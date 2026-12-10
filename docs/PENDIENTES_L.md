# Pendientes legales y de SignPath

Actualizado: **30/11/2026**, America/Lima. Base local: `c5dc014`; contribuciones
revisadas desde `29bf2b0`. Cada entrada sigue **PENDIENTE / NO VERIFICADO** en
el alcance indicado. Este documento no es un dictamen legal ni acredita
admisión en SignPath. Solo enumera comprobaciones abiertas.

## Aspecto legal

### L01. Originalidad y derechos de las contribuciones nuevas

- Completar la evidencia de autoría y derecho a aportar el coordinador
  (`4e41fbb` y correcciones), el script Inno (`015e1ff`), la integración Java
  de PawnIO (`43d63b0`), la presentación de temperatura compartida (`64b32ea`)
  y los cambios asociados de pruebas, CI y documentación.
- Obtener de quien aportó el material una confirmación de creación propia o
  una relación de fuentes ajenas, licencias y atribuciones, indicando si
  existen derechos de un empleador u otra entidad que deban comprobarse.
  El nombre de autor de un commit y una firma de merge no prueban esos derechos.
- Para cerrar: conservar la confirmación o evidencia equivalente asociada al
  rango revisado y resolver cualquier material ajeno identificado. No se
  exige adoptar DCO, CLA, cesión de derechos ni cambiar el titular de LICENSE.
  La licencia MIT ya declarada no está pendiente de elección; queda por
  acreditar la procedencia material, no por volver a licenciar el proyecto.

### L02. Instalador y driver PawnIO exactos

- Acreditar los términos de redistribución del **instalador completo 2.2.0.0**,
  sus componentes y el driver realmente incluido; vincularlos con fuentes,
  revisiones, avisos y obligaciones de entrega u oferta de código fuente.
- Determinar con revisión cualificada el alcance de GPL y la excepción IOCTL
  en esta arquitectura. No extender la excepción a módulos Pawn por inferencia.
- Para cerrar: evidencia por artefacto y obligaciones cumplidas en la entrega.
  El hash fijado, la firma upstream y conservar el EXE intacto no sustituyen
  esa evidencia. Referencia: [consulta pendiente](../helper/FASE3-CONSULTA-PAWNIO-BORRADOR.md).

### L03. Los doce módulos PawnIO incluidos en LHM

- Vincular los doce recursos binarios de LHM 0.9.6 con las fuentes, revisión,
  licencia y proceso de construcción correspondientes a cada uno.
- Reconciliar la observación histórica sobre `IsaBridgeEC.bin` y la fuente
  atribuida a Modules 0.1.6 contra los recursos efectivos. No dar por resuelta
  la correspondencia por leer la rama actual de upstream.
- Para cerrar: procedencia y obligaciones GPL/LGPL por módulo, incluidos los
  avisos, fuentes y condiciones de modificación o sustitución que correspondan.
  Referencia: [consulta pendiente a LHM](../helper/FASE3-CONSULTA-LHM-BORRADOR.md).

### L04. Inno: versión efectiva, motor y desinstalador

- Identificar la versión exacta del compilador que produce el instalador:
  el workflow utiliza una instalación existente o Chocolatey sin fijarla.
- Revisar la licencia de esa versión y de las porciones redistribuidas
  —loader, motor, compresores y desinstalador—, con sus avisos y atribuciones.
