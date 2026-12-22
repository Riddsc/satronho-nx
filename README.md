<!--
SPDX-FileCopyrightText: Copyright 2026 Satronho NX
SPDX-FileCopyrightText: Copyright 2025 Eden Emulator Project
SPDX-FileCopyrightText: 2018 yuzu Emulator Project
SPDX-License-Identifier: GPL-3.0-or-later
-->

<p align="center">
  <img src="dist/branding/satronho-nx.svg" alt="Satronho NX: el planeta con Samy, Troya, Ñoño, Juana y MechaRidds en órbita" width="180">
</p>

<h1 align="center">Satronho NX</h1>
<p align="center"><b>por Ridds</b> · Emulador de Nintendo Switch y Switch 2 para Windows y Android</p>

<p align="center">
  <a href="https://github.com/Riddsc/satronho-nx/releases"><b>Descargar Satronho NX</b></a>
</p>

---

Satronho NX es parte de la familia Satronho. Cada build se mide en sesiones de juego reales, con transmisión en vivo incluida, y te acompañan los guías: **MechaRidds**, **Samy**, **Troya**, **Ñoño** y **Juana**.

Es un proyecto experimental: el rendimiento y la compatibilidad cambian según el juego y el equipo.

## Lo propio de Satronho NX

- **Preparar para directo**: deja armados los shaders de un juego antes de transmitir, para que haya menos tirones en vivo.
- **Modo directo automático**: si OBS, Streamlabs o TikTok LIVE Studio están abiertos, baja la carga de los shaders. Se puede apagar.
- **Medidor Satronho**: FPS, tirones, núcleos, RAM y memoria de video, con filas, tamaño y colores a tu gusto.
- **Configuraciones sugeridas**: revisa tu equipo y te dice qué conviene. «Aplícalo por mí» lo deja listo.
- **Ficha de cada juego**: tiempo jugado, sesiones, FPS de las últimas y respaldo de partidas, que pasan entre PC y teléfono.
- **Salas Satronho**: salas privadas para jugar en línea con un código o un QR.
- **Estilo de control**: el de la consola, Xbox o PS5, con botones por nombre o por posición.
- **Los guías**: novedades, consejos y respuestas sobre el emulador.
- **Arreglos propios** para tarjetas AMD y para teléfonos con GPU Mali. El detalle está en Satronho » Novedades y en cada [release](https://github.com/Riddsc/satronho-nx/releases).

## Descargar e instalar

Entra a [Releases](https://github.com/Riddsc/satronho-nx/releases) y baja el archivo de la build con el número más alto:

| Sistema | Archivo | Qué hacer |
|---|---|---|
| Windows (64 bits) | `satronho-nx-windows-x86_64-pgo.zip` (recomendado) | Descomprime toda la carpeta y abre `satronho-nx.exe` |
| Windows (64 bits) | `satronho-nx-windows-x86_64.zip` | Úsalo si la versión recomendada te da problemas |
| Android 13 o más nuevo (arm64) | `satronho-nx-android-arm64.apk` | Instálalo; después la app avisa cuando hay una build nueva |

El APK aparece en el release unos minutos después que la versión de Windows.

También puedes abrirlo desde [Satronho Emulation](https://github.com/Riddsc/Satronho-Emulation), el hub de la familia.

**No incluye juegos, claves ni firmware.** Usa solo los que hayas obtenido legalmente.

## Tus datos

En Windows, las partidas, la configuración y la caché de shaders están en `%APPDATA%\eden`, la misma carpeta que usan Eden y Lichii. Haz un respaldo antes de probar una build nueva.

## Si algo falla

Para reportarlo, incluye:

- el número de build y el juego;
- tu procesador, tarjeta gráfica y driver, o el modelo del teléfono;
- los pasos para repetirlo y el registro de esa sesión. Revísalo antes por si trae datos personales.

No compartas juegos, claves ni firmware.

## Compilar

La [guía de compilación](docs/Build.md) está en inglés. Cómo se mantiene el proyecto: [`SATRONHO.md`](SATRONHO.md).

## Créditos y licencia

Nombre, ícono, guías y funciones de Satronho: **Ridds**.

Satronho NX parte de [Lichii](https://github.com/zortos293/Lichii), de zortos293, que a su vez viene de Eglantine (creado por Camille LaVey), Eden, yuzu y Sudachi. Se conservan sus avisos de copyright y sus licencias. El arte original de Lichii es de YOB (yobslab).

Software libre bajo la licencia GPL 3.0 o posterior: ver [`LICENSE.txt`](LICENSE.txt) y la carpeta [`LICENSES`](LICENSES). No está afiliado a Nintendo; Nintendo Switch es una marca de Nintendo.
