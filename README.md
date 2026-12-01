# MACE

Monitor de hardware y gestor manual de procesos para Windows 10/11 x64 y Linux x86_64.
La capa nativa en C obtiene datos de CPU, GPU, RAM y procesos; Java/JavaFX
presenta las métricas, sus estados, las alertas y el historial local.
La disponibilidad de cada sensor depende del equipo y de sus proveedores:
una lectura no disponible se muestra como **N/D**.

**Estado al 01/12/2026:** versión **1.1.1** publicada para Windows y Linux en
[GitHub Releases](https://github.com/DanielDdeY/MACE/releases/tag/v1.1.1), por
decisión del mantenedor (variable `MACE_PUBLICAR_RELEASES`). Los archivos no
llevan firma de código y la revisión legal formal de los componentes de terceros
sigue abierta ([docs/PENDIENTES_L.md](docs/PENDIENTES_L.md)). SignPath: solicitud
en preparación, aprobación no acreditada.

## Características y límites

- Uso de CPU y RAM mediante Windows; enumeración y gestión manual de procesos.
- Temperatura/potencia CPU mediante el helper LibreHardwareMonitor, cuando
  existen sensores compatibles, acceso suficiente y PawnIO operativo.
- GPU NVIDIA mediante NVML, Intel mediante IGCL y LHM como respaldo; Radeon
  mediante LHM, con límites de cobertura y ámbito de potencia documentados.
- Micro-HUD para escritorio, alertas e historial/caja negra local. Superposición
  sobre juegos de pantalla completa: **NO VERIFICADO**.
- La finalización de programas del usuario requiere su confirmación. MACE
  gestiona automáticamente el cierre/recuperación de su propio helper.
- En Linux ([linux/](linux/README.md)): CPU y RAM de `/proc`, temperatura de
  hwmon, potencia de RAPL si el sistema lo permite y GPU NVIDIA mediante NVML.
  La lista de procesos es solo de consulta y la caja negra no está activa.

No se ofrece consumo eléctrico total del equipo ni compatibilidad universal
de sensores. Los datos simulados (modo de desarrollo `-Ppreview`) no acreditan
funcionamiento físico y no se distribuyen.
Consultar [compatibilidad y límites nativos](native/docs/HARDWARE_COMPATIBILITY.md).

## Requisitos y ejecutables

Windows 10/11 de 64 bits y controladores del fabricante compatibles.
El launcher principal solicita elevación; eso no garantiza por sí solo una
lectura válida. CPU puede quedar en N/D si falta PawnIO, permisos o un sensor.
El helper es autocontenido: no se exige instalar un SDK .NET para ejecutarlo.

El empaquetado app-image contiene:

| Archivo | Función |
|---|---|
| `MACE.exe` | Interfaz con telemetría real; manifiesto requireAdministrator |
| `app/mace_native.dll` | Biblioteca nativa, ABI 1.5 |
| `app/lhm/` | Helper 1.1.1, protocolo privado 2 y runtime/dependencias |
| `runtime/`, `app/*.jar` | Java y dependencias de la aplicación |
| `app/prerequisites/PawnIO_setup.exe` | Instalador oficial intacto, con pin y firma upstream verificados por el empaquetado |

La carpeta completa es necesaria; copiar un launcher aislado no incluye su
runtime. `MACE-Setup.exe` ([installer/](installer/README.md), Inno Setup 6.7.1)
instala esa carpeta y ofrece PawnIO como casilla recomendada, después de
comprobar su hash y su firma; si PawnIO falla, MACE queda instalado igual.
Pruebas físicas en distintos equipos: parciales
([installer/PRUEBAS-USUARIO.md](installer/PRUEBAS-USUARIO.md)).

## Descargas y estado de las releases

Página de descargas: <https://web-production-97ad0842.up.railway.app>, desplegada en
Railway desde [web/](web/README.md). Detecta el sistema del visitante y enlaza los
archivos de la release con su SHA-256. La antigua página de GitHub Pages
([docs/index.html](docs/index.html)) solo redirige allí.

| Sistema | Archivos de la release `v1.1.1` |
|---|---|
| Windows 10/11 x64 | `MACE-Setup.exe` (instalador) o `MACE-portable.zip` |
| Linux x86_64 (Ubuntu 22.04+, Debian 12, Linux Mint 21) | `mace_1.1.1_amd64.deb` o `MACE-1.1.1-linux-x64.tar.gz` |

Los SHA-256 están en `SHA256SUMS-MACE.txt` y `SHA256SUMS-MACE-linux.txt`. Las
releases `v1.0.0`, `v1.1.0-rc3` y `v1.1.0` son anteriores a LHM, siguen en
borrador y no son base de esta versión. macOS no está previsto.
[Historial de releases](https://github.com/DanielDdeY/MACE/releases).

## Code signing policy

[Política de firma y privacidad](CODE_SIGNING_POLICY.md).

SignPath Foundation es el programa elegido; no consta confirmación de una
solicitud presentada ni aceptación del proyecto. La atribución al servicio,
los artefactos previstos y el orden de firma se describen allí de forma
condicionada. Una suma SHA-256 identifica bytes: no sustituye una firma del
editor, la revisión legal o una prueba funcional.

## Compilar desde el código fuente

**NO VERIFICADO en un clon limpio**, incluida una ruta con espacios.
No se ha construido ni descargado nada para validar esta sección en el Paso C.
Los procedimientos enlazados son referencias de preparación, no una receta
certificada de release ni autorización para descargar, instalar o publicar.

La fuente actual declara C17/MSVC x64, CMake 3.28+, Java release **22**,
JavaFX **22.0.2**, AtlantaFX **2.0.1**, Mockito **5.12.0** y .NET SDK **10.0.401**
con runtime autocontenido **10.0.12**. También se necesitan Windows SDK y Maven.
La imagen congelada conserva su Java anterior; no se ha migrado al JDK nuevo.

La combinación seleccionada para una candidata futura es **Temurin 25 LTS**,
JavaFX **27.0.1.1 JAR** provisional, Mockito **5.20.0** y Byte Buddy **1.17.7**.
La build concreta de Temurin, las descargas y los diffs siguen pendientes de
aprobación. Compatibilidad AtlantaFX, dependency:tree y regresión de esa
combinación: **NO VERIFICADO**. No confundir selección con implementación.

Preparación documentada:

1. Aprobar insumos, diffs y una variante Mono; la exclusión no se integra en
   ninguna candidata hasta obtener los resultados físicos código 0 exigidos.
2. Publicar primero el helper final y verificar su manifiesto; compilar después
   la DLL de producción ligada a él. La DLL de desarrollo no se distribuye.
3. Usar la DLL final, PawnIO oficial intacto y avisos en el staging; crear
   runtime, launchers y app-image antes de cualquier instalador.
4. Ejecutar la regresión con las precondiciones de integración, distinguir
   simulación/hardware y validar manifiestos, pins y contenido del paquete.

Ver [plan aislado con dos variantes](helper/FASE3-PLAN-CANDIDATA-AISLADA.md),
[comandos futuros NO VERIFICADOS](helper/FASE3-CANDIDATA-COMANDOS.md) y
[descargas propuestas, no autorizadas por este README](helper/FASE3-CANDIDATA-DESCARGAS.md).
El [procedimiento histórico de empaquetado](packaging/README.md) describe la
imagen anterior; tampoco acredita por sí solo un clon limpio de la candidata.
No se presentan los dos comandos aislados del borrador como receta completa.

## CI y contribuciones

[`build-and-test.yml`](.github/workflows/build-and-test.yml) se ejecuta en cada
push a `main`, `develop`, `LHM_implementado` y `ci/**`, y en cada pull request a
`main`/`develop`, en Windows con MSVC, JDK 22 (el `maven.compiler.release` del
POM actual) y el SDK .NET fijado en `helper/global.json`:

| Job / paso | Script | Comprueba |
|---|---|---|
| build-and-verify 1 | `helper/Build-Helper.ps1` | Restore bloqueado, pruebas y publicación sin firma del helper LHM |
| build-and-verify 2 | `native/scripts/test-lhm1b.ps1` | DLL perfil desarrollo y CTest |
| build-and-verify 3 | `native/scripts/build-native.ps1` | DLL perfil producción ligada al manifiesto del helper publicado y CTest |
| build-and-verify 4 | `native/scripts/test-java-regression.ps1` | JUnit contra la DLL de desarrollo |
| build-and-verify 5–6 | `check-protected-telemetry.ps1`, `audit-retired-providers.ps1` | Telemetría protegida y proveedores retirados |
| herramientas-auditoria | `helper/auditoria-licencias/test-*.py`, `test-mono-discovery.ps1` | Pruebas offline de las compuertas de descarga/metadatos y del arnés Mono, sintaxis Python y Windows PowerShell 5.1 |

El CI no instala PawnIO, no se eleva, no usa hardware físico ni publica
binarios: solo sube informes de pruebas. Un check verde **no acredita** la
candidata Temurin 25/JavaFX 27 (sus parches de `helper/pendientes/` no están
aplicados a esta rama), UI, administrador, hardware nuevo, licencias ni firma.

[`release-installer.yml`](.github/workflows/release-installer.yml) (Windows) y
[`release-linux.yml`](.github/workflows/release-linux.yml) (Linux) construyen los
paquetes sin firma desde un tag `v*`, abren MACE en el runner y guardan una captura.
Solo publican en GitHub Releases si la variable de repositorio
`MACE_PUBLICAR_RELEASES` vale `true`; si no, dejan un artefacto de prueba con
retención corta. El mantenedor activó la variable el 01/12/2026 para publicar la
`v1.1.1`, con la revisión legal formal todavía abierta. No hay pipeline SignPath
implementado.

Para aportar cambios, ver [CONTRIBUTING.md](CONTRIBUTING.md) y las plantillas
del repositorio. DCO no adoptado por ahora. La integración a main la decide
el mantenedor; no se presume configuración de protecciones o checks obligatorios.

## Privacidad

MACE consulta información de hardware y procesos y conserva caja negra y
preferencias localmente. La revisión estática del código propio no identificó
un cliente que envíe automáticamente esas métricas a un servidor. **No se ha
verificado mediante una captura exhaustiva el tráfico o diagnóstico de terceros**,
incluidos runtimes, controladores y sistema operativo.

Los datos de procesos e informes pueden ser sensibles: revisar antes de
compartir por [GitHub Issues](https://github.com/DanielDdeY/MACE/issues).
No adjuntar perfiles, identidades locales, correos, SID, secretos o datos de
máquina. Modelos CPU/GPU y mediciones pueden compartirse según la decisión
del mantenedor. Alcance y límites en la [política](CODE_SIGNING_POLICY.md#privacidad).

## Licencias

Código propio bajo [MIT](LICENSE), copyright declarado en ese archivo.
Los terceros conservan sus términos: MIT no los relicencia ni acredita su
redistribución. [THIRD-PARTY-NOTICES.txt](packaging/THIRD-PARTY-NOTICES.txt) sigue
**como borrador**, no como lista final jurídicamente aprobada. La revisión
cualificada y los [pendientes de B](helper/PENDIENTE-FASE-3B.md) siguen abiertos.
