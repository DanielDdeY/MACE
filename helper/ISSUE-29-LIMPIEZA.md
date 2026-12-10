# Issue #29: sin datos simulados en el instalador y sin código obsoleto

Fecha: 2026-11-30, America/Lima.
Partida: rama `feat/issue-29-limpieza`, creada desde `main` en d076885.
No cambia la DLL, el helper, PawnIO, el protocolo, los pins ni el ABI.

## Diagnóstico

| Punto del issue | Estado al empezar |
|---|---|
| La app instalada no muestra datos simulados sin la DLL | Ya resuelto en 2ef7dbf: `MACE.exe` arranca con `-Dmace.infra.mode=native`; sin DLL muestra un error y se cierra. `AUTO` solo cae a simulados en desarrollo. Lo cubre `NativeProductionPolicyTest`. El comentario de `InfrastructureAdapters` seguía describiendo el comportamiento anterior. |
| El instalador solo trae `MACE.exe` | No. `package-windows.bat` añadía `MACE-Preview.exe` con `--add-launcher`, y `mace.iss` creaba el acceso «MACE Preview (datos simulados)». |
| `TerminateProcessService.terminate(ProcessId)` | Seguía marcado `@Deprecated` y solo devolvía `IDENTITY_REQUIRED`. Ese estado no se producía en ningún otro sitio. |
| `ProcessEntry.pid()` y `fullPath()`, `MemoryMetrics.workingSetBytes()` y `privateBytes()` | Sin uso en el código de la app. Al quitarlos y compilar, solo fallaron pruebas. |
| `TelemetrySnapshot.fromHardwareSnapshot` | `PollSystemMetricsService` lo calculaba en cada ciclo y lo publicaba por `TelemetryPublisherPort`, pero **nadie se suscribía**: la interfaz y el Micro-HUD usan `MonitoringSnapshot`. Era trabajo sin efecto en cada sondeo. |

## Cambios

### Código obsoleto (app)

- Se borran `TerminateProcessService.terminate(ProcessId)` y la ruta que solo servía a ese
  método: `TerminationStatus.IDENTITY_REQUIRED`, `TerminationResult.identityRequired()` e
  `identityOptional()`, y su mensaje en `MainDashboardController`. `TerminationResult` ahora
  exige identidad completa.
- Se borran `ProcessEntry.pid()` y `fullPath()`, y `MemoryMetrics.workingSetBytes()` y
  `privateBytes()`. Las pruebas pasan a `identity().pid()`, `imagePath()` y las lecturas con
  estado (`workingSetReading()` y `privateBytesReading()`).
- Se borra el flujo heredado completo:
  - `TelemetrySnapshot` y `TelemetryPublisherPort`.
  - `HardwareSensorsPort.fetchCurrentTelemetry()`.
  - La sobrecarga `ThermalAlertEvaluator.evaluate(TelemetrySnapshot)`.
  - El segundo publicador de `SubmissionTelemetryPublisher`.
  - El parámetro que `PollSystemMetricsService` recibía para publicarlo.
- Pruebas:
  - Se elimina `TelemetrySnapshotCompatibilityTest`, porque probaba la conversión borrada.
  - En `ThermalAlertEvaluatorTest`, cinco pruebas pasan a `HardwareSnapshot`. Las otras dos ya
    estaban cubiertas por las parametrizadas de V2 (umbral exacto y sensor no válido).
  - Se elimina la prueba del método `@Deprecated`.

### Sin datos simulados en el instalador

- `installer/inno/mace.iss`: sin el acceso de MACE Preview.
- `packaging/package-windows.bat`:
  - Sin `--add-launcher`; se borra `preview-launcher.properties`.
  - Nuevo control: si la raíz de la app-image trae otro `.exe` además de `MACE.exe`, el
    empaquetado falla.
