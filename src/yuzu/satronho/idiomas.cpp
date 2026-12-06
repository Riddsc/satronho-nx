// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#include <QCoreApplication>
#include <QFile>
#include <QHash>
#include <QJsonDocument>
#include <QJsonObject>
#include <QLocale>
#include <QTranslator>

#include "yuzu/satronho/idiomas.h"

namespace Satronho::Idiomas {
namespace {

/// Looks a text up by its Spanish original, whatever its context (each Satronho file has its own).
class JsonTranslator final : public QTranslator {
public:
    bool Load(const QString& code) {
        table.clear();
        QFile file(QStringLiteral(":/satronho/idiomas/%1.json").arg(code));
        if (!file.open(QIODevice::ReadOnly)) {
            return false;
        }
        const QJsonObject object = QJsonDocument::fromJson(file.readAll()).object();
        for (auto it = object.begin(); it != object.end(); ++it) {
            table.insert(it.key(), it.value().toString());
        }
        return !table.isEmpty();
    }

    QString translate(const char*, const char* source_text, const char*, int) const override {
        if (source_text == nullptr) {
            return {};
        }
        return table.value(QString::fromUtf8(source_text));
    }

    bool isEmpty() const override {
        return table.isEmpty();
    }

private:
    QHash<QString, QString> table;
};

JsonTranslator g_translator;
bool g_installed = false;
QString g_code = QStringLiteral("es");

} // Anonymous namespace

void Apply(const std::string& language) {
    QString name = language.empty() ? QLocale::system().name() : QString::fromStdString(language);
    QString code = name.left(2).toLower();
    if (code != QStringLiteral("es") && code != QStringLiteral("fr") && code != QStringLiteral("pt") &&
        code != QStringLiteral("it")) {
        code = QStringLiteral("en"); // the rest of the app is in English then
    }
    if (g_installed) {
        QCoreApplication::removeTranslator(&g_translator);
        g_installed = false;
    }
    g_code = code;
    if (code != QStringLiteral("es") && g_translator.Load(code)) {
        // Installed last, so it is asked first; texts it doesn't have go on to Qt's translator.
        g_installed = QCoreApplication::installTranslator(&g_translator);
    }
}

QString Code() {
    return g_code;
}

} // namespace Satronho::Idiomas
