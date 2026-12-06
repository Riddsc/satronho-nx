// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#include <cstring>
#include <memory>
#include <random>
#include <utility>
#include <vector>

#include <QApplication>
#include <QClipboard>
#include <QComboBox>
#include <QCoreApplication>
#include <QDialog>
#include <QDir>
#include <QFileDialog>
#include <QFont>
#include <QHBoxLayout>
#include <QHostAddress>
#include <QImage>
#include <QLabel>
#include <QLineEdit>
#include <QNetworkAccessManager>
#include <QNetworkInterface>
#include <QNetworkReply>
#include <QNetworkRequest>
#include <QPixmap>
#include <QPushButton>
#include <QRegularExpression>
#include <QSpinBox>
#include <QStandardPaths>
#include <QTabWidget>
#include <QVBoxLayout>
#include <QtConcurrentRun>

#include "common/announce_multiplayer_room.h"
#include "common/settings.h"
#include "core/core.h"
#include "core/internal_network/network_interface.h"
#include "network/network.h"
#include "network/room.h"
#include "network/room_member.h"
#include "network/verify_user.h"
#include "qt_common/config/uisettings.h"
#include "qt_common/qt_common.h"
#include "yuzu/multiplayer/message.h"
#include "yuzu/satronho/guides.h"
#include "yuzu/satronho/qrcodegen.hpp"
#include "yuzu/satronho/salas.h"

