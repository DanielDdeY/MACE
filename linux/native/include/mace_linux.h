#ifndef MACE_LINUX_H
#define MACE_LINUX_H

#include <stddef.h>
#include <stdint.h>

#if defined(_WIN32) && defined(ML_ABI_FIXTURE)
#define ML_API __declspec(dllexport)
#elif defined(__GNUC__) && defined(__linux__)
#define ML_API __attribute__((visibility("default")))
#else
#define ML_API
#endif

/* Independent Linux ABI. Never include or renumber the Windows ABI here. */
#define ML_ABI_MAJOR 1u
#define ML_ABI_MINOR 1u /* hwmon/RAPL/NVML capability; record layouts unchanged */
#define ML_STALE_NS UINT64_C(3000000000)
#define ML_BASELINE_GAP_NS UINT64_C(5000000000)

enum { ML_OK=0, ML_INVALID_ARGUMENT=1, ML_BUFFER_TOO_SMALL=2, ML_BUSY=3,
       ML_NOT_INITIALIZED=4, ML_INTERNAL_ERROR=5 };
enum { ML_VALID=0, ML_NO_DEVICE=1, ML_NO_PROVIDER=2, ML_UNSUPPORTED=3,
       ML_ACCESS_DENIED=4, ML_WARMING_UP=5, ML_READ_FAILED=6,
       ML_DEVICE_INACTIVE=7, ML_METRIC_NOT_INITIALIZED=8 };
enum { ML_SOURCE_NONE=0, ML_SOURCE_PROC=1, ML_SOURCE_HWMON=2,
       ML_SOURCE_RAPL=3, ML_SOURCE_NVML=4 };
enum { ML_VENDOR_UNKNOWN=0, ML_VENDOR_INTEL=1, ML_VENDOR_AMD=2 };
enum { ML_POWER_UNKNOWN=0, ML_POWER_CPU_PACKAGE=1, ML_POWER_GPU_BOARD=2, ML_POWER_GPU_CHIP=3 };

typedef struct { double value; uint64_t sample_boottime_ns; uint32_t state, source; } ML_Metric;
typedef struct { uint64_t value, sample_boottime_ns; uint32_t state, source; } ML_LongMetric;
typedef struct { ML_Metric usage, temperature, power; uint32_t vendor, power_scope; } ML_Cpu;
typedef struct { ML_LongMetric total, available; } ML_Memory;
typedef struct { char pci[32], name[128]; uint32_t vendor_id, device_id; } ML_GpuDescriptor;
typedef struct {
    ML_GpuDescriptor adapter;
    uint32_t power_scope, reserved;
    ML_Metric temperature, power, usage;
    ML_LongMetric fan_percent, fan_rpm, memory_used, memory_total;
} ML_Gpu;
typedef struct {
    uint32_t struct_size, major, minor, pointer_bits;
    uint32_t metric_size, long_metric_size, cpu_size, memory_size, gpu_descriptor_size, gpu_size;
} ML_AbiInfo;
typedef struct ML_Context ML_Context;

_Static_assert(sizeof(void*)==8, "Linux ABI requires 64-bit pointers");
_Static_assert(sizeof(ML_AbiInfo)==40, "AbiInfo layout");
_Static_assert(sizeof(ML_Metric)==24 && sizeof(ML_LongMetric)==24, "Metric layout");
_Static_assert(offsetof(ML_Metric,sample_boottime_ns)==8 && offsetof(ML_Metric,state)==16
               && offsetof(ML_Metric,source)==20, "Metric offsets");
_Static_assert(offsetof(ML_LongMetric,sample_boottime_ns)==8 && offsetof(ML_LongMetric,state)==16
               && offsetof(ML_LongMetric,source)==20, "LongMetric offsets");
_Static_assert(sizeof(ML_Cpu)==80 && offsetof(ML_Cpu,temperature)==24
               && offsetof(ML_Cpu,power)==48 && offsetof(ML_Cpu,vendor)==72
               && offsetof(ML_Cpu,power_scope)==76, "CPU layout");
_Static_assert(sizeof(ML_Memory)==48 && offsetof(ML_Memory,available)==24, "Memory layout");
_Static_assert(sizeof(ML_GpuDescriptor)==168 && offsetof(ML_GpuDescriptor,name)==32
               && offsetof(ML_GpuDescriptor,vendor_id)==160
               && offsetof(ML_GpuDescriptor,device_id)==164, "GPU descriptor layout");
_Static_assert(sizeof(ML_Gpu)==344 && offsetof(ML_Gpu,power_scope)==168
               && offsetof(ML_Gpu,reserved)==172 && offsetof(ML_Gpu,temperature)==176
               && offsetof(ML_Gpu,power)==200 && offsetof(ML_Gpu,usage)==224
               && offsetof(ML_Gpu,fan_percent)==248 && offsetof(ML_Gpu,fan_rpm)==272
               && offsetof(ML_Gpu,memory_used)==296 && offsetof(ML_Gpu,memory_total)==320, "GPU layout");

ML_API int32_t ML_GetAbiInfo(ML_AbiInfo*, uint32_t capacity_bytes, uint32_t* required_bytes);
ML_API int32_t ML_Create(ML_Context**);
ML_API int32_t ML_PollCpu(ML_Context*, ML_Cpu*, uint32_t capacity_bytes);
ML_API int32_t ML_PollMemory(ML_Context*, ML_Memory*, uint32_t capacity_bytes);
ML_API int32_t ML_EnumerateGpus(ML_Context*, ML_GpuDescriptor*, uint32_t capacity_entries, uint32_t* count);
ML_API int32_t ML_PollGpu(ML_Context*, const char* pci, ML_Gpu*, uint32_t capacity_bytes);
ML_API int32_t ML_RequestStop(ML_Context*);
/* On BUSY ownership remains with caller. Serialize poll/close; do not unload. */
ML_API int32_t ML_Close(ML_Context*, uint32_t timeout_ms);

#endif
