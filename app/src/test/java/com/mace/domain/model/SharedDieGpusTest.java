package com.mace.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedDieGpusTest {

    private static final int RENOIR = 0x1636;
    private static final int RX_5500_XT = 0x7340;

    @Test
    void radeonIntegradaDeRenoirMuestraLaTemperaturaDelChip() {
        CpuReading cpu = cpu(CpuVendor.AMD, MetricReading.valid(47.4));
        GpuReading apu = gpu(RENOIR, MetricReading.unavailable(MetricState.UNSUPPORTED));
        assertTrue(SharedDieGpus.sharesDieWithCpu(apu.adapter(), CpuVendor.AMD));
        assertEquals(47.4, SharedDieGpus.chipTemperature(apu, cpu).orElseThrow().value());
    }

    @Test
    void radeonDedicadaEnUnRyzenTieneSuPropioChip() {
        CpuReading cpu = cpu(CpuVendor.AMD, MetricReading.valid(47.4));
        GpuReading dedicated = gpu(RX_5500_XT, MetricReading.unavailable(MetricState.UNSUPPORTED));
        assertFalse(SharedDieGpus.sharesDieWithCpu(dedicated.adapter(), CpuVendor.AMD));
        assertTrue(SharedDieGpus.chipTemperature(dedicated, cpu).isEmpty());
    }

    @Test
    void sinCpuAmdNoHayChipCompartido() {
        CpuReading intel = cpu(CpuVendor.INTEL, MetricReading.valid(50));
        assertTrue(SharedDieGpus.chipTemperature(
                gpu(RENOIR, MetricReading.unavailable(MetricState.UNSUPPORTED)), intel).isEmpty());
    }

    @Test
    void soloSustituyeLaAusenciaDeSensorYNuncaInventaUnValor() {
        CpuReading cpu = cpu(CpuVendor.AMD, MetricReading.valid(47.4));
        assertTrue(SharedDieGpus.chipTemperature(gpu(RENOIR, MetricReading.valid(52)), cpu).isEmpty());
        assertTrue(SharedDieGpus.chipTemperature(
                gpu(RENOIR, MetricReading.unavailable(MetricState.HELPER_RETRYING)), cpu).isEmpty());
        CpuReading withoutTemperature = cpu(CpuVendor.AMD, MetricReading.unavailable(MetricState.PAWNIO_MISSING));
        assertTrue(SharedDieGpus.chipTemperature(
                gpu(RENOIR, MetricReading.unavailable(MetricState.UNSUPPORTED)), withoutTemperature).isEmpty());
    }

    static CpuReading cpu(CpuVendor vendor, MetricReading temperature) {
        return new CpuReading(vendor, SensorProvider.LHM, PowerScope.CPU_PACKAGE, temperature,
                MetricReading.valid(2.8), MetricReading.valid(41.2), 1L);
    }

    static GpuReading gpu(int deviceId, MetricReading temperature) {
        GpuAdapter adapter = new GpuAdapter(new GpuAdapterId(deviceId, 0), 0x1002, deviceId, 0, 0, 0, 0,
                "AMD Radeon(TM) Graphics");
        MetricReading unsupported = MetricReading.unavailable(MetricState.UNSUPPORTED);
        LongMetricReading noFan = LongMetricReading.unavailable(MetricState.UNSUPPORTED);
        return new GpuReading(adapter, SensorProvider.LHM, PowerScope.UNKNOWN, temperature, unsupported,
                MetricReading.valid(6), noFan, noFan, LongMetricReading.valid(358L << 20),
                LongMetricReading.valid(512L << 20), 1L);
    }
}
