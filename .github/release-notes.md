## Descargas

| Sistema | Archivo |
|---|---|
| Windows 10 y 11 de 64 bits | **`MACE-Setup.exe`** (instalador) o `MACE-portable.zip` |
| Linux x86_64 (Ubuntu, Debian, Linux Mint) | **`mace_<versión>_amd64.deb`** o `MACE-<versión>-linux-x64.tar.gz` |

## Windows

1. Descarga **MACE-Setup.exe** y ejecútalo. Los archivos no llevan firma de código, así que
   Windows SmartScreen puede avisar: elige «Más información» y después «Ejecutar de todas formas».
2. La casilla «Instalar PawnIO (recomendado)» habilita la temperatura y la potencia de la CPU.
   Sin PawnIO, esas lecturas aparecen como N/D y el resto funciona igual.
3. Abre MACE. Pide permisos de administrador para leer los sensores.

## Linux

1. En Ubuntu, Debian o Linux Mint: `sudo apt install ./mace_<versión>_amd64.deb` y abre MACE
   desde el menú de aplicaciones. En otras distribuciones, descomprime el `.tar.gz` y ejecuta
   `MACE/bin/MACE`.
2. Se usa sin `sudo`. CPU y RAM salen de `/proc`, la temperatura de hwmon (coretemp o k10temp),
   la potencia de RAPL si el sistema lo permite y las GPU NVIDIA del controlador instalado (NVML).
   Lo que no esté disponible aparece como N/D.
3. En Linux la lista de procesos es solo de consulta.

## Verificación

Compara los SHA-256 con `SHA256SUMS-MACE.txt` (Windows) y `SHA256SUMS-MACE-linux.txt` (Linux).
Compilado en GitHub Actions desde el tag de esta versión. `MACE-build-tools.txt` indica la versión
de Inno Setup del instalador de Windows.

Avisos de terceros: `THIRD-PARTY-NOTICES.txt` dentro de cada paquete. La revisión legal formal de
los componentes de terceros no se ha cerrado (ver `docs/PENDIENTES_L.md`).
