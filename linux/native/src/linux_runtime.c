#define _GNU_SOURCE
#include "core.h"
#include "sensors.h"
#include "nvml_provider.h"
#include <dirent.h>
#include <errno.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#define ML_GPU_LIMIT 64u
struct ML_Context {
    pthread_t worker;
    pthread_mutex_t lock;
    atomic_bool stop;
    ML_Cpu cpu;
    ML_Memory memory;
    ML_Gpu gpus[ML_GPU_LIMIT];
    uint32_t gpu_count;
    int inventory_ready;
    uint64_t inventory_time;
};

static uint64_t clock_ns(clockid_t clock) {
    struct timespec t;
    if (clock_gettime(clock,&t)) return 0;
    return (uint64_t)t.tv_sec*UINT64_C(1000000000)+(uint64_t)t.tv_nsec;
}
/* Only called by worker; fixed roots are not overridable by environment. */
static uint32_t read_text(const char* path, char* out, size_t capacity) {
    FILE* file=fopen(path,"r");
    if (!file) return ml_io_state(errno);
    size_t count=fread(out,1,capacity-1,file);
    int failed=ferror(file) || (count==capacity-1 && fgetc(file)!=EOF);
    fclose(file); out[count]='\0';
    return failed ? ML_READ_FAILED : ML_VALID;
}
static uint32_t vendor(void) {
    FILE* file=fopen("/proc/cpuinfo","r");
    if (!file) return ML_VENDOR_UNKNOWN;
    char line[1024]; uint32_t value=ML_VENDOR_UNKNOWN;
    while (fgets(line,sizeof(line),file)) {
        if (!strncmp(line,"vendor_id",9)) {
            if (strstr(line,"GenuineIntel")) value=ML_VENDOR_INTEL;
            else if (strstr(line,"AuthenticAMD")) value=ML_VENDOR_AMD;
            break;
        }
    }
    fclose(file); return value;
}
static int pci_valid(const char* pci) {
    size_t size=strnlen(pci,32);
    if (size!=12 && size!=16) return 0;
    size_t domain=size-8;
    for (size_t i=0;i<size;i++) {
        if (i==domain || i==domain+3) { if (pci[i]!=':') return 0; }
        else if (i==domain+6) { if (pci[i]!='.') return 0; }
        else if (!((pci[i]>='0' && pci[i]<='9') || (pci[i]>='a' && pci[i]<='f'))) return 0;
    }
    return pci[size-1]<='7';
}
static int hex_file(const char* pci, const char* field, uint32_t* value) {
    char path[160], text[64], *end;
    snprintf(path,sizeof(path),"/sys/bus/pci/devices/%.31s/%.16s",pci,field);
    if (read_text(path,text,sizeof(text))!=ML_VALID) return 0;
    errno=0; unsigned long parsed=strtoul(text,&end,16);
    if (errno || end==text || parsed>UINT32_MAX) return 0;
    while (*end==' ' || *end=='\n' || *end=='\r' || *end=='\t') ++end;
    if (*end) return 0;
    *value=(uint32_t)parsed; return 1;
}
static int inventory(ML_GpuDescriptor* out, uint32_t* count) {
    DIR* dir=opendir("/sys/bus/pci/devices");
    *count=0;
    if (!dir) return 0;
    struct dirent* entry; int ok=1;
    for (;;) {
        errno=0; entry=readdir(dir);
        if (!entry) { if (errno) ok=0; break; }
        uint32_t class_id, manufacturer, device;
        if (!pci_valid(entry->d_name) || !hex_file(entry->d_name,"class",&class_id) || (class_id>>16)!=3) continue;
        if (!hex_file(entry->d_name,"vendor",&manufacturer) || !hex_file(entry->d_name,"device",&device)) { ok=0; break; }
        if (*count==ML_GPU_LIMIT) { ok=0; break; } /* Never silently truncate. */
        ML_GpuDescriptor* gpu=&out[(*count)++];
        memset(gpu,0,sizeof(*gpu));
        memcpy(gpu->pci,entry->d_name,strlen(entry->d_name)+1);
        gpu->vendor_id=manufacturer; gpu->device_id=device;
        snprintf(gpu->name,sizeof(gpu->name),"%s PCI %04x (%s)",
            manufacturer==0x10de ? "NVIDIA" : manufacturer==0x8086 ? "Intel" : manufacturer==0x1002 ? "AMD" : "GPU",
            device,gpu->pci);
    }
    closedir(dir); return ok;
}
static void unavailable_cpu(ML_Cpu* cpu, uint64_t now) {
    memset(cpu,0,sizeof(*cpu));
    ml_metric(&cpu->usage,ML_WARMING_UP,ML_SOURCE_PROC,now,0);
    ml_metric(&cpu->temperature,ML_WARMING_UP,ML_SOURCE_HWMON,now,0);
    ml_metric(&cpu->power,ML_WARMING_UP,ML_SOURCE_RAPL,now,0);
    cpu->power_scope=ML_POWER_CPU_PACKAGE;
}
static void* collect(void* argument) {
    ML_Context* ctx=argument;
    ml_baseline baseline={0};
    ml_sensor_io sensor_io=ml_linux_sensor_io();
    ml_sensor_state sensor_state={0};
    ml_nvml_provider nvml={0};
    uint32_t cpu_vendor=vendor();
    while (!atomic_load(&ctx->stop)) {
        ML_Cpu cpu; ML_Memory memory;
        uint64_t now=clock_ns(CLOCK_BOOTTIME);
        unavailable_cpu(&cpu,now); cpu.vendor=cpu_vendor;
        char text[65536]; ml_counters counters;
        /* /proc/stat may be large: read only its aggregate CPU line. */
        uint32_t state;
        FILE* stat=fopen("/proc/stat","r");
        if (!stat) state=ml_io_state(errno);
        else {
            state=fgets(text,sizeof(text),stat) && !ferror(stat) ? ML_VALID : ML_READ_FAILED;
            if (state==ML_VALID && !strchr(text,'\n') && !feof(stat)) state=ML_READ_FAILED;
            fclose(stat);
        }
        now=clock_ns(CLOCK_BOOTTIME);
        if (state==ML_VALID && now && ml_parse_cpu(text,&counters)) ml_cpu_update(&baseline,&counters,now,&cpu.usage);
        else {
            baseline.ready=0;
            ml_metric(&cpu.usage,state==ML_VALID ? ML_READ_FAILED : state,ML_SOURCE_PROC,now,0);
        }
        uint64_t total=0, available=0;
        state=read_text("/proc/meminfo",text,sizeof(text));
        now=clock_ns(CLOCK_BOOTTIME);
        if (state==ML_VALID && (!now || !ml_parse_memory(text,&total,&available))) state=ML_READ_FAILED;
        ml_long_metric(&memory.total,state,ML_SOURCE_PROC,now,total);
        ml_long_metric(&memory.available,state,ML_SOURCE_PROC,now,available);
        ml_cpu_temperature(&sensor_io,&cpu.temperature);
        ml_cpu_power(&sensor_io,&sensor_state,&cpu.power);
        cpu.power_scope=ML_POWER_CPU_PACKAGE;
        ML_GpuDescriptor descriptors[ML_GPU_LIMIT]; uint32_t count=0;
        int ready=inventory(descriptors,&count);
        uint64_t inventory_time=clock_ns(CLOCK_BOOTTIME);
        ML_Gpu gpus[ML_GPU_LIMIT];
        for (uint32_t i=0;i<count;i++) {
            if (atomic_load(&ctx->stop)) break;
            ml_gpu_empty(&gpus[i],&descriptors[i],ML_UNSUPPORTED,inventory_time);
            if (descriptors[i].vendor_id==0x10de) {
                ml_nvml_open(&nvml);
                ml_nvml_collect(&nvml.api,&sensor_io,&gpus[i]);
            } else ml_gpu_hwmon(&sensor_io,&gpus[i]);
        }
        if (atomic_load(&ctx->stop)) break; /* Never publish a partially filled array. */
        pthread_mutex_lock(&ctx->lock);
        ctx->cpu=cpu; ctx->memory=memory; ctx->gpu_count=count;
        memcpy(ctx->gpus,gpus,count*sizeof(*gpus));
        ctx->inventory_ready=ready; ctx->inventory_time=inventory_time;
        pthread_mutex_unlock(&ctx->lock);
        /* Interruptible ordinary wait; never force-cancel a worker. */
        for (unsigned i=0;i<10 && !atomic_load(&ctx->stop);i++) {
            struct timespec pause={0,100000000};
            while (nanosleep(&pause,&pause) && errno==EINTR && !atomic_load(&ctx->stop)) { }
        }
    }
    ml_nvml_close(&nvml);
    return NULL;
}

