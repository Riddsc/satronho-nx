// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#pragma once

#include <functional>
#include <string>

#include "common/common_types.h"
#include "core/file_sys/vfs/vfs_types.h"

namespace FileSys {

enum class NszConvertResult : int {
    Success = 0,
    Cancelled = 1,
    NotNsz = 2,
    WriteError = 3,
    BadData = 4,
    HashMismatch = 5,
};

/**
 * Size of the NSP that ConvertNszToNsp would write for `file`, or 0 when there is nothing to
 * convert: not a PFS0 container, or no solid NCZ in it (a plain NSP or an `nsz -B` NSZ already
 * plays as it is).
 */
[[nodiscard]] u64 SolidNszOutputSize(const VirtualFile& file);

/**
 * Rebuilds an NSZ as the NSP it came from, like `nsz -D`: every `<id>.ncz` becomes `<id>.nca`
 * and each one is checked against the SHA-256 its name carries. Writes `out_path` + ".parcial"
 * and renames it to `out_path` only once everything checked out. `progress(done, total)` returns
 * false to cancel.
 */
NszConvertResult ConvertNszToNsp(const VirtualFile& file, const std::string& out_path,
                                 const std::function<bool(u64, u64)>& progress);

} // namespace FileSys
