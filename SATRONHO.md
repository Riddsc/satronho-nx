# Satronho NX: cómo se mantiene y qué hemos aprendido

Satronho NX es el fork de Riddsc de **Lichii** (zortos293/Lichii, emulador experimental de Switch 2,
que a su vez viene de Eglantine → Eden → yuzu/Sudachi). Este archivo es la memoria técnica del
proyecto: léelo antes de tocar algo.

## Repositorio y ramas

- `Riddsc/satronho-nx`, rama **`main`** = Satronho NX. La rama `nx2` es una copia vieja de Lichii; no se usa.
- `main` **no comparte historia git con Lichii**: empezó como snapshot de Lichii `588bfa6`.
  `git merge-base main lichii/nx2` sale vacío. Por eso **no se hace merge**; se aplican diffs.
- Último commit de Lichii integrado: **`31b7d67e`** (2026-11-12, #1479; build 45 —la 44 falló por una función sin usar—: 52 commits, entre
  ellos #1441 búferes uniformes, #1479 lecturas sin bloqueos, #1449/#1450 cierre, #1485 agua OoT,
  #1493/#1508 generación de cuadros). **Excluido además:** `5b099465` #1365 (tema Lichii Dark,
  ventana What's new, logo de Lichii en Acerca de; forzaba el cambio de tema): se revierte en un
  worktree de lichii/nx2 (`git revert -n`, conflicto en style.qrc → borrar, uisettings.h → dejar
  solo `show_low_ram_warning`) y se aplica el diff 4d884cbb..worktree con
  `--exclude=src/common/recommended_settings.h --exclude='dist/qt_themes/lichii/*'
  --exclude='dist/lichii_wordmark*'`. `IsLichiiTheme()` vive en game_list_p.h (#1371 lo usa;
  siempre falso). Antes:
- Último commit de Lichii integrado antes: **`4d884cbb`** (2026-11-11, #1232; build 38: medidor
  rediseñado #1345, HDR nativo #1326, perfiles DLSS #1249, pipelines con límite de RAM #1334,
  casa de la guardia de OoT #1313, falta de memoria en OoT #1210, chasquido de la ocarina #1196).
  **Excluidos a propósito** (revertidos tras aplicar el diff; vuelve a revertirlos al integrar):
  `290da9e8` #1253 (carpeta de datos propia de Lichii: seguimos en `%APPDATA%\eden`),
  `467e7724` #1200 + `093e264c` #1212 + `17baed71` #1264 (ventana de ajustes recomendados de
  Lichii: tenemos nuestras «Configuraciones sugeridas», y Lichii no nos dio crédito).
  `git show --binary <c> | git apply -R -3 --index`, en orden #1264, #1212, #1200, #1253.
  Antes: `d2eaae4f` (#1143; build 36: arreglo del cierre
  #1058, FSR 3.1/4 para Ocarina #1060-#1062, nxformat 1.0.1 #1078/#1127, reintentos del
  actualizador #1101), `1a5e995a` (#1056, build 35: caché v2 #1036, lectura asíncrona
  #1028, HostTiming #1016, .nx #923, rastreador #975/#1039), `cbb512ee` (#932).
  Actualiza esta línea cada vez que integres.
- Builds publicadas: release `build-N` en GitHub (N = número de ejecución del workflow).
  El historial se reescribió el 2026-11-08 (mismo código, commits a nombre de Riddsc) y las builds
  2–20 se retiraron. build-21 = primera del historial reescrito: Lichii hasta bf4c42e, ajustes de
  niebla/exposición, alineado con Lichii, actualizador propio y detector de esperas lentas.
- Commits: autor Riddsc <richardsc921@gmail.com>, sin firmas ni menciones de IA en mensajes,
  archivos ni releases.

## Cómo traer cambios de Lichii

```bash
git remote add lichii https://github.com/zortos293/Lichii   # una vez
git fetch --depth=3000 lichii nx2
git log --oneline <ultimo_integrado>..lichii/nx2             # qué hay nuevo
git diff --binary <ultimo_integrado> lichii/nx2 > lichii.patch
git apply -3 --index lichii.patch                            # conflictos → resolver a mano
git diff --stat lichii/nx2   # debe mostrar SOLO los cambios propios de Satronho
```

Al resolver conflictos: **si Lichii ya resolvió lo mismo, gana la versión de Lichii** (no
reprocesar). Mantener solo lo que Lichii no tiene. La última comprobación (`git diff --stat
lichii/nx2`) es la prueba de que no se perdió nada propio ni quedó nada viejo.

## Qué es propio de Satronho NX (todo lo demás es Lichii)

- Marca: nombre "Satronho NX", `satronho-nx.exe` (`src/yuzu/CMakeLists.txt` OUTPUT_NAME), ícono
  (`dist/lichii.ico/png`, 5 guías orbitando un planeta), textos de la UI.
- Actualizador: `CMakeModules/GenerateSCMRev.cmake` apunta a `Riddsc/satronho-nx`;
  `src/common/net/net.cpp` busca `satronho-nx-<plataforma>[-pgo].zip`. El ejecutable auxiliar
  es `satronho-updater.exe` desde la build 26 (antes `lichii-updater.exe`; una instalación vieja
  usa su `lichii-updater.exe` para instalar la 26, que trae ya el nuevo; el viejo queda sobrante).
- Marca completa (build 27): textos visibles con "Lichii", "Eden" o "Eglantine" pasan a "Satronho NX"
  (firmware, migración, accesos directos, multijugador, actualizador, atajo "Exit Satronho NX" — el
  atajo personalizado viejo "Exit Eglantine" se pierde y vuelve al de fábrica), CLI
  `satronho-cli.exe` (`src/CMakeLists.txt` OUTPUT_NAME; antes `eden-cli.exe`), User-Agent
  `Satronho-NX`, enlaces de "Acerca de" a Riddsc/satronho-nx con crédito a Lichii. Los informes
  de compatibilidad siguen yendo al sitio de Lichii (lichii.zortos.me): el usuario quiere
  compartirlos; ya se identifican como "Satronho NX, fork of Lichii build-N (commit)".
  Se mantienen a propósito: el texto de "Acerca de" que dice que se basa en Lichii, Eglantine y Eden
  (crédito/licencia GPL), los avisos de copyright, la carpeta de datos `AppData\Roaming\eden`
  (compartida con Lichii: cambiarla perdería configuración y cachés), "cuenta de Eden" en
  multijugador (los servidores de Eden; al usuario le parece bien), los nombres de otros emuladores en la migración, y el ID
  de Discord (es la aplicación de Eden; para mostrar "Satronho NX" hace falta crear una propia en
  el portal de desarrolladores de Discord). Al integrar Lichii, estos textos pueden dar conflictos:
  conservar los de Satronho.
- Ajustes de Ocarina: `oot_fog_density` (0–200 %) y `oot_exposure` (25–200 %) en Gráficos;
  100 % = el juego tal cual. Se aplican al traducir dos shaders concretos
  (`src/shader_recompiler/ir_opt/oot_visual_workaround.h`), así que cambian al reiniciar el juego.
- Migración de configuración (`src/frontend_common/config.cpp`, grupo `SatronhoNX`,
  `settings_version`): v1/v2 GPU "Fast", ASTC en GPU, presentación y shaders asíncronos;
  v3 `native_async_draws = Bounded`. Cada versión solo escribe sus propios ajustes.
- Diagnóstico: medidor `EDEN_NX2_GPU_PROFILE` (lectura perezosa del interruptor para que funcione
  desde `nx2_switches.txt`, sitios de Flush/Finish), y detector de esperas lentas
  `vk_slow_wait.cpp` (`EDEN_NX2_SLOW_WAIT_MS`, por defecto 250, 0 = apagado). Desde la build 22
  pone timestamps de GPU a cada despacho de cómputo y, en cada espera lenta, escribe una segunda
  línea `Slow GPU wait for tick N: X dispatches took Y ms on the GPU, slowest first` con el tiempo
  real de cada shader. `Scheduler::Wait` también anota su sitio (antes salía `(unknown)`).
  Desde la build 24 la lista muestra todas las etapas de cada pipeline gráfico con su nombre
  (`vsA vs tcs tes gs fs`), y con `EDEN_NX2_SLOW_WAIT_DRAWS=1` también mide en la GPU cada dibujo
  gráfico (reinicia las consultas desde el host: necesita hostQueryReset; usa 131072 ranuras).
  Cuesta algo de FPS, por eso va apagado por defecto.
  También desde la build 24, cada espera lenta añade una tercera línea con los envíos (submissions)
  de esos ticks: cuándo llegó cada uno a la cola respecto al inicio de la espera (`submitted`), el
  tiempo que la GPU estuvo parada antes de empezarlo (`idle`: un semáforo o un envío tardío), y la
  duración en la GPU de sus subidas (`uploads`, el buffer que va primero: copias, decodificación de
  ASTC) y de sus comandos (`commands`).
  Desde la build 30, una cuarta línea dice qué tuvo ocupado al hilo `VulkanWorker` durante la
  espera: cada compilación de pipeline de cómputo que tuvo que esperar (hash y ms; además se
  avisa en el log al pasar de 100 ms) y cada bloque de comandos de más de 100 ms.
- (El arreglo propio del log repetido de umbrales de la caché de texturas se reemplazó por el de
  Lichii en la build 35.)
- Diagnóstico en conjunto (build 35): `StutterTrace::SetFrameDetailHook` (añadido a
  `nx2_stutter_trace.{h,cpp}`) agrega `waited=` a cada línea `Nx2StutterDetail` con lo que el
  VulkanWorker esperó en ese cuadro (`SlowWait::FrameWorkerText`: `compute:<hash>:<ms>`,
  `gfx:<clave>:<ms>`, `chunk:<ms>`). Con `EDEN_NX2_STUTTER_TRACE=1` se guardan esperas desde 4 ms
  (trozos desde 20 ms) en un anillo de 512; las esperas lentas siguen listando solo las de 100 ms o
  más. Las esperas por pipelines gráficos (`vk_graphics_pipeline.cpp`) también se anotan.
  Conflicto típico al integrar: el lambda de espera de `vk_compute_pipeline.cpp` (conservar la
  zona `PipelineWait` y `jobs->RunOrWait` de Lichii más nuestro `wait_start`/`NoteWorkerBuild`) y
  `vk_master_semaphore.cpp` (zona `GpuWait` + nuestro cronómetro).
- Medidor Satronho (build 40; la ejecución 39 quedó cancelada porque le faltaba meter.cpp en CMakeLists, `src/yuzu/satronho/meter.{h,cpp}`): medidor propio que reemplaza al
  `PerformanceOverlay` de Lichii (sus archivos quedan intactos y sin usar, para integrar sin
  conflictos; `perf_overlay` en `main_window` es `Satronho::Meter*`). Mismos datos que el de
  Lichii (PerfStats, DkbCpuTrace, GPU busy) más: tirones >100 ms y por minuto, shaders armándose
  (`MainWindow::ShadersBuildingNow`), modo Docked/Handheld y Fast/Accurate, RAM
  (`Common::GetProcessMemoryUsage`) y VRAM (`RendererBase::GetVideoMemoryUsage`: uso + holgura de
  VMA contra el presupuesto; naranja 85 %, rojo 97 %). Opciones en `UISettings::satronho_meter_*`
  (filas por bits `Meter::Row`, tamaño, fondo, color, esquina/libre x-y, compacto), editables con
  clic derecho o «Satronho → Medidor». El texto del menú View dice «Show Satronho Meter» (main.ui).
  Tema de Samy: `medidor`. Vista previa sin emulador: harness con stubs (`meterharness` en el
  scratchpad, compila meter.cpp con Qt de PySide).
- Conflicto en `vk_rasterizer.cpp` (build 38): las lambdas de despacho llevan
  `slot = note_slow_wait()` + `SlowWait::ResetSlot` nuestro y `RecordDispatchBarrier` de Lichii.
- Caché v2: los registros guardan el código nativo, no SPIR-V, así que el ajuste de niebla y
  exposición de Ocarina (`CreateGraphicsPipeline`/`CreateComputePipeline`) se sigue aplicando.
- CI (`.github/workflows/release-binaries.yml`): solo Windows, estándar + PGO (clang-cl, ThinLTO,
  perfil de Ocarina de Lichii), se dispara con push a `main`, artefactos `satronho-nx-*`.

## Compilar y entregar

- No se puede compilar ni probar el emulador en el entorno de trabajo remoto: **la compilación de
  GitHub Actions es la primera verificación**. Un push a `main` con cambios en `src/` lanza la build
  (~25 min con caché caliente, ~50 min sin ella).
- Descargar el asset `satronho-nx-windows-x86_64-pgo.zip` de la release con
  `gh api -H "Accept: application/octet-stream" repos/Riddsc/satronho-nx/releases/assets/<id>`.
- Entregar descomprimido en `R:\Claude\APK-APPS\Satronho Switch\Satronho NX build-N` (una carpeta
  por build, junto a las anteriores), y dentro de esa carpeta también el zip tal cual
  (`Satronho NX build-N (PGO).zip`) para que el usuario lo comparta sin bajarlo de GitHub. Los .exe grandes (satronho-nx.exe, eden-cli.exe) no pasan por
  `stagedPath`: enviarlos con SendUserFile y copiar con su `fileUuid`.

## Datos del usuario y de su PC (para interpretar resultados)

- AMD Radeon **RX 9070 XT** (RDNA4, 16 GB), Ryzen 7 **5800XT**, 64 GB RAM, Windows 11, monitor ~2560×1440.
- Datos en `C:\Users\Ridds\AppData\Roaming\eden` (compartidos con Lichii/Eden): `log\eden_log.txt`
  (sesión actual) y `.old.txt` (anterior), `config\qt-config.ini`, `config\custom\<titleid>.ini`,
  `nx2_switches.txt` del usuario (gana sobre el que viene con la build), caché de shaders en
  `cache\shader\<titleid>\vulkan.fork-v<N>.bin`.
- Juego de prueba: Ocarina of Time `0400486024DEC000`. Configuración recomendada: 1x, FSR o
  ScaleForce, SMAA, GPU "Fast", Bounded.
- Riddsc juega en **modo Docked** al menos desde la build 30 (`System.use_docked_mode: Docked`, con
  `M-` por ser distinto del valor por defecto, Handheld). En Docked Ocarina compone a 2560×1440
  (`nx2:vi2 composite image … layout 2560x1440`), justo su monitor; en Handheld sería 1920×1080.
  Antes de comparar sesiones, revisar que ambas tengan el mismo modo.

## Cómo leer un log (método que funcionó)

1. Primera línea = versión/build. `LogSettings` = ajustes efectivos de esa sesión.
2. **FPS reales**: líneas `last 600 presents: frame X us (max Y, N over 100 ms) … vblank pacing Z us`.
   Con `vblank pacing` < 1000 µs es juego real (si es ~15000 µs es menú/video a 60 fijos).
   FPS = 1e6 / X. Tirones = N cuadros de más de 100 ms por cada 600.
3. **Shaders**: `Runtime pipelines in the last 10 s: N built, X ms on the GPU thread … Y ms of draws held`.
   X = traducción en el hilo de la GPU (tirones), Y = imagen congelada esperando shaders.
4. **Medidor** (`GPU thread per second` / `GPU back thread per second`, cada 10 s): en Ocarina el
   hilo principal pasa ~2/3 esperando al secundario (`split drain`, `writer wait`) y el secundario
   ~80 % ocupado → el límite es la CPU, no la GPU real. `finishes waiting X ms` y
   `GPU idle waits … from <sitio>` = esperas completas a la GPU real.
5. **Detector**: `Slow GPU wait: X ms … from <sitio>` + lista de pipelines/shaders en vuelo, y
   `Slow GPU wait for tick N: …` con el tiempo de GPU de cada shader de cómputo. Si la suma de
   cómputo no explica la espera, el culpable es un shader gráfico.
6. Comparar siempre a igualdad: misma resolución, misma zona, **caché de shaders caliente**.

## Herramientas de diagnóstico útiles (de Lichii, ver tabla en AGENTS.md)

- `EDEN_NX2_REJECT_HASH=<hash16>,...` en `nx2_switches.txt` del usuario: desactiva esos shaders.
  Sirve para confirmar un culpable (p. ej. el que nombre el detector de esperas lentas).
- `EDEN_NX2_PIPELINE_BUILD_TRACE=<archivo>`: cada build de pipeline del driver con su tiempo.
- `EDEN_NX2_FRAME_DUMP=<dir>`: volcado de un cuadro para fallos visuales.
- Política heredada: los interruptores de experimento no se quedan; un arreglo probado pasa a ser
  comportamiento fijo y uno descartado se elimina. Las herramientas de diagnóstico sí se quedan,
  apagadas por defecto.
- Lichii a su vez integra de Eglantine (`Djihads80/Eglantine`): un arreglo puede estar allí antes.

## Lecciones aprendidas

- **Antes de mantener un parche propio, comprobar si Lichii ya lo resolvió** y de qué forma. Varios
  arreglos propios (NaN en min/max en AMD, reorden de descartes = bigote del Árbol Deku, texturas
  formato 0) quedaron obsoletos porque Lichii los resolvió mejor.
- **Medir antes de quedarse con un "ajuste de rendimiento"**: la espera activa a la GPU y las
  lecturas agrupadas no mostraron ganancia medible y se quitaron.
- **Buscar si una idea ya es una opción de Lichii**: "no congelar al compilar shaders" ya existía
  como `native_async_draws` (Wait/Bounded/Skip); la variable oculta `EDEN_NX2_ASYNC_DISCARD` era peor.
- **Correcciones visuales a ojo = opciones graduables con 100 % = original**, nunca un valor fijo
  por defecto: el usuario prioriza la fidelidad a la consola.
- **La versión de la caché de shaders cambia** cuando Lichii cambia la semántica de los shaders
  (v53→v54 con NaN min/max); la caché vieja se descarta a propósito y la primera sesión tiene
  muchos tirones. No comparar builds con caché fría contra caliente.
- **1x vs 2x solo cambió ~20 % los FPS** en una RX 9070 XT: Ocarina está limitado por los hilos de la
  GPU emulada (CPU). Subir resolución cuesta poco si la GPU sobra.
- **La traducción de shaders no se puede mover a otro hilo** con el diseño actual: lee estado vivo
  de Maxwell (cbufs, TIC, viewport) en el momento del dibujo. Opciones reales: caché caliente,
  precompilación (issue #601 de Lichii).
- **Los "panic" justo después de cerrar el emulador** son el juego reaccionando al cierre forzado:
  no son un fallo.
- Ocarina tiene pausas de 1–3 s al **explotar un Deku Baba**: una espera a la GPU de 1.3–2.6 s
  desde `buffer_cache.h` (DownloadBufferMemory → Finish). También ocurre en Lichii. El detector de
  esperas lentas (build 19) existe para nombrar el shader culpable. En la sesión de la build 19
  (65 min, varias zonas) 12 de 13 pausas duraron casi lo mismo (1.40–1.51 s), casi siempre al
  pelear las primeras veces con un enemigo: parece un límite fijo (los bucles de shader se cortan
  a 0x2000 vueltas, `emit_spirv.cpp`), sin confirmar. Sospechoso: compute `e2ce39e630ce65f3`
  (32x32, presente en las 12). La build 22 mide cada despacho para confirmarlo.
  **Resultado build-23 (2026-11-08):** 3 pausas de 1412/1436/1471 ms; todo el cómputo de cada una
  sumó < 1 ms de GPU, así que `e2ce39e630ce65f3` queda descartado (0.0 ms). El único gráfico
  presente en las tres es `vs a2c7af4889370200` (nuevo sospechoso). Ojo: el detector imprime como
  "fs" el hash del índice 4, que es geometry; el fragment es el índice 5 (orden VertexA, VertexB,
  TessCtrl, TessEval, Geometry, Fragment). Corregido en la build 24, que además puede medir los
  dibujos gráficos (`EDEN_NX2_SLOW_WAIT_DRAWS=1`).
  **Resultado build-23, segunda sesión (peahats, con `REJECT_HASH=a2c7af4889370200`):** 15 pausas
  de 1.42–1.86 s, casi siempre en pareja (`buffer_cache.h:404` y luego `:2801`, ~3 s por evento);
  el rechazo no actuó ni una vez (0 líneas `rejected by`), y en varias pausas ese shader ni
  aparece. Clave: esperas de ~1.5 s por un tick con solo 3 despachos que suman 0.1 ms de GPU y
  ningún dibujo. El tiempo no está en los shaders: o el envío llegó tarde, o la GPU estuvo parada
  (semáforo), o está en el buffer de subidas (copias/ASTC), que no se medía. Sin relación clara con
  las compilaciones de pipelines.
  **Build-25 (Lichii hasta bbf3e629), misma pelea desde el mismo guardado: 0 esperas lentas**, peor
  cuadro 135 ms, mediana 34 FPS (sesión corta, ~2 min de juego). Las pausas de 1.5 s parecen
  resueltas por algún commit de Lichii posterior a bf4c42e2; candidatos: #752 (un canal espera una
  lista de comandos escrita por la GPU sin bloquear a los demás), #337 (consultas con fence
  pendientes hasta que corre su fence), #621. Sin confirmar cuál; vigilar en sesiones largas.
  **Build-28 (20 min de juego, mediana 43 FPS): 2 esperas seguidas de 1381/1388 ms.** La línea de
  envíos lo explicó: el tick llegó a la cola **1379 ms después** de empezar la espera y la GPU
  estuvo parada ese tiempo (`idle 1394.9 ms`); sus comandos duraron 1.3 ms. O sea, el hilo
  `VulkanWorker` tardó 1.4 s en llegar a enviar. Causa probable: `ComputePipeline::Configure`
  graba en el worker una espera a que el pipeline de cómputo termine de compilarse (`RunBuild` +
  `build_condvar.wait`), y el driver de AMD tarda ~1.4 s con ciertos shaders de cómputo nuevos.
  Encaja con "la primera vez que peleo con un enemigo" y con que la 25 no pausara en una pelea ya
  vista (el driver ya tenía ese pipeline en su caché). Confirmar con
  `EDEN_NX2_PIPELINE_BUILD_TRACE=<archivo>` (líneas END compute con ms≈1400 a la hora de la
  pausa). Arreglo ya hecho por Lichii (#781, #812): clic derecho en el juego → "Build Shader
  Precache" y "Precache shaders before game start" (Graphics → Advanced) en Ask o Always.
  **Confirmado en la build 30:** las dos pausas de la sesión (2555 y 2021 ms) coincidieron al
  milisegundo con `Compute pipeline a2a69408ebf4ba53 / 34c23e5edd42e3c5 kept the Vulkan worker
  waiting …`. El rastro de compilaciones mostró ~125 shaders de cómputo que en sesiones anteriores
  salían de la caché (0 ms) y en la primera sesión de la build 30 se compilaron otra vez (2–5 s
  cada uno): tras una build que cambia la traducción de shaders, el driver no los reconoce. Por eso
  la primera sesión después de actualizar tiene pausas y texturas tardías; el precache las evita.
  **Sesión de 67 min con la build 30 (2026-11-08):** solo 3 pausas (2369, 2243, 2330 ms), cada
  una un shader de cómputo nuevo (5dbb633ac79d913f, fd6880439158691e, ade9ffd111cf30a1) que nunca
  se había visto; los de las pausas anteriores (a2a69408…, 34c23e5e…) ya salieron de la caché del
  driver en 0.6 y 0.2 ms. Sin cierres (el PANIC del final es del cierre forzado al salir). Idea para
  quitar también esas: compilar primero sin optimizar (`VK_PIPELINE_CREATE_DISABLE_OPTIMIZATION_BIT`,
  ya usado en `pipeline_optimization.h`) y cambiar a la versión optimizada cuando termine.
- **Cementerio de Kakariko (build-23, video de un amigo, de noche con lluvia)**: paredes y lápidas
  como bloques oscuros con rayas verticales, sobre todo cerca de la cámara; en otra zona, paredes
  muy verdes. Sin diagnosticar. Relacionados en Lichii: #760 (luz del cementerio), #441 (AMD,
  basura en piedras por pesos a cero en la composición) y #820 (varyings noperspective recortados
  junto a la cámara en AMD; viene en la build 24). Probar primero en la build 24 en el mismo punto.
