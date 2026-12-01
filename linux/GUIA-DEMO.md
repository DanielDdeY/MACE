# Presentación Linux con backend C

Actualización 2026-12-01, posterior a la demo Java guardada por el usuario.
El modo real actual requiere la nueva validación física de parte 3. Los
resultados de parte 2 no acreditan todavía los sensores C de esta versión.

## Antes de presentar

Usar el mismo equipo/JDK ya preparados, sin actualizar drivers o herramientas.
En consola normal, desde la raíz del repositorio:

```bash
bash linux/test-native.sh --require-cpu-temperature --require-nvidia
echo "EXIT=$?"
```

Si pasa, abrir una vez la UI y comprobar que actualiza y cierra normalmente:

```bash
bash linux/run-demo.sh --real --offline
```

Si no hay NVIDIA, omitir la flag correspondiente. Si esta versión no supera
las pruebas, usar la copia histórica que el usuario declara guardada o Preview
explícito; no presentar la versión nueva como físicamente verificada.

## Guion breve

1. Panel y título **DATOS REALES C NATIVO**: Java dibuja la interfaz y C recoge
   los sensores; no son datos simulados.
2. CPU: uso y temperatura. RAM: total, disponible y usada.
3. NVIDIA: temperatura/VRAM; explicar N/D por métrica cuando no hay soporte.
4. Intel integrada: detectada por PCI, con N/D donde no expone datos propios.
5. HUD solo si se ha comprobado previamente; overlay de escritorio, sin promesa
   de juegos en pantalla completa. Cerrar con la X.

No llamar consumo total del equipo a la potencia CPU package ni sumar CPU/GPU.
El ventilador ASUS no se presenta como GPU. Instalador, firma, terminación de
procesos y paridad Windows están fuera del alcance de esta demostración.

## Respaldo explícito

Cerrar la ejecución anterior antes de lanzar:

```bash
bash linux/run-demo.sh --preview --offline
```

Anunciar: «Estos son datos simulados para mostrar la interfaz». Si el problema
es exclusivamente de renderizado, añadir --software al modo previamente
ensayado. No arregla sensores ni prerrequisitos ausentes. Sin kill automático.

Receta completa y límites: [native/README.md](native/README.md).
