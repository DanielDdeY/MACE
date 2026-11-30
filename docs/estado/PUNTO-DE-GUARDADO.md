# Punto de guardado de MACE — línea Windows

**2026-11-29 · America/Lima · trabajo detenido.** Solo documentación e inspección;
no se ejecutaron nuevas suites, producto, red, servicios o instaladores.
Este punto no autoriza reanudar ninguna etapa ni iniciar Linux.

Leyenda de certeza: **U = VERIFICADO POR EL USUARIO**, **A = AUTOMATIZADO**,
**R = REPORTADO POR EL AGENTE**, **N = NO VERIFICADO**. A describe la medición
o inspección indicada, nunca una prueba física implícita. Cada tabla cita su fuente.

Fuentes abreviadas: **S0** prompt de punto de guardado y conversación recibidos;
**S1** [tracker local](../../helper/PENDIENTE-FASE-3B.md);
**S2** [cierre Fase 2](../../helper/FASE2-CIERRE.md);
**S3** [protocolo](../../helper/PROTOCOL.md) y fuentes actuales;
**S4** [candidata actual](../../helper/FASE3-CANDIDATA-HEAD-RESULTADOS.md), local sin seguimiento;
**S5** [candidata histórica](../../helper/FASE3-ETAPA4-RESULTADOS.md);
**S6** [revisión del pull](../../helper/FASE3-REVISION-PULL.md), consolidación local sin confirmar.
Los informes locales no viajan en este commit: este documento conserva el estado esencial.

## 1. Identificación del punto

**A — inventario Git local y JSON adjunto.** Partida `269dc70a`, rama
`LHM_implementado`, seguimiento local `origin/LHM_implementado` en `73918ec2`;
antes del punto: 2 commits por delante, 0 por detrás (`6c2e51c`, `269dc70`).
Este punto añade **un commit documental**. No se consultó el remoto.

Ramas locales auxiliares: `codex/dev4-presentation` (`2baf2721`),
`codex/native-phase0` (`771df94a`) y `main` (`5a1d534e`). La referencia local
origin/main es distinta; no se decide reconciliarlas ni hacer merge.
Etiquetas existentes: v1.0.0, v1.1.0, v1.1.0-rc1, v1.1.0-rc2 y v1.1.0-rc3.
El JSON conserva sus destinos; existir como tag no acredita estado de Release.

**A — árbol inicial:** 16 cambios seguidos (14 documentos Fase 2 borrados de
sus rutas originales y 2 Markdown modificados) y 22 archivos sin seguimiento.
Se conservan; **el commit de este punto no los incluye**. Hay una carpeta local
helper/FASE2 con la reorganización y borradores/informes/parches sin seguimiento.
Los cuatro TXT de diagnóstico conocidos están ignorados y no versionados.

**A — clones privados:** histórico `0352f58`; activo detenido `a3324b23`, sobre
269dc70a, bajo native/build. Sus commits pertenecen a repositorios anidados:
un bundle del repositorio principal no los guarda automáticamente.

El hash literal del commit no puede incluirse dentro del mismo archivo que
lo determina. El JSON registra una **referencia resoluble al commit de alta
del JSON**; el script la resuelve con Git y comprueba su ascendencia y padre.
El hash real se entrega al terminar y se registra en el anexo privado. Crear
otro punto futuro en archivos nuevos; no actualizar este para ocultar diferencias.

## 2. Resumen en diez líneas

