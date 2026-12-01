package com.mace.linux.demo;

import com.mace.domain.model.*;
import java.lang.foreign.*;
import java.nio.charset.StandardCharsets;
import static java.lang.foreign.ValueLayout.*;

/** Linux ABI 1.1 minimum. Never depends on Windows NativeLayouts or enum ordinals. */
final class LinuxNativeCodec {
    static final MemoryLayout METRIC = MemoryLayout.structLayout(JAVA_DOUBLE, JAVA_LONG, JAVA_INT, JAVA_INT);
    static final MemoryLayout LONG_METRIC = MemoryLayout.structLayout(JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_INT);
    static final MemoryLayout CPU = MemoryLayout.structLayout(METRIC, METRIC, METRIC, JAVA_INT, JAVA_INT);
    static final MemoryLayout MEMORY = MemoryLayout.structLayout(LONG_METRIC, LONG_METRIC);
    static final MemoryLayout DESCRIPTOR = MemoryLayout.structLayout(MemoryLayout.sequenceLayout(32,JAVA_BYTE),
            MemoryLayout.sequenceLayout(128,JAVA_BYTE), JAVA_INT, JAVA_INT);
    static final MemoryLayout GPU = MemoryLayout.structLayout(DESCRIPTOR, JAVA_INT, JAVA_INT,
            METRIC, METRIC, METRIC, LONG_METRIC, LONG_METRIC, LONG_METRIC, LONG_METRIC);
    static final MemoryLayout ABI = MemoryLayout.sequenceLayout(10,JAVA_INT);

    private LinuxNativeCodec() { }

    static void verify(MemorySegment info) {
        int[] expected = {40,1,1,64,24,24,80,48,168,344};
        for (int i=0;i<expected.length;i++) {
            if (i==2) { if (Integer.compareUnsigned(info.get(JAVA_INT,i*4L),1)<0) throw failure(); }
            else if (info.get(JAVA_INT,i*4L)!=expected[i]) throw failure();
        }
        if (METRIC.byteSize()!=24 || LONG_METRIC.byteSize()!=24 || CPU.byteSize()!=80
                || MEMORY.byteSize()!=48 || DESCRIPTOR.byteSize()!=168 || GPU.byteSize()!=344) throw failure();
    }

    static IllegalStateException failure() { return new IllegalStateException("No se pudo verificar el componente nativo Linux."); }

    static MetricState state(int code) {
        return switch(code) {
            case 0 -> MetricState.VALID;
            case 1 -> MetricState.NO_DEVICE;
            case 2 -> MetricState.NO_PROVIDER;
            case 3 -> MetricState.UNSUPPORTED;
            case 4 -> MetricState.ACCESS_DENIED;
            case 5 -> MetricState.WARMING_UP;
            case 6 -> MetricState.READ_FAILED;
            case 7 -> MetricState.DEVICE_INACTIVE;
            case 8 -> MetricState.NOT_INITIALIZED;
            default -> MetricState.READ_FAILED;
        };
    }

    static MetricState operation(int code) {
        return code==4 ? MetricState.NOT_INITIALIZED : MetricState.READ_FAILED;
    }

    static MetricReading decimal(MemorySegment data, long offset, double maximum) {
        MetricState state=state(data.get(JAVA_INT,offset+16));
        if (!state.isValid()) return MetricReading.unavailable(state);
        double value=data.get(JAVA_DOUBLE,offset);
        int source=data.get(JAVA_INT,offset+20);
        if (!Double.isFinite(value) || value<0 || value>maximum || source<1 || source>4
                || data.get(JAVA_LONG,offset+8)<=0) return MetricReading.unavailable(MetricState.READ_FAILED);
        return MetricReading.valid(value);
    }

    static LongMetricReading integer(MemorySegment data, long offset) {
        MetricState state=state(data.get(JAVA_INT,offset+16));
        if (!state.isValid()) return LongMetricReading.unavailable(state);
        long value=data.get(JAVA_LONG,offset);
        int source=data.get(JAVA_INT,offset+20);
        if (value<0 || source<1 || source>4 || data.get(JAVA_LONG,offset+8)<=0)
            return LongMetricReading.unavailable(MetricState.READ_FAILED);
        return LongMetricReading.valid(value);
    }

    static CpuReading cpu(MemorySegment data, long now) {
        CpuVendor vendor=switch(data.get(JAVA_INT,72)) {
            case 1 -> CpuVendor.INTEL; case 2 -> CpuVendor.AMD; default -> CpuVendor.UNKNOWN;
        };
        PowerScope scope=switch(data.get(JAVA_INT,76)) {
            case 1 -> PowerScope.CPU_PACKAGE; case 2 -> PowerScope.GPU_BOARD;
            case 3 -> PowerScope.GPU_CHIP; default -> PowerScope.UNKNOWN;
        };
        MetricReading power=decimal(data,48,Double.MAX_VALUE);
        if (scope==PowerScope.UNKNOWN && power.isValid()) power=MetricReading.unavailable(MetricState.READ_FAILED);
        return new CpuReading(vendor,SensorProvider.NONE,scope,decimal(data,24,200),power,decimal(data,0,100),now);
    }

    static SystemMemoryReading memory(MemorySegment data, long now) {
        LongMetricReading total=integer(data,0), available=integer(data,24);
        if (total.isValid() && (total.value()==0 || (available.isValid() && available.value()>total.value())))
            return SystemMemoryReading.unavailable(MetricState.READ_FAILED,now);
        return new SystemMemoryReading(total,available,now);
    }

    static String text(MemorySegment source,long offset,int capacity) {
        byte[] bytes=source.asSlice(offset,capacity).toArray(JAVA_BYTE);
        int end=0;
        while (end<capacity && bytes[end]!=0) end++;
        if (end==capacity) throw failure();
        return new String(bytes,0,end,StandardCharsets.UTF_8);
    }

    static GpuReading gpu(MemorySegment data,GpuAdapter adapter,String pci,long now) {
        if (!text(data,0,32).equals(pci) || data.get(JAVA_INT,160)!=adapter.vendorId()
                || data.get(JAVA_INT,164)!=adapter.deviceId() || data.get(JAVA_INT,172)!=0)
            return GpuReading.unavailable(adapter,MetricState.READ_FAILED,now);
        PowerScope scope=switch(data.get(JAVA_INT,168)) {
            case 2 -> PowerScope.GPU_BOARD; case 3 -> PowerScope.GPU_CHIP; default -> PowerScope.UNKNOWN;
        };
        MetricReading power=decimal(data,200,Double.MAX_VALUE);
        if (scope==PowerScope.UNKNOWN && power.isValid()) power=MetricReading.unavailable(MetricState.READ_FAILED);
        LongMetricReading used=integer(data,296), total=integer(data,320);
        if (total.isValid() && (total.value()==0 || (used.isValid() && used.value()>total.value()))) {
            total=LongMetricReading.unavailable(MetricState.READ_FAILED);
            used=LongMetricReading.unavailable(MetricState.READ_FAILED);
        }
        return new GpuReading(adapter,adapter.vendorId()==0x10de ? SensorProvider.NVIDIA_NVML : SensorProvider.NONE,
                scope,decimal(data,176,200),power,decimal(data,224,100),integer(data,272),integer(data,248),used,total,now);
    }
}
