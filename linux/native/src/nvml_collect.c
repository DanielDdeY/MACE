#include "nvml_provider.h"
#include <string.h>

uint32_t ml_nvml_state(int code) {
    switch(code) {
        case 0: return ML_VALID;
        case 3: case 13: return ML_UNSUPPORTED;
        case 4: return ML_ACCESS_DENIED;
        case 6: return ML_NO_DEVICE;
        case 9: case 12: case 18: return ML_NO_PROVIDER;
        case 15: return ML_DEVICE_INACTIVE;
        default: return ML_READ_FAILED;
    }
}
static void failed_gpu(const ml_sensor_io* io,ML_Gpu* gpu,uint32_t state) {
    ML_GpuDescriptor adapter=gpu->adapter;
    ml_gpu_empty(gpu,&adapter,state,io->now(io->user));
    gpu->temperature.source=gpu->power.source=gpu->usage.source=ML_SOURCE_NVML;
    gpu->fan_percent.source=gpu->memory_used.source=gpu->memory_total.source=ML_SOURCE_NVML;
}
void ml_nvml_collect(const ml_nvml_api* api,const ml_sensor_io* io,ML_Gpu* gpu) {
    if (!api->ready || !api->by_pci) { failed_gpu(io,gpu,api->failure ? api->failure : ML_NO_PROVIDER); return; }
    void* device=NULL;
    int result=api->by_pci(gpu->adapter.pci,&device);
    if (result || !device) { failed_gpu(io,gpu,result ? ml_nvml_state(result) : ML_READ_FAILED); return; }
    if (api->name) {
        char name[128]={0};
        if (!api->name(device,name,sizeof(name)) && memchr(name,0,sizeof(name)) && name[0])
            memcpy(gpu->adapter.name,name,sizeof(name));
    }
    unsigned int scalar=0;
    uint32_t state=api->temperature ? ml_nvml_state(api->temperature(device,0,&scalar)) : ML_UNSUPPORTED;
    if (state==ML_VALID && scalar>200) state=ML_READ_FAILED;
    ml_metric(&gpu->temperature,state,ML_SOURCE_NVML,io->now(io->user),scalar);
    scalar=0;
    state=api->power ? ml_nvml_state(api->power(device,&scalar)) : ML_UNSUPPORTED;
    ml_metric(&gpu->power,state,ML_SOURCE_NVML,io->now(io->user),(double)scalar/1000.0);
    gpu->power_scope=state==ML_VALID ? ML_POWER_GPU_BOARD : ML_POWER_UNKNOWN;
    ml_nvml_util utilization={0};
    state=api->utilization ? ml_nvml_state(api->utilization(device,&utilization)) : ML_UNSUPPORTED;
    if (state==ML_VALID && utilization.gpu>100) state=ML_READ_FAILED;
    ml_metric(&gpu->usage,state,ML_SOURCE_NVML,io->now(io->user),utilization.gpu);
    scalar=0;
    state=api->fan ? ml_nvml_state(api->fan(device,&scalar)) : ML_UNSUPPORTED;
    /* NVML may report >100%; never convert percentage to RPM. */
    ml_long_metric(&gpu->fan_percent,state,ML_SOURCE_NVML,io->now(io->user),scalar);
    ml_long_metric(&gpu->fan_rpm,ML_UNSUPPORTED,ML_SOURCE_NVML,io->now(io->user),0);
    ml_nvml_memory memory={0};
    state=api->memory ? ml_nvml_state(api->memory(device,&memory)) : ML_UNSUPPORTED;
    if (state==ML_VALID && (!memory.total || memory.total>(unsigned long long)INT64_MAX
            || memory.used>memory.total || memory.free>memory.total)) state=ML_READ_FAILED;
    uint64_t now=io->now(io->user);
    ml_long_metric(&gpu->memory_total,state,ML_SOURCE_NVML,now,memory.total);
    ml_long_metric(&gpu->memory_used,state,ML_SOURCE_NVML,now,memory.used);
}
