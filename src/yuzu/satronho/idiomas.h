// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#pragma once

#include <string>

#include <QString>

namespace Satronho::Idiomas {

/// Puts our own texts (the guides, the Satronho windows and menus, written in Spanish) in the
/// app's language: English, French, Portuguese or Italian from dist/satronho/idiomas/<code>.json.
/// `language` is UISettings::values.language ("" = the system's). Call it after the Qt translator.
void Apply(const std::string& language);

/// "es", "en", "fr", "pt" or "it": the language our texts are shown in.
QString Code();

} // namespace Satronho::Idiomas
