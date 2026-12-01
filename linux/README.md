# MACE Linux demo — sensores reales y preparación de la demo

**Real por defecto; Preview siempre explícito.** Lee CPU/RAM mediante `/proc`,
temperatura por hwmon y NVIDIA por NVML del driver instalado. Potencia CPU por
RAPL es opcional y depende de permisos. No usa DLL Windows, LHM, helper .NET ni
PawnIO, no instala drivers y no exige administrador para abrir la interfaz.
El usuario confirmó apertura/cierre de Preview y una primera prueba satisfactoria
del Paso 2: resultado esperado, UI con datos CPU/NVIDIA e Intel integrada N/D.
La preparación de diez minutos, guion de cinco minutos, Plan B y prueba de humo
de dos minutos están en [GUIA-DEMO.md](GUIA-DEMO.md). El cierre tras esos 120 s
todavía no se ha confirmado.

## 1. Llevar las fuentes a Mint

Conserva esta estructura al copiar las fuentes desde Windows:

```text
MACE/
  app/src/main/...
  linux/pom.xml
  linux/maven-settings.xml
  linux/*.sh
  linux/src/main/...
```

Puedes copiar el repositorio completo, excluyendo salidas y cachés. No necesitas
copiar `native/build`, las imágenes Windows, `linux/.m2` ni `linux/target`.
No se ha hecho push ni commit de estos archivos. Un clon del remoto por sí
solo no contiene este trabajo local hasta que tú decidas compartirlo.

Abre una terminal **normal, sin sudo**, dentro de la carpeta MACE en la sesión
gráfica de Mint. Los scripts se invocan con `bash`; no requieren `chmod +x`.

## 2. JDK y Maven

Se necesita un **JDK completo 22 o posterior**. Si ya existe uno en Mint,
utilízalo. Esta compilación mantiene Java release 22, JavaFX 22.0.2 y
AtlantaFX 2.0.1; no aplica la migración pendiente de Windows.

Si falta el JDK, la [API oficial de Adoptium](https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture=x64&image_type=jdk&os=linux&vendor=eclipse)
consultada el **01/12/2026** identifica Temurin **25.0.5.1+2**, Linux x64,
HotSpot, JDK, como release LTS disponible. El agente solo consultó metadatos;
no descargó ese JDK ni probó esa combinación gráfica en Mint.

Descarga manual opcional en tu carpeta personal, **sin instalar paquetes del
sistema ni sustituir Java**. Los enlaces siguientes son los publicados por la
API Adoptium; sus binarios se alojan en el repositorio oficial de Adoptium en GitHub:

```bash
mkdir -p "$HOME/.local/share/mace-demo/temurin25"
cd "$HOME/.local/share/mace-demo/temurin25"
curl --fail --location --proto '=https' --proto-redir '=https' -O 'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz'
curl --fail --location --proto '=https' --proto-redir '=https' -O 'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz.sha256.txt'
sha256sum --check OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz.sha256.txt
```

Solo si devuelve **OK**:

```bash
tar -xzf OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz
```

Usa la carpeta `jdk-...` extraída como argumento `--java-home`; confirma su
nombre mirando el directorio. Los ejemplos siguientes presuponen
`jdk-25.0.5.1+2`; ajusta únicamente ese nombre si el archivo lo extrae distinto.
El SHA-256 comprueba integridad contra el editor; **firma GPG NO VERIFICADA**.
No se importan claves ni se adquiere un certificado.

Si Maven no está instalado, el preflight te lo indicará. Comando manual para
que tú decidas ejecutarlo: `sudo apt install maven`. El agente no lo ejecuta.
No instales paquetes GTK a ciegas: si el preflight informa de alguna biblioteca
ausente, entrega su nombre antes de cambiar el sistema.

## 3. Comprobación y arranque real, en este orden

Vuelve a la carpeta de fuentes MACE y define una variable solo de esa terminal:

```bash
cd "/ruta/a/MACE"
DEMO_JDK="$HOME/.local/share/mace-demo/temurin25/jdk-25.0.5.1+2"
bash linux/preflight.sh --java-home "$DEMO_JDK"
```

Si usas un JDK existente, sustituye el valor de `DEMO_JDK` por su carpeta.
El preflight consulta plataforma, JDK/javac, Maven, sesión y bibliotecas GTK/X11,
y llama al inventario de archivos /proc, hwmon, PCI y permisos RAPL. No instala,
cambia permisos, abre la UI, compila, carga NVML ni mide valores de sensores.
Resultado esperado: `PREFLIGHT PASS ... measured_values_verified=0 ...`, código **0**.
Código **2** significa requisito obligatorio pendiente o no verificable para el
modo real; no demuestra ausencia de todo el hardware. Bibliotecas/PCI presentes
no acreditan todas las funciones NVML ni que una muestra sea válida.

Después, compilación y comprobación de archivos/sensores **simulados** sin ventana:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-fixtures
```

Maven descarga dependencias y plugins **solo desde Maven Central**. Su caché
es `linux/.m2/repository`; los resultados quedan en `linux/target`. No reutiliza
candidatas Windows ni modifica la caché Maven del usuario. Se usan settings
propios tanto para configuración global como de usuario.
Resultado esperado: `PASS sensor_fixtures=18 simulated=1 ...`, código **0**.
Esto **no acredita** que JavaFX haya renderizado ni que funcionen los sensores.

Comprobar CPU/RAM y la NVIDIA **físicas**, tres muestras separadas por un segundo:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-real --require-nvidia --offline
```