1. **R/S3:** MACE combina telemetría y gestión de procesos, con UI y Micro-HUD de escritorio.
2. **A/S3:** Windows usa DLL C, puente Java FFM y helper .NET con LHM/PawnIO.
3. **R/S2:** Fase 2 se cerró con deuda explícita, sin aprobar todo el hardware o la distribución.
4. **A/S4:** La nueva candidata aislada parte de 269dc70a e incorpora el código del pull.
5. **A/S4:** Sus ocho archivos parcheados coinciden con los de la candidata histórica.
6. **A/S4:** Tree, restore y compilación pasaron; JUnit dio 352 aprobados, 13 fallidos y 1 omitido.
7. **A/S4:** El fallo es una precondición de rutas del arnés, anterior a las sondas production.
8. **R/S4:** No hay imagen nueva; payload y resto de regresión de esa campaña no se ejecutaron.
9. **U/S0:** Las autorizaciones históricas caducan para la reanudación y deben reconfirmarse.
10. **N/S0,S4:** Falta aprobar el arreglo del arnés; no continuar Etapa 4, 3.2, 3.3 o Linux ahora.

## 3. Arquitectura vigente y contratos congelados

**A — fuentes; R — garantías de ejecución históricas, S2/S3.** Java FFM llama
a la DLL; los sondeos consultan caché y no esperan al helper. El receptor C
recibe por tubería privada las muestras de LHM desde el helper .NET aislado.
PawnIO proporciona acceso a sensores que lo requieren; no lo instala la app.
NVML sigue primaria NVIDIA, IGCL Intel, DXGI inventario y GetSystemTimes/Windows
uso CPU/RAM. La falta de sensores no convierte ceros inválidos en lecturas válidas.

| Contrato | Congelado | Fuente |
|---|---|---|
| DLL / ABI / helper / protocolo | **1.5.0 / 1.5 / 1.1.1 / 2** | CMake, plantilla ABI, csproj y WireProtocol/lhm_wire |
| Estructuras CPU/GPU/inventario/legado | **56 / 104 / 296 / 28 bytes** | native/tests/test_abi_layouts.c |
| Exports | **24** | native/include/mace_api.h; prueba de exports histórica |
| Estados aditivos | **9–16**, no válidos y valor 0 | native/include/mace_status.h; S2 |
| Política | **4A**: tres relanzamientos/60 s activos, backoff y modo lento acotados; recuperación con cooldown 30 s | lhm_retry.c/h y registro 4A |
| Cierre | Control protocolo 2 y EOF independiente; job y watchdog Java 10 s | S2/S3 |

Sin aprobación no cambiar valores, tamaños, offsets, política, manifiestos o
launchers. El verificador inspecciona **fuentes**, no valida una DLL o sensores.

## 4. Registro de decisiones

Las decisiones históricas **no son permisos operativos vigentes**.

| Decisión | Motivo / límite | Certeza y fuente |
|---|---|---|
| Helper + PawnIO; vías Windows/NVML/IGCL conservadas | Separar proveedor y responsabilidades | R/S2,S3 |
| MIT, derivados cerrados permitidos | Elección expresa; terceros se revisan aparte | U/S0 histórico, LICENSE, 7be9ab0 |
| Preparar SignPath; sin solicitud enviada por el agente | Admisión/firma no acreditadas; contacto lo decide usuario | R/CODE_SIGNING_POLICY.md |
| Inno sujeto a consulta; NSIS no adoptado | Sin implementación o aceptación implícita | U/S1, propuestas de instalador |
| Temurin 25; JavaFX 27.0.1.1 JAR provisional; AtlantaFX 2.0.1 | Validar combinación antes de instalador | U/S1,S4 |
| Mockito 5.20.0 / Byte Buddy 1.17.7 | Combinación de pruebas elegida | U/S4, parche común |
| Excluir Mono solo de candidata Windows | Cuatro ceros del experimento; no acredita licencia ni Linux | U/S1,S4 |
| Señal 3010 volátil, un valor de 32 bytes, aprobada en principio | Revisar esquema, ACL y consumo antes de implementar | U/adenda del diseño, paso 3.4 |
| Reintento manual diferido; DCO no por ahora | No reabrir decisiones sin petición | U/S1,S2 |
| No nuevas releases con terceros hasta cierre legal | Código fuente público separado | U/S1 |
| Nueva base HEAD; 0352f58 histórica | Cubrir el código importado por el pull | U/S4 |
| Mantener borradas las dos guías raíz | Confirmación expresa | U/S0 histórico y S4 |
| B22/B23, propuestas solamente | Revisión antes de cambios de producto/entrega | U/S4; detalle restringido en anexo |
| Parar si JUnit falla por causa ajena a migración | Ahora hay una precondición de arnés incumplida | U/S4 |
| Reconfirmar TODAS las autorizaciones al reanudar | Nueva regla del punto de guardado | U/S0 actual |

