# L06: Mono fuera del instalador

Fecha: 2026-11-30, America/Lima.
Partida: rama `feat/excluir-mono`, creada desde `main` en dcc90f9.

**Aprobación:** DanielDdeY decidió «sin Mono» el 2026-11-30; lo comunicó ALI-SKAN. Con eso se
aplica la decisión vigente desde el 25/11 (`helper/FASE3-ETAPA3-CIERRE-METADATOS.md`: «EXCLUIR
Mono, CONSERVAR solo como alternativa ante fallo Intel/NVIDIA»).

## Diagnóstico

- `Mono.Posix.NETStandard 1.0.0` llega como dependencia transitiva de `LibreHardwareMonitorLib
  0.9.6`, según `packages.lock.json`. Sirve para Linux; en Windows MACE no la usa.
- Pese a la decisión, la construcción de prueba 16 llevaba sus tres archivos en `app/lhm`:
  `Mono.Posix.NETStandard.dll`, `MonoPosixHelper.dll` y `libMonoPosixHelper.dll`.
  Inventario: `helper/L05-L07-INVENTARIO-INSTALADOR.md`.
- En `helper/pendientes/` había tres parches. Se usa `MONO-EXPERIMENTO-COMPLETO.patch` porque es el
  único que trae los dos locks y nada más. **No** se usa `CANDIDATA-EXCLUIR-MONO.patch`: además
  cambia a Java 25 y JavaFX 27, que no están aprobados. `git apply --check --unidiff-zero` pasó
  sobre `main`.
- Ningún código, script ni prueba del repositorio nombra los archivos de Mono.

## Cambio

- `helper/Mace.Lhm.Helper/Mace.Lhm.Helper.csproj`: referencia directa exacta
  `Mono.Posix.NETStandard [1.0.0]` con `ExcludeAssets="all"`. El paquete sigue en el grafo de
  restauración, pero sus archivos no se copian al helper publicado.
- `packages.lock.json` del helper y de las pruebas: Mono pasa de «Transitive» a «Direct». Es lo
  que trae el parche; no se recalculó nada a mano.
- `packaging/verify-runtime.ps1`: si el paquete trae cualquiera de los tres archivos de Mono, la
  construcción falla.
- `packaging/THIRD-PARTY-NOTICES.txt`: Mono queda como «no distribuido».

Efecto esperado: el manifiesto del helper (`helper-runtime.manifest`) pierde tres entradas. Por
eso la DLL de producción, que fija el SHA-256 de ese manifiesto, sale con otro pin en la
siguiente construcción. Es la consecuencia aprobada de la decisión. No cambian la versión del
helper (1.1.1), la DLL (1.5.0), el ABI (1.5) ni el protocolo (2).

## Verificación

| Comprobación | Estado |
|---|---|
| El parche se aplica limpio sobre `main` | VERIFICADO |
| El control nuevo rechaza los tres archivos de Mono y acepta el resto (prueba local con nombres de ejemplo) | VERIFICADO |
| Restauración con lock, compilación del helper y pruebas .NET y Java con la DLL ligada al helper nuevo | VERIFICADO (CI del PR #53, run 46568157545: los tres trabajos en verde, 389 pruebas Java sin fallos) |
| El instalador nuevo no trae Mono | NO VERIFICADO: el registro del CI no lista los archivos del helper; lo comprueba `verify-runtime.ps1` en la próxima construcción del instalador |
| Lecturas en un equipo real Intel o NVIDIA sin Mono (la condición de Daniel) | NO VERIFICADO: prueba física pendiente |

## Siguiente paso

1. Integrar el PR cuando el CI esté en verde.
2. Construir un instalador de prueba con el flujo «Entrega continua - Instalador de Windows»
   (Run workflow sobre `main`) y probarlo en un equipo Intel o NVIDIA. Ese artefacto es
   descargable (L09); su uso para la prueba lo decide Daniel.
3. Si algo falla sin Mono, la alternativa aprobada es conservarlo: revertir este PR.