namespace Satronho::Salas {
namespace {

constexpr char Alphabet[] = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
constexpr u8 Version = 0x10;
constexpr u8 CustomPort = 0x01;

QString Tr(const char* text) {
    return QCoreApplication::translate("Satronho", text);
}

u8 Check(const std::vector<u8>& bytes) {
    u8 check = 0x5A;
    for (const u8 b : bytes) {
        check = static_cast<u8>(static_cast<u8>((check << 1) | (check >> 7)) ^ b);
    }
    return check;
}

QString ToBase32(const std::vector<u8>& bytes) {
    QString out;
    u32 buffer = 0;
    int bits = 0;
    for (const u8 b : bytes) {
        buffer = (buffer << 8) | b;
        bits += 8;
        while (bits >= 5) {
            bits -= 5;
            out += QLatin1Char(Alphabet[(buffer >> bits) & 31]);
        }
    }
    if (bits > 0) {
        out += QLatin1Char(Alphabet[(buffer << (5 - bits)) & 31]);
    }
    return out;
}

std::optional<std::vector<u8>> FromBase32(const QString& letters) {
    std::vector<u8> out;
    u32 buffer = 0;
    int bits = 0;
    for (const QChar c : letters) {
        const char* found = std::strchr(Alphabet, c.toLatin1());
        if (c.toLatin1() == 0 || found == nullptr) {
            return std::nullopt;
        }
        buffer = (buffer << 5) | static_cast<u32>(found - Alphabet);
        bits += 5;
        if (bits >= 8) {
            bits -= 8;
            out.push_back(static_cast<u8>((buffer >> bits) & 0xFF));
        }
    }
    return out;
}

/// The last invitation made here, to show it again while that room is open.
QString g_last_code;

bool RoomOpen() {
    const auto room = Network::GetRoom().lock();
    return room && room->GetState() == Network::Room::State::Open;
}

/// A way in to this computer: a private network (Tailscale, ZeroTier), the internet or the house.
struct Route {
    enum class Kind { Private, Internet, Home };
    Kind kind;
    QString name;
    QHostAddress address;
};

bool InRange(const QHostAddress& a, const char* net, int prefix) {
    return a.isInSubnet(QHostAddress(QString::fromLatin1(net)), prefix);
}

std::vector<Route> LocalRoutes() {
    std::vector<Route> routes;
    for (const QNetworkInterface& iface : QNetworkInterface::allInterfaces()) {
        const auto flags = iface.flags();
        if (!flags.testFlag(QNetworkInterface::IsUp) || !flags.testFlag(QNetworkInterface::IsRunning) ||
            flags.testFlag(QNetworkInterface::IsLoopBack)) {
            continue;
        }
        const QString name = iface.humanReadableName();
        for (const QNetworkAddressEntry& entry : iface.addressEntries()) {
            const QHostAddress ip = entry.ip();
            if (ip.protocol() != QAbstractSocket::IPv4Protocol || ip.isLoopback() ||
                InRange(ip, "169.254.0.0", 16)) {
                continue;
            }
            if (InRange(ip, "100.64.0.0", 10) || name.contains(QStringLiteral("tailscale"), Qt::CaseInsensitive)) {
                routes.push_back({Route::Kind::Private, Tr("Tailscale (%1)").arg(ip.toString()), ip});
            } else if (name.contains(QStringLiteral("zerotier"), Qt::CaseInsensitive)) {
                routes.push_back({Route::Kind::Private, Tr("ZeroTier (%1)").arg(ip.toString()), ip});
            } else if (InRange(ip, "10.0.0.0", 8) || InRange(ip, "172.16.0.0", 12) ||
                       InRange(ip, "192.168.0.0", 16)) {
                routes.push_back({Route::Kind::Home, Tr("Tu red de casa (%1)").arg(ip.toString()), ip});
            } else {
                routes.push_back({Route::Kind::Internet, Tr("Internet (%1)").arg(ip.toString()), ip});
            }
        }
    }
    return routes;
}

QPixmap QrPixmap(const QString& text, int scale) {
    const auto qr = qrcodegen::QrCode::encodeText(text.toUtf8().constData(), qrcodegen::QrCode::Ecc::MEDIUM);
    const int border = 4;
    const int size = qr.getSize() + border * 2;
    QImage image(size, size, QImage::Format_RGB32);
    image.fill(Qt::white);
    for (int y = 0; y < qr.getSize(); ++y) {
        for (int x = 0; x < qr.getSize(); ++x) {
            if (qr.getModule(x, y)) {
                image.setPixel(x + border, y + border, qRgb(0x15, 0x13, 0x1f));
            }
        }
    }
    return QPixmap::fromImage(image.scaled(size * scale, size * scale, Qt::KeepAspectRatio, Qt::FastTransformation));
}

QString InviteMessage(const QString& code) {
    return Tr("¡Te invito a jugar en mi sala de Satronho NX!\nCódigo: %1\nEn Satronho NX: Salas "
              "Satronho » Unirme con código (en el celular también puedes leer el QR). Sirve "
              "mientras mi sala esté abierta.")
        .arg(code);
}

class SalasDialog : public QDialog {
public:
    SalasDialog(QWidget* parent, std::function<bool()> close_room_, std::function<void()> save_config_)
        : QDialog(parent), close_room{std::move(close_room_)}, save_config{std::move(save_config_)} {
        setWindowTitle(Tr("Salas Satronho"));
        setObjectName(QStringLiteral("satronhoHub"));
        setStyleSheet(QStringLiteral(
            "QDialog#satronhoHub { background-color: #15131f; }"
            "QDialog#satronhoHub QLabel { color: #ebe8f5; }"
            "QLineEdit, QComboBox, QSpinBox { background: #232036; color: #ffffff; border: 1px solid #3a3360;"
            " border-radius: 9px; padding: 7px 10px; }"
            "QPushButton { background: #2b2550; color: #ffffff; border: none; border-radius: 9px; padding: 8px 14px; }"
            "QPushButton:hover { background: #3a3270; }"
            "QPushButton#satronhoPrimary { background: #4fd1c5; color: #0e1a1a; font-weight: 700; }"
            "QTabWidget::pane { border: 1px solid #2c2842; border-radius: 10px; background: #1b1829; }"
            "QTabBar::tab { background: #1b1829; color: #a9a4c2; padding: 9px 18px; border: 1px solid #2c2842;"
            " border-bottom: none; border-top-left-radius: 9px; border-top-right-radius: 9px; margin-right: 4px; }"
            "QTabBar::tab:selected { background: #262140; color: #ffffff; }"));
        resize(720, 640);

        auto* layout = new QVBoxLayout(this);
        layout->addWidget(MakeGuideBanner(
            Speaker(GuideId::Troya),
            Tr("Aquí juegas en línea con quien tú quieras, en salas privadas de Satronho. Crea una "
               "sala y manda el código o el QR, o únete con el código que te mandaron. La lista "
               "pública de salas sigue en Multijugador, como en Eden."),
            this));
        tabs = new QTabWidget(this);
        tabs->addTab(BuildCreate(), Tr("Crear sala"));
        tabs->addTab(BuildJoin(), Tr("Unirme con código"));
        layout->addWidget(tabs);

        if (RoomOpen() && !g_last_code.isEmpty()) {
            ShowInvite(g_last_code);
        }
        FetchPublicAddress();
    }

private:
    QWidget* BuildCreate() {
        auto* page = new QWidget(this);
        auto* layout = new QVBoxLayout(page);
        layout->addWidget(new QLabel(Tr("Tu nombre en la sala"), page));
        host_nick = new QLineEdit(Nickname(), page);
        host_nick->setMaxLength(20);
        layout->addWidget(host_nick);
        layout->addWidget(new QLabel(Tr("¿Por dónde van a entrar tus amigos?"), page));
        route_box = new QComboBox(page);
        for (const Route& route : LocalRoutes()) {
            AddRoute(route);
        }
        layout->addWidget(route_box);
        route_note = new QLabel(page);
        route_note->setWordWrap(true);
        route_note->setStyleSheet(QStringLiteral("color: #b9b2cc;"));
        layout->addWidget(route_note);
        connect(route_box, &QComboBox::currentIndexChanged, this, [this] { UpdateRouteNote(); });

        auto* players_row = new QHBoxLayout();
        players_row->addWidget(new QLabel(Tr("Jugadores (contándote)"), page));
        players = new QSpinBox(page);
        players->setRange(2, 16);
        players->setValue(4);
        players_row->addWidget(players);
        players_row->addStretch(1);
        layout->addLayout(players_row);

        auto* create = new QPushButton(Tr("Crear sala e invitar"), page);
        create->setObjectName(QStringLiteral("satronhoPrimary"));
        connect(create, &QPushButton::clicked, this, [this] { Host(); });
        layout->addWidget(create);

        invite_panel = new QWidget(page);
        auto* invite = new QVBoxLayout(invite_panel);
        invite->addWidget(new QLabel(Tr("Tu invitación (mándala solo por chats privados):"), invite_panel));
        code_label = new QLabel(invite_panel);
        QFont mono(QStringLiteral("Consolas"));
        mono.setStyleHint(QFont::Monospace);
        mono.setPointSize(20);
        mono.setBold(true);
        code_label->setFont(mono);
        code_label->setStyleSheet(QStringLiteral("color: #4fd1c5;"));
        code_label->setTextInteractionFlags(Qt::TextSelectableByMouse);
        invite->addWidget(code_label, 0, Qt::AlignHCenter);
        qr_label = new QLabel(invite_panel);
        invite->addWidget(qr_label, 0, Qt::AlignHCenter);
        auto* buttons = new QHBoxLayout();
        auto* copy = new QPushButton(Tr("Copiar invitación"), invite_panel);
        connect(copy, &QPushButton::clicked, this, [this] {
            QApplication::clipboard()->setText(InviteMessage(code_label->text()));
            copy_note->setText(Tr("Copiada: pégala en WhatsApp o donde quieras."));
        });
        auto* save_qr = new QPushButton(Tr("Guardar el QR"), invite_panel);
        connect(save_qr, &QPushButton::clicked, this, [this] { SaveQr(); });
        auto* close = new QPushButton(Tr("Cerrar la sala"), invite_panel);
        connect(close, &QPushButton::clicked, this, [this] {
            if (close_room && close_room()) {
                g_last_code.clear();
                invite_panel->hide();
            }
        });
        buttons->addWidget(copy);
        buttons->addWidget(save_qr);
        buttons->addWidget(close);
        invite->addLayout(buttons);
        copy_note = new QLabel(invite_panel);
        invite->addWidget(copy_note);
        invite_panel->hide();
        layout->addWidget(invite_panel);
        layout->addStretch(1);
        UpdateRouteNote();
        return page;
    }

