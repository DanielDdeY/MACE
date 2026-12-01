package com.mace.linux.demo;

import com.mace.domain.model.LongMetricReading;
import com.mace.domain.model.MetricReading;
import com.mace.domain.model.MetricState;

/** Independent availability per NVML metric, also injectable for hardware-free checks. */
interface NvidiaTelemetry extends AutoCloseable {
    record Sample(String name, MetricReading temperature, MetricReading power, MetricReading usage,
                  LongMetricReading fanPercent, LongMetricReading used, LongMetricReading total) {
        static Sample unavailable(MetricState state) {
            var decimal = MetricReading.unavailable(state);
            var integer = LongMetricReading.unavailable(state);
            return new Sample("", decimal, decimal, decimal, integer, integer, integer);
        }
    }

    Sample read(String pciBusId);
    @Override default void close() { }
}
