package com.mace.linux.demo;

import com.mace.domain.model.LongMetricReading;
import com.mace.domain.model.MetricReading;
import com.mace.domain.model.MetricState;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import static java.lang.foreign.ValueLayout.*;

/** Read-only NVML calls. dlopen/dlsym load the installed driver; nothing is bundled. */
final class NvmlLibrary implements NvidiaTelemetry {
    private Arena libraryArena;
    private MemorySegment module = MemorySegment.NULL;
    private MethodHandle dlclose, shutdown, byPci, name, temperature, power, utilization, memory, fan;
    private boolean initialized;
    private MetricState initializationFailure = MetricState.NO_PROVIDER;

    static MetricState state(int result) {
        return switch (result) {
            case 0 -> MetricState.VALID;
            case 3, 13 -> MetricState.UNSUPPORTED;
            case 4 -> MetricState.ACCESS_DENIED;
            case 6 -> MetricState.NO_DEVICE;
            case 9, 12, 18 -> MetricState.NO_PROVIDER;
            case 15 -> MetricState.DEVICE_INACTIVE;
            default -> MetricState.READ_FAILED;
        };
    }

    private static Object call(MethodHandle function, Object... arguments) {
        try { return function.invokeWithArguments(arguments); }
        catch (Throwable error) { throw new IllegalStateException("No se pudo consultar NVML.", error); }
    }

    private static MethodHandle link(Linker linker, SymbolLookup lookup, String symbol, FunctionDescriptor descriptor) {
        return linker.downcallHandle(lookup.find(symbol).orElseThrow(), descriptor);
    }

