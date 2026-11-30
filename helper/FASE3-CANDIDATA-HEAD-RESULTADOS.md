# Candidata sobre HEAD — resultados y parada por el arnés

Fecha: **2026-11-29**, America/Lima. **DETENIDA antes de crear imagen**, por
la condición del usuario: si JUnit falla por una causa ajena a la migración,
describirla y detenerse antes de continuar. No se corrige el arnés en esta entrega.

## 1. Decisiones y fuente realmente utilizada

- HEAD registrado mediante git rev-parse al comenzar: **269dc70a**. El hash
  completo queda en el índice privado de evidencia, sin publicarlo aquí.
- Raíz nueva: `native/build/candidata-head-20261129-01`; fuente en `source`,
  commit candidato **a3324b23**. La candidata **0352f58** queda como referencia
  histórica. No se hace merge, push, PR o sustitución de imagen.
- Se clonó **el commit**, no los cambios sin confirmar. Se preservan la
  reorganización local de documentos Fase 2, el informe consolidado modificado
  y los informes sin seguimiento. No se decide ni confirma esa reorganización.
- Orden aplicado solo en el clon: MONO-EXPERIMENTO-COMPLETO,
  CANDIDATA-CONSERVAR-MONO y DISABLE-TRANSITIVE-FRAMEWORK-DOWNLOADS.
  El común CONSERVAR ya contiene MIT y JDK/JavaFX/Mockito: no se duplican.
- **Ocho archivos base idénticos a 8de433b y ocho archivos parcheados idénticos
  por SHA-256 a 0352f58.** POM, props, tres csproj, dos locks y stage-runtime.
- Temurin **25.0.5.1+2**, Maven **3.9.16**, JavaFX **27.0.1.1**, AtlantaFX
  **2.0.1**, Mockito **5.20.0**, Byte Buddy **1.17.7**. Herramientas extraídas
  cotejadas con sus ZIP verificados; 220 insumos originales cotejados por hash.
- Se reutilizan herramientas y caché verificados, **no resultados de pruebas**
  para bytes distintos. No se adjudican 105/76/77 históricos a esta campaña.
- El usuario confirma que CONTEXTO.md y METODO_ENTREGA.md permanecen borradas.
  No se restauran. Firma, licencia de terceros y revisión legal siguen pendientes.

## 2. Suplemento autorizado y resolución

El usuario confirmó que el límite de 60 incluía checksums. Con **57 archivos**
ya descargados se identificaron 12 padres ausentes mediante lectura local y
se pausó la red. El usuario **amplió expresamente a 120 archivos totales**,
incluidos checksums, conservando 30 MB y el resto de restricciones.

Resultado medido: **105 archivos = 35 artefactos + 70 checksums**,
**1.198.953 bytes**. Artefactos: **34 POM y el JAR commons-io 2.15.1**.
El lote original 192 JAR/28 NuGet no se modifica. El suplemento no va al producto.

Índice público saneado: [FASE3-SUPLEMENTO-MAVEN.csv](FASE3-SUPLEMENTO-MAVEN.csv),
105 filas con URL, tamaño, tipo y método de verificación. SHA-256 completos,
respuestas y procedencias de cada expansión quedan solo en el índice privado.

- Único dominio solicitado: **repo.maven.apache.org**, prefijo /maven2/.
  Solo .pom, .jar y checksums; redirecciones bloqueadas. No se solicitan .asc,
  claves, documentación externa, SNAPSHOT o nuevas versiones de plugins.
- Se consultaron los sidecars sha512, sha256, sha1 y md5 de cada artefacto;
  en este suplemento solo estaban publicados SHA-1 y MD5, ambos cotejados.
  **Son controles débiles**; SHA-256 local detecta cambios posteriores, no
  acredita por sí solo al editor. No se verifican firmas del suplemento.
- La resolución y build usan Maven **-o** y caché aislada. NuGet usa feed
  local verificado y locked-mode. NuGetAudit=false solo se pasa por CLI,
  nunca en archivos; no acredita ausencia de vulnerabilidades.