## 5. Estado por fase y paso

| Tramo | Hecho / pendiente | Certeza y fuente |
|---|---|---|
| 1A | Helper y contrato inicial; no confundir wire histórico con actual 2 | R/RESULTADOS-1A.md |
| 1B | Receptor C/caché/validez, no bloqueo; pruebas simuladas y AMD de alcance local | R/RESULTADOS-1B.md |
| 1C | Java/estados y potencia AMD acotada; no toda GPU o plataforma | U y R/RESULTADOS-1C.md |
| 1D | Retirada de proveedores y verificación histórica; excepciones de compatibilidad limitadas | R/RESULTADOS-1D-FINAL.md |
| Fase 2 | Cerrada con deuda explícita; seguridad/cierre/instancia/4A/4B y referencia | U y R/S2 |
| 3.0 / 3.1 / adenda | Inventario/diseño y aclaraciones; no instalador implementado | R/FASE3-DISENO.md y adenda |
| 3.1c A–C | Inventario provisional, propuestas, políticas y página; no cierre legal | R/S1; informes de licencia y PASOC |
| 3.1d Etapas 1–2 | Arnés corregido; cuatro ensayos Mono 0 del usuario; revisión provisional | U y R/ETAPA1-MONO, ETAPA2-EVIDENCIA |
| 3.1d Etapa 3 | Lote y metadatos; suplemento posterior acotado; firmas/confianza con límites | A y R/informes ETAPA3, lote, S4 |
| 3.1d Etapa 4 | Dos candidatas parciales; actual detenida por arnés, sin imagen | A/S4,S5 y resúmenes locales |
| 3.2–3.9 | No avanzados: VM, instalador, 3010, mantenimiento, firma, avisos, VM y cierre | N/adenda, S1 |

## 6. Matriz de verificación y contradicciones

**No se ejecutan suites para este punto.** Se lee evidencia existente; nunca
se trasladan aprobados entre campañas/bytes. Cada fila conserva su contexto.

| Contexto | Helper | CTest dev/prod | Java | Payload / protección / auditoría | Certeza y fuente |
|---|---:|---:|---|---|---|
| Fase 2 5.3, normal, artefactos de entonces | 105 | 76/77 | 347 aprobados + 1 omitida = 348; 0 fallos | 8 + rechazo DLL dev y Java dev / PASS / 181 aceptadas, 0 inesperadas | R/S2, ejecución automatizada histórica reportada |
| Candidata histórica 0352f58, normal | 105 | 76/77 | 0 ejecutados, Maven salió 1 | No ejecutados en esa campaña | A/resúmenes locales; S5 |
| Revisión del pull Parte 3, normal, sin migración | 105 | 76/77 | 0 ejecutados | Sin payload / PASS / 181,0 | R/S6 y Parte 3 local; evidencia bruta de esa raíz ausente |
| Candidata a3324b23, normal, Java 25/FX27 | No ejecutado | No ejecutado | **366: 352 aprobados, 13 fallidos, 0 errores, 1 omitida** | No ejecutados tras parada | A/XML y resumen existentes; S4 |

**Físico, sin generalizar:** U/RESULTADOS-1C y S2: el usuario confirmó CPU
elevada/UI local; los informes sitúan las pruebas AMD en Ryzen 5 3600 y Radeon
RX 5500 XT, Windows 10. Las mediciones físicas hechas por el agente se conservan
como **R**, distintas de esa confirmación. U/S2: cierres y recuperación parcial
observados por el usuario, con complementos de logs separados; no toda variante
quedó validada. U/S0 actual: declara haber realizado HVCI e instalación limpia
en otro equipo; **N** versiones, conjunto exacto, retornos y cobertura actual.