    QWidget* BuildJoin() {
        auto* page = new QWidget(this);
        auto* layout = new QVBoxLayout(page);
        layout->addWidget(new QLabel(Tr("Tu nombre en la sala"), page));
        join_nick = new QLineEdit(Nickname(), page);
        join_nick->setMaxLength(20);
        layout->addWidget(join_nick);
        layout->addWidget(new QLabel(Tr("Código de la invitación"), page));
        code_edit = new QLineEdit(page);
        code_edit->setPlaceholderText(QStringLiteral("SAT-XXXXX-XXXXX-XXXXX"));
        layout->addWidget(code_edit);
        auto* join = new QPushButton(Tr("Unirme"), page);
        join->setObjectName(QStringLiteral("satronhoPrimary"));
        connect(join, &QPushButton::clicked, this, [this] { Join(); });
        layout->addWidget(join);
        join_note = new QLabel(page);
        join_note->setWordWrap(true);
        layout->addWidget(join_note);
        layout->addStretch(1);
        return page;
    }

    static QString Nickname() {
        QString nick = QString::fromStdString(UISettings::values.multiplayer_nickname.GetValue());
        if (nick.isEmpty()) {
            nick = QString::fromStdString(Settings::values.eden_username.GetValue());
        }
        return nick;
    }