- **Al escribir un archivo en el PC con `device_commit_files` usar un `stagedPath` con nombre
  nuevo cada vez**: reutilizar la misma ruta envió la versión anterior en caché (el
  `nx2_switches.txt` quedó con el contenido viejo aunque la herramienta dijo "written"). Releer
  el archivo del PC después de escribirlo.
- **Cierre al cargar la partida (builds 25 y 28, RX 6700 XT de un amigo; la 23 no):** volcados de
  Windows con `abort()` en `ucrtbase.dll+0xa527e` (fast-fail 7) al entrar al juego; uno guardó en
  memoria `surface.h:193:BitsPerBlock: unreachable`. Era una regresión de Lichii #858 (memo de
  texturas preparaba la imagen nula, de formato inválido): Lichii #904, arreglado en #910, #921 y
  #918 (Log2Ceil(0)). La build 29 se canceló; sale en la build 30. También se cerraba así en la PC
  de Riddsc al entrar a Kakariko (dos veces con la build 28). Lección: leer volcados con el paquete Python
  `minidump` y buscar en la memoria cruda las últimas líneas del log (`[ t] Clase <Critical> …`).
- **Guías (build 32):** guías (MechaRidds, Samy, Troya, Ñoño, Juana), Novedades,
  Configuraciones sugeridas con botón automático y base de conocimiento local (código en
  `src/yuzu/satronho/`, datos en `dist/satronho/`). Sale en la build 32 (la 31 falló al compilar por una función sin usar: el CI usa -Werror=unused; revisar en local con esas mismas opciones). La base de conocimiento
  se probó con una réplica en Python del buscador (192 preguntas).
  **Build 33:** burbuja de los guías en la esquina inferior derecha de la lista de juegos
  (`dock.cpp`, hija de `game_list`, así que se oculta sola mientras se juega; máscara para no
  tapar clics; se apaga con clic derecho o en Guías, ajuste `satronho_bubble`). Da consejos de la
  base de conocimiento y Juana anuncia ahí la build nueva (si la burbuja está apagada, se abre la
  ventana de Novedades como antes). Arreglado el recuadro de guías encimado arriba a la izquierda
  en Configuraciones sugeridas: `deleteLater` dentro de `exec()` no borraba el banner viejo hasta
  cerrar la ventana; ahora se borra en el momento. Las novedades se redactan destacando nuestro
  trabajo (integramos, probamos, rastreamos), sin atribuirnos arreglos ajenos.
  Revisión visual local: arnés offscreen con Qt 6.8.3 de la rueda de PySide6 (trae `uic` y `rcc`,
  no `moc`); con `uic` también se puede revisar `main_window.cpp`.
  **Error de la build 32-33, corregido en la 34:** Configuraciones sugeridas recomendaba Wait y
  VRAM Aggressive (≥15 GiB). Sesión de Riddsc con la 33 tras «Aplícalo por mí» (y en stream): 100
  esperas lentas (total 103 s, máx. 14.5 s, 26 de más de 1 s) contra 3 con la 30 en Bounded; el
  Vulkan worker se quedaba ejecutando un trozo de comandos 1–3 s esperando pipelines gráficos
  nuevos (Wait). Se vuelve a Bounded (también por migración de ajustes v4) y Conservative hasta
  16 GB. ASTC no cambia nada aquí: bajo 20 GB Satronho usa BC3 igual (`UseBc3ForSwitch2OnSmallCards`).
  Regla: no recomendar un ajuste que contradiga lo que ya se eligió y probó antes (v3 = Bounded).
  **Confirmado con la build 34 (2026-11-09, 67 min):** Bounded restablecido por la migración v4,
  0 esperas lentas, mediana de 16.9 ms por cuadro (59 FPS; p90 21.4 ms) y 71 cuadros de más de
  100 ms, contra 351 con la 30 y 848 con la 33. VRAM seguía en Aggressive (la migración no la
  toca) sin problemas visibles.
  Configuraciones sugeridas cubre AMD (RX 9000/7000/6000, anteriores e
  integradas), NVIDIA (RTX 50/40/30/20, GTX 16/10, profesionales) e Intel (Arc A/B, Arc
  integrada, UHD/Iris Xe); el clasificador se probó con 31 nombres reales de Vulkan.