- Para cerrar: evidencia de la herramienta efectiva y conservación de los
  avisos exigibles en el resultado. La [licencia oficial consultada](https://jrsoftware.org/files/is/license.txt)
  no acredita por sí sola el cumplimiento de una build todavía no examinada.

### L05. CRT, UCRT, cabecera IGCL y bibliotecas externas

- Acreditar los términos del toolchain y la redistribución del CRT enlazado
  estáticamente en el coordinador nuevo y en la DLL, además de las copias
  VC/UCRT que realmente acompañen al runtime Java/JavaFX/.NET.
- Revisar el alcance de los términos de la cabecera IGCL versionada y sus
  avisos. Distinguir las bibliotecas IGCL/NVML y DLL del sistema cargadas desde
  el equipo de cualquier archivo copiado al instalador.
- Para cerrar: identificar cada componente, sus términos y su modalidad de
  uso o copia. La ausencia de una DLL separada no excluye código CRT enlazado.
  Referencia: [dossier de revisión](../helper/FASE3-DOSSIER-REVISION.md).

### L06. Dependencias del payload final, incluido Mono

- Acreditar licencias, correspondencia de fuentes y avisos de los JDK,
  JavaFX, .NET, LHM y demás dependencias que efectivamente viajen en la build
  que se pretenda distribuir; no trasladar la aprobación de una imagen anterior.
- Para la variante **EXCLUIR Mono** ya elegida, comprobar la ausencia de sus
  tres activos en el payload final. Su exclusión en una candidata aislada no
  acredita el contenido del instalador nuevo ni la licencia de copias históricas.
- Si algún artefacto a distribuir conserva Mono, resolver la correspondencia
  de fuentes/licencias del paquete 1.0.0 y de sus dos activos nativos antes de
  darlo por conforme. No se reabre la decisión de excluirlo de la candidata.
- Para cerrar: inventario del paquete efectivo, evidencia de licencias y
  obligaciones por componente. Priorizar ese paquete frente a filas históricas
  reemplazadas; no repetir ensayos físicos como sustituto de evidencia legal.

### L07. Avisos y material legal que acompañan al instalador

- Completar `packaging/THIRD-PARTY-NOTICES.txt` sobre el payload efectivo,
  incorporando Inno y los nuevos componentes cuando corresponda.
- Comprobar que la entrega conserva LICENSE propia, textos y atribuciones
  ajenos y cualquier material de fuentes u oferta válida que exijan sus términos.
- Para cerrar: cotejo contra el instalador final y resolución de sus marcas
  PENDING. No afirmar que todo su contenido queda cubierto por MIT.

### L08. Privacidad e información sobre cambios del sistema

- Completar la revisión de red y escrituras del conjunto nuevo: comprobación
  de certificados/revocación del coordinador, setup PawnIO, runtimes, logs,
  informes y datos locales. No afirmar ausencia universal de tráfico o de
  datos personales a partir de la inspección del código propio.
- Verificar que los avisos y el consentimiento informan de la instalación del
  driver, privilegios, posible reinicio, datos conservados y permanencia de
  PawnIO al desinstalar MACE; contrastar también el flujo silencioso.
- Para cerrar: declaración de privacidad ajustada a la evidencia y avisos
  coherentes con el comportamiento real. No se presupone envío de métricas.

### L09. Bloqueo efectivo de distribución y coherencia pública

- Comprobar que no se entregan binarios con revisión legal abierta mediante
  Releases **ni artefactos descargables de Actions**. La variable de Releases
  no bloquea `upload-artifact`; una retención de tres días tampoco lo convierte
  en privado. [GitHub documenta el acceso de lectura a artefactos](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts).
- Verificar la configuración remota, permisos y ejecuciones por el mantenedor.
  No se consultaron esas opciones ni se modificó el workflow en esta revisión.
- Reconciliar las afirmaciones documentales sobre las releases pre-LHM
  `v1.0.0`, `v1.1.0-rc3` y `v1.1.0`; no usarlas como validación de la entrega nueva.
- Para cerrar: evidencia del bloqueo y de la información pública efectiva,
  manteniendo la regla del usuario de no publicar terceros hasta el cierre legal.

### L10. Revisión cualificada antes de publicar

- Designar la persona cualificada y resolver el dossier acotado de PawnIO,
  módulos, Inno, CRT/IGCL y dependencias que sigan presentes en la entrega.
- Para cerrar: conclusiones por componente, obligaciones accionables y
  evidencias faltantes resueltas. La firma, el CI y una aprobación técnica del
  inventario no constituyen ese dictamen. No se ha contactado a terceros.

## SignPath

### S01. Elegibilidad y aceptación del conjunto concreto

- Confirmar la aplicación a MACE de los requisitos de licencias OSI, ausencia
  de doble licencia comercial y excepción de bibliotecas del sistema, con
  especial atención a Inno, PawnIO, CRT y términos Intel.
- Para cerrar: respuesta aplicable al payload propuesto y admisión efectiva.
  Los precedentes de otros proyectos no acreditan aceptación de MACE.

### S02. Qué artefactos pueden firmarse y cuáles solo se incluyen

- Confirmar el tratamiento del contenedor Inno, su motor y desinstalador,
  launchers, coordinador, DLL y helper propios, y dependencias upstream.
- Verificar la configuración que mantiene PawnIO y los demás binarios de
  terceros intactos y fuera de refirma con el certificado de MACE.
- Para cerrar: alcance de firma admitido, soporte del formato Inno y reglas
  de inspección del contenido. Incluir un tercero sin refirmarlo no exime de
  sus licencias; tampoco se presupone prohibido todo upstream sin firma.

### S03. Procedencia verificable de builds y metadatos

- Acreditar la cadena fuente revisada → build → firma → manifiestos/pins,
  incluyendo código y scripts de construcción nuevos y dependencias utilizadas.
- Confirmar con el servicio qué metadatos deben coincidir y cómo conviven las
  versiones del producto, DLL 1.5.0, helper 1.1.1 y coordinador 1.0.0.
- Para cerrar: receta verificable, restricciones de artefactos y orden de firma
  aprobado sin romper integridad. No cambiar versiones, ABI ni pins por esta lista.

### S04. Roles, acceso y autenticación efectiva

- Verificar los permisos y MFA efectivos de las cuentas que participen en
  repositorio y SignPath, y la cobertura de las nuevas contribuciones en el
  procedimiento de revisión. La declaración previa de 2FA no es una auditoría.
- Confirmar si el servicio acepta la combinación de roles declarada por el
  mantenedor; no reasignar automáticamente esos roles a la colaboradora.
- Para cerrar: configuración comprobada y aprobación manual por release.
  No se exige DCO como condición inventada del servicio.

### S05. Solicitud, política pública y condición de release

- Resolver las [preguntas preparadas](../helper/FASE3-PREGUNTAS-SIGNPATH.md)
  contra el payload y decisiones actuales antes de presentar la solicitud.
- Aclarar con SignPath cómo acreditar reputación y una release en la forma
  propuesta respetando el bloqueo legal de distribución. Las releases pre-LHM
  no acreditan por sí solas el instalador nuevo.
- Verificar la política pública de firma, privacidad, responsables y páginas
  de descarga. La atribución de patrocinio solo debe activarse cuando proceda.
- Para cerrar: solicitud y respuesta acreditadas, política coherente y servicio
  efectivamente habilitado. No consta aceptación de MACE en esta revisión.

Fuentes oficiales consultadas el **30/11/2026**: [condiciones de SignPath](https://signpath.org/terms),
[licencias de repositorios en GitHub](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/licensing-a-repository),
[contribuciones bajo la licencia del repositorio, sección D.6](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service#6-contributions-under-repository-license),
y las páginas de Inno y artefactos enlazadas arriba. La regla contractual de
contribuir bajo la licencia del repositorio no demuestra originalidad ni
sustituye la revisión de material ajeno indicada en L01.
