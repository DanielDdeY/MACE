# B22 y B23 — propuestas sin aplicar

Fecha: **2026-11-29**, America/Lima. Base **269dc70**. No son cambios
integrados, aprobaciones de publicación ni resultados físicos. No se ejecutan
HardwareReport.main, el workflow, PawnIO o servicios para elaborar estas propuestas.

## B23: dejar inofensivo el workflow de entrega

Diff: `pendientes/B23-ENTREGA-BLOQUEADA-PROPUESTA.patch`.

- Elimina disparadores de tags, CI reutilizable y todos los pasos de build,
  descarga de PawnIO, instalación de WiX, empaquetado, subida de artefactos y
  Releases. No queda --clobber ni referencia al token de publicación.
- Deja únicamente workflow_dispatch con permisos vacíos y un aviso que termina
  con error. Una ejecución manual indicaría explícitamente el bloqueo, sin
  checkout, descargas o distribución de binarios del proyecto.
- No modifica build-and-test.yml, el producto, los launchers o el instalador.
  Es una pausa de entrega, no una implementación de Fase 3.
- El usuario revisa en GitHub MACE_PUBLICAR_RELEASES, permisos y ejecuciones.
  Su estado real permanece **NO VERIFICADO**; el diff no cambia el remoto.

**Impacto sobre Inno:** se retira la receta jpackage EXE/WiX 3 del workflow
propuesto, sin sustituirla automáticamente. Un futuro flujo Inno necesitará
aprobación, revisión legal, comprobación de sus componentes/desinstalador,
insumos con pins y los gates de firma. No se instala ni se ejecuta Inno/WiX.
La regla de no nuevas releases con terceros sigue vigente.

## B22: saneamiento del diagnóstico y corrección de la guía

Diff: `pendientes/B22-DIAGNOSTICO-SANEADO-PROPUESTA.patch`.
Incluye HardwareReport.java, app/lib/README.txt y ajustes mínimos de sus tests
de render. **No se aplica ni se compila este diff** en la candidata.

| Requisito | Propuesta |
|---|---|
| Equipo | No leer COMPUTERNAME; no emitir la fila de equipo. Conservar el campo del record por compatibilidad sin usarlo para salida. |
| Archivo | Nombre aleatorio UUID. Solo un nombre .md relativo al directorio actual; rechazar rutas absolutas o subdirectorios. |
| Hash | Mostrar únicamente los primeros 12 caracteres de un SHA-256 válido, identificado como prefijo. No cambia la verificación completa interna de integridad. |
| Consola | Mensajes genéricos y nombre relativo; no concatenar excepciones que puedan revelar rutas. |
| Escritura | Temporal propio en el mismo directorio, escribir completamente y force(true); publicar mediante createLink y eliminar solo el temporal en finally. Si el destino existe, no reemplazarlo. |
| Guía | Pasar -Dmace.native.lib y -Dmace.native.sha256 como argumentos JVM, con classpath de dependencias. El argumento de aplicación de la DLL no sustituye los pins. |

### Atomicidad, alternativas y límites

Se propone publicar por enlace físico para combinar contenido completo y
rechazo de destino existente. Files.move con ATOMIC_MOVE no se propone como
garantía de no reemplazo: el tratamiento del destino existente puede depender
del proveedor y las otras opciones de movimiento no bastan para prometerlo.

Si el sistema de archivos no admite enlaces físicos, la propuesta falla
cerrada; no hay fallback de escritura directa o reemplazo. Un cierre antes
de publicar puede dejar un temporal; después de publicar puede dejar dos
enlaces al mismo contenido completo. No se promete durabilidad frente a
corte de energía ni limpieza del temporal ante Runtime.halt. **NO VERIFICADO**
físicamente en NTFS, otros sistemas de archivos, antivirus o carpetas de red.

Antes de aplicar: revisar esta elección y añadir pruebas de publicación,
destino ya existente, concurrencia, interrupción y sistema sin enlaces; pruebas
de render con nombre de equipo ausente y hash completo nunca mostrado. El
diff solo ajusta las aserciones de render que el cambio hace incompatibles;
no se presenta como una suite nueva ejecutada. Revisar también datos indirectos
de los campos de hardware antes de afirmar privacidad integral.

El cálculo local del hash en la receta propuesta selecciona unos bytes; no
acredita por sí solo la procedencia del archivo elegido. La receta queda marcada
**NO VERIFICADA** y requiere aprobación antes de usarse. HardwareReport continúa
fuera de la imagen candidata aunque esta propuesta siga sin integrar.

## Comprobación y decisiones

Ambos diffs pasan `git apply --check --ignore-space-change` sobre la base
actual: solo comprobación textual, tolerando finales de línea, sin aplicarlos.
La fuente real de HardwareReport, su test, la guía y el workflow permanecen
intactos. No se reutiliza este check como aprobación funcional o jurídica.

Decisiones posteriores del usuario: aprobar o ajustar el bloqueo de B23;
aprobar o ajustar B22 y su elección de publicación por enlace físico. No se
solicitan ahora servicios de firma ni cambios de configuración remota.
