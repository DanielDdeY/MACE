# Publicación de MACE 1.1.1 para Windows y Linux

Fecha: 2026-12-01, America/Lima.
Partida: rama `feat/web-publicar-1.1.1`, creada desde `main` en d99abfc (merge del #55).

**Decisión:** DanielDdeY, mantenedor, creó la variable de repositorio
`MACE_PUBLICAR_RELEASES=true` el 2026-12-01 a las 16:36 (21:36 UTC). Con eso decidió publicar
con la revisión legal formal todavía abierta (`docs/PENDIENTES_L.md`, L01 a L10). ALI-SKAN subió
el tag anotado `v1.1.1` sobre d99abfc.

## Construcción y publicación

| Flujo | Run | Resultado |
|---|---|---|
| Entrega continua - Instalador de Windows | 46751023034 | success |
| Entrega continua - Paquete de Linux | 46751023239 | success |

Release: <https://github.com/DanielDdeY/MACE/releases/tag/v1.1.1>. No es borrador ni prerelease;
la creó `github-actions[bot]` a las 21:45:54 UTC con las notas de `.github/release-notes.md`.

| Archivo | Bytes | SHA-256 |
|---|---|---|
| `MACE-Setup.exe` | 72307587 | `8f49b3248181cc2e9a1f1774b5bcffb688756f5e1cf8090b939e3a2b2b5daf8b` |
| `MACE-portable.zip` | 85822860 | `bfb8dad6f9bca4da0c81e83ffa2ab65dd5d0ab51f1d18a09bb69551c4470eefa` |
| `mace_1.1.1_amd64.deb` | 31428152 | `eefbe1b87c84baace612cda40063eef9e69cef28c10b5b72741f372d40e32af8` |
| `MACE-1.1.1-linux-x64.tar.gz` | 39459380 | `334f66655128790060aaf803dea2997f634e5af4c9b9c3f216aea047dbd021ae` |

La release trae también `SHA256SUMS-MACE.txt`, `SHA256SUMS-MACE-linux.txt`,
`MACE-native-report.txt` y `MACE-build-tools.txt`.

## Cambios de esta rama

1. `fix(ci)`: el paso «Abrir MACE.exe y capturar la ventana» de `release-installer.yml` usaba
   `MainWindowTitle`, que da una sola ventana por proceso. En el run 46751023034 devolvió la del
   Micro-HUD («Ventanas: MACE: MACE Micro-HUD») y la comprobación falló aunque la captura muestra
   la ventana principal abierta. Ahora se enumeran las ventanas visibles con `EnumWindows` y se
   exige una titulada exactamente `MACE`. El paso sigue con `continue-on-error`.
2. `feat(web)`: `web/site/releases.json` pasa a `publicado` con `url`, `sha256` y `tamano` de la
   release. El texto fijo de `web/site/index.html` dice «Publicado» y enlaza la release para quien
   no tenga JavaScript. El aviso de firma y revisión legal no cambia.
3. `docs`: `README.md` (plataformas, estado, Linux, instalador, descargas y flujos de
   publicación) y este informe.

La web se desplegó en Railway desde esta rama con `railway up` (servicio `web`, entorno
`production`).

## Verificación

VERIFICADO:

- La variable `MACE_PUBLICAR_RELEASES` vale exactamente `true` (API de variables del repositorio).
- Los dos runs terminaron en success y la release es pública con los ocho archivos.
- Los SHA256SUMS publicados coinciden con el digest SHA-256 que GitHub calcula para cada archivo.
- Se descargaron `MACE-Setup.exe` y `mace_1.1.1_amd64.deb` desde la release. Su SHA-256 es igual
  al que muestra la web. Los archivos se borraron después y no se ejecutaron.
- Web en vivo (<https://web-production-97ad0842.up.railway.app>):
  - Sirve el mismo `releases.json` de esta rama.
  - El HTML dice «Publicado» en los cuatro indicadores.
  - Mantiene las cabeceras CSP, HSTS, `nosniff` y `Referrer-Policy`.
  - Los cuatro enlaces de descarga responden 200 con el tamaño exacto.
- Con las expresiones de `app.js` (`URL_PERMITIDA` y `SHA256`), cada sistema queda publicado con sus
  dos enlaces válidos.
- Ventana real en los runners de la release:
  - Linux, desde el `.deb` instalado: Ubuntu 22.04.5 y AMD EPYC 9V45, con «Datos reales».
  - Windows: Windows Server 2022 24H2 y AMD EPYC 9V74, con «Datos reales · DLL 1.5.0 (ABI 1.5)».
    Sin PawnIO, la temperatura de CPU aparece como N/D con su motivo.
- Arreglo del paso de ventana:
  - El script del paso, extraído tal como lo deja YAML, no tiene errores de sintaxis de PowerShell.
  - Su parte C# compila y enumera ventanas en un Windows 11 local.
  - Run en un runner real: PENDIENTE de completar en este informe.

NO VERIFICADO:

- Instalación física de `MACE-Setup.exe` sin Mono en equipos Intel y NVIDIA, y del `.deb` en un
  escritorio Linux real.
- La web en un navegador real después del despliegue. Se comprobó con `curl` y con las reglas de
  `app.js` ejecutadas en Node.
- Revisión legal formal (L01 a L10) y firma de código (SignPath): siguen abiertas.
