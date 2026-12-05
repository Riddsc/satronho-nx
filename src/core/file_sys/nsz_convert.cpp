// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#include <array>
#include <cstring>
#include <memory>
#include <optional>
#include <span>
#include <vector>

#include <openssl/evp.h>

#include "common/fs/file.h"
#include "common/fs/fs.h"
#include "common/logging.h"
#include "core/crypto/ncz_decompressor.h"
#include "core/file_sys/nsz_convert.h"
#include "core/file_sys/partition_filesystem.h"
#include "core/file_sys/vfs/vfs.h"
#include "core/loader/loader.h"

namespace FileSys {

namespace {

struct Entry {
    std::string name;
    VirtualFile source;
    bool ncz;
    u64 size;
};

bool EndsWith(const std::string& s, std::string_view suffix) {
    return s.size() >= suffix.size() && s.compare(s.size() - suffix.size(), suffix.size(), suffix) == 0;
}

// The 16 bytes a content NCA's name carries (the start of its SHA-256), if the name has them.
std::optional<std::array<u8, 16>> HashFromName(const std::string& name) {
    const auto dot = name.find('.');
    if (dot != 32) return std::nullopt;
    std::array<u8, 16> out{};
    for (std::size_t i = 0; i < 16; ++i) {
        const auto nibble = [](char c) -> int {
            if (c >= '0' && c <= '9') return c - '0';
            if (c >= 'a' && c <= 'f') return c - 'a' + 10;
            if (c >= 'A' && c <= 'F') return c - 'A' + 10;
            return -1;
        };
        const int hi = nibble(name[i * 2]);
        const int lo = nibble(name[i * 2 + 1]);
        if (hi < 0 || lo < 0) return std::nullopt;
        out[i] = static_cast<u8>((hi << 4) | lo);
    }
    return out;
}

// Lists what the NSP will hold. Empty when `file` is not a PFS0 or has no solid NCZ.
std::vector<Entry> Plan(const VirtualFile& file) {
    if (!file) return {};
    PartitionFilesystem pfs{file};
    if (pfs.GetStatus() != Loader::ResultStatus::Success) return {};

    std::vector<Entry> entries;
    bool any_solid = false;
    for (const auto& f : pfs.GetFiles()) {
        const auto name = f->GetName();
        if (EndsWith(name, ".ncz")) {
            const u64 size = Core::Crypto::NCZDecompressedSize(f);
            if (size == 0) {
                LOG_ERROR(Loader, "NSZ to NSP: {} is not a valid NCZ", name);
                return {};
            }
            any_solid |= !Core::Crypto::IsBlockCompressedNCZ(f);
            entries.push_back({name.substr(0, name.size() - 4) + ".nca", f, true, size});
        } else {
            entries.push_back({name, f, false, f->GetSize()});
        }
    }
    if (!any_solid) return {};
    return entries;
}

std::vector<u8> BuildHeader(const std::vector<Entry>& entries) {
    std::vector<u8> strings;
    std::vector<u32> name_offsets;
    for (const auto& e : entries) {
        name_offsets.push_back(static_cast<u32>(strings.size()));
        strings.insert(strings.end(), e.name.begin(), e.name.end());
        strings.push_back(0);
    }
    const std::size_t fixed = 0x10 + 0x18 * entries.size();
    // Pad the string table so the data starts on a 0x20 boundary, as nsz and other tools do.
    while ((fixed + strings.size()) % 0x20 != 0) strings.push_back(0);

    std::vector<u8> header(fixed + strings.size(), 0);
    const auto put32 = [&](std::size_t at, u32 v) { std::memcpy(header.data() + at, &v, 4); };
    const auto put64 = [&](std::size_t at, u64 v) { std::memcpy(header.data() + at, &v, 8); };
    std::memcpy(header.data(), "PFS0", 4);
    put32(4, static_cast<u32>(entries.size()));
    put32(8, static_cast<u32>(strings.size()));
    u64 offset = 0;
    for (std::size_t i = 0; i < entries.size(); ++i) {
        const std::size_t at = 0x10 + 0x18 * i;
        put64(at, offset);
        put64(at + 8, entries[i].size);
        put32(at + 16, name_offsets[i]);
        offset += entries[i].size;
    }
    std::memcpy(header.data() + fixed, strings.data(), strings.size());
    return header;
}

} // Anonymous namespace

u64 SolidNszOutputSize(const VirtualFile& file) {
    const auto entries = Plan(file);
    if (entries.empty()) return 0;
    u64 total = BuildHeader(entries).size();
    for (const auto& e : entries) total += e.size;
    return total;
}

NszConvertResult ConvertNszToNsp(const VirtualFile& file, const std::string& out_path,
                                 const std::function<bool(u64, u64)>& progress) {
    const auto entries = Plan(file);
    if (entries.empty()) return NszConvertResult::NotNsz;

    const auto header = BuildHeader(entries);
    u64 total = header.size();
    for (const auto& e : entries) total += e.size;

    const std::string temp_path = out_path + ".parcial";
    NszConvertResult result = NszConvertResult::Success;
    {
        Common::FS::IOFile out{temp_path, Common::FS::FileAccessMode::Write,
                               Common::FS::FileType::BinaryFile};
        if (!out.IsOpen()) {
            LOG_ERROR(Loader, "NSZ to NSP: cannot create {}", temp_path);
            return NszConvertResult::WriteError;
        }

        u64 done = 0;
        bool cancelled = false;
        bool write_failed = false;
        const auto write = [&](std::span<const u8> data) {
            if (out.WriteSpan(data) != data.size()) {
                write_failed = true;
                return false;
            }
            done += data.size();
            if (!progress(done, total)) {
                cancelled = true;
                return false;
            }
            return true;
        };

        if (!write(header)) {
            result = cancelled ? NszConvertResult::Cancelled : NszConvertResult::WriteError;
        }

        std::unique_ptr<EVP_MD_CTX, decltype(&EVP_MD_CTX_free)> sha{EVP_MD_CTX_new(),
                                                                   &EVP_MD_CTX_free};
        for (std::size_t i = 0; i < entries.size() && result == NszConvertResult::Success; ++i) {
            const auto& e = entries[i];
            const u64 start = done;
            if (e.ncz) {
                const auto expected = HashFromName(e.name);
                if (expected) EVP_DigestInit_ex(sha.get(), EVP_sha256(), nullptr);
                const bool ok = Core::Crypto::StreamNCZ(e.source, [&](std::span<const u8> data) {
                    if (expected) EVP_DigestUpdate(sha.get(), data.data(), data.size());
                    return write(data);
                });
                if (!ok || done - start != e.size) {
                    result = cancelled      ? NszConvertResult::Cancelled
                             : write_failed ? NszConvertResult::WriteError
                                            : NszConvertResult::BadData;
                    LOG_ERROR(Loader, "NSZ to NSP: could not decompress {}", e.name);
                    break;
                }
                if (expected) {
                    std::array<u8, 32> digest{};
                    unsigned int length = 0;
                    EVP_DigestFinal_ex(sha.get(), digest.data(), &length);
                    if (std::memcmp(digest.data(), expected->data(), expected->size()) != 0) {
                        LOG_ERROR(Loader, "NSZ to NSP: {} does not match its hash", e.name);
                        result = NszConvertResult::HashMismatch;
                        break;
                    }
                }
            } else {
                std::vector<u8> buf(4 * 1024 * 1024);
                for (u64 off = 0; off < e.size;) {
                    const std::size_t n =
                        static_cast<std::size_t>(std::min<u64>(buf.size(), e.size - off));
                    if (e.source->Read(buf.data(), n, off) != n) {
                        result = NszConvertResult::BadData;
                        break;
                    }
                    if (!write(std::span<const u8>(buf.data(), n))) {
                        result = cancelled ? NszConvertResult::Cancelled
                                           : NszConvertResult::WriteError;
                        break;
                    }
                    off += n;
                }
            }
        }
        if (result == NszConvertResult::Success && !out.Flush()) {
            result = NszConvertResult::WriteError;
        }
    }

    if (result != NszConvertResult::Success) {
        Common::FS::RemoveFile(temp_path);
        return result;
    }
    Common::FS::RemoveFile(out_path);
    if (!Common::FS::RenameFile(temp_path, out_path)) {
        Common::FS::RemoveFile(temp_path);
        return NszConvertResult::WriteError;
    }
    LOG_INFO(Loader, "NSZ to NSP: wrote {} ({} bytes)", out_path, total);
    return NszConvertResult::Success;
}

} // namespace FileSys
