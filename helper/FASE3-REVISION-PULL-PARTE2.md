# Revisión del pull — Parte 2: comprobaciones estáticas

Fecha: **29/11/2026, America/Lima**. Ampliación separada del
[informe general](FASE3-REVISION-PULL.md). Rango del pull: **28a477e → 73918ec**.
HEAD al comenzar: **6c2e51cf**, commit documental posterior; árbol seguido limpio.
No se ejecutan producto, pruebas, compilaciones, workflows ni consultas remotas.
No se repite el intento de clon rechazado ni se avanza a la Parte 3.

## Resultado ejecutivo

| Punto solicitado | Resultado |
|---|---|
| 1. Contratos | **VERIFICADO en fuente:** 66 archivos del núcleo sin cambios; 24 declaraciones/definiciones/exports esperados; versiones, estados y layouts intactos. DLL recién compilada: **NO VERIFICADA**. |
| 2. Binarios y tamaño | Sin binarios compilados/paquetes añadidos ni blobs nuevos mayores de 1 MiB. Una captura PNG de **35 186 bytes**. |
| 3. Datos/secretos | **0 coincidencias** en líneas añadidas con los patrones declarados; no es certificación exhaustiva. El diagnóstico puede generar datos sensibles al ejecutarse: B22 sigue abierto. |
| 4. Licencias/dependencias | **8 archivos** de dependencias sin cambios; LICENSE conserva los **1067 bytes** originales; avisos intactos y borrador. No implica conformidad legal. |
| 5. Red/privilegios | Fuentes propias **164/0 → 175/0** con patrón equivalente explícito. Scripts CI sí declaran descargas. Guardas de producción y UAC de fuente sin cambios. |
| 6. CI/publicación | Discrepancia de configuración parcialmente cubierta. Actions, variable real, publicaciones y firma: **NO VERIFICADOS**. El flujo puede reemplazar assets existentes. |
| 7. Documentación | README cambia en CI/entrega; página y política conservan el contenido del Paso C. Hay un límite adicional de la receta del diagnóstico en producción, detallado abajo. |

## 1. Contratos congelados

Se compararon por objetos Git **66 archivos**: C/H de producción, include,
plantillas de versión/recursos, helper/Protocol, configuración de construcción,
tests de layout/exports y manifiesto UAC. **Ninguno cambia** entre BASE y TIP.
No se deduce este resultado del mensaje de un commit o de una DLL antigua.

| Contrato | Fuente primaria y resultado |
|---|---|
| DLL 1.5.0 | `native/CMakeLists.txt`, project VERSION 1.5.0, y plantilla de recursos sin cambios. |
| ABI 1.5 | `native/cmake/mace_version.h.in`, major 1 y minor 5. |
| Helper 1.1.1 | `helper/Mace.Lhm.Helper/Mace.Lhm.Helper.csproj`, Version 1.1.1. |
| Protocolo 2 | `helper/Mace.Lhm.Protocol/WireProtocol.cs` y `native/src/telemetry/lhm_wire.h`, sin cambios. |
| Política 4A | Código de reintentos/receptor/transporte y código C# del helper sin cambios. El nuevo muestreo de caja negra Java no es esa política. |
| Estados 9–16 | `native/include/mace_status.h`: NOT_ELEVATED=9, PAWNIO_MISSING=10, PAWNIO_STOPPED=11, REBOOT_REQUIRED=12, HELPER_UNAVAILABLE=13, HELPER_RETRYING=14, HELPER_UNTRUSTED=15, HELPER_CONTAINMENT_FAILED=16. |
| Exports esperados | **24 nombres idénticos** en declaraciones de mace_api.h, definiciones CP_API en native/src y listado de test_abi_exports.c. |
| Layouts | Cabeceras y test_abi_layouts.c intactos: CPU **56**, GPU **104**, inventario **296**, legado **28** bytes; también sus aserciones de offsets/alineación. |

El cambio en `native/tests/test_metric_reasons.c` sustituye CHECK sobre
constantes por `_Static_assert`, conservando sus valores y verificaciones
dinámicas. El ejemplo `NativeContractProbe.java` pasa sus expectativas de
1.4/1.4.2 a 1.5/1.5.0; no modifica la DLL ni su ABI.

