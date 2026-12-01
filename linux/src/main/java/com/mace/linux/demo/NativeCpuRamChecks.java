package com.mace.linux.demo;

import com.mace.domain.model.*;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.Locale;
import static java.lang.foreign.ValueLayout.*;

/** Explicit checks; fixture checks never access /proc or load the Linux product. */
public final class NativeCpuRamChecks {
    private NativeCpuRamChecks() { }
    private static void check(boolean value) { if (!value) throw new IllegalStateException("Fallo de comprobacion C/FFM Linux."); }

    public static void main(String[] args) {
        try {
            if (args.length==1 && args[0].equals("--codec")) codec();
            else if (args.length==2 && args[0].equals("--fixture")) fixture(Path.of(args[1]));
            else throw new IllegalArgumentException("Usa --codec o --fixture <ruta-absoluta>.");
        } catch (RuntimeException | LinkageError error) {
            System.err.println("FAIL native_cpu_ram_check=1 details=withheld"); System.exit(1);
        }
    }

    static void codec() {
        try (Arena arena=Arena.ofConfined()) {
            MemorySegment info=arena.allocate(40,4);
            int[] expected={40,1,1,64,24,24,80,48,168,344};
            for (int i=0;i<10;i++) info.set(JAVA_INT,i*4L,expected[i]);
            LinuxNativeCodec.verify(info);
            info.set(JAVA_INT,8,0);
            boolean oldRejected=false;
            try { LinuxNativeCodec.verify(info); } catch (IllegalStateException expectedFailure) { oldRejected=true; }
            check(oldRejected); info.set(JAVA_INT,8,1);
            MemorySegment cpu=arena.allocate(LinuxNativeCodec.CPU);
            cpu.set(JAVA_LONG,8,1); cpu.set(JAVA_INT,20,1);
            cpu.set(JAVA_INT,40,3); cpu.set(JAVA_INT,64,3);
            check(LinuxNativeCodec.cpu(cpu,10).usagePercent().isValid()); // legitimate zero
            cpu.set(JAVA_INT,16,999); cpu.set(JAVA_DOUBLE,0,77);
            check(LinuxNativeCodec.cpu(cpu,10).usagePercent().state()==MetricState.READ_FAILED);
            cpu.set(JAVA_INT,16,0); cpu.set(JAVA_DOUBLE,0,Double.NaN);
            check(!LinuxNativeCodec.cpu(cpu,10).usagePercent().isValid());
            cpu.set(JAVA_DOUBLE,0,101); check(!LinuxNativeCodec.cpu(cpu,10).usagePercent().isValid());
            cpu.set(JAVA_DOUBLE,0,50); cpu.set(JAVA_LONG,8,0);
            check(!LinuxNativeCodec.cpu(cpu,10).usagePercent().isValid());
            MemorySegment memory=arena.allocate(LinuxNativeCodec.MEMORY);
            memory.set(JAVA_LONG,8,1); memory.set(JAVA_INT,20,1);
            memory.set(JAVA_LONG,32,1); memory.set(JAVA_INT,44,1);
            memory.set(JAVA_LONG,0,100); memory.set(JAVA_LONG,24,101);
            check(!LinuxNativeCodec.memory(memory,10).totalBytes().isValid());
            memory.set(JAVA_LONG,24,0); check(LinuxNativeCodec.memory(memory,10).availableBytes().isValid());
            memory.set(JAVA_LONG,0,-1); check(!LinuxNativeCodec.memory(memory,10).totalBytes().isValid());
            MemorySegment gpu=arena.allocate(LinuxNativeCodec.GPU);
            gpu.setString(0,"0000:04:00.0"); gpu.set(JAVA_INT,160,0x10de); gpu.set(JAVA_INT,164,0x1299);
            for (long offset:new long[]{176,200,224,248,272,296,320}) gpu.set(JAVA_INT,offset+16,3);
            gpu.set(JAVA_DOUBLE,176,43); gpu.set(JAVA_LONG,184,100); gpu.set(JAVA_INT,192,0); gpu.set(JAVA_INT,196,4);
            for (long offset:new long[]{296,320}) {
                gpu.set(JAVA_LONG,offset+8,100); gpu.set(JAVA_INT,offset+16,0); gpu.set(JAVA_INT,offset+20,4);
            }
            gpu.set(JAVA_LONG,320,2004*1024*1024L);
            GpuAdapter adapter=fixtureAdapter();
            check(LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).temperatureCelsius().value()==43);
            gpu.set(JAVA_LONG,280,100); gpu.set(JAVA_INT,288,0); gpu.set(JAVA_INT,292,4);
            check(LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).fanRpm().isValid());
            gpu.set(JAVA_INT,240,999);
            check(LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).usagePercent().state()==MetricState.READ_FAILED);
            gpu.set(JAVA_LONG,296,2004*1024*1024L+1);
            check(!LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).videoMemoryTotalBytes().isValid());
            gpu.set(JAVA_LONG,296,0); gpu.set(JAVA_LONG,208,100); gpu.set(JAVA_INT,216,0); gpu.set(JAVA_INT,220,4);
            check(!LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).powerWatts().isValid());
            gpu.set(JAVA_INT,172,1);
            check(!LinuxNativeCodec.gpu(gpu,adapter,"0000:04:00.0",1).temperatureCelsius().isValid());
            gpu.set(JAVA_INT,172,0);
            check(!LinuxNativeCodec.gpu(gpu,adapter,"0000:05:00.0",1).temperatureCelsius().isValid());
        }
        System.out.println("PASS native_codec_cases=17 simulated=1 hardware_tested=0");
    }

    static void fixture(Path path) {
        if (!path.isAbsolute()) throw LinuxNativeCodec.failure();
        try (Arena control=Arena.ofConfined()) {
            SymbolLookup symbols=SymbolLookup.libraryLookup(path,control);
            MethodHandle scenario=LinuxNativeLibrary.bind(symbols,"ML_TestSetCase",FunctionDescriptor.ofVoid(JAVA_INT));
            setCase(scenario,0);
            try (LinuxNativeLibrary library=new LinuxNativeLibrary(path); Arena arena=Arena.ofConfined()) {
                MemorySegment cpu=arena.allocate(LinuxNativeCodec.CPU), memory=arena.allocate(LinuxNativeCodec.MEMORY);
                check(library.cpu(cpu)==0 && library.memory(memory)==0);
                check(LinuxNativeCodec.cpu(cpu,1).usagePercent().value()==50);
                check(LinuxNativeCodec.memory(memory,1).totalBytes().value()==8192);
                setCase(scenario,1); check(library.cpu(cpu)==0);
                check(LinuxNativeCodec.cpu(cpu,1).usagePercent().state()==MetricState.READ_FAILED);
                setCase(scenario,2); check(library.cpu(cpu)==0);
                check(!LinuxNativeCodec.cpu(cpu,1).usagePercent().isValid());
                setCase(scenario,4); check(library.memory(memory)==0);
                check(!LinuxNativeCodec.memory(memory,1).totalBytes().isValid());
                setCase(scenario,5); check(library.cpu(cpu)==3);
                setCase(scenario,6); library.close(); check(!library.closed());
                setCase(scenario,0); library.close(); check(library.closed());
            }
            setCase(scenario,3);
            boolean rejected=false;
            try (LinuxNativeLibrary ignored=new LinuxNativeLibrary(path)) { /* must reject size mismatch */ }
            catch (IllegalStateException expected) { rejected=true; }
            check(rejected); setCase(scenario,0);
            setCase(scenario,10); rejected=false;
            try (LinuxNativeLibrary ignored=new LinuxNativeLibrary(path)) { /* old Linux capability rejected */ }
            catch (IllegalStateException expected) { rejected=true; }
            check(rejected); setCase(scenario,0);
            setCase(scenario,7);
            try (LinuxNativeLibrary library=new LinuxNativeLibrary(path); Arena arena=Arena.ofConfined()) {
                MemorySegment count=arena.allocate(JAVA_INT), descriptors=arena.allocate(168,8), gpu=arena.allocate(LinuxNativeCodec.GPU);
                check(library.gpus(MemorySegment.NULL,0,count)==2 && count.get(JAVA_INT,0)==1);
                check(library.gpus(descriptors,1,count)==0 && descriptors.get(JAVA_INT,160)==0x10de);
                MemorySegment pci=arena.allocateFrom("0000:04:00.0");
                check(library.gpu(pci,gpu)==0);
                GpuReading reading=LinuxNativeCodec.gpu(gpu,fixtureAdapter(),"0000:04:00.0",1);
                check(reading.temperatureCelsius().isValid() && reading.videoMemoryTotalBytes().value()==2004*1024*1024L
                        && reading.usagePercent().state()==MetricState.UNSUPPORTED);
                setCase(scenario,8); check(library.gpu(pci,gpu)==0);
                check(!LinuxNativeCodec.gpu(gpu,fixtureAdapter(),"0000:04:00.0",1).videoMemoryTotalBytes().isValid());
                setCase(scenario,9); check(library.gpu(pci,gpu)==0);
                check(!LinuxNativeCodec.gpu(gpu,fixtureAdapter(),"0000:04:00.0",1).temperatureCelsius().isValid());
            }
            setCase(scenario,0);
        }
        System.out.println("PASS native_ffi_cases=12 simulated=1 hardware_tested=0");
    }

    private static GpuAdapter fixtureAdapter() {
        return new GpuAdapter(new GpuAdapterId(1,0x4c4e5801),0x10de,0x1299,0,0,0,0,"NVIDIA fixture");
    }

    private static void setCase(MethodHandle handle, int value) {
        try { handle.invokeExact(value); }
        catch (Throwable error) { throw LinuxNativeCodec.failure(); }
    }

    private static String value(MetricReading reading) {
        return reading.state()+(reading.isValid() ? "="+String.format(Locale.ROOT,"%.2f",reading.value()) : "");
    }
    private static String value(LongMetricReading reading) {
        return reading.state()+(reading.isValid() ? "="+reading.value() : "");
    }

    static void real() throws InterruptedException {
        int valid=0, temperatures=0, nvidia=0;
        try (LinuxNativeSensorsAdapter sensors=new LinuxNativeSensorsAdapter()) {
            for (int i=0;i<6;i++) {
                if (i>0) Thread.sleep(1100);
                HardwareSnapshot nativeData=sensors.fetchHardwareSnapshot();
                System.out.println("NATIVE_SAMPLE n="+(i+1)+" cpu_usage="+value(nativeData.cpu().usagePercent())
                        +" cpu_C="+value(nativeData.cpu().temperatureCelsius())+" cpu_W="+value(nativeData.cpu().powerWatts())
                        +" ram_total="+value(nativeData.memory().totalBytes())+" ram_available="+value(nativeData.memory().availableBytes()));
                for (GpuReading gpu:nativeData.gpus()) {
                    System.out.println("NATIVE_GPU index="+gpu.adapter().adapterIndex()+" vendor="+gpu.adapter().vendor()
                            +" temp_C="+value(gpu.temperatureCelsius())+" usage="+value(gpu.usagePercent())
                            +" watts="+value(gpu.powerWatts())+" fan_percent="+value(gpu.fanPercent())
                            +" fan_rpm="+value(gpu.fanRpm())+" vram_used="+value(gpu.videoMemoryUsedBytes())
                            +" vram_total="+value(gpu.videoMemoryTotalBytes()));
                }
                valid=nativeData.cpu().usagePercent().isValid() && nativeData.memory().totalBytes().isValid()
                        && nativeData.memory().availableBytes().isValid() ? valid+1 : 0;
                temperatures=nativeData.cpu().temperatureCelsius().isValid() ? temperatures+1 : 0;
                nvidia=nativeData.gpus().stream().anyMatch(gpu -> gpu.adapter().vendorId()==0x10de
                        && gpu.temperatureCelsius().isValid() && gpu.videoMemoryTotalBytes().isValid()) ? nvidia+1 : 0;
            }
        }
        check(valid>=2);
        if (Boolean.getBoolean("mace.linux.requireCpuTemperature")) check(temperatures>=2);
        if (Boolean.getBoolean("mace.linux.requireNvidia")) check(nvidia>=2);
        System.out.println("PASS native_sensors_real=1 cpu_ram_valid_samples="+valid+" cpu_temp_valid_samples="+temperatures
                +" nvidia_temp_vram_valid_samples="+nvidia+" cpu_power_required=0 gpu_usage_fan_required=0 gui_tested=0");
    }
}
