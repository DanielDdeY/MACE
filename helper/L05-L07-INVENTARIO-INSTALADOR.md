# Inventario de lo que viaja en el instalador (L05, L06 y L07)

Fecha: 2026-11-30, America/Lima.
Partida: rama `feat/inventario-instalador`, creada desde `main` en d076885.
Puntos de `docs/PENDIENTES_L.md` que atiende:
- **L06**: inventario del paquete efectivo.
- **L05**: identificar el CRT y las copias de VC/UCRT.
- **L07**: completar `THIRD-PARTY-NOTICES.txt` y conservar `LICENSE`.

**Este documento no es un dictamen legal.** Ordena la evidencia para la revisión cualificada
(L10) y no cierra ningún punto por sí solo.

## De dónde sale el inventario

- **Lista de archivos.** Sale del registro de la construcción de prueba 16 (run 46525808920,
  2026-11-30, commit eb8379c, lanzada a mano). El paso que crea `MACE-portable.zip` escribe una
  línea «Compressing» por cada archivo de `packaging/dist/MACE`. Es la misma carpeta que
  `mace.iss` empaqueta (`Source: "{#AppImage}\*"`), a la que el instalador añade el coordinador en
  `{app}\installer`. Hay **381 archivos**, guardados en `helper/inventario/payload-prueba-16.txt`.
  No se descargó el artefacto ni ningún binario.
- **Versiones:**
  - Temurin: registro de `actions/setup-java` de ese run.
  - .NET: nombre de `mscordaccore_amd64_amd64_10.0.1226.42308.dll`.
  - MSVC: identificación de CMake en el mismo run.
  - Dependencias Java: `mvn dependency:list` (runtime).
  - NuGet: `packages.lock.json` y `THIRD-PARTY-NOTICES.txt`.
  - Inno: `installer/inno/innosetup-6.7.1.json`.

## Qué hay dentro