**Límite:** sin compilar/cargar no se mide el layout real ni el directorio PE
de exports de un binario nuevo. El test de exports comprueba presencia de sus
24 símbolos, no ausencia de cualquier símbolo adicional. No se presenta esta
comparación como un CTest aprobado o una prueba física.

## 2. Binarios y archivos grandes

La revisión del rango comprende **38 rutas netas** y **161 versiones nuevas
de blobs alcanzables** respecto de BASE. Se examinó extensión y tamaño por
metadatos Git, sin extraer ni ejecutar binarios.

- **0** EXE, DLL, JAR, ZIP, MSI, PDB, SYS, LIB o nupkg añadidos en esos objetos.
- **0** blobs nuevos mayores de **1 MiB**.
- Binario neto añadido: `docs/img/mace-panel.png`, **35 186 bytes**. No es un
  instalador ni SDK. La inspección visual de la revisión previa no mostró
  identificadores personales; sí muestra DLL 1.4.2/ABI 1.4 y sensores N/D.
  No acredita el producto ni la candidata actual.
- El workflow declara descargar el setup PawnIO cuando se ejecute; eso no
  significa que se incorporara el setup al árbol Git o que se ejecutara aquí.

Lista completa por ruta: [CSV de la revisión](FASE3-REVISION-PULL-ARCHIVOS.csv).

## 3. Datos locales y secretos

Se volvieron a examinar **líneas añadidas**, sin mostrar valores sospechosos:

| Patrón | Coincidencias |
|---|---:|
| Rutas de perfil Windows y Unix | 0 |
| SID completos de usuario | 0 |
| Correos literales | 0 |
| Tokens GitHub y claves de acceso de formato conocido | 0 |
| Cabeceras de clave privada PEM/OpenSSH | 0 |
| Asignaciones entre comillas de password/secret/token/API key | 0 |
| Nombres de equipo de formatos comunes | 0 |
| Hashes completos literales en texto añadido | 0 |

Esto es detección por patrones, no prueba de inexistencia de secretos en
cualquier formato. La historia importada tenía dos coincidencias de ruta
en una guía antigua: eran marcadores genéricos de ejemplo, no perfiles
concretos. No se reproducen nombres ni correos de autores.

**HECHO distinto del escaneo de literales:** HardwareReport toma COMPUTERNAME,
lo incluye en contenido/nombre de salida, escribe el SHA completo de la DLL y
anuncia la ruta absoluta. El nuevo lector de historial también maneja ubicaciones
completas para presentación local. **INFERENCIA:** compartir esas salidas sin
sanear puede incumplir la regla de privacidad. No se constató filtración real.
Ese riesgo y la escritura directa no atómica ya están registrados en **B22**.
No se ejecutó el generador para probarlo ni se alteró el producto.

## 4. Licencias y terceros

Los ocho archivos de declaración/resolución comparados son: `app/pom.xml`,
los tres `.csproj`, los tres `packages.lock.json` y `helper/global.json`.
**Todos son idénticos** entre los extremos del pull. Directory.Build.props
tampoco cambia. No aparecen coordenadas Maven/NuGet nuevas por este código.

- LICENSE coincide byte a byte en Git con el original incorporado en **7be9ab0**:
  **1067 bytes**. Se compara igualdad sin publicar el hash completo.
- `packaging/THIRD-PARTY-NOTICES.txt` no cambia y sigue siendo **borrador**.
- No se añaden rutas vendor/third-party ni cabeceras de SDK ajeno al diff neto.
  Nuevos fuentes Java no incorporan avisos de terceros identificados por esta
  inspección; esto no acredita jurídicamente su procedencia ni la de la captura.
- CI referencia acciones de herramientas: checkout@v4, setup-java@v4,
  setup-dotnet@v4, setup-python@v5 y upload-artifact@v4; también Chocolatey/WiX.
  Son dependencias de construcción/servicio, no nuevos paquetes del lote
  de aplicación. Su ejecución y condiciones aplicables no se verificaron aquí.