**N expresos:** Intel/NVIDIA con el conjunto actual, VM limpia actual, 3010
real, instalación del instalador nuevo, recuperación física completa de PawnIO,
UI inmediata tras reanudar, coexistencia completa y regresión completa en admin.
Java 25/FX27 **sí se ejecutó parcialmente**; UI y validación completa siguen N.
Resolución offline **sí pasó tree/restore y ejecutó Surefire**; packaging y
caché frío completo siguen N. No se entrega una imagen nueva ni se retestó la vieja.

**Contradicciones registradas, no corregidas en los originales:**

- S0 describe la parada antigua de 0352f58/base pendiente/Maven ausente; S4
  documenta después base decidida, suplemento y 13 fallos del arnés. Se conserva
  esa cronología; el estado operativo es el más reciente, sin atribuir nueva aprobación.
- S0 pide listar Java/offline como N absolutos: la evidencia obliga a separar
  lo parcial logrado de la validación completa que sigue N.
- Los informes antiguos conservan CONSERVAR Mono, WiX y MIT pendiente; las
  decisiones posteriores los superan con los límites de la sección 4.
- La declaración HVCI/instalación limpia del prompt no cierra B21 del paquete actual.
- El hash autorreferente del JSON se resuelve por Git; no se inventa un hash literal.

## 7. Pendientes B01–B24 y CI

**Fuente S1 local; certeza R salvo U en B05/B18.** 7 resueltos con alcance
limitado y 17 abiertos, además de CI. No se alteró el tracker para este punto.

| ID | Estado exacto de alcance | Qué bloquea | Quién / reanudación |
|---|---|---|---|
| B01 | Implementado solo en candidatas | Imagen/cadena final pendiente | Agente con permiso nuevo, Etapa 4 |
| B02 | Borrador | Avisos finales/distribución | Agente + revisión, 3.7 |
| B03 | Provisional | Cierre legal | Revisión cualificada + usuario |
| B04 | No verificado, licencia histórica Mono | Acreditar redistribución histórica | Revisión cualificada |
| B05 | U: cuatro ensayos 0 | No cubre paquete/plataformas nuevos | Usuario, histórico |
| B06 | Implementado, detector del arnés | No amplía hardware | Agente, histórico |
| B07 | Implementado, motivos; no reaplicar | No cierra otras deudas | Agente, histórico |
| B08 | Implementado solo candidatas Windows | Ausencia en imagen pendiente | Usuario/agente, Etapa 4 |
| B09 | Herramienta aislada obtenida/verificada | No equivale a UI validada | Agente, Etapa 4 |
| B10 | Cubierto parcialmente | Regresión y UI completas | Agente/usuario, Etapa 4 |
| B11 | Cubierto parcialmente | Todos los goals/caché frío | Agente, tras permisos nuevos |
| B12 | Construida parcialmente, sin imagen | Imagen y aceptación técnica | Agente, Etapa 4 |
| B13 | Fallo observado del arnés; detenido | Regresión e imagen | Usuario aprueba; agente después |
| B14 | Cubierto parcialmente | Comandos README/Java verificados | Agente, después del arnés |
| B15 | Revisión pendiente | Distribución de terceros | Revisión cualificada, 3.7 |
| B16 | Admisión no verificada | Aceptación de paquete por servicio | Usuario/tercero, 3.6 |
| B17 | Revisor no designado | Dictamen y release binaria | Usuario, antes de distribuir |
| B18 | U: releases históricas pasadas a borrador | Remoto actual no consultado | Usuario, histórico |
| B19 | No verificado | Cuenta/admisión/firma activa | Usuario/tercero, 3.6 |
| B20 | No verificado integral/dinámico | Declaración completa de privacidad | Agente/revisión separada |
| B21 | No verificado para conjunto actual | Cobertura física/instalación | Usuario, 3.2/3.4/3.8 |
| B22 | Propuesta sin aplicar | Tratamiento de diagnóstico aprobado | Usuario decide; agente después |
| B23 | Propuesta sin aplicar | Entrega revisada/aprobada | Usuario revisa; agente después |
| B24 | Base decidida; cubierto parcialmente | Revalidación de nueva candidata | Usuario/agente, Etapa 4 |
| CI | Configuración parcial, remoto N | Dar ejecución/entrega por verificadas | Usuario revisa GitHub |

