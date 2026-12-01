# Paquete de Linux y web con descargas de Windows y Linux

Fecha: 2026-12-01, America/Lima.
Partida: rama `feat/linux-paquete`, creada desde `main` en 8d58897 (tras el #54 de Daniel).
Pedido del usuario: dejar la web lista para descargar Windows y Linux, y quitar macOS. Los
compañeros ya no intervienen; el usuario decide.

**Decisión de publicación.** Publicar las descargas levanta el bloqueo L09 de
`docs/PENDIENTES_L.md`. La revisión legal formal (L02, L03, L05 y L10) sigue sin cerrarse. La
web lo dice en Descargas. Los flujos mantienen la compuerta `MACE_PUBLICAR_RELEASES`, que solo el
administrador del repositorio puede activar.

## Diagnóstico

- El #54 añadió `linux/` a `main` (51 archivos, sin tocar nada más), pero **no compilaba**:
  - `NativeRealSession` y `PreviewSession` creaban `PollSystemMetricsService` con 4 argumentos;
    desde el #51 tiene 3.
  - `--check-preview` buscaba `/styles/dark-theme.css`, que el #47 renombró a `mace.css`.
  - El CI de `main` no compila `linux/`, por eso no se vio.
- No existía ningún paquete de Linux: solo scripts para ejecutarlo desde el código fuente.
- `main` exige la aprobación de otra persona para integrar un PR, y la cuenta del usuario no puede
  aprobar sus propios PR. La variable `MACE_PUBLICAR_RELEASES` solo la puede crear el
  administrador.

## Cambios

- **Módulo de Linux:**
  - Las tres correcciones anteriores.
  - Sin argumentos (menú de aplicaciones o paquete instalado), el launcher abre el modo real.
- **`.github/workflows/release-linux.yml`** (nuevo):
  - Compila la parte C y ejecuta CTest, más un control de glibc.
  - Compila el módulo Java con Maven y ejecuta las comprobaciones sin hardware.
  - Arma el runtime con jlink y, con jpackage, el `.tar.gz` y el `.deb`.
  - Instala el `.deb` y prueba el launcher instalado; calcula los SHA-256.
  - Publica en la release con la misma compuerta que Windows.
- **Control de glibc:** la primera construcción, en Ubuntu 24.04, exigía **glibc 2.38**, así que
  no habría funcionado en Ubuntu 22.04 ni en Mint 21. Ahora se compila en Ubuntu 22.04 (exige
  glibc 2.34) y el flujo falla si alguna vez se exige más de la 2.35.
- **`.github/release-notes.md`:** notas compartidas por los dos flujos. El de Windows ya no falla
  si el de Linux crea la release primero.
- **`linux/THIRD-PARTY-NOTICES-LINUX.txt`:** avisos del paquete de Linux (Temurin, OpenJFX,
  AtlantaFX y la biblioteca C propia; NVML no se incluye).
- **Web (`web/site`):**
  - Sin macOS en la portada, en Descargas ni en la detección del sistema.
  - Linux con descarga `.deb` y `.tar.gz`, pasos de instalación, requisitos y columna «En Linux».
  - `releases.json` admite varias descargas por sistema.
  - El aviso de Descargas dice que los archivos no llevan firma y que la revisión legal formal
    sigue abierta.
- **GitHub Pages (`docs/index.html`):** redirige a la web de Railway.

## Verificación

| Comprobación | Estado |
|---|---|
| El módulo de Linux compila con `main`; `--check-preview` y el códec (17 casos) pasan en local | VERIFICADO |
| Construcción de Linux en Ubuntu 22.04 (run 46736896286): 42 CTest, códec 17, FFM 12 y Preview | VERIFICADO |
| `libmace_linux.so` exige glibc ≥ 2.34 (funciona en Ubuntu 22.04, Mint 21, Debian 12 y posteriores) | VERIFICADO (objdump en el CI) |
| El `.deb` se instala, crea su entrada de menú y `/opt/mace/bin/MACE --check-native` carga la biblioteca empaquetada y lee CPU y RAM reales del runner | VERIFICADO (5 muestras válidas; temperatura N/D en la VM, como se espera) |
| Construcción del instalador de Windows con todos los cambios (run 46735353304): Inno 6.7.1, un único `MACE.exe`, `LICENSE.txt`, sin Mono y verificación del runtime | VERIFICADO (377 archivos) |
| Web: los dos estados (en pruebas y publicado), con Edge sin interfaz, escritorio en los dos temas | VERIFICADO |
| Ventana de MACE en un escritorio Linux real a partir del `.deb` | NO VERIFICADO: el CI no tiene pantalla. Daniel comunicó que la versión de Linux funciona en su equipo, desde el código fuente |
| Instalador de Windows sin Mono en un equipo Intel o NVIDIA (condición de Daniel para quitar Mono) | NO VERIFICADO: falta la prueba física con el artefacto de esta construcción |

## Para publicar

1. Integrar este PR. Necesita la aprobación de otra persona, por la regla de `main`.
2. Crear la variable de repositorio `MACE_PUBLICAR_RELEASES=true`, en Settings → Secrets and
   variables → Actions → Variables. Requiere ser administrador.
3. Subir el tag `v1.1.1` sobre `main`. Los dos flujos construyen y publican en la misma release.
4. Rellenar `web/site/releases.json` con las URL, los SHA-256 y los tamaños de la release, y
   desplegar con `railway up . --path-as-root` desde `web/`.
