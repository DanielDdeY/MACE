# Linux demo — Paso 1: resultados y comprobación pendiente en Mint

**01/12/2026 · rama linux/demo · base 479b855.** El usuario aprobó B con NVML
por FFM y entrada Linux separada. Este paso implementa **solo Preview**;
NVML y sensores reales siguen para el Paso 2.

## Cambios por archivo

| Archivo nuevo | Propósito |
|---|---|
| `pom.xml` | Build independiente; lee 128 fuentes Java compartidas y añade 3 Linux; Java release 22 y perfil linux |
| `maven-settings.xml` | Mirror único Maven Central, usado como settings global y de usuario |
| `.gitignore`, `.gitattributes` | Excluir caché/salidas/herramientas locales y conservar LF de scripts, sin editar archivos raíz |
| `src/main/resources/com/mace/infrastructure/nativebridge/native-profile.properties` | Metadatos development de la build Linux; no altera producción Windows |
| `src/main/java/com/mace/linux/demo/PreviewSession.java` | Composición de mocks, monitor compartido, publicador y sink sin persistencia |
| `src/main/java/com/mace/linux/demo/LinuxDemoLauncher.java` | Entrada nueva; Preview Linux y comprobación portátil sin ventana |
| `src/main/java/com/mace/linux/demo/LinuxPreviewApplication.java` | Reutiliza FXML/controlador con banner simulado y cierre en segundo plano; no llama WindowsSingleInstance ni MaceApplication |
| `demo-common.sh` | Selección temporal de JDK y comprobación Linux x86_64 |
| `preflight.sh` | Entorno y bibliotecas, solo lectura; no sensores ni sudo |
| `run-demo.sh` | Resolver/compilar, ejecutar Preview y respaldo por software; también build-only y check-preview |
| `README.md` | Transferencia de fuentes, JDK opcional, comandos Mint, resultados esperados y errores |
| `PASO1-RESULTADOS.md` | Este informe |

Se actualizó únicamente el documento Linux `DEUDA-DEMO.md` para distinguir
implementación de verificación. El informe histórico del Paso 0 se conserva.
**No se modificó ningún archivo existente de Windows o de la compañera.**
No hubo commits, push, PR, merge ni ejecución de la interfaz o sensores reales.

## Verificado desde Windows

| Comprobación | Resultado y límite |
|---|---|
| Compilación del POM Linux | **PASS**, 131 fuentes, Oracle JDK 22.0.2 local y Maven 3.9.16; no es una ejecución en Mint |
| Repetición offline final | **PASS**, compile + dependency:build-classpath + dependency:tree con caché Linux ya resuelta |
| Runtime resuelto | **5 JAR**: JavaFX base/graphics/controls/fxml 22.0.2 con classifier linux y AtlantaFX 2.0.1 |
| Inspección de esos JAR | **0 DLL Windows, 0 clases duplicadas** excluyendo module-info; graphics contiene 10 bibliotecas `.so` de JavaFX, no librerías propietarias de NVIDIA |
| Flujo Preview sin ventana | **PASS**, 4 ciclos con secuencias crecientes, RAM/uso CPU simulados, inventario simulado, 2 GPU en DUAL_GPU y caja negra desactivada |
| Perfil y recursos | **PASS**, development y 3 recursos UI presentes; XML de POM/settings/FXML parseable. No equivale a ejecutar FXMLLoader o renderizar |
| Scripts Bash | **PASS**, sintaxis de 3 scripts, dos ayudas y rechazo de modo real/argumento incompleto. Git Bash en Windows; no prueba el preflight físico Mint |

La primera resolución reveló **9 JAR con clasificadores Windows** pese a la
propiedad del perfil: la selección de plataforma de los POM transitivos se
realizaba según el host. Se corrigió **solo el POM Linux**: cuatro dependencias
JavaFX explícitas con classifier linux y exclusión de sus selecciones transitivas
y las de AtlantaFX. Las cifras de la tabla corresponden a la resolución final,
no a aquel intento. La caché puede conservar dependencias del intento anterior;
no forma parte del runtime ni debe copiarse como producto.

Queda un aviso de compilación `unchecked` en `BlackboxHistoryPane.java`, fuente
compartida preexistente; no se modificó. No se ejecutó JUnit/CTest/helper ni
regresión amplia Windows: están fuera del alcance de este paso de demo.

El primer Git Bash no pudo crear su mapeo del entorno aislado (Win32 5).
La comprobación de sintaxis/ayudas se ejecutó fuera de ese aislamiento con la
autorización solicitada; no usa RunAs, no cambia el sistema ni termina procesos.

## Descargas, JDK y separación de Windows

- Maven fue autorizado para red normal solo Central. La receta usa mirror `*`
  hacia `https://repo.maven.apache.org/maven2/` y una caché nueva en
  `linux/.m2/repository`, sin usar `native/build` ni cachés de candidatas.
- No se descargó un JDK ni se modificó JAVA_HOME/PATH del usuario o del equipo.
  Para compilar se seleccionó el JDK 22 instalado solo en el proceso hijo.
- La API oficial de Adoptium confirma disponibilidad de Temurin **25.0.5.1+2
  LTS Linux x64**, tamaño publicado 141.362.230 bytes. Consulta de metadatos,
  no descarga ni autenticación de firma del binario. La guía ofrece ese JDK
  opcional en carpeta personal si Mint no dispone de un JDK 22+.
- No se descargaron bibliotecas NVIDIA, no se cargó NVML y no se construyó
  una imagen distribuible ni instalador. Firmas/licencias de distribución
  siguen fuera del alcance de esta demo, sin cambiar bloqueos Windows.

Fuentes públicas leídas: [API Adoptium](https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture=x64&image_type=jdk&os=linux&vendor=eclipse)
y solicitudes a los POM de build-helper 3.6.1 y dependency-plugin 3.8.1 en
repo.maven.apache.org. El lector web no pudo abrir estos dos POM; Maven sí
resolvió y ejecutó esos plugins desde Central. No se consultaron otras webs.

## NO VERIFICADO en Mint

- JDK/Maven disponibles, GTK3/X11 y permisos del usuario efectivo.
- Ejecución del preflight y scripts completos sobre Linux.
- Compatibilidad de Temurin 25 elegido con esta UI/JavaFX y AtlantaFX.
- Carga real del FXML, renderizado, ambas GPU simuladas visibles y gráficas.
- Si requiere `--software`, HUD flotante, Java Preferences y cierre con la X.
- CPU/RAM/GPU físicos, RAPL y NVML: **no implementados en este paso**.

## Validación que hace el usuario

Seguir `README.md`, desde una terminal normal de Mint en la raíz del proyecto:

```bash
bash linux/preflight.sh --java-home "$DEMO_JDK"
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-preview
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline
```

Si falla el renderizado, cerrar manualmente antes de intentar:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline --software
```

Entregar salidas saneadas y confirmar apertura/cierre; nunca interpretar
`--check-preview` como prueba gráfica o medición física. El criterio del Paso 1
**aún no está verificado en Mint**. No se avanza al Paso 2 en esta entrega.