La aplicación de esta rama sigue declarando Java 22, JavaFX 22.0.2 y Mockito
5.12.0. Java 25/JavaFX 27/Mockito 5.20 corresponden a la candidata aislada;
el pull no realiza esa migración ni cierra su revisión legal. No se reauditan
las filas históricas reemplazadas ni se certifica cumplimiento por mantener MIT.

## 5. Red, anulaciones y privilegios

### Fuentes propias

Se reconstruyó el mismo alcance: Java main + C/H de native/src + C# del helper
sin Tests. Con patrón explícito de clientes HTTP/socket:

| Revisión | Archivos | Coincidencias |
|---|---:|---:|
| Paso C, 4cf5161 | 164 | 0 |
| Antes del pull, 28a477e | 164 | 0 |
| Después del pull, 73918ec | 175 | 0 |

La expresión literal original no quedó guardada: se utilizó el patrón
equivalente documentado en el informe general, no se afirma identidad exacta
del regex histórico. No cubre tráfico de runtimes, controladores, sistema,
CIM, acciones o scripts. Las consultas CIM del diagnóstico son locales según
sus comandos; no se ejecutan y no sustituyen una captura dinámica.

### Guardas de producción

**Seis archivos de carga/validación/UAC comparados sin cambios.** Lectura de flujo:

- `NativeLoadProfile.readDevelopmentBuild()` selecciona por recurso de build;
  el entorno no convierte por sí solo un JAR production en development.
- `NativeLibraryLocator.locate()` entra primero en la rama de producción y
  exige `productionParameters()`. No pasa a la búsqueda por MACE_NATIVE_LIB.
- `NativeLibraryIntegrity.expectedSha256()` exige el pin de producción antes
  de consultar MACE_NATIVE_SHA256 de desarrollo. La carga explícita también
  se contrasta con esos parámetros.
- En C, MACE_LHM_HELPER y MACE_LHM_HELPER_SHA256 están bajo
  `#if MACE_LHM_DEVELOPMENT`; producción conserva su ruta y manifiesto fijados.
- `packaging/app.manifest` es idéntico. Las opciones win-menu/win-shortcut de
  Preview no cambian el nivel UAC de ese archivo. Un launcher nuevo aún debe
  verificarse cuando se genere.
- MACE_APP_VERSION afecta al empaquetado; MACE_PUBLICAR_RELEASES controla
  entrega CI. No son nuevas anulaciones de carga de DLL/helper en producción.

El recurso `profile=development` en **src/test/resources** es del classpath de
pruebas. No demuestra una excepción de producción. Staging exige el recurso
`profile=production` en el JAR; los tests de política crean procesos con
metadata de producción separada. Se leyó ese diseño, **no se ejecutó JUnit**.

### Red y procesos declarados fuera de ese escaneo

El nuevo flujo CI contiene setup de herramientas, restore/Maven, descarga
PawnIO, Chocolatey, subida de artefactos y gh release. **La fuente declara
operaciones de red; no se han ejecutado.** No se deben describir esos workflows
como una receta offline de la candidata.

HardwareReport crea un PowerShell para CIM y puede usar destroyForcibly al
vencer 20 s. Eso no se ejecuta bajo la autorización de simulaciones CTest/Java:
no es el arnés autorizado con PID/creación y también inicializa telemetría real.
No hay elevación nueva ni acción sobre servicios en los cambios netos examinados.

## 6. CI, publicación y firmas

| Elemento | Hecho observado en el archivo | Límite |
|---|---|---|
| build-and-test.yml | Configura helper, nativo dev/prod con manifiesto, Java y auditorías; añade job de herramientas, Python y fetch-depth:0. Declara contents:read. | Cubre parcialmente la discrepancia de configuración; no acredita ningún run exitoso ni la candidata Java 25. |
| release-installer.yml | Reutiliza CI, usa tags/manual, contents:write y GH_TOKEN desde github.token. | No es un token literal descubierto; permisos reales/remotos NO VERIFICADOS. |
| Secretos | No hay referencias explícitas secrets.* ni credenciales literales detectadas en los workflows actuales. | No se consultó la configuración de secretos/variables del repositorio. |
| Instalador | Llama jpackage EXE y utiliza/instala WiX 3 si falta; descarga PawnIO según política del repositorio. | No es la implementación Inno acordada en diseño ni una aprobación para ejecutarlo. B23 abierto. |
| Variable de entrega | Si MACE_PUBLICAR_RELEASES no satisface la condición de publicación, se guardan binarios como artefactos por 3 días; con la condición true entra en la rama de Releases. | Valor real y entregas realizadas NO VERIFICADOS. Artefacto CI no equivale a revisión legal aprobada. |
| Release existente | Tras gh release view, el flujo usa gh release upload --clobber; si no existe, usa gh release create. | Puede reemplazar assets existentes. No se constató que haya ocurrido ni se autoriza tocar releases anteriores. |
| Firma | No se configura una acción SignPath ni se aportan certificados/servicio de firma MACE; los scripts conservan sus hooks previos. | No hay firma activa acreditada, ni se presume que todos los terceros estén firmados. |

