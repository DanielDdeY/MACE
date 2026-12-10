# Interfaz «MACE Neon»: sala de control, con tema claro y animaciones

Fecha: 2026-11-30, America/Lima.
Partida: rama `feat/frontend-vantage`, creada desde `main` en 0dc6ceb (tras el #44).
Alcance pedido por el usuario: una interfaz «más futurista y llamativa», con el logo de MACE y el
diseño de Yair. Solo Java y recursos de la aplicación. Sin cambios en la DLL, el helper, PawnIO, el
protocolo, los pins ni el instalador.

Una primera versión clara, inspirada en Lenovo Vantage, se descartó a pedido del usuario antes de
hacer commit. De ella se conservan la identidad del equipo, el resumen de salud, el menú agrupado y
los motivos de N/D en lenguaje llano.

## Resultado

Se fusionan el logo (cian eléctrico sobre azul noche) y los dos temas de Yair:

- **De «NEON SIGNAL»** (el tema que había en `main`): paneles con esquinas cortadas y borde
  superior encendido.
- **De «VANTA / CONTROL ROOM»** (PR #39): base grafito, acento violeta, Franklin Gothic en los
  títulos, Consolas en las lecturas y el **termómetro de CPU** (`CpuThermometer`), que se integra en
  la página Procesador.

El color indica qué se mide: cian para el procesador y la interacción, violeta para los gráficos y
azul hielo para la memoria. Verde, ámbar y rojo solo indican salud.

Yair aprobó que su diseño y su termómetro se integren en esta rama (comunicado por el usuario).

## Temas

- **Oscuro (por defecto) y claro**, con el interruptor «Tema claro» al pie del menú. MACE recuerda
  la elección por usuario de Windows (`Preferences`, clave `lightTheme`).
- Todos los colores, también los de los brillos, son variables de `.root`; `.root.theme-light` solo
  las redefine. En el tema claro los acentos son más profundos para leerse sobre blanco, y los
  números no brillan.
- La consola de Inicio se ve oscura en los dos temas, como una pantalla encendida.

## Animaciones

Van ligadas a eventos, nunca en bucle: una animación infinita haría que JavaFX redibujara sin
parar y subiría el consumo de CPU y GPU que MACE mide.

| Momento | Animación |
|---|---|
| Al abrir la ventana | La consola y las tarjetas de Inicio aparecen en cascada (`playEntrance`) |
| Al cambiar de página | Fundido y leve ascenso de 200 ms |
| Al entrar en Inicio | Un barrido de escáner por la consola |
| Cada lectura nueva | El arco del anillo y su número avanzan hasta el valor nuevo (350 ms). Desde N/D no se cuenta desde cero |
| Temperatura de CPU | El marcador del termómetro de Yair se desliza (280 ms) |
| Temperatura crítica | El punto de la línea de salud late mientras dure |
| Cambio de tema | Fundido corto del contenido |

Si Windows tiene desactivados los «Efectos de animación» (Accesibilidad), MACE tampoco anima nada
(`MotionPreference`, `SPI_GETCLIENTAREAANIMATION` por FFM). `-Dmace.motion=off` hace lo mismo.

## Qué cambia en pantalla

- **Inicio:** consola «Mi equipo» con cuadrícula de radar, borde degradado de cian a violeta y el
  logo como emblema luminoso. Muestra el modelo del equipo, el nombre comercial del procesador,
  los gráficos, la memoria, el sistema y los sensores, y una línea de salud que lleva a Alertas.
  Debajo, una cuadrícula 2×2 con **anillos animados** (temperatura de CPU y de GPU, memoria) y el
  recuento de procesos.
- **Anillos de temperatura:** pasan a ámbar por encima de 75 °C y a rojo por encima de 85 °C, los
  mismos umbrales que `ThermalAlertEvaluator`.
- **Procesador:** el termómetro de Yair junto a las tarjetas. Sus textos de rango usan ahora esos
  umbrales (antes 70 y 85 °C fijos).
- **Logo:** en el menú lateral y como icono de la ventana.
- **Tipografía:** Franklin Gothic Medium, Consolas y Segoe UI vienen con todo Windows. Century
  Gothic, la del tema anterior, solo existe con Office.

## Cambios por archivo

| Archivo | Cambio |
|---|---|
| `domain/model/DeviceIdentity.java`, `domain/port/out/DeviceIdentityPort.java` (nuevos) | Identidad del equipo; vacío significa desconocido |
| `infrastructure/system/WindowsDeviceIdentityAdapter.java` (nuevo) | Lee el registro con FFM (`RegGetValueW`): solo lectura, sin procesos hijos ni administrador. Filtra textos de relleno de firmware, usa el nombre comercial en Lenovo y la placa base en PC armados |
| `infrastructure/InfrastructureAdapters.java` | `deviceIdentity()`: real con datos reales; «Equipo simulado» con datos simulados |
| `presentation/viewmodel/HealthSummary.java` (nuevo) | Resumen de salud a partir de las alertas del dominio |
| `presentation/viewmodel/MainDashboardViewModel.java` | Uso de la GPU del resumen |
| `presentation/viewmodel/MetricMessages.java` | Motivos en lenguaje llano para `NO_PROVIDER`, `NO_DEVICE`, `ACCESS_DENIED`, `DEVICE_INACTIVE` y `NOT_INITIALIZED` |
| `view/component/RingGauge.java`, `GaugeCard.java`, `UsageMeter.java`, `Chamfer.java` (nuevos) | Anillo animado, tarjeta de Inicio, barra de porcentaje y esquinas cortadas a 45° que no se deforman en paneles anchos |
| `view/component/CpuThermometer.java` (de Yair, PR #39) | Integrado; umbrales del dominio |
| `view/component/MetricCard.java`, `GpuCard.java` | Barra de porcentaje, esquinas cortadas y texto de proveedor en lenguaje llano |
| `view/MainDashboardController.java`, `MaceApplication.java` | Consola, salud, anillos, termómetro, cuadrícula adaptable, temas, animaciones e icono de ventana |
| `view/MotionPreference.java` (nuevo) | Lee si Windows permite animaciones |
| `resources/fxml/MainDashboard.fxml` | Menú agrupado con logo y fuente de datos, consola de Inicio y títulos llanos. Se eliminan `homeCpuLabel` y `homeGpuCountLabel` |
| `resources/styles/mace.css` (nuevo), `dark-theme.css` (eliminado), `hud.css` | Tema completo; la ventana flotante del Micro-HUD conserva su estilo |
| `resources/images/mace-logo.png`, `mace-icon-*.png` (nuevos) | Logo recortado en círculo con transparencia y sus tamaños de icono |

## Verificación

| Estado | Comprobación | Observado |
|---|---|---|
| VERIFICADO | `mvn -o -f app/pom.xml test`, Temurin 25 local | 384 pruebas; solo fallan las 13 de `NativeProductionPolicyTest`, que necesitan la DLL de producción y pasan en Actions. 16 pruebas nuevas: identidad del equipo (incluida una lectura real del registro en Windows), resumen de salud, barra, anillo y esquinas |
| VERIFICADO | Capturas de todas las páginas con la interfaz real y datos simulados, en los dos temas: 1100×700, 900×600 (mínimo) y 1440×860, más temperatura crítica, CPU sin sensor y dos GPU | Todo cabe; en ventanas estrechas el emblema se oculta y la cuadrícula sigue en dos columnas |
| VERIFICADO | Interfaz con animaciones activas y temperatura crítica, recorriendo las nueve páginas en los dos temas | Sin excepciones |
| NO VERIFICADO | Fluidez de las animaciones en una ventana real | Las capturas no muestran movimiento; requiere abrir MACE |
| VERIFICADO | Lector del registro en el equipo del usuario | «ASUS PRIME Z890-P WIFI», «Intel(R) Core(TM) Ultra 7 265», «Windows 11, versión 26H2» |
| NO VERIFICADO | CI con JDK 22 e instalador con datos reales | Requiere push |

## Riesgos y pendientes

| Punto | Detalle |
|---|---|
| PR de Yair | Esta rama incluye su termómetro y retoma sus dos temas, con su visto bueno. Su PR #39 queda cubierto y se puede cerrar al integrar este; los antiguos #12 y #13 chocarían igual |
| Icono del `.exe` y del instalador | Sigue el de jpackage: cambiarlo toca `packaging/` y los bytes del lanzador. Queda para otro cambio |
| Linux | Fuera de Windows no hay Franklin Gothic ni Segoe UI; JavaFX usa la fuente del sistema |
| Datos reales | Las capturas usan datos simulados; falta verlo con el instalador en equipos reales |
