// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

#include <array>
#include <utility>

#include <QButtonGroup>
#include <QCoreApplication>
#include <QFrame>
#include <QHBoxLayout>
#include <QLabel>
#include <QPainter>
#include <QPainterPath>
#include <QRadioButton>
#include <QVBoxLayout>

#include "common/settings.h"
#include "yuzu/satronho/controles.h"
#include "yuzu/satronho/guides.h"

namespace Satronho::Controles {
namespace {

std::function<int()> g_reapply;

QString Tr(const char* text) {
    return QCoreApplication::translate("Satronho", text);
}

constexpr int Original = 0;
constexpr int Xbox = 1;
constexpr int Ps5 = 2;

/// A small controller with the face of `style`, like the cards of Satronho Emulation: the d-pad
/// on the left, the Satronho planet in the middle (never a brand's logo) and the four buttons.
class PadDrawing : public QWidget {
public:
    PadDrawing(int style_, QWidget* parent) : QWidget(parent), style{style_} {
        setMinimumSize(180, 110);
    }

protected:
    void paintEvent(QPaintEvent*) override {
        QPainter p(this);
        p.setRenderHint(QPainter::Antialiasing);
        const qreal w = width();
        const qreal h = height();
        const QColor body = style == Original ? QColor(0x3b, 0x3b, 0x44)
                                              : (style == Xbox ? QColor(0xe8, 0xe8, 0xec)
                                                               : QColor(0xf2, 0xf2, 0xf6));
        QPainterPath shell;
        shell.addRoundedRect(QRectF(w * 0.06, h * 0.2, w * 0.88, h * 0.66), h * 0.3, h * 0.3);
        p.fillPath(shell, body);

        // D-pad.
        const QColor dark(0x2a, 0x27, 0x35);
        const qreal dx = w * 0.27;
        const qreal dy = h * 0.52;
        const qreal a = h * 0.07;
        p.fillRect(QRectF(dx - a * 3, dy - a, a * 6, a * 2), dark);
        p.fillRect(QRectF(dx - a, dy - a * 3, a * 2, a * 6), dark);

        // The Satronho planet on the middle button.
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(0x8b, 0x5c, 0xf6));
        p.drawEllipse(QPointF(w * 0.5, h * 0.34), h * 0.07, h * 0.07);

        // Four face buttons: bottom, right, left, top.
        static constexpr std::array<std::pair<qreal, qreal>, 4> spots{
            {{0.0, 1.0}, {1.0, 0.0}, {-1.0, 0.0}, {0.0, -1.0}}};
        const qreal bx = w * 0.73;
        const qreal by = h * 0.52;
        const qreal step = h * 0.15;
        const qreal r = h * 0.08;
        for (int spot = 0; spot < 4; ++spot) {
            const QPointF c(bx + spots[spot].first * step, by + spots[spot].second * step);
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(0x1f, 0x1d, 0x27));
            p.drawEllipse(c, r, r);
            DrawFace(p, c, r, spot);
        }
    }

private:
    void DrawFace(QPainter& p, QPointF c, qreal r, int spot) const {
        static constexpr std::array<QRgb, 4> xbox{0xff5dc21e, 0xffe2231a, 0xff1e73e8, 0xfff5c400};
        static constexpr std::array<QRgb, 4> ps5{0xff7ca8f0, 0xfff0606e, 0xffe08ad0, 0xff46d1b0};
        if (style != Ps5) {
            // The console's face: B at the bottom, A right, Y left, X top. Xbox: A B X Y.
            static constexpr std::array<const char*, 4> console{"B", "A", "Y", "X"};
            static constexpr std::array<const char*, 4> letters{"A", "B", "X", "Y"};
            QFont font = p.font();
            font.setBold(true);
            font.setPixelSize(static_cast<int>(r * 1.2));
            p.setFont(font);
            p.setPen(style == Xbox ? QColor::fromRgba(xbox[spot]) : QColor(0xe0, 0xdc, 0xec));
            p.drawText(QRectF(c.x() - r, c.y() - r, r * 2, r * 2), Qt::AlignCenter,
                       QString::fromLatin1(style == Xbox ? letters[spot] : console[spot]));
            return;
        }
        QPen pen(QColor::fromRgba(ps5[spot]), r * 0.22, Qt::SolidLine, Qt::RoundCap,
                 Qt::RoundJoin);
        p.setPen(pen);
        p.setBrush(Qt::NoBrush);
        const qreal s = r * 0.45;
        switch (spot) {
        case 0:
            p.drawLine(QPointF(c.x() - s, c.y() - s), QPointF(c.x() + s, c.y() + s));
            p.drawLine(QPointF(c.x() - s, c.y() + s), QPointF(c.x() + s, c.y() - s));
            break;
        case 1:
            p.drawEllipse(c, s * 1.05, s * 1.05);
            break;
        case 2:
            p.drawRect(QRectF(c.x() - s, c.y() - s, s * 2, s * 2));
            break;
        default: {
            QPainterPath tri;
            tri.moveTo(c.x(), c.y() - s * 1.15);
            tri.lineTo(c.x() + s * 1.1, c.y() + s * 0.8);
            tri.lineTo(c.x() - s * 1.1, c.y() + s * 0.8);
            tri.closeSubpath();
            p.drawPath(tri);
            break;
        }
        }
    }

