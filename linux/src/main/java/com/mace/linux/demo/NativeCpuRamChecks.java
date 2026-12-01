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
            int[] expected={40,1,0,64,24,24,80,48,168,344};
            for (int i=0;i<10;i++) info.set(JAVA_INT,i*4L,expected[i]);
            LinuxNativeCodec.verify(info);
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
        }
        System.out.println("PASS native_codec_cases=9 simulated=1 hardware_tested=0");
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
        }
        System.out.println("PASS native_ffi_cases=8 simulated=1 hardware_tested=0");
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
        LinuxCpuMemory javaReference=new LinuxCpuMemory(Path.of("/proc"),Path.of("/sys"));
        int validPairs=0;
        try (LinuxNativeSensorsAdapter sensors=new LinuxNativeSensorsAdapter()) {
            for (int i=0;i<6;i++) {
                if (i>0) Thread.sleep(1100);
                HardwareSnapshot nativeData=sensors.fetchHardwareSnapshot();
                long now=System.nanoTime();
                CpuReading javaCpu=javaReference.cpu(now);
                SystemMemoryReading javaMemory=javaReference.memory(now);
                System.out.println("NATIVE_COMPARE sample="+(i+1)+" cpu_c="+value(nativeData.cpu().usagePercent())
                        +" cpu_java="+value(javaCpu.usagePercent())+" total_c="+value(nativeData.memory().totalBytes())
                        +" total_java="+value(javaMemory.totalBytes())+" available_c="+value(nativeData.memory().availableBytes())
                        +" available_java="+value(javaMemory.availableBytes()));
                if (nativeData.cpu().usagePercent().isValid() && javaCpu.usagePercent().isValid()
                        && nativeData.memory().totalBytes().isValid() && javaMemory.totalBytes().isValid()
                        && nativeData.memory().availableBytes().isValid() && javaMemory.availableBytes().isValid()) {
                    check(nativeData.memory().totalBytes().value()==javaMemory.totalBytes().value());
                    validPairs++;
                }
            }
        }
        check(validPairs>=2);
        System.out.println("PASS native_cpu_ram_real=1 valid_pairs="+validPairs
                +" comparison=contract_and_total_capacity timing_equivalence_asserted=0 gpu_sensors_tested=0 gui_tested=0");
    }
}