    private boolean initialize() {
        if (initialized) return true;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).equals("linux")) return false;
        try {
            Linker linker = Linker.nativeLinker();
            libraryArena = Arena.ofShared();
            SymbolLookup loader = linker.defaultLookup();
            if (loader.find("dlopen").isEmpty()) loader = SymbolLookup.libraryLookup("libdl.so.2", libraryArena);
            MethodHandle dlopen = link(linker, loader, "dlopen", FunctionDescriptor.of(ADDRESS, ADDRESS, JAVA_INT));
            MethodHandle dlsym = link(linker, loader, "dlsym", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS));
            dlclose = link(linker, loader, "dlclose", FunctionDescriptor.of(JAVA_INT, ADDRESS));
            try (Arena strings = Arena.ofConfined()) {
                // Prefer absolute system paths, including the path declared for the demo laptop.
                String path = "libnvidia-ml.so.1";
                for (String candidate : new String[]{"/lib/x86_64-linux-gnu/libnvidia-ml.so.1",
                        "/usr/lib/x86_64-linux-gnu/libnvidia-ml.so.1", "/usr/lib64/libnvidia-ml.so.1"}) {
                    if (Files.isRegularFile(Path.of(candidate))) { path = candidate; break; }
                }
                module = (MemorySegment) call(dlopen, strings.allocateFrom(path), 2); // Linux RTLD_NOW | RTLD_LOCAL.
            }
            if (module.address() == 0) { close(); return false; }
            SymbolLookup nvml = symbol -> {
                try (Arena strings = Arena.ofConfined()) {
                    MemorySegment address = (MemorySegment) call(dlsym, module, strings.allocateFrom(symbol));
                    return address.address() == 0 ? java.util.Optional.empty() : java.util.Optional.of(address);
                }
            };
            MethodHandle init = link(linker, nvml, "nvmlInit_v2", FunctionDescriptor.of(JAVA_INT));
            shutdown = link(linker, nvml, "nvmlShutdown", FunctionDescriptor.of(JAVA_INT));
            byPci = link(linker, nvml, "nvmlDeviceGetHandleByPciBusId_v2", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            int result = (int) call(init);
            if (result != 0) { initializationFailure = state(result); close(); return false; }
            initialized = true;
            name = optional(linker, nvml, "nvmlDeviceGetName", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));
            temperature = optional(linker, nvml, "nvmlDeviceGetTemperature", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, ADDRESS));
            power = optional(linker, nvml, "nvmlDeviceGetPowerUsage", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            utilization = optional(linker, nvml, "nvmlDeviceGetUtilizationRates", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            memory = optional(linker, nvml, "nvmlDeviceGetMemoryInfo", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            fan = optional(linker, nvml, "nvmlDeviceGetFanSpeed", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            return true;
        } catch (RuntimeException | LinkageError error) {
            initializationFailure = MetricState.NO_PROVIDER;
            close();
            return false;
        }
    }

    private static MethodHandle optional(Linker linker, SymbolLookup lookup, String symbol, FunctionDescriptor descriptor) {
        return lookup.find(symbol).map(address -> linker.downcallHandle(address, descriptor)).orElse(null);
    }

    @Override public synchronized Sample read(String pciBusId) {
        if (!initialize()) return Sample.unavailable(initializationFailure);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment handle = arena.allocate(ADDRESS);
            int result = (int) call(byPci, arena.allocateFrom(pciBusId), handle);
            if (result != 0) return Sample.unavailable(state(result));
            MemorySegment device = handle.get(ADDRESS, 0);
            if (device.address() == 0) return Sample.unavailable(MetricState.READ_FAILED);
            String deviceName = "";
            if (name != null) {
                MemorySegment buffer = arena.allocate(128);
                if ((int) call(name, device, buffer, 128) == 0) deviceName = buffer.getString(0);
            }
            // Each query executes independently, including when utilization is NOT_SUPPORTED.
            MetricReading temp = scalar(temperature, device, arena, true, 1);
            MetricReading watts = scalar(power, device, arena, false, 1000);
            MetricReading usage = MetricReading.unavailable(MetricState.UNSUPPORTED);
            if (utilization != null) {
                MemorySegment values = arena.allocate(8, 4); // nvmlUtilization_t: uint gpu, memory.
                int code = (int) call(utilization, device, values);
                long gpu = Integer.toUnsignedLong(values.get(JAVA_INT, 0));
                usage = code == 0 && gpu <= 100 ? MetricReading.valid(gpu)
                        : MetricReading.unavailable(code == 0 ? MetricState.READ_FAILED : state(code));
            }
            MetricReading fanValue = scalar(fan, device, arena, false, 1);
            LongMetricReading fanPercent = fanValue.isValid() ? LongMetricReading.valid((long) fanValue.value())
                    : LongMetricReading.unavailable(fanValue.state());
            LongMetricReading used = LongMetricReading.unavailable(MetricState.UNSUPPORTED), total = used;
            if (memory != null) {
                MemorySegment info = arena.allocate(24, 8); // nvmlMemory_t v1: ulonglong total, free, used.
                int code = (int) call(memory, device, info);
                long capacity = info.get(JAVA_LONG, 0), free = info.get(JAVA_LONG, 8), allocated = info.get(JAVA_LONG, 16);
                if (code == 0 && capacity > 0 && free >= 0 && allocated >= 0 && free <= capacity && allocated <= capacity) {
                    total = LongMetricReading.valid(capacity); used = LongMetricReading.valid(allocated);
                } else {
                    MetricState failure = code == 0 ? MetricState.READ_FAILED : state(code);
                    total = LongMetricReading.unavailable(failure); used = total;
                }
            }
            return new Sample(deviceName, temp, watts, usage, fanPercent, used, total);
        } catch (RuntimeException error) { return Sample.unavailable(MetricState.READ_FAILED); }
    }

    private static MetricReading scalar(MethodHandle query, MemorySegment device, Arena arena, boolean temp, double divisor) {
        if (query == null) return MetricReading.unavailable(MetricState.UNSUPPORTED);
        MemorySegment value = arena.allocate(JAVA_INT);
        int result = temp ? (int) call(query, device, 0, value) : (int) call(query, device, value);
        return result == 0 ? MetricReading.valid(Integer.toUnsignedLong(value.get(JAVA_INT, 0)) / divisor)
                : MetricReading.unavailable(state(result));
    }

    @Override public synchronized void close() {
        try { if (initialized && shutdown != null) call(shutdown); }
        catch (RuntimeException ignored) { }
        finally {
            initialized = false;
            try { if (module.address() != 0 && dlclose != null) call(dlclose, module); }
            catch (RuntimeException ignored) { }
            finally {
                module = MemorySegment.NULL;
                if (libraryArena != null) { libraryArena.close(); libraryArena = null; }
            }
        }
    }
}