**Ruta crítica pedida por S0:** revisión legal → release autorizada → solicitud
a SignPath por el usuario. No es permiso para publicar, garantía de admisión ni
obligación de enviar binarios antes de una consulta. Confirmar la secuencia y
los requisitos del servicio con el usuario antes de actuar. Una primera release
sin firma, si se autoriza después del cierre legal, deberá declararlo claramente.

## 8. Trabajo en curso y próxima acción

**A/S4:** candidata activa a3324b23; histórica 0352f58 conservada. Tree, restore
y compilación pasaron; JUnit se detuvo por 13 precondiciones del arnés antes de
sus sondas production. No es una regresión atribuida a Java 25/FX27/Mockito ni
un aprobado de esas 13 políticas. Su corrección está propuesta, **no aprobada**.

**R/S0,S4:** mensaje de decisiones sobre la nueva base/suplemento **ENVIADO Y
PROCESADO** en esta conversación. Pendiente: respuesta a la propuesta de
corregir el arnés. No se presume enviada una aprobación posterior. El anexo
registra el estado; no hay texto de una aprobación inexistente que conservar.

Orden futuro, solo tras nueva autorización: revisar y aprobar corrección privada
del arnés → repetir JUnit completo → completar helper/CTest/payload/protección/
auditoría de la campaña → una imagen → verificar contenido/UAC/pins → comandos
manuales al usuario. Si falla por causa ajena a migración, detener y clasificar.
No convertir el antiguo permiso de 120 archivos o procesos en permiso vigente.

## 9. Diez riesgos abiertos, generales y ordenados

**R/S1–S4; detalle restringido al anexo**, sin nuevas correcciones:
1. Revisión jurídica de redistribución incompleta.
2. Entrega remota aún no revisada/aprobada.
3. Firma, admisión y procedencia del paquete sin cerrar.
4. Regresión detenida y sondas production pendientes en candidata nueva.
5. Cobertura hardware/instalación insuficiente para generalizar soporte.
6. Tratamiento y persistencia del diagnóstico pendientes de revisión.
7. Durabilidad de escrituras bajo cierre abrupto sin garantía física completa.
8. Confianza de insumos y resolución offline con límites documentados.
9. Imagen nueva y composición final todavía no verificadas.
10. Estado local no incluido en Git y pérdida de evidencia si se borra el equipo.

## 10. Entorno y reproducción

**A — metadatos locales; R — versiones usadas según S4/Etapa 3.** Java
seleccionado instalado 22.0.2.0, JAVA_HOME no definido al inventariar; aislado
Temurin 25.0.5.1+2-LTS; Maven 3.9.16; SDK .NET 10.0.401/runtime 10.0.12;
MSVC 19.51.36257.0. GnuPG 2.4.8 de Git fue reportado en Etapa 3; ahora solo
se comprobó su presencia, sin ejecutarlo. No depender del PATH para elegir JDK.
Windows PowerShell **5.1 x64** para manifiestos/payload. No heredar MACE_* al
ejecutar el arnés; no cambiar variables de usuario/máquina. Ensayos elevados,
servicios y hardware solo por el usuario y con nueva aprobación de alcance.