| Componente | Dónde | Archivos | Origen y versión | Licencia declarada | Aviso en el paquete | Pendiente |
|---|---|---|---|---|---|---|
| MACE: `MACE.exe`, `mace-app-*.jar`, `mace_native.dll`, `Mace.Lhm.*` y coordinador | raíz, `app/`, `app/lhm/`, `{app}\installer` | 6 + coordinador | Código propio | MIT | **Faltaba**; este cambio añade `LICENSE.txt` | L01 (autoría, issue #50) |
| Runtime Java (jlink) | `runtime/` | 152 | Eclipse Temurin 22.0.2+9; 11 módulos (`java.base` a `jdk.unsupported`) | GPL-2.0 con Classpath Exception | `runtime/legal/` por módulo | L06 |
| CRT de Microsoft que trae Temurin | `runtime/bin/` | 4 + 42 | `msvcp140`, `vcruntime140`, `vcruntime140_1`, `ucrtbase` y 42 `api-ms-win-*` | Términos de redistribución de Microsoft | Sin aviso propio | **L05** |
| OpenJFX | `app/` | 8 | 22.0.2: base, controls, fxml y graphics, cada uno con su jar de Windows | GPL-2.0 con Classpath Exception | Mencionado en `THIRD-PARTY-NOTICES.txt` | L06 |
| AtlantaFX | `app/` | 1 | 2.0.1 | MIT | Mencionado | Comprobar el aviso upstream |
| Runtime .NET del helper | `app/lhm/` | la mayoría de los 203 | Microsoft.NETCore.App 10.0.12 (10.0.1226.42308); incluye `msquic.dll` y `Microsoft.DiaSymReader.Native.amd64.dll` | MIT | `third-party/` (LICENSE y THIRD-PARTY-NOTICES) | Si los avisos cubren msquic y DiaSymReader |
| LibreHardwareMonitorLib | `app/lhm/` | 1 | 0.9.6 | MPL-2.0 | Fuente y revisión en los avisos | **L03** (12 módulos PawnIO incrustados) |
| BlackSharp.Core, DiskInfoToolkit, RAMSPDToolkit-NDD | `app/lhm/` | 3 | 1.0.7, 1.1.2 y 1.4.2 | MPL-2.0 | Fuente y revisión en los avisos | L06 |
| HidSharp | `app/lhm/` | 1 | 2.6.4 | Texto propio | `third-party/HidSharp-LICENSE.txt` | L06 |
| System.CodeDom, System.IO.Ports, System.Management | `app/lhm/` | 3 | 10.0.2, 10.0.3 y 10.0.2 | MIT | `third-party/*-THIRD-PARTY-NOTICES.TXT` | — |
| Mono.Posix.NETStandard | `app/lhm/` en la construcción 16 | 3 | 1.0.0, dependencia transitiva de LHM | No declarada en el paquete | — | **Excluido** desde `feat/excluir-mono` (ver `helper/L06-EXCLUIR-MONO.md`) |
| Instalador de PawnIO | `app/prerequisites/` | 1 | 2.2.0, hash fijado y firma del autor | Por revisar | Mención y hash | **L02** |
| Cabecera IGCL de Intel | compilada en `mace_native.dll` | — | Copia en el repositorio | Texto de Intel | `third-party/Intel-IGCL-LICENSE.txt` | L05 |
| CRT estático de MSVC | dentro de `mace_native.dll` y del coordinador | — | MSVC 19.52 (Visual Studio 18, toolset 14.52), `/MT` | Términos del toolchain | **Faltaba**; ahora en los avisos | **L05** |
| Inno Setup | dentro de `MACE-Setup.exe` | — | 6.7.1 (#49): cargador, motor/desinstalador, LZMA2 y `Spanish.isl` | Licencia de Inno | **Faltaba**; ahora en los avisos | L04 y L07 |
| `MACE-Preview.exe` y `MACE-Preview.cfg` | raíz y `app/` | 2 | Launcher simulado | MIT | — | Lo quita el PR #51 |

Resto de archivos: `.jpackage.xml`, `MACE.cfg`, `runtime-manifest.json`, `THIRD-PARTY-NOTICES.txt`
y los textos de `app/third-party/`.

## Hallazgos

1. **Mono sigue dentro del paquete.** La decisión vigente es «EXCLUIR Mono»
   (`helper/FASE3-ETAPA3-CIERRE-METADATOS.md`). Aun así, la construcción 16 lleva sus tres
   archivos: `Mono.Posix.NETStandard.dll`, `MonoPosixHelper.dll` y `libMonoPosixHelper.dll`. Los
   parches ya existen en `helper/pendientes/` (`MONO-EXCLUSION.patch` y
   `CANDIDATA-EXCLUIR-MONO.patch`), pero no están aplicados en `main`. Aplicarlos cambia el
   manifiesto del helper y, con él, el pin de la DLL. Por eso **lo decide y aplica Daniel**; aquí
   no se toca.
2. **La licencia de MACE no viajaba en el paquete.** Corregido: `stage-runtime.ps1` copia
   `LICENSE` como `LICENSE.txt`, y `verify-runtime.ps1` la exige. Un paquete sin ella ahora no pasa
   la verificación.
3. **`THIRD-PARTY-NOTICES.txt` describía otro JDK.** Hablaba de un JDK de Oracle 22.0.2 local,
   pero las versiones publicables usan Temurin 22.0.2+9. Corregido, con la lista de módulos y del
   CRT que trae Temurin.
4. **Faltaban en los avisos:** Inno Setup, el CRT estático de MSVC de la DLL y del coordinador, y
   los archivos de Mono. Añadidos, cada uno con su punto PENDING.
5. **El CRT de Microsoft viaja en dos formas (L05):**
   - Como DLL, dentro del runtime de Temurin: 4 DLL más 42 `api-ms-win-*`.
   - Enlazado de forma estática en `mace_native.dll` y en el coordinador.
   - En `app/lhm` no hay copias de `vcruntime` ni de `ucrtbase`: el runtime .NET del helper no trae
     DLL del CRT.

## Cambios de este PR

- `packaging/THIRD-PARTY-NOTICES.txt`:
  - Referencia a este inventario y entrada de MACE con su licencia.
  - Temurin 22.0.2+9 con sus módulos y su CRT.
  - JavaFX por jar.
  - .NET con `msquic` y `DiaSymReader`.
  - LHM con sus módulos PawnIO (L03).
  - Estado de Mono.
  - Nuevas entradas de la DLL y el coordinador (CRT estático) y de Inno Setup 6.7.1.
- `packaging/stage-runtime.ps1` y `packaging/verify-runtime.ps1`: `LICENSE.txt` en el paquete, y
  obligatorio.
- `helper/inventario/payload-prueba-16.txt`: los 381 archivos de la construcción 16.

## Verificación

| Comprobación | Estado |
|---|---|
| Lista de 381 archivos extraída del registro del run 46525808920 | VERIFICADO |
| Versiones de Temurin, .NET, MSVC, Java y NuGet, cada una con la fuente indicada arriba | VERIFICADO |
| Los tres archivos de Mono están en la construcción 16 | VERIFICADO |
| `LICENSE.txt` copiada y exigida en una construcción real | NO VERIFICADO: no se lanzó el flujo de entrega para no generar otro artefacto descargable (L09). La siguiente construcción lo comprueba: si faltara, `verify-runtime.ps1` la rechaza |
| Licencias, obligaciones y suficiencia de los avisos | NO VERIFICADO: es la revisión cualificada (L10) |

## Lo que queda para Daniel o la revisión legal

- **L02 y L03**: términos de PawnIO 2.2.0 y de los 12 módulos dentro de LHM.
- **L05**: términos de redistribución del CRT de Microsoft (las DLL de Temurin y el estático de
  MSVC).
- **L06**: aplicar la exclusión de Mono, o justificar que se conserve.
- **L07**: cotejar los avisos con el instalador final cuando se construya con el #51 y este cambio.
- **L08 a L10**: privacidad, bloqueo de distribución y dictamen final.