La discrepancia antigua «helper/manifiesto ausentes» está **cubierta parcialmente
por configuración**, como ya registra el tracker. Protección de ramas,
aprobaciones, variable real, ejecución, resultados y revisión del flujo de
entrega siguen pendientes. La lectura del YAML no convierte las condiciones
de publicación en consentimiento del usuario.

## 7. Documentación pública

Comparación tanto con BASE del pull como con **4cf5161**, entrega del Paso C:

| Archivo | Cambia | Evaluación |
|---|---|---|
| README.md | Sí | Cambia CI/entrega y expresa límites de candidata, hardware y firma. Sus afirmaciones de ejecución deben leerse como configuración declarada, no como resultado observado en esta revisión. |
| docs/index.html | No | Conserva el contenido del Paso C; no se verificó despliegue web. |
| CODE_SIGNING_POLICY.md | No | Mantiene atribución SignPath condicionada, builds MACE sin firma y revisión legal pendiente. No demuestra admisión. |

No aparece una nueva afirmación de SignPath activo ni una promesa nueva de
ausencia universal de red. El README explica la condición de Releases, pero
esta revisión no puede certificar su estado real en GitHub. La política
conserva alguna nota histórica de confirmación de releases pendiente; el
tracker posterior ya registra la confirmación del usuario. Es un desfase
preexistente, no una modificación del colaborador; no se corrige aquí.

### Detalle adicional: receta de HardwareReport y pins de producción

**HECHOS:** `app/lib/README.txt` añade una receta de empaquetado/arranque que
solo pasa la DLL como argumento del programa, sin las propiedades JVM de
ruta/hash. El POM genera production por defecto; HardwareReport llama a
`InfrastructureAdapters.nativeFrom(Path)` → `NativeFunctions.load(Path)` →
`NativeLibraryIntegrity.expectedSha256()` → `productionParameters()`.
Esa última función exige las dos propiedades de producción.

**INFERENCIA acotada:** con JAR production y JVM limpia, esa receta se
rechazaría por falta de pins; no basta el argumento de aplicación para
eludirlos. **NO VERIFICADO por ejecución**. Los tests HardwareReportTest
examinan render con fixtures y no acreditan esa receta real de arranque.
Corresponde a B14/B22 ya abiertos: revisar la documentación o procedimiento
cuando se autorice, preservando el fallo cerrado. No debilitar el cargador
para hacer funcionar el ejemplo ni afirmar ahora que el CLI fue probado.

## Cierre de esta Parte 2

- Comprobaciones **estáticas** completadas; binario/instalador/firma, UI,
  tráfico dinámico y ejecución de CI siguen **NO VERIFICADOS**.
- No se vuelven a atribuir las cifras históricas de suites a esta revisión.
  No se ejecutan helper, CTest, Java/JUnit, diagnósticos o instaladores.
- Los hallazgos están cubiertos por CI parcial y B14/B22/B23/B24 existentes.
  **No se cambia PENDIENTE-FASE-3B.md ni se añade otro commit documental.**
- No se modifican el informe histórico, CSV, producto, candidata, referencia,
  archivos locales, servicios, registro, HVCI o rama. Sin push ni contactos.

Evidencia nueva de lectura: subcarpeta `parte2` de la raíz ignorada de revisión
bajo native/build, separada de las salidas anteriores. No se versionan digests
completos, identidades de autores ni índices privados. Este análisis no es
asesoría legal ni autoriza continuar con pruebas o con otra fase.