    int style;
};

QFrame* Card(QWidget* parent) {
    auto* card = new QFrame(parent);
    card->setObjectName(QStringLiteral("satronhoCard"));
    return card;
}

} // Anonymous namespace

void SetReapplyHook(std::function<int()> hook) {
    g_reapply = std::move(hook);
}

QWidget* BuildPage(QWidget* parent, std::function<void()> save_config) {
    auto* page = new QWidget(parent);
    auto* layout = new QVBoxLayout(page);
    layout->setContentsMargins(14, 14, 14, 14);
    layout->setSpacing(10);
    layout->addWidget(MakeGuideBanner(
        Speaker(GuideId::Samy),
        Tr("Elige la cara de tu mando. Con «por nombre», la A de tu mando es la A de la consola; con "
           "«por posición», el botón de la derecha es la A, como en la consola. Lo de los botones "
           "se aplica al momento a los mandos que ya tienes configurados."),
        page));

    auto* title = new QLabel(Tr("<b>Estilo de control</b>"), page);
    layout->addWidget(title);
    auto* row = new QHBoxLayout();
    auto* style_group = new QButtonGroup(page);
    const std::array<std::pair<int, QString>, 3> styles{{
        {Original, Tr("El de la consola")},
        {Xbox, QStringLiteral("Xbox Series S")},
        {Ps5, QStringLiteral("PS5")},
    }};
    const int current_style = Settings::values.satronho_pad_style.GetValue();
    for (const auto& [value, name] : styles) {
        QFrame* card = Card(page);
        auto* card_layout = new QVBoxLayout(card);
        card_layout->addWidget(new PadDrawing(value, card));
        auto* radio = new QRadioButton(name, card);
        radio->setChecked(current_style == value);
        style_group->addButton(radio, value);
        card_layout->addWidget(radio, 0, Qt::AlignHCenter);
        row->addWidget(card);
    }
    layout->addLayout(row);
    QObject::connect(style_group, &QButtonGroup::idClicked, page, [save_config](int id) {
        Settings::values.satronho_pad_style.SetValue(static_cast<u8>(id));
        if (save_config) {
            save_config();
        }
    });

    layout->addWidget(new QLabel(Tr("<b>Botones del mando</b>"), page));
    auto* names_group = new QButtonGroup(page);
    auto* by_name = new QRadioButton(
        Tr("Por nombre: la A de tu mando es la A de la consola (en PS5, la cruz es la A)"), page);
    auto* by_position =
        new QRadioButton(Tr("Por posición: el botón de la derecha es la A, como en la consola"), page);
    names_group->addButton(by_name, 1);
    names_group->addButton(by_position, 0);
    (Settings::values.satronho_pad_by_name.GetValue() ? by_name : by_position)->setChecked(true);
    layout->addWidget(by_name);
    layout->addWidget(by_position);
    auto* result = new QLabel(page);
    result->setWordWrap(true);
    layout->addWidget(result);
    QObject::connect(names_group, &QButtonGroup::idClicked, page, [save_config, result](int id) {
        const bool value = id == 1;
        if (Settings::values.satronho_pad_by_name.GetValue() == value) {
            return;
        }
        Settings::values.satronho_pad_by_name.SetValue(value);
        const int changed = g_reapply ? g_reapply() : 0;
        if (save_config) {
            save_config();
        }
        result->setText(changed > 0 ? QCoreApplication::translate("Satronho", "Listo: %n mando(s) cambiaron A/B/X/Y.", nullptr, changed)
                                    : Tr("Listo. Se aplica cuando configures tu mando."));
    });
    layout->addStretch(1);
    return page;
}

} // namespace Satronho::Controles
