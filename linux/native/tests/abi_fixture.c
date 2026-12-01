/* Test library only: never linked into libmace_linux.so. No files, worker or sensors. */
#include "core.h"
#include <stdlib.h>
#include <string.h>
#include <math.h>
struct ML_Context { int unused; };
static uint32_t scenario;
ML_API void ML_TestSetCase(uint32_t value) { scenario=value; }
int32_t ML_GetAbiInfo(ML_AbiInfo* out, uint32_t capacity, uint32_t* required) {
    if (!required) return ML_INVALID_ARGUMENT;
    *required=sizeof(*out);
    if (!out || capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    *out=ml_abi_info(); if (scenario==3) out->metric_size=32;
    return ML_OK;
}
int32_t ML_Create(ML_Context** out) {
    if (!out) return ML_INVALID_ARGUMENT;
    *out=calloc(1,sizeof(**out)); return *out ? ML_OK : ML_INTERNAL_ERROR;
}
int32_t ML_PollCpu(ML_Context* ctx, ML_Cpu* out, uint32_t capacity) {
    if (!ctx || !out) return ML_INVALID_ARGUMENT;
    if (capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    if (scenario==5) return ML_BUSY;
    memset(out,0,sizeof(*out)); out->vendor=ML_VENDOR_INTEL;
    ml_metric(&out->usage,ML_VALID,ML_SOURCE_PROC,100,50);
    ml_metric(&out->temperature,ML_UNSUPPORTED,ML_SOURCE_NONE,100,0);
    ml_metric(&out->power,ML_UNSUPPORTED,ML_SOURCE_NONE,100,0);
    if (scenario==1) { out->usage.state=99; out->usage.value=999; }
    if (scenario==2) out->usage.value=NAN;
    return ML_OK;
}
int32_t ML_PollMemory(ML_Context* ctx, ML_Memory* out, uint32_t capacity) {
    if (!ctx || !out) return ML_INVALID_ARGUMENT;
    if (capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    ml_long_metric(&out->total,ML_VALID,ML_SOURCE_PROC,100,8192);
    ml_long_metric(&out->available,ML_VALID,ML_SOURCE_PROC,100,4096);
    if (scenario==4) out->available.value=9000;
    return ML_OK;
}
int32_t ML_EnumerateGpus(ML_Context* ctx, ML_GpuDescriptor* out, uint32_t capacity, uint32_t* count) {
    (void)out; (void)capacity;
    if (!ctx || !count) return ML_INVALID_ARGUMENT;
    *count=0; return ML_OK;
}
int32_t ML_PollGpu(ML_Context* ctx, const char* pci, ML_Gpu* out, uint32_t capacity) {
    (void)ctx; (void)pci; (void)out; (void)capacity; return ML_INVALID_ARGUMENT;
}
int32_t ML_RequestStop(ML_Context* ctx) { return ctx ? ML_OK : ML_INVALID_ARGUMENT; }
int32_t ML_Close(ML_Context* ctx, uint32_t timeout) {
    (void)timeout;
    if (scenario==6) return ML_BUSY;
    free(ctx); return ML_OK;
}