- **dependency:tree y restore bloqueado: código 0.** La resolución de Surefire
  permitió ejecutar JUnit. Packaging y sus plugins pendientes de ejecutar
  no quedan acreditados como un cierre exhaustivo de caché frío.

## 3. Mediciones reales de esta campaña

| Comprobación | Resultado y alcance |
|---|---|
| Java development / test-compile | **0**, 52 fuentes de prueba compiladas con release 25. No equivale a pruebas aprobadas. |
| Helper Release | Compilado, sin ejecutarlo físicamente. |
| Publicación false/true | **204 archivos cada una, 0 diferencias** de nombres o SHA-256; una compilación satisfactoria y dos publishes --no-build --no-restore. |
| Entradas del helper | **202 artifact-manifest, 199 runtime**. Los tres activos Mono no aparecen en las dos publicaciones. |
| Nativo dev/prod | Ambas DLL compiladas en el clon, con auditoría externa solo en fixtures. Sin ejecución CTest posterior. |
| JUnit | **366 totales: 352 aprobados, 13 fallidos, 0 errores, 1 omitido**; salida 1. Objetivo histórico 347 + 1 omitida no se convierte en resultado de esta campaña. |
| Helper 105 / CTest 76 y 77 | **NO EJECUTADOS** en esta campaña: parada tras JUnit. |
| Payload, protección y auditoría | **NO EJECUTADOS** tras la parada. Los aprobados de Parte 3 pertenecen al producto sin migrar. |
| App-image | **0 invocaciones jpackage; no existe imagen nueva**. |
| Referencia anterior | **370 archivos**, mismo inventario y hashes que al iniciar: no sustituida. |
| Administrador/UI/hardware | **NO VERIFICADO** en esta campaña. No se ejecutan sensores reales ni se actúa sobre laptops. |

Se observó la advertencia JavaFX de clases en unnamed module al ejecutar tests
en classpath. No es uno de los 13 fallos ni se usa como prueba visual de UI.
El omitido corresponde a la comparación heredada de NativeV2IntegrationTest
que requiere MACE_LEGACY_DLL; no se proporcionó una DLL antigua para esa prueba.
Los tests del diagnóstico ejercitan su render con datos simulados: no se
ejecutó HardwareReport.main, su consulta CIM ni la escritura de un informe real.

## 4. Diagnóstico de JUnit y clasificación

Los **13 fallos** pertenecen a **NativeProductionPolicyTest**, con mensaje:
`Build the production native regression first`, aserción previa de línea 59.

**HECHOS comprobados:**

1. El test busca `native/build/fase2-paso4b/prod/Release/mace_native.dll`
   relativo a la fuente del clon. Ese archivo **no existe** en el clon limpio.
2. La DLL recién compilada sí existe en la raíz aislada:
   `native/prod/Release/mace_native.dll`. El fixture dev también existe allí,
   en `native/dev/Release/lhm_fake_helper.exe`.
3. La siguiente precondición del test usa igualmente una ruta histórica para
   el fixture dev. Tampoco existe bajo source; no llegó a evaluarse.
4. El test es idéntico al de **8de433b**. Los ocho parches aprobados no lo
   modifican. El overlay de auditoría registra sus procesos, pero conservó
   esas dos rutas fijas. Ninguna de las 13 sondas production se inició.

**Conclusión respaldada:** fallo de precondición/portabilidad del **arnés
preexistente**, expuesto por la nueva ubicación aislada. No es un fallo de
aserción causado por Java 25, JavaFX 27 o Mockito. Tampoco demuestra que las
13 políticas de producción funcionen: quedan sin comprobar en esta campaña.
No se atribuye el defecto al código Java importado ni a su autor.

Por esta causa ajena a la migración **se detiene**, sin corregir ni repetir
JUnit y sin continuar a CTest, payload o imagen. No se omiten los 13 casos,
no se debilitan aserciones ni se toman los 352 aprobados como regresión completa.

## 5. Corrección propuesta, sin aplicar

