#include "nvml_provider.h"
#include <dlfcn.h>
#include <string.h>

#define LOAD(target,symbol_name) do { \
    void* address=dlsym(provider->module,symbol_name); \
    _Static_assert(sizeof(target)==sizeof(address),"function pointer representation"); \
    memcpy(&(target),&address,sizeof(address)); \
} while(0)

void ml_nvml_open(ml_nvml_provider* provider) {
    if (provider->api.ready) return;
    memset(provider,0,sizeof(*provider)); provider->api.failure=ML_NO_PROVIDER;
    const char* paths[]={"/lib/x86_64-linux-gnu/libnvidia-ml.so.1",
        "/usr/lib/x86_64-linux-gnu/libnvidia-ml.so.1","/usr/lib64/libnvidia-ml.so.1"};
    for (unsigned i=0;i<sizeof(paths)/sizeof(paths[0]);i++) {
        provider->module=dlopen(paths[i],RTLD_NOW|RTLD_LOCAL);
        if (provider->module) break;
    }
    if (!provider->module) return;
    LOAD(provider->init,"nvmlInit_v2"); LOAD(provider->shutdown,"nvmlShutdown");
    LOAD(provider->api.by_pci,"nvmlDeviceGetHandleByPciBusId_v2");
    if (!provider->init || !provider->shutdown || !provider->api.by_pci) { ml_nvml_close(provider); return; }
    int result=provider->init();
    if (result) {
        uint32_t failure=ml_nvml_state(result);
        ml_nvml_close(provider); provider->api.failure=failure; return;
    }
    provider->api.ready=1;
    LOAD(provider->api.name,"nvmlDeviceGetName");
    LOAD(provider->api.temperature,"nvmlDeviceGetTemperature");
    LOAD(provider->api.power,"nvmlDeviceGetPowerUsage");
    LOAD(provider->api.utilization,"nvmlDeviceGetUtilizationRates");
    LOAD(provider->api.memory,"nvmlDeviceGetMemoryInfo");
    LOAD(provider->api.fan,"nvmlDeviceGetFanSpeed");
}
void ml_nvml_close(ml_nvml_provider* provider) {
    if (provider->api.ready && provider->shutdown) provider->shutdown();
    if (provider->module) dlclose(provider->module);
    memset(provider,0,sizeof(*provider)); provider->api.failure=ML_NO_PROVIDER;
}
