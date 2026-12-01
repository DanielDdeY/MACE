#ifndef ML_NVML_PROVIDER_H
#define ML_NVML_PROVIDER_H
#include "sensors.h"

/* Minimal C ABI declarations for read-only NVML calls, matching the previously
 * used FFM signatures. No vendor binary/header is bundled. */
typedef struct { unsigned int gpu, memory; } ml_nvml_util;
typedef struct { unsigned long long total, free, used; } ml_nvml_memory;
typedef struct {
    int ready;
    uint32_t failure;
    int (*by_pci)(const char*,void**);
    int (*name)(void*,char*,unsigned int);
    int (*temperature)(void*,unsigned int,unsigned int*);
    int (*power)(void*,unsigned int*);
    int (*utilization)(void*,ml_nvml_util*);
    int (*memory)(void*,ml_nvml_memory*);
    int (*fan)(void*,unsigned int*);
} ml_nvml_api;
typedef struct {
    void* module;
    int (*init)(void);
    int (*shutdown)(void);
    ml_nvml_api api;
} ml_nvml_provider;

_Static_assert(sizeof(unsigned int)==4 && sizeof(ml_nvml_util)==8 && sizeof(ml_nvml_memory)==24,"NVML ABI layouts");
uint32_t ml_nvml_state(int);
void ml_nvml_collect(const ml_nvml_api*,const ml_sensor_io*,ML_Gpu*);
void ml_nvml_open(ml_nvml_provider*);
void ml_nvml_close(ml_nvml_provider*);
#endif
