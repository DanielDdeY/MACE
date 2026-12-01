# MACE Linux demo — Paso 1: Preview

**Solo simulación.** Todavía no lee CPU, RAM o GPU físicas. No usa la DLL
Windows, LHM, helper .NET, PawnIO ni permisos de administrador. Los sensores
reales y NVML se implementan en el Paso 2.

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

## 3. Comprobación y arranque, en este orden

Vuelve a la carpeta de fuentes MACE y define una variable solo de esa terminal:

```bash
cd "/ruta/a/MACE"
DEMO_JDK="$HOME/.local/share/mace-demo/temurin25/jdk-25.0.5.1+2"
bash linux/preflight.sh --java-home "$DEMO_JDK"
```

Si usas un JDK existente, sustituye el valor de `DEMO_JDK` por su carpeta.
El preflight solo consulta plataforma, JDK/javac, Maven, sesión y bibliotecas
GTK/X11. No instala, cambia permisos, abre la UI ni mide sensores. Resultado
esperado: `PREFLIGHT PASS ... gui_tested=0 sensors_tested=0`, código **0**.
Código **2** significa requisito pendiente, no una medición física fallida.

Después, compilación y comprobación de cuatro ciclos simulados sin ventana:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-preview
```

Maven descarga dependencias y plugins **solo desde Maven Central**. Su caché
es `linux/.m2/repository`; los resultados quedan en `linux/target`. No reutiliza
candidatas Windows ni modifica la caché Maven del usuario. Se usan settings
propios tanto para configuración global como de usuario.
Resultado esperado: `PASS preview_pipeline=4 simulated=1 ...`, código **0**.
Esto **no acredita** que JavaFX haya renderizado ni que funcionen los sensores.

Abrir la ventana con las dependencias ya resueltas:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline
```

Si al abrir falla Prism/OpenGL o aparece una ventana vacía, cierra esa
ejecución manualmente y prueba el respaldo por software:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline --software
```

No ejecutar dos instancias a la vez: la reserva de instancia Linux se ha
diferido. No uses sudo para solucionar errores gráficos.

## 4. Qué comprobar visualmente y qué devolver

- La ventana muestra **MACE Linux - PREVIEW - DATOS SIMULADOS** y una franja
  permanente que identifica CPU, RAM, GPU y procesos como simulados.
- El escenario predeterminado `DUAL_GPU` enseña dos GPU simuladas; sus nombres
  y cifras **no identifican** la HD 5500 o 920M físicas del equipo.
- Cambian las cifras y gráficas; puedes navegar por CPU, RAM, GPU y Micro-HUD.
  Si aparece el HUD flotante, sus cifras también son simuladas.
- Caja negra sin persistencia; sin botón de instalación PawnIO. Las acciones
  de procesos afectan únicamente al adaptador simulado, nunca a procesos reales.
- Cierra con la X; la ventana y el HUD deben cerrarse y volver a la terminal.

Devuelve: salida del preflight y de `--check-preview`, si abrió el dashboard,
si necesitó `--software` y si cerró correctamente. Si falla, copia el texto
del error saneado, omitiendo rutas personales e identidades locales.
Las preferencias del HUD pueden guardarse mediante Java Preferences en la
carpeta personal de Mint; no se configura acceso root ni persistencia de métricas.

## 5. Errores previstos

| Error | Qué hacer |
|---|---|
| JDK anterior a 22, JRE o JAVA_HOME inválido | Pasar `--java-home` de un JDK completo 22+; no cambiar el Java del sistema |
| Maven ausente | Decidir manualmente si instalar Maven con el comando indicado arriba |
| Falta DISPLAY | Abrir una terminal de la sesión gráfica X11; no inventar `DISPLAY=:0` ni usar sudo |
| Biblioteca GTK/X11 ausente | Entregar la línea `LIBRARY ... found=0`; no instalar drivers para resolver un error de JavaFX |
| Prism/GL no inicializa | Probar `--software`; anotar si fue necesario |
| Maven falla en `--offline` | Repetir `--check-preview` sin `--offline` con acceso a Central, luego reabrir |
| `--real` devuelve 2 | Es intencionado: el Paso 1 todavía no implementa sensores reales |
| `bad interpreter` o permisos del `.sh` | Invocar con `bash linux/run-demo.sh`; los scripts deben conservar finales LF |

No hay `.deb`, AppImage, instalador, redistribución de NVIDIA o firma de la demo.
La interfaz, cierre, HUD y JDK 25 en Mint permanecen **NO VERIFICADOS** hasta tus
resultados. La situación legal/SignPath de Windows no cambia con esta demo.
