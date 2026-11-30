package com.mace.domain.model;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Gráficas integradas que están en el mismo chip que la CPU y no tienen sensor de temperatura
 * propio. En ellas, la temperatura de la CPU (Tctl/Tdie en AMD) es la del chip completo, gráfica
 * incluida.
 *
 * <p>Solo se incluyen modelos confirmados por su ID PCI: uno que no esté en la lista sigue
 * mostrando N/D. El fabricante no basta, porque un Ryzen puede llevar una Radeon dedicada con su
 * propio chip y su propio sensor.</p>
 */
public final class SharedDieGpus {

    /**
     * AMD Renoir (Ryzen 4000 para portátiles): {@code DEV_1636} confirmado en un Ryzen 3 4300U,
     * helper/FASE3-TEMPERATURA-CHIP-GPU-INTEGRADA.md.
     */
    private static final Set<Integer> AMD_DEVICE_IDS = Set.of(0x1636);

    private SharedDieGpus() {
    }

    /** @return {@code true} si la GPU es una integrada confirmada en el mismo chip que esta CPU */
    public static boolean sharesDieWithCpu(GpuAdapter gpu, CpuVendor cpuVendor) {
        Objects.requireNonNull(gpu, "gpu no puede ser null");
        Objects.requireNonNull(cpuVendor, "cpuVendor no puede ser null");
        return cpuVendor == CpuVendor.AMD && gpu.vendor() == GpuVendor.AMD
                && AMD_DEVICE_IDS.contains(gpu.deviceId());
    }

    /**
     * Temperatura del chip para mostrar en la GPU. Solo existe si la GPU no tiene sensor
     * ({@link MetricState#UNSUPPORTED}), comparte chip con la CPU y la temperatura de la CPU es
     * válida. Es solo para la vista: alertas, caja negra e historial usan la lectura de la GPU.
     */
    public static Optional<MetricReading> chipTemperature(GpuReading gpu, CpuReading cpu) {
        Objects.requireNonNull(gpu, "gpu no puede ser null");
        Objects.requireNonNull(cpu, "cpu no puede ser null");
        if (gpu.temperatureCelsius().state() != MetricState.UNSUPPORTED
                || !cpu.temperatureCelsius().isValid()
                || !sharesDieWithCpu(gpu.adapter(), cpu.vendor())) {
            return Optional.empty();
        }
        return Optional.of(cpu.temperatureCelsius());
    }
}
