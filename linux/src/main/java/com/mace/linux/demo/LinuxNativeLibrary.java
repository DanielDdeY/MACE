package com.mace.linux.demo;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import static java.lang.foreign.ValueLayout.*;

/** Library/context lifetime owner. Driver work is never performed by a poll call. */
final class LinuxNativeLibrary implements AutoCloseable {
    private static final Set<LinuxNativeLibrary> PENDING_CLOSE=ConcurrentHashMap.newKeySet();
    private final Arena libraryArena=Arena.ofShared();
    private final MethodHandle pollCpu, pollMemory, enumerate, pollGpu, requestStop, close;
    private MemorySegment context=MemorySegment.NULL;
    private boolean stopping;

    LinuxNativeLibrary(Path path) {
        try {
            if (!path.isAbsolute() || !Files.isRegularFile(path)) throw LinuxNativeCodec.failure();
            SymbolLookup symbols=SymbolLookup.libraryLookup(path.toRealPath(),libraryArena);
            MethodHandle abi=bind(symbols,"ML_GetAbiInfo",FunctionDescriptor.of(JAVA_INT,ADDRESS,JAVA_INT,ADDRESS));
            MethodHandle create=bind(symbols,"ML_Create",FunctionDescriptor.of(JAVA_INT,ADDRESS));
            pollCpu=bind(symbols,"ML_PollCpu",FunctionDescriptor.of(JAVA_INT,ADDRESS,ADDRESS,JAVA_INT));
            pollMemory=bind(symbols,"ML_PollMemory",FunctionDescriptor.of(JAVA_INT,ADDRESS,ADDRESS,JAVA_INT));
            enumerate=bind(symbols,"ML_EnumerateGpus",FunctionDescriptor.of(JAVA_INT,ADDRESS,ADDRESS,JAVA_INT,ADDRESS));
            pollGpu=bind(symbols,"ML_PollGpu",FunctionDescriptor.of(JAVA_INT,ADDRESS,ADDRESS,ADDRESS,JAVA_INT));
            requestStop=bind(symbols,"ML_RequestStop",FunctionDescriptor.of(JAVA_INT,ADDRESS));
            close=bind(symbols,"ML_Close",FunctionDescriptor.of(JAVA_INT,ADDRESS,JAVA_INT));
            try (Arena arena=Arena.ofConfined()) {
                MemorySegment info=arena.allocate(40,4), required=arena.allocate(JAVA_INT);
                if (invoke(abi,info,40,required)!=0 || required.get(JAVA_INT,0)!=40) throw LinuxNativeCodec.failure();
                LinuxNativeCodec.verify(info);
                MemorySegment pointer=arena.allocate(ADDRESS);
                if (invoke(create,pointer)!=0 || pointer.get(ADDRESS,0).address()==0) throw LinuxNativeCodec.failure();
                context=pointer.get(ADDRESS,0);
            }
        } catch (Exception | LinkageError error) {
            libraryArena.close();
            throw LinuxNativeCodec.failure(); // Do not expose loader paths or OS error text.
        }
    }

    static MethodHandle bind(SymbolLookup symbols, String name, FunctionDescriptor descriptor) {
        return Linker.nativeLinker().downcallHandle(symbols.find(name).orElseThrow(LinuxNativeCodec::failure),descriptor);
    }

    static int invoke(MethodHandle function, Object... args) {
        try { return (int)function.invokeWithArguments(args); }
        catch (Throwable error) { throw new IllegalStateException("No se pudo consultar el componente nativo Linux."); }
    }

    synchronized int cpu(MemorySegment out) { return stopping ? 4 : invoke(pollCpu,context,out,(int)out.byteSize()); }
    synchronized int memory(MemorySegment out) { return stopping ? 4 : invoke(pollMemory,context,out,(int)out.byteSize()); }
    synchronized int gpus(MemorySegment out, int count, MemorySegment required) {
        return stopping ? 4 : invoke(enumerate,context,out,count,required);
    }
    synchronized int gpu(MemorySegment pci, MemorySegment out) {
        return stopping ? 4 : invoke(pollGpu,context,pci,out,(int)out.byteSize());
    }

    synchronized boolean closed() { return context.address()==0; }

    @Override public synchronized void close() {
        if (context.address()==0) return;
        stopping=true;
        // Keep all symbols alive even if a native close call fails unexpectedly.
        PENDING_CLOSE.add(this);
        invoke(requestStop,context);
        int code=invoke(close,context,1000);
        if (code==0) {
            context=MemorySegment.NULL;
            libraryArena.close();
            PENDING_CLOSE.remove(this);
        } else {
            System.err.println("MACE Linux: cierre nativo pendiente; recursos conservados.");
        }
    }
}
