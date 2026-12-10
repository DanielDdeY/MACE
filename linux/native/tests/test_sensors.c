#include "sensors.h"
#include "nvml_provider.h"
#include <stdio.h>
#include <string.h>

#define CHECK(x) do { if (!(x)) { fprintf(stderr,"FAIL line=%d\n",__LINE__); return 1; } } while(0)
typedef struct { const char* path; const char* value; } file;
typedef struct { file files[128]; uint32_t count; uint64_t now; const char* denied; } fixture;
static void put(fixture* f,const char* path,const char* value) {
    for (uint32_t i=0;i<f->count;i++) if (!strcmp(f->files[i].path,path)) { f->files[i].value=value; return; }
    f->files[f->count++]=(file){path,value};
}
static uint32_t read_file(void* user,const char* path,char* out,size_t size) {
    fixture* f=user;
    if (f->denied && !strcmp(f->denied,path)) return ML_ACCESS_DENIED;
    for (uint32_t i=0;i<f->count;i++) if (!strcmp(path,f->files[i].path)) {
        if (strlen(f->files[i].value)>=size) return ML_READ_FAILED;
        strcpy(out,f->files[i].value); return ML_VALID;
    }
    return ML_NO_PROVIDER;
}
static uint32_t list(void* user,const char* path,char names[][ML_NAME_SIZE],uint32_t capacity,uint32_t* count) {
    fixture* f=user; size_t length=strlen(path); *count=0;
    if (f->denied && !strcmp(f->denied,path)) return ML_ACCESS_DENIED;
    for (uint32_t i=0;i<f->count;i++) {
        const char* file_path=f->files[i].path;
        if (strncmp(file_path,path,length) || file_path[length]!='/') continue;
        const char* start=file_path+length+1; const char* end=strchr(start,'/');
        size_t n=end ? (size_t)(end-start) : strlen(start);
        if (!n || n>=ML_NAME_SIZE) return ML_READ_FAILED;
        char leaf[ML_NAME_SIZE]; memcpy(leaf,start,n); leaf[n]=0;
        uint32_t j=0;
        while (j<*count && strcmp(leaf,names[j])) j++;
        if (j<*count) continue;
        if (*count==capacity) return ML_READ_FAILED;
        strcpy(names[(*count)++],leaf);
    }
    return *count ? ML_VALID : ML_NO_PROVIDER;
}
static uint32_t canonical(void* user,const char* path,char* out,size_t size) {
    (void)user;
    const char* key=strstr(path,"intel-rapl:0") ? "/canonical/package-0" : path;
    if (strlen(key)>=size) return ML_READ_FAILED;
    strcpy(out,key); return ML_VALID;
}
static uint64_t now(void* user) { return ((fixture*)user)->now; }
static ml_sensor_io io_for(fixture* f) { return (ml_sensor_io){f,read_file,list,canonical,now}; }
static void cpu_files(fixture* f) {
    put(f,"/sys/class/hwmon/hwmon7/name","coretemp\n");
    put(f,"/sys/class/hwmon/hwmon7/temp1_label","Package id 0\n");
    put(f,"/sys/class/hwmon/hwmon7/temp1_input","43000\n");
    put(f,"/sys/class/hwmon/hwmon7/temp2_label","Core 0\n");
    put(f,"/sys/class/hwmon/hwmon7/temp2_input","47000\n");
    put(f,"/sys/class/hwmon/hwmon9/name","asus\n");
    put(f,"/sys/class/hwmon/hwmon9/fan1_input","2800\n");
}
static void rapl_files(fixture* f) {
    put(f,"/sys/class/powercap/intel-rapl:0/name","package-0\n");
    put(f,"/sys/class/powercap/intel-rapl:0/energy_uj","95000000\n");
    put(f,"/sys/class/powercap/intel-rapl:0/max_energy_range_uj","100000000\n");
}
static int mode, correct_pci;
static int by_pci(const char* pci,void** device) {
    correct_pci=!strcmp(pci,"0000:04:00.0");
    *device=(void*)(uintptr_t)1; return mode==3 ? 4 : correct_pci ? 0 : 2;
}
static int nv_temperature(void* device,unsigned sensor,unsigned* value) { (void)device; (void)sensor; *value=43; return 0; }
static int nv_scalar(void* device,unsigned* value) { (void)device; *value=0; return mode==0 ? 3 : 0; }
static int nv_usage(void* device,ml_nvml_util* value) { (void)device; value->gpu=mode==2 ? 101 : 0; return mode==0 ? 3 : 0; }
static int nv_memory(void* device,ml_nvml_memory* value) {
    (void)device; value->total=2004*1024*1024ULL; value->used=mode==2 ? value->total+1 : 0; value->free=value->total; return 0;
}
int main(int argc,char** argv) {
    if (argc!=2) return 2;
    const char* test=argv[1]; fixture f={0}; f.now=1000000000;
    ml_sensor_io io=io_for(&f); ml_sensor_state power={0}; ML_Metric reading;
    ML_GpuDescriptor descriptor={0}; strcpy(descriptor.pci,"0000:04:00.0"); descriptor.vendor_id=0x10de;
    ML_Gpu gpu; ml_gpu_empty(&gpu,&descriptor,ML_UNSUPPORTED,f.now);
    ml_nvml_api nv={1,0,by_pci,NULL,nv_temperature,nv_scalar,nv_usage,nv_memory,nv_scalar};
    if (!strcmp(test,"temperature_priority")) {
        cpu_files(&f); ml_cpu_temperature(&io,&reading); CHECK(reading.state==ML_VALID && reading.value==43 && reading.source==ML_SOURCE_HWMON);
    } else if (!strcmp(test,"temperature_fault")) {
        cpu_files(&f); put(&f,"/sys/class/hwmon/hwmon7/temp1_fault","1\n");
        ml_cpu_temperature(&io,&reading); CHECK(reading.state==ML_VALID && reading.value==47);
    } else if (!strcmp(test,"temperature_denied")) {
        f.denied="/sys/class/hwmon"; ml_cpu_temperature(&io,&reading); CHECK(reading.state==ML_ACCESS_DENIED && reading.value==0);
    } else if (!strcmp(test,"temperature_missing")) {
        ml_cpu_temperature(&io,&reading); CHECK(reading.state==ML_NO_PROVIDER && reading.value==0);
    } else if (!strcmp(test,"temperature_invalid")) {
        cpu_files(&f); put(&f,"/sys/class/hwmon/hwmon7/temp1_input","invalid");
        put(&f,"/sys/class/hwmon/hwmon7/temp2_input","999999");
        ml_cpu_temperature(&io,&reading); CHECK(reading.state==ML_READ_FAILED && reading.value==0);
    } else if (!strncmp(test,"rapl_",5)) {
        rapl_files(&f);
        if (!strcmp(test,"rapl_alias")) {
            put(&f,"/sys/class/powercap/intel-rapl/intel-rapl:0/name","package-0");
            put(&f,"/sys/class/powercap/intel-rapl/intel-rapl:0/energy_uj","95000000");
            put(&f,"/sys/class/powercap/intel-rapl/intel-rapl:0/max_energy_range_uj","100000000");
        }
        if (!strcmp(test,"rapl_multi")) {
            put(&f,"/sys/class/powercap/intel-rapl:1/name","package-1");
            put(&f,"/sys/class/powercap/intel-rapl:1/energy_uj","0");
            put(&f,"/sys/class/powercap/intel-rapl:1/max_energy_range_uj","100000000");
        }
        ml_cpu_power(&io,&power,&reading); CHECK(reading.state==ML_WARMING_UP && reading.value==0);
        if (!strcmp(test,"rapl_first")) { CHECK(power.count==1); }
        else {
            f.now+=1000000000;
            if (strcmp(test,"rapl_zero")) put(&f,"/sys/class/powercap/intel-rapl:0/energy_uj","5000000");
            if (!strcmp(test,"rapl_gap")) f.now+=5000000001ULL;
            if (!strcmp(test,"rapl_denied")) f.denied="/sys/class/powercap/intel-rapl:0/energy_uj";
            if (!strcmp(test,"rapl_invalid")) put(&f,"/sys/class/powercap/intel-rapl:0/max_energy_range_uj","0");
            if (!strcmp(test,"rapl_multi")) put(&f,"/sys/class/powercap/intel-rapl:1/energy_uj","20000000");
            ml_cpu_power(&io,&power,&reading);
            if (!strcmp(test,"rapl_gap")) CHECK(reading.state==ML_WARMING_UP);
            else if (!strcmp(test,"rapl_denied")) CHECK(reading.state==ML_ACCESS_DENIED && reading.value==0 && power.count==0);
            else if (!strcmp(test,"rapl_invalid")) CHECK(reading.state==ML_READ_FAILED && reading.value==0);
            else if (!strcmp(test,"rapl_zero")) CHECK(reading.state==ML_VALID && reading.value==0);
            else if (!strcmp(test,"rapl_multi")) CHECK(reading.state==ML_VALID && reading.value==30);
            else if (!strcmp(test,"rapl_wrap") || !strcmp(test,"rapl_alias")) CHECK(reading.state==ML_VALID && reading.value==10 && power.count==1);
            else return 2;
        }
    } else if (!strcmp(test,"gpu_attached")) {
        cpu_files(&f); ml_gpu_hwmon(&io,&gpu); CHECK(gpu.temperature.state==ML_UNSUPPORTED && gpu.fan_rpm.state==ML_UNSUPPORTED);
        put(&f,"/sys/bus/pci/devices/0000:04:00.0/hwmon/hwmon8/temp1_input","45000");
        ml_gpu_hwmon(&io,&gpu); CHECK(gpu.temperature.state==ML_VALID && gpu.temperature.value==45);
        CHECK(gpu.memory_total.state==ML_UNSUPPORTED);
    } else if (!strcmp(test,"gpu_fan_zero")) {
        put(&f,"/sys/bus/pci/devices/0000:04:00.0/hwmon/hwmon8/fan1_input","0");
        ml_gpu_hwmon(&io,&gpu); CHECK(gpu.fan_rpm.state==ML_VALID && gpu.fan_rpm.value==0);
        CHECK(gpu.fan_percent.state==ML_UNSUPPORTED);
        put(&f,"/sys/bus/pci/devices/0000:04:00.0/hwmon/hwmon8/fan1_fault","1");
        ml_gpu_empty(&gpu,&descriptor,ML_UNSUPPORTED,f.now);
        ml_gpu_hwmon(&io,&gpu); CHECK(gpu.fan_rpm.state==ML_READ_FAILED && gpu.fan_rpm.value==0);
    } else if (!strcmp(test,"nvml_partial")) {
        mode=0; ml_nvml_collect(&nv,&io,&gpu); CHECK(correct_pci && gpu.temperature.state==ML_VALID && gpu.temperature.value==43);
        CHECK(gpu.memory_total.state==ML_VALID && gpu.memory_total.value==2004*1024*1024ULL);
        CHECK(gpu.usage.state==ML_UNSUPPORTED && gpu.power.state==ML_UNSUPPORTED && gpu.fan_percent.state==ML_UNSUPPORTED);
    } else if (!strcmp(test,"nvml_zero")) {
        mode=1; ml_nvml_collect(&nv,&io,&gpu); CHECK(gpu.usage.state==ML_VALID && gpu.usage.value==0);
        CHECK(gpu.power.state==ML_VALID && gpu.power.value==0 && gpu.power_scope==ML_POWER_GPU_BOARD);
        CHECK(gpu.fan_percent.state==ML_VALID && gpu.fan_percent.value==0 && gpu.fan_rpm.state==ML_UNSUPPORTED);
    } else if (!strcmp(test,"nvml_invalid")) {
        mode=2; ml_nvml_collect(&nv,&io,&gpu); CHECK(gpu.usage.state==ML_READ_FAILED && gpu.usage.value==0);
        CHECK(gpu.memory_used.state==ML_READ_FAILED && gpu.memory_total.state==ML_READ_FAILED && gpu.temperature.state==ML_VALID);
    } else if (!strcmp(test,"nvml_states")) {
        CHECK(ml_nvml_state(3)==ML_UNSUPPORTED && ml_nvml_state(4)==ML_ACCESS_DENIED && ml_nvml_state(15)==ML_DEVICE_INACTIVE);
        mode=3; ml_nvml_collect(&nv,&io,&gpu); CHECK(gpu.temperature.state==ML_ACCESS_DENIED && gpu.temperature.value==0);
    } else if (!strcmp(test,"nvml_missing")) {
        nv.ready=0; nv.failure=ML_NO_PROVIDER; ml_nvml_collect(&nv,&io,&gpu); CHECK(gpu.temperature.state==ML_NO_PROVIDER);
        nv.ready=1; nv.utilization=NULL; mode=1; ml_nvml_collect(&nv,&io,&gpu);
        CHECK(gpu.usage.state==ML_UNSUPPORTED && gpu.temperature.state==ML_VALID && gpu.memory_total.state==ML_VALID);
    } else return 2;
    printf("PASS %s simulated=1 nvml_driver_loaded=0\n",test); return 0;
}