**Único comando autorizado por esta tarea para comprobación**, desde la raíz:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File helper/auditoria-licencias/verificar-punto-de-guardado.ps1
```

OK = coincide en el alcance indicado; DIFIERE = cambió/ausente o árbol no limpio,
inspeccionar sin restaurar/borrar; NO COMPROBABLE = falta evidencia/herramienta/
clon privado, no reconstruir automáticamente. Salidas 0/1/2/3 significan
todo OK / diferencias / solo no comprobables / ambos. Tras el commit se espera
**DIFIERE por el árbol preexistente**, no un fallo del producto. No forzar un 0.

Recetas históricas, **NO ejecutar hasta reconfirmar permisos y precondiciones**:

```powershell
# Normal; el objetivo histórico es 105, CTest 76/77 según campaña, no promesa.
powershell.exe -NoProfile -File native/scripts/test-lhm1b.ps1 -BuildDirectory native/build/MI_BUILD
# Ensayo físico futuro, solo por el usuario en administrador y con aprobación nueva:
powershell.exe -NoProfile -File native/scripts/test-lhm1b.ps1 -BuildDirectory native/build/MI_BUILD -RealHelper -RequireCpu
# Candidata actual: solo después de aprobar el arreglo y reconfirmar procesos propios.
python -B native/build/candidata-head-20261129-01/runtime/ejecutar-regresion-candidata.py java
```

MI_BUILD es un marcador, no una carpeta probada. La receta Java actual reproduce
el bloqueo conocido hasta corregir el arnés; no la interpretar como validación.
Payload/imagen requieren prerequisitos y comandos de S4; no hay imagen nueva.

## 11. Trampas conocidas y lecciones

**R — fuentes históricas citadas; no se repitieron ensayos:**
- Prefijo DOS extendido de rutas: comparación estricta equivalente corregida;
  no ampliar adopción de procesos por nombre (ETAPA1-MONO, 530f0ec).
- Git/MSBuild/tuberías pueden fallar por sandbox; salir de él no equivale a UAC
  y requiere autorización propia. No usarlo para eludir un rechazo (S4/S6).
- El transporte normaliza TEMP; la auditoría no puede depender solo del TEMP
  heredado. La identidad es PID más creación (S5, arnés de auditoría).
- NuGet offline: NuGetAudit=false fue CLI histórica, no prueba de seguridad;
  XML con codificación coherente y feed cerrado (NU1101-PROPIEDAD, lote).
- Metadatos estáticos no cierran todos los realms de Maven/Surefire (S4/S5).
- Artefactos publicados, runtime e imagen tienen conteos distintos: histórica
  205/202; candidata sin Mono 202/199 y directorio 204 (S2/S4).
- jpackage puede producir launcher y JVM con el mismo nombre; no usar nombres
  globales para observar o terminar procesos (S2).
- No copiar fixtures viejos para esconder precondiciones de rutas del arnés (S4).
- Un cero puede ser legítimo; estado VALID=0 no significa medición física cero (S2/S3).

## 12. Mapa documental y prioridades

| Fuente | Uso y estado |
|---|---|
| Este punto + JSON | Snapshot para reanudar; no reemplaza decisiones nuevas del usuario |
| PROTOCOL.md, cabeceras y CMake | Fuente vigente de contratos; algunas notas de imágenes son históricas |
| RESULTADOS-1A/1B/1C y RESULTADOS-1D-FINAL | Historia de implementación, alcance y pruebas de Fase 1 |
| FASE2-CIERRE.md, FASE2-PENDIENTES.md | Cierre con deuda, no distribución aprobada |
| helper/FASE2/ | Reorganización local sin seguimiento; rutas originales figuran borradas |
| FASE3-DISENO.md y adenda | Diseño y numeración; decisiones antiguas superadas están fechadas |
| PENDIENTE-FASE-3B.md | Tracker operativo local modificado sin confirmar; snapshot en sección 7 |
| FASE3-ESTADO-PENDIENTES.md | No existe al inventariar; no suponer una consolidación adicional |
| ETAPA1-MONO / ETAPA2-EVIDENCIA / ETAPA3-* | Historia; CONSERVAR Mono fue superado por decisión posterior Windows |
| ETAPA4-RESULTADOS / ETAPA4-BLOQUEO-MAVEN | Referencia de 0352f58; bloqueo antiguo superado parcialmente por S4 |
| FASE3-REVISION-PULL.md y CSV | Rango 28a477e→73918ec; consolidación del informe sin confirmar |
| REVISION-PULL-PARTE2/3 | Locales sin seguimiento; no atribuirlos a un commit |
| REVISION-PULL-PARTE4 | Commit 269dc70, B14 parcial |
| CANDIDATA-HEAD-RESULTADOS / B22-B23-PROPUESTAS / SUPLEMENTO-MAVEN.csv | Locales sin seguimiento, estado posterior más reciente |
| helper/pendientes/*.patch | Propuestas/recetas; no aplicar todos juntos, tres nuevos sin seguimiento |
| CODE_SIGNING_POLICY / avisos / dossier | Preparación, borradores y revisión pendientes; no aprobación externa |
| Anexo privado ignorado | Identidades, ubicaciones reales, riesgos sensibles e índices; nunca subir |

## 13. Frontera Windows/Linux

**A/S3, inventario solamente.** Específicos de esta línea: API Win32, uso de
GetSystemTimes/RAM Windows, named pipes/jobs/UAC, PawnIO y carga de proveedores
de drivers; receta Windows de jpackage/Inno y dependencias VC/UCRT/firma PE.
Dominio Java, modelos y puertos podrían evaluarse para reutilización; eso no
demuestra que sus adaptadores actuales funcionen en Linux. FFM y jpackage son
herramientas generales; su implementación/receta aquí es Windows.

La exclusión de Mono, feed NuGet y política de integridad aprobados son **de
Windows**. No generalizarlos a Linux sin evaluación y decisiones propias. No
se diseña, crea rama, compila o inicia Linux en este punto de guardado.

## 14. Protocolo de reanudación y respaldo propuesto

1. Leer este punto/JSON, tracker local y S4; después protocolo y diseño/adenda.
2. Ejecutar solo el verificador de lectura; revisar HEAD/ramas/estado. Si faltan
   clones o evidencia, recuperar un respaldo privado antes de plantear reconstrucción.
3. No confirmar/revertir la reorganización documental ni archivos ajenos por rutina.
4. Preguntar al usuario si quiere reanudar Windows y si aprueba el arreglo privado
   del arnés; reconfirmar los permisos de procesos (propios, PID/creación, normal).
5. Si falta un insumo, pedir autorización nueva de red con dominio/tipo/versión/
   presupuesto. Ni los 120 archivos ni los permisos anteriores siguen vigentes.
6. Solo después, acordar la secuencia de sección 8. Instalaciones, elevación,
   servicios, pruebas físicas, publicación y contacto externo requieren decisiones nuevas.
7. Mantener informes separados, distinguir U/A/R/N, conservar logs privados,
   detener ante causas fuera de alcance y no extrapolar resultados entre imágenes.

**A — inventario de respaldo, sin ejecutarlo:** native/build ocupa ~5,30 GB;
otros outputs ~2,07 GB; 22 archivos sin seguimiento y 16 cambios seguidos no
están guardados por el commit. Selección crítica: ~166,8 MB/2694 archivos
de registros exactos, índices, contexto y Git de candidatas, más los nuevos
archivos del anexo. Cachés y compilados pueden regenerarse con nuevos permisos
e insumos; no se promete reproducir bytes ni registros históricos. El anexo
indica tamaños y qué es insustituible. El bundle solo guarda Git principal.

**Propuesta para el usuario**, no ejecutada. Usar PowerShell 7 para estas copias
con rutas largas (el verificador sigue siendo Windows PowerShell 5.1 x64).
Usar destino NUEVO fuera del repo,
preferentemente almacenamiento cifrado con segunda copia independiente. Desde raíz:

```powershell
$Commit=(git log --diff-filter=A --format=%H -- docs/estado/punto-de-guardado.json | Select-Object -Last 1).Trim()
$Repo=[IO.Path]::GetFullPath((git rev-parse --show-toplevel).Trim()).TrimEnd([char]92,[char]47)
$Destino=[IO.Path]::GetFullPath((Read-Host 'Destino externo NUEVO para respaldo'))
if($Destino -eq $Repo -or $Destino.StartsWith($Repo.TrimEnd([char]92,[char]47)+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'El destino debe quedar fuera del repositorio'}
if(Test-Path -LiteralPath $Destino){throw 'Elige un destino nuevo'}
New-Item -ItemType Directory -Path $Destino | Out-Null
git tag -a punto-de-guardado-2026-11-29 $Commit -m 'Punto de guardado Windows; no autoriza publicar binarios'
if($LASTEXITCODE -ne 0){throw 'No se creo la etiqueta; no la reemplaces automaticamente'}
git bundle create "$Destino/MACE.bundle" --all
if($LASTEXITCODE -ne 0){throw 'Fallo el bundle'}
git bundle verify "$Destino/MACE.bundle"
if($LASTEXITCODE -ne 0){throw 'Bundle no verificado'}
$Anexo=Join-Path $Repo 'native/build/punto-de-guardado-privado'
$Lista=@(Get-Content -LiteralPath "$Anexo/ARCHIVOS-INSUSTITUIBLES.txt")+@(Get-ChildItem -LiteralPath $Anexo -Recurse -File | ForEach-Object {$_.FullName.Substring($Repo.Length+1)})
$Sumas=foreach($Rel in @($Lista | Sort-Object -Unique)){
  $Origen=[IO.Path]::GetFullPath((Join-Path $Repo $Rel))
  if(-not $Origen.StartsWith($Repo.TrimEnd([char]92,[char]47)+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Entrada fuera del repo'}
  $Copia=Join-Path "$Destino/privado" $Rel
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Copia) | Out-Null
  Copy-Item -LiteralPath $Origen -Destination $Copia -ErrorAction Stop
  $Hash=(Get-FileHash -LiteralPath $Origen -Algorithm SHA256).Hash
  if($Hash -ne (Get-FileHash -LiteralPath $Copia -Algorithm SHA256).Hash){throw 'Copia diferente'}
  [pscustomobject]@{Ruta=$Rel;SHA256=$Hash}
}
$Sumas | Export-Csv -LiteralPath "$Destino/SHA256-PRIVADO.csv" -NoTypeInformation -Encoding UTF8
```

Conservar SHA256-PRIVADO.csv **fuera de Git**. Probar restauración en carpeta
nueva: `git clone "$Destino/MACE.bundle" "$Destino/restauracion"`; verificar
el commit, copiar lo privado preservando rutas y cotejar todas las sumas. No
construir/ejecutar para comprobar una restauración sin permiso nuevo. Este
respaldo selectivo incluye la referencia histórica y las fuentes/Git de candidatas,
pero no todos los compilados/cachés. Al restaurar en otra ubicación, inspeccionar
y adaptar con permiso nuevo las rutas de scripts privados antes de ejecutarlos.

GitHub: solo rama Windows y etiqueta saneadas, **cuando el usuario revise** el
contenido y CI; no subir anexo, logs, índices, TXT, cachés, candidatas o binarios.
No se hace push en esta tarea. No asumir que subir una rama/tag carece de efectos
de CI. Revisar esa configuración antes de decidirlo.

**Lagunas al releer:** permisos futuros no confirmados; corrección B13 no
aprobada; falta imagen/comandos manuales de esa imagen; detalles de HVCI/instalación
externa insuficientes; pruebas/brutos perdidos de una campaña antigua; solo
bundle no conserva el estado local; hash del propio commit se resuelve por Git.
Con esos límites, detenerse aquí y esperar instrucciones del usuario.