    static bool ValidNick(const QString& nick) {
        static const QRegularExpression regex(QStringLiteral("^[a-zA-Z0-9._ -]{4,20}$"));
        return regex.match(nick).hasMatch();
    }

    void AddRoute(const Route& route) {
        routes.push_back(route);
        route_box->addItem(route.name);
        // Lo que más suele servir va primero: una red privada, después internet, después la casa.
        int best = 0;
        for (int i = 1; i < static_cast<int>(routes.size()); ++i) {
            if (routes[i].kind < routes[best].kind) {
                best = i;
            }
        }
        if (!host_started) {
            route_box->setCurrentIndex(best);
        }
    }

    void FetchPublicAddress() {
        auto* manager = new QNetworkAccessManager(this);
        QNetworkReply* reply = manager->get(QNetworkRequest(QUrl(QStringLiteral("https://api.ipify.org"))));
        connect(reply, &QNetworkReply::finished, this, [this, reply] {
            reply->deleteLater();
            const QHostAddress ip(QString::fromLatin1(reply->readAll()).trimmed());
            if (reply->error() != QNetworkReply::NoError || ip.protocol() != QAbstractSocket::IPv4Protocol) {
                public_note = Tr("No pude saber la dirección de tu internet; si eliges internet, "
                                 "revisa que tengas conexión.");
                UpdateRouteNote();
                return;
            }
            for (const Route& route : routes) {
                if (route.address == ip) {
                    public_direct = true; // this computer has the public address itself
                    UpdateRouteNote();
                    return;
                }
            }
            AddRoute({Route::Kind::Internet, Tr("Internet (%1)").arg(ip.toString()), ip});
            UpdateRouteNote();
        });
    }

    void UpdateRouteNote() {
        const int i = route_box->currentIndex();
        if (i < 0 || i >= static_cast<int>(routes.size())) {
            route_note->setText(public_note.isEmpty() ? Tr("Buscando tus conexiones…") : public_note);
            return;
        }
        const Route& route = routes[i];
        QString text;
        switch (route.kind) {
        case Route::Kind::Private:
            text = Tr("Bien: entran los amigos que estén en tu misma red privada. No hace falta "
                      "abrir puertos.");
            break;
        case Route::Kind::Home:
            text = Tr("Así solo entran los que estén conectados a tu mismo Wi-Fi o cable. Para "
                      "otra casa elige internet o usa Tailscale (gratis).");
            break;
        case Route::Kind::Internet:
            text = public_direct
                       ? Tr("Tu equipo tiene la dirección de internet directa: solo deja pasar "
                            "Satronho NX en el firewall de Windows.")
                       : Tr("Para que entren desde otra casa, tu módem debe dejar pasar el puerto "
                            "UDP %1 hacia este equipo (reenvío de puertos). Si tu internet usa "
                            "CGNAT (pasa mucho), no se puede: usa Tailscale.")
                             .arg(Network::DefaultRoomPort);
            break;
        }
        route_note->setText(text);
    }