- `packaging/verify-runtime.ps1`: ya no acepta `MACE-Preview.cfg` como archivo no declarado.
- Pruebas manuales de la imagen (`packaging/tests`): se retiran el tipo `Preview` y los roles
  `PreviewOwner` y `SecondPreview`. `helper/FASE2-PENDIENTES.md` lo indica. La exclusión entre
  MACE y el modo simulado de desarrollo la sigue cubriendo `SingleInstanceProcessTest`.
- El modo simulado sigue disponible para desarrollo: `mvn javafx:run -Ppreview` y
  `app/scripts/run-source.ps1 -Preview`.

### Documentación

- `README.md`, `packaging/README.md`, `DEV4_HANDOFF.md`, `DEV4_PLAN.md` y la plantilla de bugs:
  sin `MACE-Preview.exe`.
- `CODE_SIGNING_POLICY.md`: se quita la fila de `MACE-Preview.exe` de los artefactos a firmar.
  **Para revisión de Daniel**, porque es su política.
- Web de Railway (`web/site/index.html`) y GitHub Pages (`docs/index.html`): «PawnIO y Preview»
  pasa a «PawnIO y datos simulados»: la versión instalada solo trae `MACE.exe`, y los datos
  simulados solo existen en desarrollo. **Para revisión de Daniel**. La web de Railway hay que
  volver a subirla después de integrar.

## Verificación

| Comprobación | Estado |
|---|---|
| `mvn test` local con JDK 25: 378 pruebas; las únicas 13 que fallan son de `NativeProductionPolicyTest`, que necesita la DLL de producción | VERIFICADO (mismo resultado esperado que antes del cambio) |
| No queda ninguna referencia a `TelemetrySnapshot`, `TelemetryPublisherPort` ni `fetchCurrentTelemetry` en `app/` | VERIFICADO |
| Sintaxis PowerShell 5.1 de los tres scripts de empaquetado tocados | VERIFICADO |
| Control «un único launcher» de `package-windows.bat`: pasa con solo `MACE.exe` y falla si aparece `MACE-Preview.exe` | VERIFICADO (lote de prueba local con el mismo bucle) |
| CI completo del PR #51 con la DLL de producción: 389 pruebas Java, 0 fallos, 1 omitida; los tres trabajos en verde | VERIFICADO (run 46558515129, commit 78aca63) |
| Construcción real de la app-image y de `MACE-Setup.exe` sin Preview | NO VERIFICADO: no se lanzó el flujo de entrega para no generar otro artefacto descargable (L09). El control nuevo hará fallar el empaquetado si apareciera un segundo launcher. |

## Ramas (punto «Ramas» del issue)

No se borró ninguna rama remota en este cambio: borrar ramas en GitHub requiere la confirmación
explícita del usuario.

- Ramas de ALI-SKAN ya integradas en `main` (0 commits fuera de `main`, ningún PR abierto):
  `ci/cd-lhm`, `ci/dotnet-build-server`, `ci/inno-version-fijada`, `docs/evidencia-hardware`,
  `feat/frontend-neon`, `feat/infra-ffm-bridge`, `feat/instalador-pawnio`, `feat/native-c`,
  `feat/web-railway`, `fix/ci-lhm`, `fix/ffm-probe-abi15`, `fix/lhm-test-c4127`,
  `fix/native-script-cmake`, `fix/test-publisher-flaky` y `merge/lhm-into-main`.
- Integradas pero de otros autores (las decide su autor o Daniel): `DanielDdeY-patch-1`,
  `LHM_implementado`, `ci/unify-build-and-test` y `feature/frontend-ui`.
- Con commits fuera de `main` (no se tocan):
  - `feat/java-backend`, `feat/dev2_Joel` y `feat/native-c+java-clean`.
  - `feat/cpu-thermometer` y `feat/ui-presentation-mvvm` (Yair).
  - `feat/pagina-descarga-v11`, del PR #41, que queda reemplazado por la web de Railway.
