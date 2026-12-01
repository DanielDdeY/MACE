# L04: versión de Inno Setup fijada en la entrega

Fecha: 2026-11-30, America/Lima.
Partida: rama `ci/inno-version-fijada`, creada desde `main` en 0dc6ceb.
Punto atendido: **L04** de `docs/PENDIENTES_L.md`, primera viñeta: «Identificar la versión exacta
del compilador que produce el instalador: el workflow utiliza una instalación existente o
Chocolatey sin fijarla».

No cambia `installer/inno/mace.iss`, la app, la DLL, el helper, PawnIO, los pins ni el ABI. No
se descarga ni se instala ningún software de terceros.

## Diagnóstico

- El paso «Inno Setup 6» de `release-installer.yml` usaba el `ISCC.exe` que trajera el runner y,
  si no había, ejecutaba `choco install innosetup` sin versión.
- El registro del último instalador de prueba (run 46525808920, 2026-11-30) muestra:
  `Compiler engine version: Inno Setup 6.7.1`. Chocolatey no llegó a ejecutarse.
- Esa versión cambiaría sola cuando GitHub actualice la imagen `windows-latest`.

## Cambio

- `installer/inno/innosetup-6.7.1.json`: política con la versión fijada, la ruta de `ISCC.exe`
  en el runner, la release oficial y el SHA-256 de `innosetup-6.7.1.exe`. Ese SHA-256 es el
  digest que GitHub publica para el asset de `jrsoftware/issrc` (`is-6_7_1`) y queda solo como
  referencia, porque nada se descarga. Incluye también la licencia y `licenseReview: PENDING`.
- `installer/inno/Resolve-InnoSetup.ps1` (Windows PowerShell 5.1):
  1. Compila en una carpeta temporal un script mínimo y lee la línea «Compiler engine version».
     Lo que compila no se conserva.
  2. Si la versión no es la fijada, falla con un mensaje que pide revisar la licencia de la nueva
     y actualizar el JSON. Con `-WarnOnly` solo avisa.
  3. Si no encuentra `ISCC.exe`, falla. Ya no instala nada con Chocolatey.
  4. Con `-ReportPath`, escribe la versión, la imagen del runner y el SHA-256 y la versión de
     archivo de cada binario de Inno: compilador, cargador, motor (que también hace de
     desinstalador), compresores y `license.txt`.
- `release-installer.yml`: el paso «Inno Setup fijado» llama al script. `MACE-build-tools.txt`
  viaja con el instalador: en `SHA256SUMS-MACE.txt`, en el artefacto de prueba y en la release, y
  las notas de la release lo mencionan.
- `build-and-test.yml`, trabajo `coordinador-pawnio`:
  - Ejecuta las pruebas del script.
  - Comprueba el Inno real del runner con `-WarnOnly`. Si GitHub cambia la versión, cada CI lo
    avisa sin bloquear cambios ajenos; la entrega sí se detiene.
- `installer/inno/tests/test-resolve-inno.ps1`: 13 comprobaciones con un `ISCC` simulado (un
  `.cmd`):
  - Versión correcta: informe, SHA-256, licencia y variables de entorno.
  - Otra versión: falla; con `-WarnOnly` solo avisa.
  - Sin la línea del motor: falla.
  - ISCC con error: falla.
  - Sin ISCC: falla sin instalar nada.
  - Sin `-PolicyPath`: usa la política junto al script. En el primer CI falló porque PowerShell 5.1 no da `$PSScriptRoot` en los valores por defecto de `param()`.
- `installer/README.md`: versión fijada y `MACE-build-tools.txt`.

## Verificación

| Comprobación | Estado |
|---|---|
| Pruebas del script con ISCC simulado, en Windows PowerShell 5.1 local (13 de 13) | VERIFICADO |
| Inno real del runner: el motor informa 6.7.1 | VERIFICADO (CI del PR #49, run 46550345978, imagen `win25-vs2026 20261123.321.1`) |
| El informe lista los binarios reales de Inno: `ISCC.exe`, `ISCmplr.dll`, `Setup.e32`, `SetupLdr.e32/.e64`, compresores y `license.txt` | VERIFICADO (mismo run) |
| Paso «Inno Setup fijado» dentro del flujo de entrega | NO VERIFICADO: no se ejecuta el flujo para no generar otro artefacto descargable (L09) |
| Que los binarios preinstalados en el runner coincidan con los del instalador oficial 6.7.1 | NO VERIFICADO: Inno no publica hashes por archivo; el informe deja los del runner como evidencia |

## Qué sigue abierto en L04

- Revisar la licencia de Inno Setup 6.7.1 y de las partes que viajan dentro de `MACE-Setup.exe`
  (cargador, motor, compresores y desinstalador), con sus avisos y atribuciones. Es trabajo de la
  revisión legal (L04, segunda viñeta, y L07). Este cambio deja identificada la herramienta
  efectiva y sus hashes en `MACE-build-tools.txt`.
- Si se quiere independencia de la imagen del runner, se puede instalar la versión fijada desde su
  release oficial verificando el SHA-256 de la política. No se hace ahora: añadiría una descarga de
  terceros que la regla del proyecto pide evitar.

## Nota sobre el informe

`ISCC.exe` e `ISCmplr.dll` declaran versión de archivo `0.0.0.0`. Por eso la versión fijada se
comprueba con la línea «Compiler engine version» de una compilación real y no con la versión de
los archivos. `unins000.exe` de esa carpeta es el desinstalador del propio Inno Setup en el
runner, no el de MACE: el desinstalador de MACE lo genera el motor (`Setup.e32`).