La primera muestra de uso CPU y RAPL puede ser WARMING_UP. Después deben ser
válidos uso/temperatura de CPU y RAM; `--require-nvidia` exige temperatura y
VRAM total válidas en la NVIDIA. No exige potencia CPU ni uso/fan/potencia GPU.
Resultado esperado: `PASS real_cpu_ram=1 nvidia_temp_vram=1 ...`, código **0**.
Si falla, enviar los estados: no elevar la app ni instalar drivers a ciegas.

Abrir la ventana real con las dependencias ya resueltas:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline
```

Si al abrir falla Prism/OpenGL o aparece una ventana vacía, cierra esa
ejecución manualmente y prueba el respaldo por software:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline --software
```

No ejecutar dos instancias a la vez: la reserva de instancia Linux se ha
diferido. No uses sudo para solucionar errores gráficos.

## 4. Qué comprobar visualmente y qué devolver

- Con `--real`, el título es **MACE Linux - DATOS REALES**. Uso/temperatura CPU
  y RAM deben cambiar; cada campo sin soporte o permisos muestra N/D.
- Deben aparecer Intel y NVIDIA separadas. La Intel HD 5500 puede quedar en N/D
  si no expone sensores propios; no hereda la temperatura CPU ni RAM como VRAM.
- En la 920M se esperan temperatura y VRAM; GPU-Util, Fan y Power pueden ser
  UNSUPPORTED según los datos aportados por el usuario. No es un fallo global.
- Los procesos reales se consultan sin terminarlos. RSS se usa como memoria
  residente; Private Bytes y respuesta de ventanas no se simulan. No hay
  columna de terminación ni respuesta Win32 en modo real.
- Caja negra sin persistencia; sin botón PawnIO. Dashboard y HUD comparten
  un único sondeo; en modo real no contienen valores de los mocks.
- Cierra con la X; la ventana y el HUD deben cerrarse y volver a la terminal.

Devuelve: salida del preflight y de `--check-real --require-nvidia`, si abrió el dashboard,
si necesitó `--software` y si cerró correctamente. Si falla, copia el texto
del error saneado, omitiendo rutas personales e identidades locales.
Las preferencias del HUD pueden guardarse mediante Java Preferences en la
carpeta personal de Mint; no se configura acceso root ni persistencia de métricas.

## 5. Potencia CPU opcional y respaldo Preview

Sin tocar permisos, puede quedar como N/D por ACCESS_DENIED o NO_PROVIDER.
Eso no bloquea la demo ni obliga a ejecutar la interfaz como root.
Para consultar nombres hwmon y permisos efectivos:

```bash
bash linux/sensors-info.sh
```

El script **solo imprime** propuestas `sudo chmod a+r -- <energy_uj>` y su
restauración al modo original para zonas RAPL package detectadas. Si no hay
proveedor CPU hwmon y reconoce Intel/AMD, puede mostrar una propuesta de
`sudo modprobe coretemp` o `sudo modprobe k10temp`; el usuario decide antes de
aplicar cambios. No ejecuta sudo, modprobe ni chmod. Si decides aplicar una
propuesta, **a+r permite leer energía a todos los usuarios locales y puede
facilitar inferencias de actividad**.
Restaura el modo original al terminar; normalmente el permiso se recrea al
reiniciar o recargar el driver, pero no se ha comprobado en esta laptop.
No cambies directorios, todos los archivos de sysfs ni permisos permanentemente.
No es necesario ejecutar estos comandos para aprobar CPU/RAM/NVIDIA de la demo.

Si algo falla en vivo, cierra la ventana antes de abrir el respaldo explícito:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline
```

En Preview todos los datos y procesos son simulados, hay franja de aviso y
escenario DUAL_GPU; el HUD también muestra esos datos simulados. Si lo necesita,
añade `--software`. No hay cambio automático de real a Preview ante un error.

## 6. Errores previstos

| Error | Qué hacer |
|---|---|
| JDK anterior a 22, JRE o JAVA_HOME inválido | Pasar `--java-home` de un JDK completo 22+; no cambiar el Java del sistema |
| Maven ausente | Decidir manualmente si instalar Maven con el comando indicado arriba |
| Falta DISPLAY | Abrir una terminal de la sesión gráfica X11; no inventar `DISPLAY=:0` ni usar sudo |
| Biblioteca GTK/X11 ausente | Entregar la línea `LIBRARY ... found=0`; no instalar drivers para resolver un error de JavaFX |
| Prism/GL no inicializa | Probar `--software`; anotar si fue necesario |
| Maven falla en `--offline` | Repetir `--check-fixtures` sin `--offline` con acceso a Central, luego reabrir |
| `--check-real` no pasa | Entregar estados de CPU/GPU; no cambiar permisos o drivers sin identificar la causa |
| CPU power ACCESS_DENIED | Es opcional; consultar `sensors-info.sh` y decidir si habilitar lectura de esa zona |
| Uso/fan/potencia NVIDIA N/D | Esperado en la 920M si devuelve NOT_SUPPORTED; temperatura/VRAM deben seguir independientes |
| Biblioteca NVML no disponible | Confirmar el driver ya instalado y la biblioteca declarada; no copiar librerías de otra versión |
| `bad interpreter` o permisos del `.sh` | Invocar con `bash linux/run-demo.sh`; los scripts deben conservar finales LF |

No hay `.deb`, AppImage, instalador, redistribución de NVIDIA o firma de la demo.
El usuario confirmó apertura/cierre de Preview y el resultado esperado de la
primera prueba del Paso 2, con datos CPU/NVIDIA en la UI e Intel N/D. Siguen
**NO VERIFICADOS** el preflight ampliado del Paso 3 en Mint, la observación de
120 s y cierre real, HUD, casos excepcionales y permisos/restauración RAPL.
No se presume qué JDK o renderizador utilizó ni estados exactos no proporcionados.
La situación legal/SignPath de Windows no cambia con esta demo.
