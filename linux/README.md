# MACE Linux — backend C y aplicación Java

Estado al 2026-12-01: parte 3 implementada; validación física nueva pendiente.
Las métricas reales pasan por **Java FFM → libmace_linux.so → /proc, hwmon,
RAPL y NVML instalada**. Java conserva interfaz, casos de uso y procesos de
solo consulta. Preview sigue siendo simulado y explícito.

El backend de sensores que leía desde Java fue retirado con autorización del
usuario, que declara haber guardado la demo anterior en su rama y localmente.
Los informes PASO1/2/3 y PARTE1/2 describen versiones históricas; no son la receta actual.

## Preparación y comprobación

Desde la raíz del repositorio, en Linux x86_64 y consola normal, sin sudo:

```bash
bash linux/test-native.sh --require-cpu-temperature --require-nvidia
echo "EXIT=$?"
```

Para una máquina sin NVIDIA, omitir --require-nvidia. Para una VM sin hwmon,
omitir también --require-cpu-temperature: así solo se exigen CPU/RAM y no se
acreditan sensores físicos ausentes. Usa --java-home con el JDK que ya funciona
si JAVA_HOME o PATH no lo seleccionan correctamente.

La receta compila C, ejecuta CTest, prepara Java offline y comprueba codec,
FFM simulado y lecturas reales. Esperado: código 0; hardware de parte 3 aún
**NO VERIFICADO** por el agente. Requisitos, etapas y fallos en
[native/README.md](native/README.md).

## Abrir y cerrar

Después de pasar la receta anterior:

```bash
bash linux/run-demo.sh --real --offline
```

--real y --native-real son el mismo backend C. Título: **MACE Linux - DATOS
REALES C NATIVO**. Cerrar con la X antes de otra ejecución. No existe instancia
única Linux ni se terminan procesos de otros programas.

Para mostrar datos simulados explícitos:

```bash
bash linux/run-demo.sh --preview --offline
```

Si la sesión requiere renderizado por software, añadir --software; eso no
habilita sensores. Preview no resuelve un JDK o bibliotecas gráficas ausentes.

## Alcance y límites

- CPU/RAM, temperatura hwmon y RAPL están en C; potencia depende de permisos.
- NVIDIA se identifica por PCI y usa la NVML del driver instalado, sin redistribuirlo.
- La Intel integrada puede mostrar N/D si no tiene sensores propios.
- Uso/fan no soportados de la 920M permanecen N/D. No se usa el fan ASUS como GPU.
- La parte 2 fue validada por el usuario para uso CPU/RAM; no se extrapola a parte 3.
- Sin LHM, helper .NET, PawnIO, cambio de driver ni acceso privilegiado.
- Sin instalador, persistencia de caja negra o paridad completa con Windows.
- El POM y los scripts usan target/native-classes; target/classes antiguo queda fuera del classpath.
- .m2 y target son caché/salidas locales: no deben subirse ni distribuirse.

Informe actual: [native/PARTE3-RESULTADOS.md](native/PARTE3-RESULTADOS.md).
Guion: [GUIA-DEMO.md](GUIA-DEMO.md). Deuda: [DEUDA-DEMO.md](DEUDA-DEMO.md).

## Paquete para distribuir (.deb y .tar.gz)

El flujo `.github/workflows/release-linux.yml` arma la versión que se descarga desde la web:

1. Compila `linux/native` en Ubuntu 22.04 y ejecuta sus 42 CTest. Comprueba que
   `libmace_linux.so` no exija una glibc posterior a la 2.35, para que funcione en Ubuntu 22.04,
   Linux Mint 21, Debian 12 y versiones posteriores.
2. Compila este módulo con Maven y ejecuta las comprobaciones sin hardware: códec, fixture FFM y
   Preview.
3. Arma un runtime Java recortado con jlink y, con jpackage, la carpeta `MACE` (`.tar.gz`) y el
   paquete `mace_<versión>_amd64.deb`, con su entrada en el menú de aplicaciones.
4. Instala el `.deb` en el runner y ejecuta el launcher instalado (`/opt/mace/bin/MACE`) con
   `--check-preview` y `--check-native`. Así comprueba que la biblioteca C empaquetada carga y
   lee CPU y RAM.

Sin argumentos (desde el menú), el launcher abre el modo real. Con un push a
`feat/linux-paquete**` deja un artefacto de prueba. Con un tag `v*` y la variable
`MACE_PUBLICAR_RELEASES=true`, sube los archivos a la release. Los avisos de terceros del paquete
están en `THIRD-PARTY-NOTICES-LINUX.txt`.