Diff revisable: `pendientes/B13-ARNES-RUTAS-CANDIDATA-PROPUESTA.patch`.
Propone ampliar el overlay privado ya existente y su invocador:

- Pasar rutas de los fixtures realmente compilados mediante propiedades de
  **tests** mace.test.productionDll y mace.test.foreignHelper.
- Leerlas solo en la copia instrumentada de NativeProductionPolicyTest,
  conservando las comprobaciones de archivo y todas las aserciones.
- No crear fallback a rutas históricas ni usar anulaciones de producción.
  No modifica main, NativeLoadProfile, manifiestos, ABI, wire, helper o 4A.
- Si se aprueba: adaptar **solo las copias privadas** del arnés de esta raíz,
  recompilar ese overlay y repetir la suite completa. Las 13 sondas seguirán
  con metadata production y las cuatro variables ajenas originales.

No se copian DLL antiguas a los directorios históricos para aparentar una
precondición cumplida. El diff pasa --check --ignore-space-change; **sin
aplicar, compilar ni ejecutar esa corrección**. Necesita decisión del usuario.

## 6. Procesos y preservación

JUnit usó token normal y preflight sin MACE/Preview/helper activos. Registros
por PID y fecha de creación: **33 identidades, 0 supervivientes, 0 consultas
sin resolver**, 2 peticiones explícitas de terminación desde tests propios;
supervisor con 0 terminaciones. No se seleccionó por nombre para terminar.
La consulta final es lectura; no se limpian procesos ajenos o supervivientes.

Las dos peticiones corresponden a los tests SingleInstanceProcessTest
(forcedKillReleasesReservationAndKillsOnlyOwnedHelper) y NativeV2IntegrationTest
(procesoAuxiliarIdentidadRutaMuestraVentanasYTerminacionManual). PID, creación
y contexto exacto están en java-development-result.json privado; no se atribuye
una petición del test a todas las salidas de sus descendientes por job.

Clon, MSBuild y consulta CIM necesitaron ejecución fuera del sandbox por sus
restricciones; eso **no elevó Windows**. Se conservaron los intentos fallidos.
Un ajuste de preparación privada corrigió la ruta del lector de herramientas;
no fue una corrección de producto ni de los 13 fallos posteriores de JUnit.
La fuente candidata queda limpia en Git; los outputs y logs están ignorados.

## 7. B22/B23 y siguientes verificaciones

Las dos propuestas se entregan **sin aplicar** en
[FASE3-B22-B23-PROPUESTAS.md](FASE3-B22-B23-PROPUESTAS.md), con sus diffs.
No se modificó el workflow, HardwareReport ni su guía reales. El usuario
revisa la configuración remota; no se da por verificada.

Pendiente tras aprobar el arnés y conseguir regresión satisfactoria: payload,
protección, auditoría, una sola imagen y sus verificaciones. **NO VERIFICADO**:
9 JAR runtime/183 excluidos en imagen, duplicados JavaFX, Mono en imagen,
ausencia del diagnóstico y scripts, UAC de ambos launchers, pins y conteos
finales frente a 370. La exclusión del diagnóstico será un paso de empaquetado
aislado previo al JAR final, sin aplicar B22 a las fuentes del producto.

No hay imagen nueva para pruebas de administrador/UI/hardware. Los comandos
manuales de esa imagen se entregarán cuando exista; no se sustituye por la
imagen vieja. Lectura exacta de los resultados actuales, desde la raíz:

```powershell
$Candidata='native/build/candidata-head-20261129-01'
Get-Content "$Candidata/evidence/java-summary.json"
Get-Content "$Candidata/evidence/helper-publish-comparison.json"
git -C "$Candidata/source" status --short
```

**Decisión requerida:** aprobar o ajustar la corrección privada del arnés B13
antes de repetir pruebas y continuar. La ampliación a 120 ya está confirmada;
no se pide de nuevo. Sin nueva red, compilaciones o pruebas después de la parada.
No se publica, firma, instala PawnIO ni se avanza a 3.2/3.3.
