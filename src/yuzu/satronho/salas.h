// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#pragma once

#include <array>
#include <functional>
#include <optional>
#include <string>

#include <QString>

#include "common/common_types.h"

class QWidget;

namespace Satronho::Salas {

/// What a Satronho invitation carries: where the room is and its password. The same code works in
/// Satronho NX for Windows and for Android (Salas.kt uses the same format).
struct Invite {
    std::array<u8, 4> ip{};
    u16 port{};
    std::string password; ///< Five letters, made from three random bytes.
};

/// «SAT-XXXXX-XXXXX-XXXXX» (a few more letters when the port is not the usual one).
QString EncodeInvite(const std::array<u8, 4>& ip, u16 port, const std::array<u8, 3>& secret);

/// Reads a code typed or pasted by a person (spaces, dashes and lower case are fine).
std::optional<Invite> DecodeInvite(const QString& text);

/// The password a room hosted with `secret` uses.
std::string PasswordFor(const std::array<u8, 3>& secret);

/// The «Salas Satronho» window: create a private room and invite with a code or a QR, or join one
/// with a code. `close_room` asks to close the room that is open (MultiplayerState::OnCloseRoom).
void Open(QWidget* parent, std::function<bool()> close_room, std::function<void()> save_config);

} // namespace Satronho::Salas
