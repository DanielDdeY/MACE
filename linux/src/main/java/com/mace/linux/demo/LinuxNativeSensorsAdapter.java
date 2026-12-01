package com.mace.linux.demo;

import com.mace.domain.model.*;
import com.mace.domain.port.out.HardwareSensorsPort;
import java.lang.foreign.*;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import static java.lang.foreign.ValueLayout.*;

/** Real Linux hardware comes exclusively from C. No Java sensor fallback. */
final class LinuxNativeSensorsAdapter implements HardwareSensorsPort, AutoCloseable {
    private final LinuxNativeLibrary library;
    private final Map<String,GpuAdapterId> identities=new HashMap<>();
    private List<GpuAdapter> adapters=List.of();
    private boolean closed;

    LinuxNativeSensorsAdapter() {
        if (!System.getProperty("os.name","").equalsIgnoreCase("linux")) throw LinuxNativeCodec.failure();
        String path=System.getProperty("mace.linux.native.lib","");
        if (path.isBlank()) throw LinuxNativeCodec.failure();
        try { library=new LinuxNativeLibrary(Path.of(path)); }
        catch (RuntimeException error) { throw LinuxNativeCodec.failure(); }
    }

    private List<GpuReading> gpus(Arena arena, long now) {
        MemorySegment count=arena.allocate(JAVA_INT);
        int code=library.gpus(MemorySegment.NULL,0,count);
        int required=count.get(JAVA_INT,0);
        if ((code!=0 && code!=2) || required<0 || required>64) return unavailableGpus(now);
        if (required==0) { adapters=List.of(); return List.of(); }
        MemorySegment buffer=arena.allocate(Math.multiplyExact(168L,required),8);
        code=library.gpus(buffer,required,count);
        int received=count.get(JAVA_INT,0);
        if (code!=0 || received<0 || received>required) return unavailableGpus(now);
        List<GpuReading> readings=new ArrayList<>();
        List<GpuAdapter> found=new ArrayList<>();
        for (int i=0;i<received;i++) {
            MemorySegment record=buffer.asSlice(i*168L,168);
            String pci=LinuxNativeCodec.text(record,0,32);
            if (!pci.matches("(?:[0-9a-f]{4}|[0-9a-f]{8}):[0-9a-f]{2}:[0-9a-f]{2}\\.[0-7]")) throw LinuxNativeCodec.failure();
            GpuAdapterId id=identities.computeIfAbsent(pci,key -> new GpuAdapterId(identities.size()+1,0x4c4e5801));
            GpuAdapter adapter=new GpuAdapter(id,record.get(JAVA_INT,160),record.get(JAVA_INT,164),0,0,0,i,LinuxNativeCodec.text(record,32,128));
            found.add(adapter);
            MemorySegment gpu=arena.allocate(LinuxNativeCodec.GPU);
            int gpuCode=library.gpu(arena.allocateFrom(pci),gpu);
            readings.add(gpuCode==0 ? LinuxNativeCodec.gpu(gpu,adapter,pci,now)
                    : GpuReading.unavailable(adapter,LinuxNativeCodec.operation(gpuCode),now));
        }
        adapters=List.copyOf(found); return readings;
    }

    private List<GpuReading> unavailableGpus(long now) {
        return adapters.stream().map(adapter -> GpuReading.unavailable(adapter,MetricState.READ_FAILED,now)).toList();
    }

    @Override public synchronized HardwareSnapshot fetchHardwareSnapshot() {
        if (closed) throw new IllegalStateException("Sensores nativos Linux cerrados.");
        long now=System.nanoTime();
        try (Arena arena=Arena.ofConfined()) {
            MemorySegment cpu=arena.allocate(LinuxNativeCodec.CPU), memory=arena.allocate(LinuxNativeCodec.MEMORY);
            int cpuCode=library.cpu(cpu), memoryCode=library.memory(memory);
            CpuReading cpuReading=cpuCode==0 ? LinuxNativeCodec.cpu(cpu,now) : CpuReading.unavailable(LinuxNativeCodec.operation(cpuCode),now);
            SystemMemoryReading memoryReading=memoryCode==0 ? LinuxNativeCodec.memory(memory,now)
                    : SystemMemoryReading.unavailable(LinuxNativeCodec.operation(memoryCode),now);
            return new HardwareSnapshot(Instant.now(),cpuReading,gpus(arena,now),memoryReading);
        }
    }

    @Override public synchronized List<GpuAdapter> listGpuAdapters() { return adapters; }
    @Override public synchronized void close() { closed=true; library.close(); }
}