    void Host() {
        const QString nick = host_nick->text().trimmed();
        if (!ValidNick(nick)) {
            NetworkMessage::ErrorManager::ShowError(NetworkMessage::ErrorManager::USERNAME_NOT_VALID);
            return;
        }
        const int i = route_box->currentIndex();
        if (i < 0 || i >= static_cast<int>(routes.size())) {
            return;
        }
        if (!Network::GetSelectedNetworkInterface()) {
            NetworkMessage::ErrorManager::ShowError(NetworkMessage::ErrorManager::NO_INTERFACE_SELECTED);
            return;
        }
        if (QtCommon::system->IsPoweredOn() && !NetworkMessage::WarnGameRunning()) {
            return;
        }
        const auto member = Network::GetRoomMember().lock();
        const auto room = Network::GetRoom().lock();
        if (!member || !room) {
            return;
        }
        if (member->GetState() == Network::RoomMember::State::Joining) {
            return;
        }
        if (member->IsConnected() || RoomOpen()) {
            if (!close_room || !close_room()) {
                return;
            }
        }

        std::random_device device;
        std::array<u8, 3> secret{};
        for (auto& b : secret) {
            b = static_cast<u8>(device() & 0xFF);
        }
        const std::string password = PasswordFor(secret);
        const u16 port = Network::DefaultRoomPort;
        const AnnounceMultiplayerRoom::GameInfo game{.name = "Satronho NX", .id = 0, .version = ""};
        const bool created = room->Create(
            Tr("Sala de %1").arg(nick).toStdString(), Tr("Sala privada de Satronho").toStdString(), "",
            port, password, static_cast<u32>(players->value()), Settings::values.eden_username.GetValue(),
            game, std::make_unique<Network::VerifyUser::NullBackend>(), {});
        if (!created) {
            NetworkMessage::ErrorManager::ShowError(NetworkMessage::ErrorManager::COULD_NOT_CREATE_ROOM);
            return;
        }
        member->Join(nick.toStdString(), "127.0.0.1", port, 0, Network::NoPreferredIP, password);
        host_started = true;

        UISettings::values.multiplayer_nickname = nick.toStdString();
        if (save_config) {
            save_config();
        }
        const quint32 v4 = routes[i].address.toIPv4Address();
        const std::array<u8, 4> ip{static_cast<u8>(v4 >> 24), static_cast<u8>(v4 >> 16),
                                   static_cast<u8>(v4 >> 8), static_cast<u8>(v4)};
        g_last_code = EncodeInvite(ip, port, secret);
        ShowInvite(g_last_code);
    }

    void ShowInvite(const QString& code) {
        code_label->setText(code);
        qr_label->setPixmap(QrPixmap(code, 6));
        copy_note->clear();
        invite_panel->show();
        tabs->setCurrentIndex(0);
    }

    void SaveQr() {
        const QString folder =
            QStandardPaths::writableLocation(QStandardPaths::PicturesLocation) + QStringLiteral("/Satronho NX");
        QDir().mkpath(folder);
        const QString suggested = folder + QStringLiteral("/Sala Satronho.png");
        const QString path = QFileDialog::getSaveFileName(this, Tr("Guardar el QR"), suggested,
                                                          QStringLiteral("PNG (*.png)"));
        if (!path.isEmpty()) {
            QrPixmap(code_label->text(), 10).save(path, "PNG");
            copy_note->setText(Tr("QR guardado: mándalo como imagen y en el celular se lee con «Leer QR "
                                  "de una imagen»."));
        }
    }

    void Join() {
        const QString nick = join_nick->text().trimmed();
        if (!ValidNick(nick)) {
            NetworkMessage::ErrorManager::ShowError(NetworkMessage::ErrorManager::USERNAME_NOT_VALID);
            return;
        }
        const auto invite = DecodeInvite(code_edit->text());
        if (!invite) {
            join_note->setText(Tr("Ese código no se ve bien. Revisa que esté completo (empieza por "
                                  "SAT y tiene 15 letras y números después)."));
            return;
        }
        if (!Network::GetSelectedNetworkInterface()) {
            NetworkMessage::ErrorManager::ShowError(NetworkMessage::ErrorManager::NO_INTERFACE_SELECTED);
            return;
        }
        if (QtCommon::system->IsPoweredOn() && !NetworkMessage::WarnGameRunning()) {
            return;
        }
        const auto member = Network::GetRoomMember().lock();
        if (!member || member->GetState() == Network::RoomMember::State::Joining) {
            return;
        }
        if ((member->IsConnected() || RoomOpen()) && (!close_room || !close_room())) {
            return;
        }
        UISettings::values.multiplayer_nickname = nick.toStdString();
        if (save_config) {
            save_config();
        }
        const std::string address = QStringLiteral("%1.%2.%3.%4")
                                        .arg(invite->ip[0])
                                        .arg(invite->ip[1])
                                        .arg(invite->ip[2])
                                        .arg(invite->ip[3])
                                        .toStdString();
        const std::string nickname = nick.toStdString();
        const std::string password = invite->password;
        const u16 port = invite->port;
        // Joining waits for the room; the Multiplayer window takes over when it answers.
        (void)QtConcurrent::run([nickname, address, port, password] {
            if (const auto room_member = Network::GetRoomMember().lock()) {
                room_member->Join(nickname, address.c_str(), port, 0, Network::NoPreferredIP, password);
            }
        });
        accept();
    }

