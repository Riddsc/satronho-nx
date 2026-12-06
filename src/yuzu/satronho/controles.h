// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#pragma once

#include <functional>

class QWidget;

namespace Satronho::Controles {

/// What the main window does to put A/B/X/Y of the connected controllers back by name or by
/// position (InputSubsystem::ReapplyFaceButtons and reload). Returns how many players changed.
void SetReapplyHook(std::function<int()> hook);

/// The «Estilo de control» page: the controller's face (console, Xbox Series S or PS5) and whether
/// the buttons go by name or by position.
QWidget* BuildPage(QWidget* parent, std::function<void()> save_config);

} // namespace Satronho::Controles