int32_t ML_GetAbiInfo(ML_AbiInfo* out, uint32_t capacity, uint32_t* required) {
    if (!required || (!out && capacity)) return ML_INVALID_ARGUMENT;
    *required=sizeof(ML_AbiInfo);
    if (!out || capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    *out=ml_abi_info(); return ML_OK;
}
int32_t ML_Create(ML_Context** out) {
    if (!out) return ML_INVALID_ARGUMENT;
    *out=NULL;
    ML_Context* ctx=calloc(1,sizeof(*ctx));
    if (!ctx) return ML_INTERNAL_ERROR;
    atomic_init(&ctx->stop,0);
    uint64_t now=clock_ns(CLOCK_BOOTTIME);
    if (!now) { free(ctx); return ML_INTERNAL_ERROR; }
    unavailable_cpu(&ctx->cpu,now);
    ml_long_metric(&ctx->memory.total,ML_WARMING_UP,ML_SOURCE_PROC,now,0);
    ml_long_metric(&ctx->memory.available,ML_WARMING_UP,ML_SOURCE_PROC,now,0);
    if (pthread_mutex_init(&ctx->lock,NULL)) { free(ctx); return ML_INTERNAL_ERROR; }
    if (pthread_create(&ctx->worker,NULL,collect,ctx)) {
        pthread_mutex_destroy(&ctx->lock); free(ctx); return ML_INTERNAL_ERROR;
    }
    *out=ctx; return ML_OK;
}
int32_t ML_PollCpu(ML_Context* ctx, ML_Cpu* out, uint32_t capacity) {
    if (!ctx || !out) return ML_INVALID_ARGUMENT;
    if (capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    if (atomic_load(&ctx->stop)) return ML_NOT_INITIALIZED;
    if (pthread_mutex_trylock(&ctx->lock)) return ML_BUSY;
    ML_Cpu copy=ctx->cpu;
    pthread_mutex_unlock(&ctx->lock);
    uint64_t now=clock_ns(CLOCK_BOOTTIME);
    ml_expire_metric(&copy.usage,now); ml_expire_metric(&copy.temperature,now); ml_expire_metric(&copy.power,now);
    *out=copy; return ML_OK;
}
int32_t ML_PollMemory(ML_Context* ctx, ML_Memory* out, uint32_t capacity) {
    if (!ctx || !out) return ML_INVALID_ARGUMENT;
    if (capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    if (atomic_load(&ctx->stop)) return ML_NOT_INITIALIZED;
    if (pthread_mutex_trylock(&ctx->lock)) return ML_BUSY;
    ML_Memory copy=ctx->memory;
    pthread_mutex_unlock(&ctx->lock);
    uint64_t now=clock_ns(CLOCK_BOOTTIME);
    ml_expire_long(&copy.total,now); ml_expire_long(&copy.available,now);
    *out=copy; return ML_OK;
}
int32_t ML_EnumerateGpus(ML_Context* ctx, ML_GpuDescriptor* out, uint32_t capacity, uint32_t* count) {
    if (!ctx || !count || (!out && capacity)) return ML_INVALID_ARGUMENT;
    if (atomic_load(&ctx->stop)) return ML_NOT_INITIALIZED;
    if (pthread_mutex_trylock(&ctx->lock)) return ML_BUSY;
    uint64_t now=clock_ns(CLOCK_BOOTTIME);
    if (!ctx->inventory_ready || !now || now<ctx->inventory_time || now-ctx->inventory_time>=ML_STALE_NS) {
        pthread_mutex_unlock(&ctx->lock); return ML_BUSY;
    }
    *count=ctx->gpu_count;
    int32_t code=out && capacity>=*count ? ML_OK : (*count ? ML_BUFFER_TOO_SMALL : ML_OK);
    if (code==ML_OK && out) for (uint32_t i=0;i<*count;i++) out[i]=ctx->gpus[i].adapter;
    pthread_mutex_unlock(&ctx->lock); return code;
}
int32_t ML_PollGpu(ML_Context* ctx, const char* pci, ML_Gpu* out, uint32_t capacity) {
    if (!ctx || !pci || !out || !pci_valid(pci)) return ML_INVALID_ARGUMENT;
    if (capacity<sizeof(*out)) return ML_BUFFER_TOO_SMALL;
    if (atomic_load(&ctx->stop)) return ML_NOT_INITIALIZED;
    if (pthread_mutex_trylock(&ctx->lock)) return ML_BUSY;
    if (!ctx->inventory_ready) { pthread_mutex_unlock(&ctx->lock); return ML_BUSY; }
    ML_Gpu copy; ML_GpuDescriptor absent={0};
    memcpy(absent.pci,pci,strlen(pci)+1);
    uint64_t now=clock_ns(CLOCK_BOOTTIME);
    ml_gpu_empty(&copy,&absent,ML_NO_DEVICE,now);
    for (uint32_t i=0;i<ctx->gpu_count;i++) if (!strcmp(ctx->gpus[i].adapter.pci,pci)) { copy=ctx->gpus[i]; break; }
    pthread_mutex_unlock(&ctx->lock);
    ml_expire_metric(&copy.temperature,now); ml_expire_metric(&copy.power,now); ml_expire_metric(&copy.usage,now);
    ml_expire_long(&copy.fan_percent,now); ml_expire_long(&copy.fan_rpm,now);
    ml_expire_long(&copy.memory_used,now); ml_expire_long(&copy.memory_total,now);
    *out=copy; return ML_OK;
}
int32_t ML_RequestStop(ML_Context* ctx) {
    if (!ctx) return ML_INVALID_ARGUMENT;
    atomic_store(&ctx->stop,1); return ML_OK;
}
int32_t ML_Close(ML_Context* ctx, uint32_t timeout_ms) {
    if (!ctx || timeout_ms>1000) return ML_INVALID_ARGUMENT;
    ML_RequestStop(ctx);
    uint64_t start=clock_ns(CLOCK_MONOTONIC), budget=(uint64_t)timeout_ms*1000000;
    if (!start) return ML_INTERNAL_ERROR;
    for (;;) {
        int code=pthread_tryjoin_np(ctx->worker,NULL);
        if (!code) { pthread_mutex_destroy(&ctx->lock); free(ctx); return ML_OK; }
        if (code!=EBUSY) return ML_INTERNAL_ERROR;
        uint64_t now=clock_ns(CLOCK_MONOTONIC);
        if (!now || now<start || now-start>=budget) return ML_BUSY;
        uint64_t remaining=budget-(now-start);
        struct timespec pause={0,(long)(remaining<1000000 ? remaining : 1000000)};
        nanosleep(&pause,NULL);
    }
}