    std::function<bool()> close_room;
    std::function<void()> save_config;
    std::vector<Route> routes;
    bool host_started = false;
    bool public_direct = false;
    QString public_note;

    QTabWidget* tabs{};
    QLineEdit* host_nick{};
    QComboBox* route_box{};
    QLabel* route_note{};
    QSpinBox* players{};
    QWidget* invite_panel{};
    QLabel* code_label{};
    QLabel* qr_label{};
    QLabel* copy_note{};
    QLineEdit* join_nick{};
    QLineEdit* code_edit{};
    QLabel* join_note{};
};

} // Anonymous namespace

std::string PasswordFor(const std::array<u8, 3>& secret) {
    return ToBase32({secret[0], secret[1], secret[2]}).toStdString();
}

QString EncodeInvite(const std::array<u8, 4>& ip, u16 port, const std::array<u8, 3>& secret) {
    std::vector<u8> bytes{static_cast<u8>(Version | (port != Network::DefaultRoomPort ? CustomPort : 0)),
                          ip[0], ip[1], ip[2], ip[3], secret[0], secret[1], secret[2]};
    if (port != Network::DefaultRoomPort) {
        bytes.push_back(static_cast<u8>(port >> 8));
        bytes.push_back(static_cast<u8>(port & 0xFF));
    }
    bytes.push_back(Check(bytes));
    const QString letters = ToBase32(bytes);
    QString code = QStringLiteral("SAT");
    for (int i = 0; i < letters.size(); i += 5) {
        code += QLatin1Char('-') + letters.mid(i, 5);
    }
    return code;
}

std::optional<Invite> DecodeInvite(const QString& text) {
    QString letters;
    for (const QChar c : text.toUpper()) {
        if (c.isLetterOrNumber()) {
            letters += c;
        }
    }
    if (letters.startsWith(QStringLiteral("SATRONHO"))) {
        letters.remove(0, 8);
    } else if (letters.startsWith(QStringLiteral("SAT"))) {
        letters.remove(0, 3);
    }
    if (letters.size() != 15 && letters.size() != 18) {
        return std::nullopt;
    }
    auto bytes = FromBase32(letters);
    if (!bytes || bytes->size() < 9) {
        return std::nullopt;
    }
    const bool custom_port = ((*bytes)[0] & CustomPort) != 0;
    const size_t size = custom_port ? 11 : 9;
    if (((*bytes)[0] & 0xF0) != Version || bytes->size() < size) {
        return std::nullopt;
    }
    bytes->resize(size);
    const u8 check = bytes->back();
    bytes->pop_back();
    if (Check(*bytes) != check) {
        return std::nullopt;
    }
    Invite invite;
    invite.ip = {(*bytes)[1], (*bytes)[2], (*bytes)[3], (*bytes)[4]};
    invite.port = custom_port ? static_cast<u16>(((*bytes)[8] << 8) | (*bytes)[9]) : Network::DefaultRoomPort;
    invite.password = PasswordFor({(*bytes)[5], (*bytes)[6], (*bytes)[7]});
    return invite;
}

void Open(QWidget* parent, std::function<bool()> close_room, std::function<void()> save_config) {
    SalasDialog dialog(parent, std::move(close_room), std::move(save_config));
    dialog.exec();
}

} // namespace Satronho::Salas