- **GitHub a veces responde 502/504 al bajar herramientas** (LLVM, sccache, dependencias CPM):
  desde la build 22 la compilación reintenta cada descarga y la configuración de CMake.
- No se hacen pull requests a Lichii; los cambios se quedan en Satronho NX. Dar crédito a Lichii y
  compartir informes de compatibilidad con ellos sí está bien (es un fork), siempre que quede
  claro que viene de Satronho NX. La carpeta `AppData\Roaming\eden` se queda así a propósito
  (trazabilidad de partidas y datos anteriores).
- **Líneas negras en cuadrícula sobre el campo de Hyrule** (se ven de lejos y desaparecen al
  acercarse; issues abiertos de Lichii #603, #709, #675, todos en AMD): **ya corregido por Lichii** en
  `bf4c42e2` (#679, "#448 uneven BCn mips stay RGBA8 on AMD"), posterior a su build 117 y ya integrado
  aquí. Causa: ASTC recomprimido a BC1/BC3 con mips de tamaño en bloques desigual; el driver AMD los
  muestrea mal en las costuras del terreno lejano, así que esas texturas quedan en RGBA8. Solo actúa
  con ASTC decodificado en GPU y recompresión distinta de "Uncompressed". Verificado por el usuario
  en build-23 (RX 9070 XT) en el mismo punto donde Lichii 117 mostraba las líneas.

## Build 36: método de medición y caché de cómputo en AMD

- **Recorrido oficial de prueba:** Docked, Fast, desde la llanura de Hyrule hasta el río Zora, unos
  5–10 minutos. Cada build se juzga ahí, con `tools/satronho/compare_logs.py viejo.txt nuevo.txt`
  (misma tabla siempre y avisos si las sesiones no son comparables: modo, precisión, filtro,
  primera sesión tras cambiar la caché, rastreador, duración).
- **Prueba 34 contra 35 en ese recorrido (2026-11-09):** la 35 no era más lenta. La 34 dio 36.9 FPS
  típicos con 12 congeladas de 1.5–5.5 s; la 35, 48 FPS sin congeladas. Las congeladas de la 34
  fueron los mismos 12 shaders de cómputo que la 35 había recompilado: el historial de
  `pipeline_builds.txt` muestra que 74ab167d83c54073 (y otros) tardaban 4–6 s cada pocas sesiones
  desde antes de la 35, con 0.2–0.8 ms entre medio: **el driver propietario de AMD los saca de su
  propia caché.** Lichii no usa caché de pipelines propia en AMD/NVIDIA
  (`Device::DriverCachesPipelines`) y en AMD tampoco VK_KHR_pipeline_binary.
- **Arreglo (build 36):** en AMD propietario, los pipelines de cómputo se construyen en una
  `VkPipelineCache` nuestra (`satronho_compute_pipelines.fork-v54.bin` en la carpeta de shaders del
  juego), cargada en `LoadDiskResources`, guardada al terminar la carga, tras el precache, a los
  20 s de cada pipeline de cómputo nuevo y al cerrar; se borra con «Remove Vulkan Driver Pipeline
  Cache». Para verificarlo: tras una sesión, en la siguiente no debe aparecer «kept the Vulkan
  worker waiting» para hashes ya vistos, y el log dice «Satronho compute driver cache: N bytes».
- **Sesiones con la 36 (2026-11-09/10), con el comparador corregido** (sin los tramos quietos a 60
  FPS exactos de menú/pausa/título, que antes inflaban los FPS: la 1.ª sesión tenía 9.8 min así):
  | | 34 | 35 | 36 (1.ª) | 36 (2.ª) |
  | FPS típicos al jugar | 36.6 | 42.2 | 38.8 | 38.2 |
  | 10 % más lento | 30.2 | 31.2 | 33.2 | 26.5 |
  | Cuadros >100 ms/min | 16.8 | 14.2 | 8.3 | 15.5 |
  | Congeladas por shaders | 12 (hasta 5.5 s) | 0 | 0 | 0 |
  La caché de cómputo de AMD guardó 22.6 MB y los recargó en las sesiones siguientes; ningún shader
  frenó al worker. Los FPS no cambiaron entre builds: los tirones que quedan son de categoría
  «other» (lado de la emulación/CPU), no shaders. FSR 4 (sesión corta): 4.1.2, sale a 3840×2160
  (supermuestreo en monitor 1440p), ~6 s de congelada al iniciarse y ~37 FPS contra ~48; no se
  recomienda en Configuraciones sugeridas por ahora.
- **Build 37 en stream (2026-11-10, 74 min, 28 jugando):** 31.9 FPS típicos (el stream le quita
  CPU: sin stream ~38–39), 12.8 cuadros >100 ms/min. 2 congeladas de ~2.3 s: a2ad0e377bf35f6f y
  ac898ad3f17a4df5, shaders de cómputo vistos una sola vez antes (5.8–6.3 s, en la build 30, antes de
  existir nuestra caché) en zonas que no se habían vuelto a visitar; ahora quedan en ella. Ninguno de
  los que ya estaban en nuestra caché volvió a compilarse.
- **Builds 38 y 40 (2026-11-11), Docked/Fast/FSR/SMAA, Bounded, Conservative:**
  | | 38 (1.ª tras actualizar, 5.5 min) | 40 (24 min jugando, 60 en total) |
  | FPS típicos al jugar | 43.4 | 44.3 |
  | 10 % más lento | 33.8 | 41.3 |
  | Cuadros >100 ms/min | 8.0 | 3.4 |
  | Congeladas por shaders | 1 (1.7 s) | 0 |
  La 38 re-tradujo 4210 programas («of another build lowered again»: los commits de Lichii tocaron
  el compilador de shaders), así que su SPIR-V cambió y el driver no lo tenía: el cómputo
  37fa0bf79db426d7 (5.4 s en una build vieja) tardó 1.66 s; en la 40 salió de nuestra caché en
  1.1 ms. Tras una actualización que toca el compilador, la primera sesión vuelve a armar shaders.
  FPS por encima de la 36 (~38–39) en ambas; la sesión de la 40 no fue solo el recorrido oficial.
  La 40 forzó la detención al cerrar («Emulation thread failed to stop»), la 38 no.
- **Hookshot (port nativo de OoT, NotRexed/hookshot, GPL-3.0, revisado 2026-11-11):** recompilación
  estática (ARM64 → C → clang) + Horizon y NVN2 reimplementados; reproduce las llamadas NVN2 en
  Vulkan con el recompilador de shaders de Eden/Eglantine (su FSR 4 viene de la rama OoT de Lichii).
  Nada de su núcleo se puede trasplantar a un emulador. Su perfil de CPU (`docs/cpu-profile.md`,
  RX 9070 XT + Ryzen 7 5700X3D, 64 GB): llanura de Hyrule 51 FPS con 8 cuadros >100 ms, Kokiri 77,
  ciudadela→Templo del Tiempo 91; el código del juego solo ya cuesta 1.7–2.1 núcleos. Nuestra 40
  en llanura→Zora: 44 FPS típicos (~86 % del nativo ahí). 60 FPS fijos en la llanura no los da ni el
  port en ese equipo. Idea útil: su método de medir qué limita el cuadro (tiempo por hilo y en qué
  espera); nosotros no registramos aún cuánto trabajan los núcleos del juego.
- **Hookshot en el PC de Riddsc (2026-11-11, v2.1.0, 2560×1440, tope 144, sin generación de cuadros,
  recorrido largo que incluye llanura→Zora):** 9.5 min de juego en ventanas de 5 s: mediana 50.3
  FPS, 10 % más lento 40.3, mínimo 32.3; solo el 20 % del tiempo a 60 o más. GPU ~10 ms por cuadro
  (p90 14): también limitado por CPU. Satronho 40 (ventanas de 10 s, sesión distinta): 44.3 / 41.3,
  o sea ~88 % de la mediana del port. Techo práctico en la llanura en este PC: ~50 FPS.
- **Build 41: medición de núcleos.** `LogCores` en `nx2_stutter_trace.cpp` (con cada
  Nx2StutterSummary): «Satronho cores window_s guest=0:x,... busiest_guest guest_sum gpu_command
  gpu_back vulkan_worker», % de un núcleo del host (DkbCpuTrace). compare_logs.py lo muestra
  (medianas en ventanas de juego). El medidor tiene la fila `Cores` (barras; naranja ≥95 %); las
  filas guardadas en 0x3FF (default de la 40) pasan a 0x7FF. Tema de Troya: `techo-fps`.
- **Sesión de la 41 (2026-11-12, 51 min jugando, recorrido largo con zonas nuevas):** 43.3 FPS
  típicos, 31.7 el 10 % más lento, 3.3 tirones/min, 42 shaders >100 ms (máx. 5.8 s) y 100 esperas
  largas. Los 42 son cómputos que no se armaban desde antes de la build 36 (líneas ~75–80k de
  pipeline_builds.txt), o sea antes de existir nuestra caché de cómputo; 1738 programas sin
  registro en la caché v2. Costo de una sola vez: la caché pasó de 23 a 30 MB.
  Núcleos (400 ventanas de juego): los 6 núcleos del juego entre 62 y 72 % de mediana, ninguno por
  encima de 92 %; suma ~409 % (el port nativo gasta 167–214 % en el código del juego). GPU back 63 %,
  GPU command 48 %, worker de Vulkan 24 %. En ventanas <38 FPS los núcleos trabajan MENOS
  (57–67 %) que en ventanas ≥44 FPS (67–86 %): no hay un hilo saturado, los hilos esperan. Siguiente
  medición: en qué esperan los núcleos del juego (sincronización con la GPU emulada, locks, etc.).
- **Build 42: esperas.** `src/common/satronho_waits.{h,cpp}`: esperas de los hilos del juego <100 ms
  por tipo (gpu_read = GPU::OnCPURead, gpu_sync = evento NVCTRL::NvEvent, present = BufferQueue/
  VI::VsyncEvent, threads = condvar/address/eventos del juego/timeout, sleep, services = IPC por
  nombre de servicio: `NamePort` en sm.cpp y server_manager.cpp). Ganchos en svc_synchronization,
  svc_condition_variable, svc_address_arbiter, svc_thread (SleepThread), svc_ipc y gpu.cpp.
  `LogWaits` escribe «Satronho waits gpu_read=ms/n ... top=etiqueta=ms/n,...» con cada resumen;
  compare_logs.py tiene filas «ms por 10 s esperando …». El medidor muestra «Esperan sobre todo a …»
  bajo las barras. `Service::Event(ctx, name)` nuevo para nombrar el evento de vsync.
- **Sesión de la 42 (2026-11-12, 40 min jugando; recorrido oficial al final, t≈4290–4903 s):**
  oficial: 44.2 FPS típicos, 35.0 el 10 % más lento, 3.8 tirones/min, 0 shaders; núcleo más ocupado
  64 %, suma 345 %, GPU back 78 %. Esperas cortas por 10 s en el oficial: threads 216 s (21 mil
  esperas/s, ~1.0 ms c/u, casi todo `threads:address` = trabajadores del juego sondeando),
  sleep 16.7 s (~1.2 ms c/u), services 13.5 s (IAudioRendererEvent ~9.7 s del hilo de audio;
  `services:?` ~860 llamadas/s a sub-interfaces sin nombre, ~0.9 ms c/u), gpu_read 1.2 s
  (~94/s, 1.25 ms c/u), gpu_sync y present 0 (los eventos se llaman `nx2:syncpt:Slot0`,
  `nx2:gsv:SyncptNotify`, `nx2:gpu:Event1`: caen en services; corregir la clasificación).
  Lo de ~1 ms por espera es la granularidad del reloj (HostTiming duerme en el SO, Lichii #1016):
  Lichii midió que la espera por hardware NO cambia FPS en OoT (p50 0.1–0.3 ms tarde) → no es
  objetivo. Candidatos reales: lecturas de GPU (~12 % de un hilo) y las ~860 llamadas/s a servicios
  a ~1 ms cada una (falta saber cuáles y si el ms es cola del hilo del servicio o trabajo).
  La línea del medidor dice casi siempre «sus otros hilos» por los trabajadores sondeando: excluir
  `threads:address` (y los timeouts) de esa línea.
- **Vuelta oficial limpia con la 42 (recién abierto, 4.7 min):** 45.4 FPS típicos, 32.3 el 10 % más
  lento, 8.6 tirones/min, 0 shaders. Ruido entre vueltas: FPS típicos ±1; el 10 % más lento ±3; los
  tirones dependen del calentamiento (8.6/min recién abierto contra 3.8 tras una hora). Para A/B:
  vuelta oficial recién abierto en ambas builds y comparar sobre todo los FPS típicos.
  Esperas de GPU en esa vuelta: lecturas ~130–230 ms/s («readers waited on their fence» hasta 227
  ms/s, la más larga 10 ms) y syncpoints nx2:syncpt:Slot0 ~120 ms/s; GPU back 77 %. Es lo más grande
  que no es ocioso. Candidato a la primera mejora.
- **Cierre colgado (40, 42 y 42b; «Emulation thread failed to stop»):** tras la petición de cierre,
  el desmontaje sigue 7–9 s después de `~Cache` (también en los cierres buenos: 38 tardó 9.4 s y 41
  10.8 s desde OnShutdownBegin). Lichii termina el hilo a los 10 s del ForceStop
  (`EmuThreadStopTimeoutMs`) y, terminado a mitad del desmontaje, la ventana se cuelga. Build 43:
  30 s y `ShutdownMainProcess` registra cada paso de >100 ms («Satronho shutdown: X took N ms»).
- **Build 43:** además, nuevo tipo `polling` (arbitraje de direcciones, timeouts, eventos de audio:
  no frenan), los eventos `nx2:syncpt/gsv/gpu` cuentan como gpu_sync, las lecturas de GPU llevan el
  hilo (`t<id> p<prioridad>`) y las fases `phase:gpu_thread` / `phase:download`. Tema de Juana:
  `cierre-colgado`.
- **Sesión de la 43 (recién abierto, 6.3 min jugando):** cerró solo en 11.1 s desde OnShutdownBegin:
  `kernel.CloseServices()` 1.3 s, `gpu_core.reset()` **8.2 s** (el desmontaje de la GPU/Vulkan es lo
  lento), `kernel.Shutdown()` 0.5 s. 38.5 FPS típicos / 34.1 el 10 % más lento / 5.8 tirones/min,
  pero la vuelta pasó ~4 min seguidos en un tramo pesado a ~36 FPS (la 42b tuvo tramos iguales de
  35–39): los FPS típicos dependen de cuánto se queda uno en los tramos pesados; corregido el «±1».
  Comparar por tramos (pesado <40 / liviano ≥44). En ventanas <40 FPS: esperas a syncpoints de la GPU
  (nx2:syncpt:Slot0) 326 ms/s contra 67 ms/s en ventanas ≥44; GPU back 84 % contra 72 %; núcleos del
  juego 47–55 % contra 57–66 %. Conclusión: en los tramos pesados el límite es el hilo «back» de la
  GPU emulada. Su perfil (Nx2Profile, 10 s): host_cpu_busy ~850 ms/s; method 220 ms/s (4.4 M
  métodos/s, el salto de escrituras repetidas ya está: EDEN_NX2_SKIP_SAME), split wait 156 (ocioso),
  bind stage buffers 105 (178 mil/s), other 93, draw 64, update buffers 55, configure 42, compute
  36–61, read handles 35. ~87 mil dibujos/s. Lecturas de GPU: ~80 ms/s, mitad esperando al hilo de
  GPU y mitad la descarga; el hilo lector cambia de id entre zonas (p44).
- **Sesión de la 45 (primera tras integrar 52 commits de Lichii):** el recompilador cambió
  (#1468, #1511): «6523 programs of another build lowered again», 3673 sin registro durante el juego,
  la caché de cómputo AMD pasó de 37 a 70 MB (todo cómputo re-armado). 8 cuadros >100 ms en pleno
  juego (la 43: 0); 15/min en total con los de la carga. Por tramos contra la 43: pesado 33.0 vs 36.2
  FPS (back 80 vs 84 %, syncpt 207 vs 354 ms/s, gpu_read 199 vs 77 ms/s), liviano 50.2 vs 51.9.
  Cierre: solo, 11.5 s (gpu_core.reset 8.5 s). Pendiente: segunda vuelta (cachés calientes) antes
  de juzgar; si el tramo pesado sigue peor y gpu_read sigue al doble, sospechar #1436 (páginas
  escritas por los motores de la GPU siguen rastreadas) o #1441.
- **Segunda vuelta de la 45 (cachés calientes: 3637 de registros, 1 nuevo):** tirones a mitad del
  juego iguales a las builds anteriores (42b 41, 43 33, 45b 34; ≥300 ms: 8, 8, 7; causa texture/other
  en entradas de zona). Por tramos (42b / 43 / 45b): pesado 37.0 / 36.2 / 34.9 FPS, liviano 51.7 /
  52.1 / 49.3; back en liviano 71 / 72 / 79 %. Probable baja de ~2 FPS (~5 %) con los 52 commits
  (una sola vuelta). Lichii midió +1.4 FPS en el agua con #1436. Sospechosos con interruptor:
  #1435/#1439 (EDEN_NX2_TC_MIN_AGE), #1479 (EDEN_NX2_READ_FASTPATH); sin interruptor: #1436, #1441.
  Cierre: 11.9 s, solo.
- **Build 46:** revertidos `31b7d67e` #1479, `6cd99d2e` #1436, `562f6ceb` #1439, `81b202fb` #1435
  (`git show --binary <c> | git apply -R -3 --index`, en ese orden; en vk_rasterizer.cpp
  `InvalidateCachedWrites` se queda con la estructura de #1441/#1460 pero `WriteMemory(addr, size)`
  sin el «tracked» de #1436). #1441 se queda (revertirlo choca con #1460). Al integrar de nuevo:
  volver a revertirlos salvo que una medición diga lo contrario. Si la 46 no recupera los ~2 FPS,
  el siguiente sospechoso es #1441.
- **Vuelta oficial de la 46 (recién abierto, 5.3 min, cachés al día: 3705 de registros):** liviano
  52.2 FPS (43: 52.1, 45b: 49.3) → recuperado; pesado solo 5 ventanas a 34.2 (poco tiempo ahí); las
  ventanas más lentas 34/34/34/38 (43: 27/28/32/34; 45b: 29/32/32/34). Típicos 50.6, 10 % más lento
  37.8 (mejor medido), 5.6 tirones/min (igual). Las lecturas de GPU siguen como en la 45 (~125 ms/s):
  no eran la causa. Cierre solo en 9.4 s (gpu_core.reset 8.5 s). Veredicto: la 46 queda; candidata
  para el amigo.
- **Sesión larga de la 46 con stream (OBS + TikTok Live Studio, 64 min, castillo de Hyrule al
  final; log b46c):** campo 23–42 FPS; castillo desde el min 53: 12–18 FPS con `memory_allocate`
  de hasta 1 s por cuadro; desde el min 56: 7–17 FPS, cada operación del back 5–10× más lenta
  (método 70 → 600 ns, cómputo 15 → 285 µs) con los núcleos poco ocupados; `TrimZeroPages` 8.5 s;
  min 64: `abort()` en GPUBack al fallar un búfer Upload de 64 MiB «over the memory budget»
  (eden_crash.dmp). Presupuesto de VRAM visto ~12 GB de 16 (el stream ocupa ~4). Nunca salió
  «Out of device memory: keeping…»: con #1335 (desborde AMD permitido, desde la build 38) el caché
  de texturas no recibe presión. Aparte: ~8 congeladas de 4–8 s esperando pipelines nuevos (597
  nuevos, zonas nuevas; drivers AMD tardan 5–8 s en algunos).
- **Build 47:** desborde AMD (`VK_AMD_memory_overallocation_behavior`) solo con heap de VRAM
  ≤ 10 GiB; reintento de imagen en memoria del host restaurado (Lichii lo quitó en #1335);
  cherry-pick de Lichii #1580 (`6e887563`) y #1581 (`e633e165`), ambos de memoria del host. Al
  integrar Lichii de nuevo, esos dos ya están. Prueba: castillo con el stream abierto, mirando VRAM.
- **Build 47 en uso:** castillo recién abierto (b47) 33–60 FPS sin presión de memoria. Segunda
  sesión (b47b): a los 6 min, al cambiar de zona (411 imágenes nuevas, `memory_allocate` 208 en
  0.6 s), cierre dentro de `amdvlk64.dll` 32.0.32015.7029, código 0xc0000409, sin volcado nuestro
  ni final del log (Visor de eventos, Application Error 1000). Con desborde AMD apagado el driver
  no aguanta: **no volver a apagar `VK_AMD_memory_overallocation_behavior`.**
- **Build 50** (la 48 fue un run cancelado y la 49 salió con las notas como build-48): vulkan_device.cpp y vulkan_memory_allocator.cpp vuelven a la 46; se quedan #1580 y
  #1581. Siguiente idea si el castillo vuelve a caer en sesión larga: medir el desborde (heap del
  host vía VK_EXT_memory_budget) y bajar los umbrales del caché de texturas antes, sin tocar el
  driver; mostrarlo también en el medidor.
- **Sesión larga de la 50 (2026-11-15, log b50; 56 min con el juego abierto: 32 jugando y 15 en
  pausa; castillo al inicio y a la mitad, recorrido oficial al final):** sin caída ni cierre.
  50.6 FPS típicos, 38.7 el 10 % más lento, 1.5 cuadros >100 ms por minuto, castillo 38–59 FPS.
  Coste por operación del back plano toda la sesión (45–48 ns por método; en la 46 subió a 600),
  `TrimZeroPages` máx. 0.97 s, 15 GB de commit libres al final, cierre solo (gpu_core.reset 11 s).
  Una congelada de 3.4 s por un pipeline de cómputo nuevo (209 programas nuevos). La 50 es la
  candidata para el amigo. Pendiente: tanda de Lichii (247 commits hasta e4919829, con #1870,
  #1803, #1845, #1906) e ideas de Hookshot v2.3 (ASTC opaco a media memoria, ventana de cierre).
- **Build 51:** código de la 50 + logo de fondo en la lista de juegos (`yuzu/satronho/watermark.*`,
  filtro de pintado en el viewport de las tres vistas; `dist/satronho/logo_fondo.png` sale de
  `dist/branding/satronho-nx-fondo.svg`, el logo sin el cuadro). Opacidad 5–100 % (pedido de
  Riddsc: mínimo 5 %, nunca apagado), por defecto 15; la vista de lista pierde las filas alternadas.
  Novedades la anuncian como la más estable (datos de la sesión larga de la 50).
- **Sesión larga de la 51 (2026-11-16, log b51):** 10–34 min a 60 FPS (zona liviana o menú),
  34–55 min jugando a 20–35 FPS con costo por operación plano; commit libre 20 → 7–8 GB;
  `TrimZeroPages` hasta 4.2 s; min 55: mismo `abort()` que la 46 (Upload de 64 MiB «over the
  memory budget» en GPUBack). La 50 se salvó por la pausa de 15 min.
- **Lichii renombró todo yuzu → lichii** (#1550–#1553, 2026-11-13: `src/yuzu` → `src/lichii`,
  paquetes, librerías). Integrar su tanda completa (327 commits desde 31b7d67e) ya no aplica con el
  diff de siempre: hay que traducir rutas o portar a mano. Pendiente de decidir con Riddsc.
- **Build 52:** portados a mano de Lichii #1870 (`fe93d543`, sin `NoteHostPlacement` de #1686),
  #1908 (`2dcf679e`, fuga de `uploads` en KeplerCompute con lanzamientos nativos de Ocarina:
  ~768 MiB en 90 min), #1906 (`e4919829`), #1931 (`dbd2e621`), #1963 (`960f2157`), #1997
  (`0d98e37f`); tests excluidos. #1686 (respuesta del caché de texturas al desborde a RAM) no
  entra suelto: depende de otros cambios del caché de texturas.
- En Docked y Handheld el rendimiento de Riddsc es el mismo (límite: procesador); Accurate cuesta
  ~35 % de FPS en Ocarina.
- El rastreador de tirones va encendido por defecto (`EDEN_NX2_STUTTER_TRACE=0` lo apaga): medido,
  no cambia los FPS.
- `tools/satronho/check_satronho.py` corre en `prepare-release` antes de etiquetar: base de los
  guías (`kb_tests/`), novedades, sugerencias (nunca Wait; migración v4 a Bounded), marca visible y
  comparador (registro de prueba en `fixtures/`).
- Pendiente: la neblina blanca del río Zora (vista una vez, en la primera sesión de la 35 en Docked
  con caché nueva) no volvió a aparecer. Si vuelve: probar con `EDEN_NX2_READ_CHECK=8` (compara la
  lectura asíncrona con una síncrona y anota diferencias).
- La caché v2, al migrar desde la v54, precarga variantes de cómputo (clave s0) distintas de las que
  pide el juego (s6): la primera visita a cada zona tras migrar arma las nuevas. Se corrige solo.
- **Sesión de la 52 (2026-11-17, 36 min, Docked/Fast/FSR/SMAA):** 60 FPS hasta el min ~18, luego
  40–45 en la llanura. Ícono del botón junto al objeto equipado (habichuelas, ocarina) como basura
  de colores; en el log, 6 avisos `Bindless ... not computable per draw (stopped at FPIsNan32):
  taking cbuf0+0x540, likely not the texture the shader reads` al cargar (t≈19.6 s). 4 congeladas
  de 2.7–2.9 s: cómputos (29670974…, c332d879…, 50e0f817…, b2f02400…) que solo se habían armado
  una vez antes de existir nuestra caché de cómputo (4–6.5 s en pipeline_builds.txt); ya quedan en
  ella. 3 texturas del dump dañadas (NUP sin cabecera zstd: suelo de la Fuente de las Hadas, Ganon,
  puerta del Templo del Agua): hay que volver a sacar el dump. Cierre: `Force stopping EmuThread` es
  el camino normal (a 1 s del pedido); `gpu_core.reset()` 10.6 s, casi todo después de `~Cache`.
- **Build 53:** `BuildHandleProgram` (texture_pass.cpp) sigue `FPIsNan32` sobre los bits
  (`(x & 0x7fffffff) > 0x7f800000`), `GetCbufF32` como palabra de cbuf e inmediatos F32. Lichii no
  lo tiene (revisado hasta 6d752409). Si el ícono sigue mal, el aviso dirá en qué otra operación se
  detiene. Diagnóstico del cierre: `SatronhoTeardownMark` (vk_rasterizer.h) intercalado entre los
  miembros de `RasterizerVulkan` y `RendererVulkan`, y pasos de `~PipelineCache`, escriben
  «Satronho shutdown: <paso> took N ms» (≥100 ms).
- **Sesión del 2026-11-19 (build 53):** a los 98 s de la carga de shaders, `VK_ERROR_DEVICE_LOST`
  en todos los pipelines (sin dibujar aún un cuadro; causa no determinada: el log no trae
  «Device loss occurred!» ni líneas de VK_EXT_device_fault). Medio segundo después se guardó la
  caché de cómputo AMD: el driver, ya sin dispositivo, la devolvió vacía y **pisó 73 MB con
  52 bytes**. La sesión siguiente recompiló todo el cómputo a 8–26 s por shader (estimación de
  ~40 min) y `warm-compute.done` hizo que el precache no lo reintentara. Ojo: los avisos «Patch
  topology not used with tessellation, using patch list» son pipelines CON teselación a los que se
  fuerza patch list (correcto según la especificación); no son la causa.
- **Build 54:** (1) `SerializeVulkanPipelineCache` no escribe tras una pérdida del dispositivo
  (`PipelineBuildsLostDevice()`, lo marcan `ReportPipelineBuildFailure` y `Device::ReportLoss`)
  ni si la caché leída es menor que la mitad del archivo (>1 MiB) en disco. (2) Cómputo «primero
  sin optimizar» en AMD propietario: con `pipelineCreationCacheControl` (activado en
  FOR_EACH_VK_FEATURE_1_3) se prueba la caché con `FAIL_ON_PIPELINE_COMPILE_REQUIRED`
  (`vk::Device::CreateComputePipelineIfCached`); si falta, se arma con
  `DISABLE_OPTIMIZATION` y, la primera vez que se despacha, `OptimizedBuildQueue` (2 hilos
  `SatronhoOptimize`, prioridad baja) arma la optimizada; el bind usa `optimized_handle` en cuanto
  existe. Sin medir aún cuánto tarda el driver sin optimizar ni si la prueba de caché acierta en
  sesiones siguientes: revisar en `pipeline_builds.txt` (END con `ms=` bajos y luego las
  optimizadas) y la línea «compute shaders missing from the driver cache start unoptimized».
- **Texturas dañadas del dump de Ocarina:** los 3 `.zs` (suelo de la Fuente de las Hadas, Ganon G_2_1,
  puerta del Templo del Agua) no existen sanos en el PC: la carpeta `R:\Switch 2\romfs` de
  Hookshot tiene copias del sustituto (el de la Fuente es idéntico byte a byte al de arena), las
  builds no llevan datos del juego y los `volcado*` son capturas de cuadros de la GPU. Solo
  sirve volver a sacar el dump (o esos 3 archivos de otro dump sano).
- **Build 55 (opción 2 + Longshot + Lichii, 2026-11-19):** se retira el optimizador en segundo plano de
  la 54 (sin probar). En su lugar, `BuildsUnoptimized` arma **todo el cómputo sin optimizar en AMD
  propietario** (`AmdBuildsUnoptimized`, `EDEN_NX2_AMD_NOOPT=0` lo apaga), como Longshot 1.0.0
  (`RX_VK_NOOPT`, por defecto en AMD; su compilador tardaba 10–60 s). Solo cómputo: los gráficos
  siguen optimizados. Se queda la protección de la caché de la 54. Portados a mano de Lichii (sin
  merge; rutas `src/lichii` → `src/yuzu`): #2041 bfc2359f, #2236 c3a82e87, #2235 d19babc8,
  #2100 19d87366, #2163 e10fe57b, #1938 21ac7636 (texto «Closing Satronho NX»), d4acca92,
  #1890 19a247b5 (sin `IsPaddedSquare`), #2012 5865e88f, #1576 0da698bb (progreso del cierre
  dentro de nuestro `satronho_step` y del `step()` de `~PipelineCache`), #1728 269be4bd, #1771
  686317da (`Log::Flush` no existe aquí: `ReportLoss` usa `Log::Stop`).
  **Descartados:** dc386a2e #2135 y la serie de write-backs del caché de texturas (dependen de ella,
  pensados para Duskbloods), ae4ea4d4 #1911 (reescribe el asignador de VA; fuga vista en FF
  Resonance), cambios de raíz de tablas NVN2 (#2140, ac09e512, 8932123c: tocan la traducción de
  shaders → recompilarlo todo), reescritura del FPS Unlock de Ocarina (#1981, 42eb98f3).
  **Errores de Lichii vistos:** #1486 (llamadas de macros de grilla) causó destellos blancos en OoT
  (#1651) y lo revirtieron en 55ad0b75: nunca llegó a Satronho. Su cierre mataba el hilo a los 10 s
  y congelaba la app (#1576). La pérdida del dispositivo terminaba en std::terminate (#1934).
- Longshot (fork de Hookshot, ahora en git.magicbean.dev/MagicBeanDev/Longshot; el repo de Hookshot
  ya no está en GitHub): además de NOOPT en AMD, reconstruye los pipelines antes del título si el
  driver perdió su caché (#1188) y no reconstruye todo si una actualización no cambia shaders
  (#1418). Su arreglo de la cuadrícula del terreno en AMD ya lo tenemos por Lichii #679.
- **Build 56 (2026-11-24, «Lista para el directo»):** portados a mano de Lichii (rutas `src/lichii` →
  `src/yuzu`, sin tests): #2311 118a52ab, #1577 390f8e16, #1619 1e5ae836, #1620 84c57209 (base de la
  precompilación), #2331 df080dd8, #2344 7e7bd04b (sin `CheckLegacyProfileBeforeConfig`, que es de
  #1253, excluido), #1799 590c1bd3, #1800 0d4e5492, #2349 29327d8d, #2256 8e7348b2, #2502 e7893bea.
  Conflictos de #2331 en `vk_pipeline_cache.*`: se conservan `ComputeDriverCache`/
  `QueueComputeDriverCacheSave` y se adopta `QueueVulkanPipelineCacheSave(after_save)`;
  `SerializeVulkanPipelineCache` devuelve bool (false también si el dispositivo se perdió o la
  caché encogió). **Regla de Riddsc: nada que toque la traducción de shaders** (descartados #2523,
  #2301 y similares). Propio: «Preparar para directo» (`yuzu/satronho/directo.*`, menú de la lista,
  estado en `config/satronho_directo.ini`; marca preparado al terminar la carga si el precache llegó
  al final o no tenía nada), guardado del precache cada 10 min (idea de Longshot #1940; el caché
  general solo si `CanReadPipelineCacheDuringBuilds`), historial `log/sesiones` (20 copias, nombre
  fecha_build_juego, en `logging.cpp` `KeepSessionCopy`), `pipeline_builds.txt` con línea `SESSION`,
  `t=` por línea y rotación a `.old.txt` pasado 64 MiB, resumen de sesión (`yuzu/satronho/session.*`,
  ajuste `satronho_session_summary`, línea «Satronho session summary» en el log) y medidor con
  shaders por armar (`ShaderNotify::ShadersLeft`) y «tirón por shaders».
- Revisión local sin compilar todo: `clang++ -fsyntax-only` con Qt de apt (`qt6-base-dev`), uic para
  los `ui_*.h`, y cabeceras clonadas (fmt, SimpleIni, nlohmann/json, frozen, SDL, VMA,
  Vulkan-Headers); `emission_stamp.h` se simula. Pilla errores de nombres e includes antes del CI.
- Android: el proyecto heredado está en `src/android` (paquete `dev.eden.eden_emulator`). Plan: un
  trabajo de CI en una rama de trabajo que solo compila; cuando compile, se conecta a `main` y el
  APK se sube al mismo release después de Windows, como en Satronho Emulation.
- **Carpeta de entrega renombrada:** ahora es `R:\Claude\APK-APPS\Satronho Switch` (antes
  `Switch Satronho`). Archivos de más de 25 MB (satronho-nx.exe, satronho-cli.exe, vc_redist, el zip,
  el APK) van por SendUserFile y `fileUuid`.
- **Android (build 56):** la rama `android` compila el APK (`.github/workflows/android.yml`): paquete
  `dev.satronho.nx`, nombre e ícono de Satronho NX, Android 13+ (minSdk 33 del sabor mainline).
  Hizo falta `src/common/polyfill_atomic_ref.h` (el libc++ del NDK no trae `std::atomic_ref`) y
  `std::max<s64>` en `nx2_gsv.h`. Firmado con la llave de depuración del proyecto mientras no estén
  los secretos `ANDROID_KEYSTORE_B64`/`ANDROID_KEYSTORE_PASS`/`ANDROID_KEY_ALIAS`. El APK de la 56
  se subió a mano al release (`gh workflow run android.yml --ref android -f tag=build-56 -f
  build=56`). Pendiente con visto bueno de Riddsc: unir `android` a `main` y llamar `android.yml`
  desde `release-binaries` para que cada build salga con los dos archivos. Los artefactos de
  Actions no se pueden bajar desde el entorno remoto (host bloqueado); los assets del release sí.
- Pruebas viejas que fallan sin relación con los cambios (Linux): `config_tests` (perfil heredado de
  Lichii) y `update_checker_tests` (nombres de assets de Lichii). El paso «nxformat.dll» de
  `build-check` ahora revisa `satronho-nx.exe`.
- **Android, vista previa 2 (rama `android`, 2026-11-25):** identidad propia (textos sin Eden en todos los
  idiomas; el nombre lo pisaba `resValue("string", "app_name", "Eden…")` en `productFlavors.all`),
  logo/splash/banner TV/notificación desde `dist/branding`, paleta Satronho en `eden_*` de
  `yuzu_colors.xml`, «Acerca de» propio. Funciones propias en `org.yuzu.yuzu_emu.satronho`:
  `Novedades` (lee `novedades_android.json` + `novedades.json`), `GuideBubble` + `Knowledge`
  (port del matcher de PC sobre `conocimiento_android.json`), `Sugeridas` (Adreno / Mali-Tensor /
  Xclipse por `Build.SOC_*`), `Meter` (spans en el overlay; tirones por JNI
  `satronhoTakeStutters`), `PrepareGame` (JNI `satronhoPrepareGame` → `ShaderWarm::BuildWarmFiles`
  + `SetWarmRequested`), `Sesiones` (comparte `log/sesiones`). Los assets salen de `dist/satronho`
  (`sourceSets.main.assets`). Las vistas previas van a la pre-release `android-vista-previa`
  (nunca artefactos); con tag, el asset es `satronho-nx-android-arm64.apk` y el actualizador lo
  encuentra (`net.cpp`, plataforma `android-arm64`, `SATRONHO_BUILD_TAG`).
- **Llave de firma Android:** creada el 2026-11-25 (alias `satronho`, SHA-256 A6:2A:08:59…); respaldo en
  `R:\Claude\APK-APPS\Satronho Switch\Llave Android (respaldo)` con su LEEME. Los secretos de GitHub
  no se pueden guardar desde el entorno remoto (403): los pega Riddsc en la web.
- Revisión local de Kotlin: `kotlinc` 1.9.20 (asset del release de JetBrains bajado con curl desde
  github.com) + `android.jar` API 33 (Sable/android-platforms) + stubs pequeños de material/androidx
  y de las clases del app; detecta errores de tipos en `org.yuzu.yuzu_emu.satronho` antes del CI.
- **Android, vista previa 3 (rama `android`, 2026-11-25):** pantalla `SatronhoScreen` (pestañas
  Novedades / Sugeridas / Pregúntale / Guías, como la ventana de PC; se abre desde Ajustes, la burbuja
  mantenida y el acceso directo del ícono, acción `dev.satronho.nx.ABRIR_SATRONHO` en `MainActivity`),
  los 5 guías con color/tamaño de `guides.cpp` y mascotas apagables (`Satronho.speaker`),
  `SesionActual` (muestrea FPS/tirones cada segundo; es el único que llama `satronhoTakeStutters`,
  el medidor lee de ahí) → `ResumenSesion` al volver a la lista y el sello `Sellos` en las tarjetas
  (`satronho_badge` en los 5 layouts de tarjeta), `PrepareGame.suggestBeforeLaunch` (una vez por
  juego), `Bienvenida` (una vez tras la configuración inicial), logo de fondo = `logo_fondo.png` con
  opacidad 0–100, ícono temático (`ic_launcher_monochrome`), controles en pantalla teñidos de violeta
  (script sobre los grises de los vectores), conocimiento y novedades en inglés (`*_en.json`, se
  usan cuando la app no está en español). Arreglos del log de Celeste: el log de Android se llama
  `satronho_log.txt` (`LOG_FILE` solo en `__ANDROID__`; PC sigue con `eden_log.txt`), la versión dice
  el build, `CreateEdenPaths()` tras `setAppDirectory`, `FileUtil.isDirectory` sin error con cursor
  vacío, `AMDBoost.fx` (`sample` es palabra reservada), y `getGpuModel`/`getSystemDriverInfo` atrapan
  la excepción de Vulkan si Android aún no da superficie (antes cerraba la app). El actualizador
  queda activo (`build.sh -r` en `android.yml`); solo busca si la build tiene tag `build-N`.
- **Android, vista previa 4 (rama `android`, 2026-11-25):** pantalla de carga propia (la tarjeta
  `loading_indicator` ahora ocupa la pantalla; `Carga.decorate` pone `logo_fondo.png` y un consejo de
  `satronho_tips_*`), `FichaJuego` al mantener presionado (tiempo jugado, historial con gráfica,
  Jugar/Preparar/Respaldar/Propiedades; el respaldo empaca `game.saveDir` en caché y lo comparte por
  `FileProvider`), `Captura` (PixelCopy del `SurfaceView` + franja, en `Pictures/Satronho NX`),
  cabecera Satronho en `header_in_game.xml` y entradas «Captura Satronho» / «Compartir log» en
  `menu_in_game.xml`, splash animado `ic_satronho_splash_animated`, pestaña Estilo (`Estilo`: temas
  sobre `THEME`/`STATIC_THEME_COLOR`/`BLACK_BACKGROUNDS`; estilos de controles con
  `Satronho.styleControl` en `InputOverlay.getBitmap`), temperatura de batería en `SesionActual`
  (aviso desde `HOT_C` = 42 °C), `AjustePorJuego` (dos sesiones < 25 fps → baja un paso la resolución
  del juego en su config propia) y el widget `ContinuarWidget`. Reparto de las mascotas en
  `Satronho.pickPet` (burbuja y consejos). Arreglos: el resumen se guarda en `onPause` (Android
  reanuda la lista antes de destruir el juego) y «Preparar juego» con 0 programas no marca ✓
  (`prepared_programs_<id>`, `prepare_nothing_<id>`).
- **Build 57 (preparada en la rama `android`, 2026-11-25):** portados de Lichii (rutas
  `src/lichii` → `src/yuzu`, sin pruebas que no tenemos): #2512, #2504, #2418, #2478, #2524, #2491,
  #2465, #2539, #2258, #2555, #2551, #2259. Fuera: #2483 (lo revertimos: su filtro usa `Nx2Slots`, que no tenemos), los de traducción de shaders (#2542, #2523,
  #2567, #2577), #2482/#2484 y sus reverts, y los que dependen de piezas que no tenemos (#2517 sparse
  buffers, #2533 HDR, #2466, #2566/#2573 efectos de OoT con su DLSS, #2576 anillo del stream buffer:
  nuestro `GetStreamBuffer` ya revisa la primera región al dar la vuelta, #2549 NUP). PC:
  **modo directo automático** (`Directo::UpdateStreamMode` cada 5 s desde `MainWindow`; detecta
  obs64/obs32/Streamlabs/TikTok LIVE Studio; `VideoCommon::SetShaderJobStreamLimit` limita a la mitad
  de cada grupo de hilos los trabajos de shader que no son NeedNow; medidor «modo directo», el
  resumen lo anota y el log dice `Satronho stream mode: on/off`; ajuste `satronho_stream_auto`),
  **Ficha Satronho** (`satronho/juegos.*`: historial por juego en `satronho_juegos.ini`, sello en
  `GameCard::paint`, respaldo con `tar -a` de Windows a Documentos\Satronho NX\Respaldos, restaurar
  desde .zip de PC o Android: la carpeta del program id en la raíz), **Captura Satronho**
  (Ctrl+Shift+P, `satronho/captura.*`, `GRenderWindow::CaptureScreenshot` acepta un `stamp`),
  **temas Satronho** (`satronho/estilo.*`, paletas sobre Fusion; `UISettings::themes` pasa a 9) y el
  consejo de un guía en la pantalla de carga (`Satronho::PickPet`). Android: carrusel Satronho
  (`satronho_carousel_*` en `layout/fragment_games.xml`, `GamesFragment.updateSatronhoCarousel`),
  «Respaldar todas las partidas» (`FichaJuego.backupAll`, un .zip con una carpeta por program id),
  `satronho_gpu.log`. `release-binaries.yml` llama a `android.yml` con el tag de la build, así cada
  release lleva el APK.
- **Android, vista previa 6 (rama `android`, va en la build 57):** (1) **.nup en Android:** el núcleo ya
  los leía (`loader/nup.cpp`, `file_sys/nup_container`), pero la lista de Android solo buscaba
  `xci nsp nca nro nsz xcz` (`Game.extensions`): ahora también `nup`, y `GameHelper`
  los monta como contenido externo (sus add-ons por `AddEntriesFromContainer`). `getIsValid` revisa
  que el NUP arranque (`IsBootableGameContainer`) y la versión sale del NACP del propio NUP, como en
  PC. Lichii para Android tampoco los lee (revisado en lichii/nx2 hasta 2026-11-26). (2) **Impulso del
  teléfono (ADPF):** `jni/satronho_adpf.*`: sesión de `APerformanceHint` (dlsym, Android 13+;
  `setThreads` en 14+, si no se recrea) con los hilos `CPUCore_*`, `GPU`, `GPUBack`, `VulkanWorker`
  y `VulkanPresent` (se buscan en `/proc/self/task/*/comm` cada 2 s); cada 100 ms reporta los
  intervalos de presentación nuevos de `PerfStats::GetRecentFrameTimes` (omite >500 ms). Meta de
  33 ms hasta que el juego pasa 2 s casi todo bajo 22 ms; luego 16 ms. Log: «Satronho ADPF: …» y
  «Satronho ADPF summary». Interruptor en Configuraciones sugeridas (`Satronho.performanceHints`,
  `satronhoSetPerformanceHints` antes de `NativeLibrary.run`). Sin medir aún en un teléfono.
  (3) **Perfil de teléfono para Switch 2** (`Switch2Telefono`, antes de `PrepareGame` en
  `GameAdapter`): la primera vez que se abre un juego de Switch 2 (`satronhoIsSwitch2` →
  `FindSwitch2Program`), Troya ofrece en su config propia resolución 1/2 (3/4 en Adreno 8 Gen 2+ y
  Xclipse) con FSR y shaders asíncronos; con menos de 16 GB de RAM avisa que Android puede cerrar
  el juego. Handheld y precisión baja ya son lo de fábrica en Android. ASTC: los GPU de teléfono lo
  leen nativo (`IsOptimalAstcSupported`), no hace falta recomprimir.
- **Desde la build 57 la rama `android` quedó unida a `main`** (avance rápido, con visto bueno de
  Riddsc): se trabaja en `main` y cada release lleva el .zip de Windows y el APK.
- **Build 58 (2026-11-26), Switch 2 en Android (Pixel 6 Pro, Mali-G78, logs de Riddsc):**
  (1) Con NCE, Ocarina se caía en `nnrtld` a los 6 s (backtrace en rtld+0xC68); con Dynarmic arranca.
  `Settings::SetNceEnabled` apaga NCE en Android si `CurrentProgramIsSwitch2()` (log «Satronho:
  Switch 2 program on Android, using Dynarmic»); `ReadTrapsEnabled` (memory.cpp) mira ahora
  `IsNceEnabled()` y no el ajuste. (2) Con Dynarmic el juego se trababa siempre a los 28.6 s tras
  `CreateStream 'InputStream-0<=1ch48kQ15<=AudioVirtualOutput0'` (micrófono): nunca salía ni
  «Opening SDL stream» ni «Error opening SDL audio device», o sea `SDL_OpenAudioDeviceStream` de
  grabación no volvía (la app no declara RECORD_AUDIO y no es una SDLActivity). El hilo atrapado
  también colgaba el cierre. En Android, `SysmixOutput::Open` usa `SilentInputStream` para las
  entradas sin abrir el micrófono. (3) Precache: «RomFS file classification and header probing» leía
  4 bytes de cada uno de 186 587 archivos (709 s en el teléfono, 0 asset packs); los `.zs` ya no se
  leen (empiezan con la magia zstd, nunca «PDAT»; solo cuenta el tamaño), y cada 512 archivos se
  revisa Stop y se informa el avance. (4) `EmulationState.watchShutdown`: si el hilo de emulación
  sigue vivo 20 s después de `stopEmulation`, la app se reinicia en la lista (`killProcess`).
  Pendiente: ver si Mali-G78 dibuja el primer cuadro (le faltan clip distances, multiViewport, etc.).
- **Prueba Android tras la 58 (rama `android`, solo APK):** log de la 58 con Ocarina ya preparado:
  «Preparar» terminó (3996 cómputos, 399 s; el sondeo bajó de 709 a 382 s) y al abrir el juego
  `PrecacheShaders` armaba los 3996 en 2 hilos antes de arrancar (más de 4.5 min en negro, sin
  llegar al micrófono). En Android, `LoadDiskResources` no hace el precache de arranque para
  juegos de Switch 2 (log «Satronho: Switch 2 game on Android, starting without the boot
  precache»); los shaders se arman al necesitarse.

- Android (prueba): en Switch 2, "Max Resolution" y "Texture Pool x2" (incluidos) no se aplican; el juego usa su resolución dinámica. "FPS Unlock" sigue. La caché de texturas se limita a 1.5/2.25 GiB en teléfonos de 12 GB o menos. El log anota el motivo de la salida anterior (ApplicationExitInfo), la memoria cada 10 s y los avisos onTrimMemory (`satronho/MemoryWatch.kt`).

- Android (prueba de memoria): opciones en Sugeridas para Switch 2. "Liberar memoria sin usar" (encendida) busca cada pocos segundos páginas del juego que solo tienen ceros y se las devuelve al teléfono (`HostMemory::TrimZeroPages` en Android, con `fallocate` PUNCH_HOLE). "Menos memoria para el juego" baja la reserva de aplicación a 7168 MiB (`SATRONHO_NX2_POOL_MIB`). "Memoria del juego en un archivo" respalda la memoria del juego con un archivo en la caché (`SATRONHO_GUEST_FILE_DIR`). El log lleva `EDEN_NX2_MEM_TRACE`, la memoria del juego cada 10 s y, si el emulador aborta, el hilo y la pila (`satronho_abort.txt`, se lee al abrir la app).
- Android (prueba de memoria 3): cada 10 s el log anota las zonas de memoria más grandes por nombre (`/proc/self/smaps`), lo que usa y retiene el asignador nativo, y devuelve a Android la memoria liberada que el asignador guardaba (`mallopt(M_PURGE)`). "Menos memoria para el juego" no sirve para Ocarina (el juego se detiene con 2162-0001).
- Android (prueba de fugas): `jni/satronho_leaks.cpp` reemplaza operator new/delete con un muestreo (1 de cada 256 KiB) que guarda la pila de llamadas; cada 10 s el log escribe "Satronho leaks" con las pilas que más memoria tienen sin liberar. Solo para pruebas: desde la build-59 ya no se compila (se quitó de `jni/CMakeLists.txt` y de `MemoryWatch.kt`; el archivo sigue en el repo).
- Android: el detector mostró que lo que se acaba la memoria son las tablas que Dynarmic guarda junto a cada bloque traducido (enlaces y fastmem, unos KiB por bloque): más de 1.2 GB a los 47 s de Ocarina. En Android la caché del traductor se reinicia al llegar a 32768 bloques por núcleo (`backend/arm64/address_space.cpp`), además de cuando se llena el código. Ese reinicio no se hace en medio del código: se pide al JIT (`SetFullClearRequest`) y ocurre al empezar la siguiente vuelta, donde también se limpia el RSB (si no, quedaban atajos de regreso apuntando a código reemplazado). Las tablas de los bloques invalidados (`InvalidateBasicBlocks`) se liberan al empezar la siguiente vuelta (`FreeInvalidatedBlocks`); antes se quedaban para siempre. Cada bloque ya no guarda `relocations` (solo se usan al enlazarlo) y `Emit` ya no copia las tablas. Eglantine no tiene arreglo para arm64; su `fix/dynarmic-compact-block-tables` (34f81e0) hace lo mismo para x64.
- Android (prueba 2, log del 26-nov): Ocarina corrió más de 10 min sin cerrarse y llegó al logo y al menú, pero tras ~3 min bajó a ~1.5 FPS con los núcleos ocupados y la GPU casi libre. El detector mostró `block_ranges` (rangos de cada bloque en `A64AddressSpace`) con 864 MiB: nunca se vaciaba en `ClearCache`, así que crecía con cada retraducción y cada invalidación lo recorría entero. Ahora `ClearCache` llama a `OnCacheCleared`, que lo vacía. El límite de reinicio empieza en 32768 bloques y se duplica (hasta 131072) si el anterior reinicio fue hace menos de 30 s. En Android el log escribe cada 10 s «Satronho JIT: N blocks compiled and M full cache clears» (contadores `conf.counters` del backend arm64).
- **Build 59 (android unida a main):** Ocarina sin cierre por memoria y sin la lentitud de `block_ranges`; hub con actualización y DLC; Switch 2 sin precache de arranque en Android. Queda el diagnóstico ligero (memoria cada 10 s, motivo de salida, aborto, «Satronho JIT»); el detector de fugas no se compila. Pendiente: AV1 en Android (FFmpeg sin dav1d: «FFmpeg has no decoder for video/av1») y `nx2:gsv` comando 903 sin implementar.
- **Tras la build-59 (log del 27-nov):** Ocarina se cerró a los ~100 s con `std::bad_alloc` (hilo CPUCore, dentro de `EmitArm64`). Con el límite subiendo a 131072 bloques por núcleo, malloc llegó a 4.7 GB; «Satronho JIT» mostró hasta ~400 mil bloques traducidos en 10 s y unos 3.4 KB por bloque. Las tablas de cada bloque (`block_relocations` y `fastmem_patch_info`) eran mapas hash y su reserva mínima ya era de cientos de bytes; ahora son vectores (`BlockLinkRelocation`, `FastmemPatchEntry` ordenado por offset, búsqueda binaria en `FastmemCallback`).
- Android: el buscador de actualizaciones (Eden: `UpdateChecker`, `MainActivity.checkForUpdates`, `updater/APK*.kt`) ya estaba apuntado a Riddsc/satronho-nx y al asset `satronho-nx-android-arm64.apk`, pero solo se compilaba con `-Pnightly`. Ahora siempre se compila (`build.gradle.kts`); solo busca cuando el APK tiene tag build-N (las builds, no los APK de prueba). Al abrir la app, si hay una build más nueva, avisa, la baja y abre el instalador de Android. El JNI pasaba solo la ruta del asset y no la URL completa (la descarga fallaba); arreglado en `native.cpp`.
- Android (prueba AV1): Ocarina reproduce videos AV1 (logos con música, fondo del menú, al empezar partida) y el FFmpeg de Android (crueter-ci) no trae AV1: «FFmpeg has no decoder for video/av1», el video se da por terminado sin cuadros y se ve negro. Nuevo paquete propio: `.github/workflows/ffmpeg-android.yml` (se compila con un push a la rama `ffmpeg-android`) + `.ci/ffmpeg-android/build.sh`: mismo FFmpeg 946fcce07b que crueter-ci 9.0.2 con dav1d 1.5.4 (unido a libavcodec.a) y `av1_mediacodec`; pre-release `9.0.2-av1-android-1`, `cpmfile.json` «ffmpeg-ci-av1-android». En el teléfono el AV1 de Switch 2 lo decodifica dav1d (`Nx2VideoDecoder` usa libdav1d cuando no hay MediaCodec para el códec); MediaCodec AV1 queda para después. `nx2:gsv` 903 (llega justo tras cerrar el decodificador de un video) responde éxito como «VideoFinalize (guessed)». La prueba enciende `EDEN_NX2_DRAW_REUSE_PROBE` («Draw reuse per frame», dibujos por cuadro).
- Android (prueba AV1, log del 27-nov 8:00): los videos ya se ven (tapiz del Árbol Deku con subtítulos), pero muy lentos y desfasados del sonido: el primero sacó unos 180 cuadros en ~74 s (~2.4 por segundo) con libdav1d. En Android `DecoderContext` pone `AV_CODEC_FLAG_LOW_DELAY`, que deja a dav1d en un cuadro a la vez (un núcleo del teléfono). Ahora `Nx2VideoDecoder` recibe el tamaño de Configure y en Android abre primero `av1_mediacodec` (decodificador por hardware del teléfono); si no abre, usa libdav1d sin LOW_DELAY (varios cuadros en paralelo). El servicio anota cada 120 cuadros «N frames out in X s (Y a second); decoding took Z ms an input».
- Android (prueba AV1 por hardware, logs del 27-nov 9:00): `av1_mediacodec` abre y el primer video sale a 40-50 cuadros/s, pero la cinemática del tapiz quedó a 3-20 por segundo (7903 cuadros tirados por tarde, 14 s de atraso): FFmpeg (mediacodecdec.c) espera hasta 8 ms la salida cada vez que la pide sin paquete nuevo, y `Nx2VideoDecoder::Receive` pedía otra después de cada cuadro (~16 ms por entrada). Ahora, con MediaCodec, una sola pedida por entrada (el Drain sigue sacando todo). Dos caídas: a los 30 s un hilo del juego saltó a 0x4 cargando datos con «Liberar memoria sin usar» encendida, y al cargar el mundo tras la cinemática el proceso murió con SIGBUS (CRASH_NATIVE status 7; el teléfono tenía 140 GB libres, así que no es el archivo de memoria lleno). «Liberar memoria sin usar» queda apagada en Android y fuera de Configuraciones sugeridas (`HostMemory::TrimZeroPages` en Android puede perder una escritura del juego entre la comprobación y el `PUNCH_HOLE`). `satronho_memory.cpp` anota ahora SIGSEGV/SIGBUS que Dynarmic no maneja (se instala antes que él y Dynarmic le pasa los que no son suyos): hilo, código y dirección del fallo, pc y lr (módulo+offset) y la pila, en `satronho_abort.txt`, que se lee al abrir la app.
- Android (prueba caídas 32c5373a, log del 27-nov 10:00): el video por hardware fue más rápido (48 cuadros/s, 7 ms por entrada) pero se vio en bloques y a los ~57 s MediaCodec dio «Generic error in an external library» en cada envío y cada recepción (16 mil errores). Causa: con una sola recepción por entrada, el paquete anterior seguía dentro de FFmpeg y el siguiente `avcodec_send_packet` devolvía EAGAIN, que `DecoderContext::SendPacket` ignora: el paquete se perdía (AV1 sin un paquete deja bloques de cuadros viejos). Ahora `Nx2VideoDecoder::Decode` llama a `avcodec_send_packet` directamente y, mientras dé EAGAIN, saca una salida y reintenta; si el decodificador del teléfono falla, sigue con libdav1d (`Impl::OpenDefault`). La sesión volvió a cortarse de golpe al cargar el mundo tras la cinemática (226 s).
- **Causa de la caída al cargar Hyrule en Android (encontrada con el registro de caídas):** SIGBUS código 1 (BUS_ADRALN, fallo de alineación) en `CPUCore_1`, dirección impar, desde `Core::Memory::WriteExclusive32`: el juego hace una escritura exclusiva de 32 bits a una dirección no múltiplo de 4 y `Common::AtomicCompareAndSwap` usa un atómico del procesador, que ARM rechaza con direcciones desalineadas (x86 sí lo hace, por eso en PC no pasa). Dynarmic primero falla en su propio camino rápido, recompila y llega a esta función. Ahora `WriteExclusive`/`WriteExclusive128` en hosts que no son x86, si el puntero está desalineado, comparan y escriben con `memcmp`/`memcpy` bajo un mutex (`MisalignedCompareAndSwap`).
- Android: las opciones de memoria de Switch 2 ya no son interruptores. «Memoria del juego en un archivo» se decide sola (teléfonos de 13 GB o menos; el lado nativo además pide espacio libre y solo actúa con memoria de juego de más de 8 GB), «Menos memoria para el juego» queda siempre apagada (Ocarina se detenía con 2162-0001) y «Liberar memoria sin usar» también. Configuraciones sugeridas muestra en su lugar una línea: la memoria se ajusta sola (`satronho_memory_auto`). Antes de la build-60: quitar `EDEN_NX2_DRAW_REUSE_PROBE` de `satronho_memory.cpp` (cuesta un poco en todos los juegos).
- Android, build-60: sección **Diagnóstico** al final de Configuraciones sugeridas, apagada por defecto. «Contar dibujos por cuadro» pone `EDEN_NX2_DRAW_REUSE_PROBE` (se lee una vez por proceso: cuenta tras reabrir la app); ya no está siempre encendido en `satronho_memory.cpp`. «Guardar una foto de un cuadro» pone `EDEN_NX2_FRAME_DUMP=<carpeta de usuario>/frame_dump` y `EDEN_NX2_FRAME_DUMP_AT=file` (JNI `satronhoSetDiagnostics`, llamado desde `Satronho.applyMemoryOptions` al abrir el juego) y muestra en el menú del juego «Tomar foto de cuadro» (vacía `frame_dump/` y crea `capture.now`) y «Compartir foto de cuadro» (cuando `manifest.jsonl` tiene la línea `summary`, mete los PNG y el manifest en `satronho_frame.zip` y lo comparte como application/zip). `FrameDumpSchedule` en modo "file" ahora borra `capture.now` al terminar y vuelve a esperar, así se pueden tomar varias fotos en una sesión; `FrameDump::ResetCapture` deja limpio el estado entre fotos.
- **Rayas de Ocarina en Android (encontrado con la foto de un cuadro, build-60, Pixel 6 Pro):** la escena a 864x480 sale bien en todos los pases (casa de Link limpia); lo roto es la imagen final de 1920x1080 (dispatch 109, shader 03bf0ffc7d2d0bed, la escalada del juego): filas de 2 en 2 con basura, NaN e Inf, y el HUD encima bien. En el log, cada cuadro: «Skipping compute storage buffer 32 due to driver limit 32» seguido de «Compute descriptor count mismatch: expected 39, got 38», y `Configure` devuelve false, así que el dispatch no corre y queda memoria vieja. El límite venía de `maxDescriptorSetStorageBuffersDynamic` (32 en Mali), pero los storage buffers son descriptores normales (no dinámicos) y el recompilador los limita por `maxPerStageDescriptorStorageBuffers`/`maxDescriptorSetStorageBuffers` (`StorageBufferLimit`): el shader tiene 33 y la caché solo enlazaba 32. Ahora `BufferCacheRuntime` usa el mismo límite que el recompilador en Mali y Adreno, y lo anota al arrancar («Storage buffer limit …»).
- **Lentitud de Ocarina en Android (log de la build-60, Pixel 6 Pro):** casi todo el cuadro es la red de antialiasing del juego (red tensorial tras el tonemap, docs/nx2/oot-network-bypass.md): «Slow GPU wait» muestra el dispatch `03bf0ffc7d2d0bed` (grid 43x24) en 3.3-3.6 s por cuadro y `e40f5efb5480e692` (grid 30x34) en 2.3-2.6 s; los cuadros duraban 4-4.5 s. En PC (RTX 5090) la red cuesta ~20 %. Ahora `oot_anti_aliasing` vale «No sharpening» por defecto en Android: se saltan el prepass y la red, y el pase de salida se cambia por una copia de la imagen tonemapeada (en la foto del cuadro, el pase 093 con el shader de tonemap de interiores `6cb06edf14be1d79` ya salía limpio). En PC sigue «Game».
- **Prueba 32a38224 (log 27-nov 16:30):** el límite de storage buffers quedó en 8388608 (dinámico 32, por etapa y por set 8388608) y ya no hay «descriptor count mismatch», pero las rayas siguen (menos: 16 mil NaN en vez de 155 mil) y la lentitud también. La red de antialiasing no corre en el teléfono (no aparece ni el aviso de la copia ni el de imágenes inesperadas): lo pesado es el **pase de escalado final del juego** (`e40f5efb5480e692` a 810p->1080p, `03bf0ffc7d2d0bed` a 854x480->1920x1080), el mismo «3/4-scale pass» que FSR/DLSS reemplazan en PC (docs/native-dlss-replacement.md), 2.3-3.6 s por cuadro en el Mali. Ahora, en Android con «No sharpening» (por defecto), `RasterizerVulkan::BlitOcarinaUpscale` lo cambia por un blit bilineal de la imagen B10G11R11 más grande que lee hacia la que escribe; si no encaja, corre el pase del juego y lo anota («the game's upscale runs (…)»). También el bypass de la red acepta ahora una imagen tonemapeada menor que la salida (viewport del tonemap, blit bilineal).
- **Prueba ff7bb81f (log 27-nov 19:40): funciona.** «upscale pass e40f5efb5480e692 replaced by a bilinear blit, 1440x810 -> 1920x1080»: imagen limpia (casa de Link, bosque Kokiri, Saria, menús). Cuadros: mediana ~99 ms (~10 fps), p90 ~950 ms; antes ~3500 ms. Lo que queda: esperas de la CPU a la GPU desde `vk_buffer_cache.cpp:574` (reusar buffers, hasta ~555 ms) y `vk_fence_manager.cpp:52`; compiles de shaders (pipeline_wait); memoria justa (rss ~7 GB, 833 MB libres en el teléfono).
- **Prueba de fluidez (después de la build-61):** (1) en Android `DownscaleHeightThreshold` baja de 512 a 400: la escena de Ocarina a 854x480 (alto 480) nunca podía achicarse con 1/2x; además `TextureCache::LogRescaleBlocker` anota («Not scaled down: …», máximo 24 casos) por qué un render target de color de 640 o más de ancho no se achica (sin `rescaleable`, sin `downscaleable` o un alias que no lo es). (2) La niebla de Ocarina (`oot_fog_density`) solo multiplica la densidad en el shader 780c0536b89fc89e: no ahorra trabajo, así que no se toca. (3) Los pases previos del escalado (a107…, d9ee…, a2fc…) cuestan ~1 ms en total: no vale el riesgo de saltarlos. (4) Caché de texturas en teléfonos de 12 GB o menos: 1/1.75 GiB (antes 1.5/2.25); en el log de la prueba ff7bb81f el teléfono quedó con ~350 MB libres y sin swap, y malloc subió de 2.2 a 2.7 GB en la sesión (vigilar).
- **Prueba fa8f6d21 (log 27-nov 22:41):** con 1/2x la escena de Ocarina sigue sin achicarse: «Not scaled down: 864x480 format 21: an aliased or overlapping image» (también 720x405 en tres formatos). Los alias salen de los pases previos del escalado del juego (a107…, d9ee… y a2fc…, que escriben vistas R32_UINT/R16G16_UINT sobre la escena). La caché de texturas a 1/1.75 GiB dejó ~900 MB libres (antes ~350). El traductor de CPU sigue empezando de nuevo 1-5 veces cada ~12 s en el bosque (~300 mil bloques), igual que en la build-61. Siguiente prueba: en Android, mientras el blit reemplaza el escalado (`oot_cheap_upscale_active`), `RasterizerVulkan::OcarinaSkippedPrepass` salta esos tres pases antes de `Configure`; el límite de bloques de Dynarmic sube a 196608 (el caché de código de arm64 no puede pasar de 128 MiB por los saltos relativos) y el log de JIT dice cuántos reinicios fueron por caché de código lleno (`g_code_full_clears`).
- **Prueba 7a047e3c (Pixel, log 28-nov 00:43; y un Redmi con Dimensity 7400-Ultra, Mali-G615 MC2, 8 GB):** en el Pixel los pases del escalado se saltan («the upscale's own passes are skipped»), pero la escena sigue sin achicarse con 1/2x («864x480 … an aliased or overlapping image», también 720x405): el propio juego reutiliza esa memoria para varias imágenes; destrabarlo es trabajo de la caché de texturas, queda aparte. El traductor empezó de nuevo 24 veces en 435 s (antes ~60 en 400 s), ninguna por caché de código lleno; malloc subió a 3.2 GB y el swap quedó en 22 MB. En el Redmi: sin AV1 por hardware («av1_mediacodec did not open»), dav1d en la CPU baja de ~20 a 2-4 cuadros/s en el video del tapiz, y Android cerró la app por memoria (LOW_MEMORY, 232 MB libres, malloc ~2.6 GB) sin llegar a jugar. Siguiente prueba (memoria): vuelve el detector de fugas por muestreo (`satronho_leaks.cpp`, «Satronho leaks» en el log); el límite de bloques del traductor es 196608 solo con más de 9 GiB de RAM (65536 si no), y la caché de texturas con 8 GB o menos queda en 768 MiB/1.25 GiB.

## Prueba de memoria 2 (JIT más liviano)
- El detector de fugas (Pixel, ~9 min en Kokiri) mostró que las listas de enlaces del JIT
  (`block_references`) ocupaban ~0,5 GiB más ~0,3 GiB de tablas: un hash set aparte por cada destino.
- Ahora cada destino guarda sus 1–2 bloques dentro de la tabla (`small_vector<CodePtr, 2>`) y
  `RelinkForDescriptor` usa `find` en vez de `operator[]` (ya no crea entradas vacías).
- El informe de fugas muestra los 12 mayores (antes 6). Sigue siendo build de prueba: quitar el
  detector antes de una build oficial.
- Resultado (Pixel, 20 min, 972f4dc2): malloc se estabiliza en ~2,56 GiB (antes 3,38 GiB a los 9 min
  y seguía subiendo); RAM libre del teléfono ~1 GiB (antes 300 MiB). Velocidad igual que antes:
  ~40–60 ms por frame en interiores (864x480) y ~400 ms afuera (1440x810), con "Slow GPU wait"
  de hasta 1,1 s: afuera el cuello de botella es la GPU, no la memoria.
- **Build-62 (28-nov):** sale de la rama android (972f4dc2 + notas) sin el detector de fugas
  (`satronho_leaks.cpp` vuelve a quedar fuera de `jni/CMakeLists.txt`, sin la llamada en
  `MemoryWatch.kt` ni la declaración en `NativeLibrary.kt`). Pendiente para después: tope gráfico más
  bajo y menor resolución en teléfonos de 8 GB (el Redmi se cierra al pasar del video al juego),
  liberar memoria al preparar pipelines, 1/2x de Ocarina (alias) y núcleos grandes.
- **Build-63 (28-nov), Switch 1 fluido en Mali (logs de Link's Awakening en un Xiaomi 15 Pro, MT6899/Mali-G720, y del Pixel):**
  (1) A ~29 fps, cada cuadro esperaba ~18 ms al GPU: `Nx2StutterSummary` con `buffer_download:373x4565` y
  `scheduler_finish:373x4560` en 10 s (categoría `query_fence`). Mali-G78 y Mali-G720 no tienen
  `VK_EXT_conditional_rendering`: `HostConditionalRenderingCompareValue(s)` devolvía false y
  `Maxwell3D::ProcessQueryCondition` leía la condición con `ReadBlock`, que descarga la memoria escrita por el
  GPU con `Scheduler::Finish`. Con la extensión, Qualcomm/ARM/Turnip ya se saltaban la condición
  («driver-bypass»); ahora también sin ella cuando la condición está en la caché de consultas o la escribió el
  GPU («driver-bypass-no-extension»). Sin medir aún en el teléfono. (2) Link's Awakening (NCE) se congeló a los
  136 s tras «Unmapped InvalidateNCE for 4096 bytes @ 0x0»: `HandleFailedGuestFault` salta el acceso o detiene el
  hilo sin dejar nada. Ahora cuenta ambos casos (atómicos en el manejador) y `satronhoPurgeNativeMemory` escribe
  cada 10 s «Satronho NCE: … skipped … halted … pc lr address». (3) Las salidas `reason=CRASH` (código 4) son
  excepciones de Kotlin/Java, sin rastro: `MemoryWatch.installCrashHandler` guarda hilo y pila en
  `satronho_java_crash.txt` y la siguiente sesión los pasa al log («Satronho last crash: …»).
- **Build-64 (28-nov):** la build-63 empeoró Ocarina en el Pixel: la casa de Link a 0.1-3 fps (antes 40-60 ms
  por cuadro), con 895 pipelines nuevos que nunca había necesitado y, ya compilados, ~400 ms por cuadro con la
  CPU sin tope (el GPU dibujaba lo que las condiciones ocultaban). El salto de condiciones sin la extensión queda
  solo para Switch 1 (`BypassesConditionsWithoutExtension`, `!Settings::CurrentProgramIsSwitch2()`); con la
  extensión sigue como en Lichii. `pipeline_worker_count` (Android) pasa de 2 a 4 por defecto (en PC son todos los
  núcleos menos uno; el Mali tarda ~0.8 s por pipeline). Los blobs de `VK_KHR_pipeline_binary` se guardan pero
  en dos sesiones se usaron 0 de 642 (997 compilaciones, 0 rechazados): `PipelineBinaries::Create` escribe cada
  10 s «Satronho driver blobs: …» con por qué no se usó cada uno (sin blob guardado, viejo, rechazado por el
  driver, sin llave, sin binarios, lleno, captura fallida). Siguiente: arreglarlo con ese registro y armar en
  segundo plano los pipelines conocidos de Switch 2 en Android.
- **Build-65 (29-nov), Xiaomi MT6899/Mali-G720 (logs de Ridds con la build-64):** (1) Tocar un juego en la
  lista de NX cerraba la app: `ShortcutManagerCompat.pushDynamicShortcut` lanza «Launcher activity not found
  for package dev.satronho.nx» en HyperOS (el ícono es un `activity-alias`); `GameAdapter` lo envuelve en
  try/catch (como `SatronhoShortcuts`) y el juego abre sin el atajo. (2) Link's Awakening (01006BB00C6F0000)
  se congela ~30 s después de entrar a jugar en las builds 62 y 64, siempre en el mismo punto: «Satronho NCE:
  access skipped at pc main+0x10CCE58 lr main+0x13C229C address 0x0» (lectura de un puntero vacío del propio
  juego; NCE la salta y el juego queda trabado). Prueba: en Android ese juego usa Dynarmic en vez de NCE
  (`SetNceEnabled`; el loader ahora fija `SetCurrentProgramID` con el title id del NPDM antes de decidir).
  Si con Dynarmic se congela igual, la causa es el dato que llega vacío (no NCE) y hay que buscar quién lo
  deja así. Marvel Cosmic Invasion «cortado»: estaba con 1/2x global (`Res1_2X`); Ridds lo pasó a 1x, falta
  que diga si se ve bien.

## Build 67 (6-dic): Salas Satronho, estilo de control y los guías en cinco idiomas

- **Salas Satronho** (PC `yuzu/satronho/salas.*`, Android `satronho/Salas.kt`): salas privadas sin
  anunciar (Room::Create con `NullBackend`, contraseña al azar) y la invitación como código
  `SAT-XXXXX-XXXXX-XXXXX`. Formato (igual en C++ y Kotlin): bytes `0x10|puerto_propio`, IPv4 (4),
  secreto (3), [puerto (2)], verificación (rotar a la izquierda y XOR, empieza en 0x5A); en base32
  con `23456789ABCDEFGHJKLMNPQRSTUVWXYZ`. La contraseña de la sala = base32 del secreto (5 letras).
  Por dónde entran: Tailscale (100.64/10 o interfaz tailscale/tun), ZeroTier, red de casa o la IP
  pública (api.ipify.org). En PC el host se une a 127.0.0.1; en Android se crea en la IP elegida
  (internet → la del Wi-Fi). QR: Nayuki qrcodegen (MIT, `qrcodegen.*`, compilado sin avisos) en PC y
  ZXing core 3.5.3 en Android (crear y leer: foto con la cámara por `TakePicture` o imagen de la
  galería). La lista pública de Eden (Multijugador) no se tocó. Menú: Satronho » Salas Satronho
  (PC), pestaña «Salas» de la pantalla Satronho y un botón arriba en el diálogo de Multijugador
  (Android). Sin probar con dos equipos reales todavía.
- **Estilo de control**: ajustes `satronho_pad_style` (0 consola, 1 Xbox, 2 PS5) y
  `satronho_pad_by_name` (Controls). «Por nombre» cambia el mapeo por defecto de A/B/X/Y
  (`SDLDriver::GetDefaultButtonBinding` mira la etiqueta del botón de abajo; `Android::
  GetButtonMappingForDevice`) e `InputSubsystem::ReapplyFaceButtons()` re-mapea al momento a los
  jugadores con mando (JNI `satronhoReapplyFaceButtons`). En Android, `EstiloControl.kt` dibuja la
  cara Xbox/PS5 en los 4 botones del control en pantalla y, por nombre, el de abajo manda la A; estilo
  por juego en la ficha (`pad_style_<programId>` en las preferencias Satronho). PC: pestaña «Estilo
  de control» del Hub (`controles.*`).
- **Idiomas**: PC `idiomas.*` instala un QTranslator propio que busca el texto en español en
  `dist/satronho/idiomas/<en|fr|pt|it>.json` (todo `Tr()` de `yuzu/satronho` y los `tr()` del menú
  Satronho). Al agregar textos nuevos: sumarlos a esos 4 JSON. Novedades de PC: `novedades_<idioma>.json`
  reemplaza por `tag` las builds traducidas (por ahora solo la 67). Android: todos los `satronho_*`
  en values-fr, values-it, values-pt-rBR y values-pt-rPT. **Falta**: «Pregúntale» (conocimiento) en
  PC sigue en español y en Android usa el inglés para fr/pt/it; unos 20 textos escritos en Kotlin
  (p. ej. ConvertirNsz) siguen en español.
