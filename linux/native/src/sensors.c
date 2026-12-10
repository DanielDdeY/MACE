#include "sensors.h"
#include <ctype.h>
#include <errno.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static int join(char* out,const char* root,const char* leaf) {
    int n=snprintf(out,ML_PATH_SIZE,"%s/%s",root,leaf);
    return n>=0 && (unsigned)n<ML_PATH_SIZE;
}
static uint32_t text(const ml_sensor_io* io,const char* path,char* out,size_t size) {
    uint32_t code=io->read(io->user,path,out,size);
    if (code!=ML_VALID) return code;
    size_t n=strlen(out);
    while (n && isspace((unsigned char)out[n-1])) out[--n]='\0';
    return ML_VALID;
}
static uint32_t numeric(const ml_sensor_io* io,const char* path,uint64_t* value) {
    char buffer[128], *end;
    uint32_t code=text(io,path,buffer,sizeof(buffer));
    if (code!=ML_VALID) return code;
    if (buffer[0]<'0' || buffer[0]>'9') return ML_READ_FAILED;
    errno=0; unsigned long long parsed=strtoull(buffer,&end,10);
    if (errno || *end) return ML_READ_FAILED;
    *value=(uint64_t)parsed; return ML_VALID;
}
static uint32_t temperature(const ml_sensor_io* io,const char* chip,const char* stem,ML_Metric* out) {
    char leaf[96], path[ML_PATH_SIZE]; uint64_t raw=0;
    ml_metric(out,ML_READ_FAILED,ML_SOURCE_HWMON,io->now(io->user),0);
    snprintf(leaf,sizeof(leaf),"%s_fault",stem);
    if (!join(path,chip,leaf)) return ML_READ_FAILED;
    uint32_t code=numeric(io,path,&raw);
    if (code!=ML_NO_PROVIDER && (code!=ML_VALID || raw)) {
        if (code==ML_VALID) code=ML_READ_FAILED;
        ml_metric(out,code,ML_SOURCE_HWMON,io->now(io->user),0); return code;
    }
    snprintf(leaf,sizeof(leaf),"%s_input",stem);
    if (!join(path,chip,leaf)) return ML_READ_FAILED;
    code=numeric(io,path,&raw);
    if (code==ML_VALID && raw>200000) code=ML_READ_FAILED;
    ml_metric(out,code,ML_SOURCE_HWMON,io->now(io->user),(double)raw/1000.0);
    return code;
}
void ml_cpu_temperature(const ml_sensor_io* io,ML_Metric* out) {
    char chips[ML_LIST_LIMIT][ML_NAME_SIZE]; uint32_t count=0;
    uint32_t code=io->list(io->user,"/sys/class/hwmon",chips,ML_LIST_LIMIT,&count);
    ml_metric(out,code==ML_VALID ? ML_NO_PROVIDER : code,ML_SOURCE_HWMON,io->now(io->user),0);
    if (code!=ML_VALID) return;
    int best=3; uint32_t failure=ML_NO_PROVIDER;
    for (uint32_t i=0;i<count;i++) {
        char chip[ML_PATH_SIZE], path[ML_PATH_SIZE], name[128];
        if (!join(chip,"/sys/class/hwmon",chips[i]) || !join(path,chip,"name")) continue;
        code=text(io,path,name,sizeof(name));
        if (code!=ML_VALID) { if (code!=ML_NO_PROVIDER) failure=code; continue; }
        if (strcmp(name,"coretemp") && strcmp(name,"k10temp")) continue;
        char inputs[ML_LIST_LIMIT][ML_NAME_SIZE]; uint32_t input_count=0;
        code=io->list(io->user,chip,inputs,ML_LIST_LIMIT,&input_count);
        if (code!=ML_VALID) { failure=code; continue; }
        for (uint32_t j=0;j<input_count;j++) {
            const char* input=inputs[j];
            if (strncmp(input,"temp",4)) continue;
            size_t k=4;
            while (isdigit((unsigned char)input[k])) ++k;
            if (k==4 || strcmp(input+k,"_input")) continue;
            char stem[ML_NAME_SIZE], leaf[96], label[128]="";
            memcpy(stem,input,k); stem[k]='\0';
            snprintf(leaf,sizeof(leaf),"%s_label",stem);
            if (!join(path,chip,leaf)) { failure=ML_READ_FAILED; continue; }
            code=text(io,path,label,sizeof(label));
            if (code!=ML_VALID && code!=ML_NO_PROVIDER) { failure=code; continue; }
            for (char* p=label;*p;p++) *p=(char)tolower((unsigned char)*p);
            int priority=!strncmp(label,"package id",10) || !strcmp(label,"tdie") ? 0 : !strcmp(label,"tctl") ? 1 : 2;
            ML_Metric candidate;
            code=temperature(io,chip,stem,&candidate);
            if (code!=ML_VALID) { failure=code; continue; }
            if (priority<best || (priority==best && candidate.value>out->value)) { *out=candidate; best=priority; }
        }
    }
    if (best==3) ml_metric(out,failure,ML_SOURCE_HWMON,io->now(io->user),0);
}

typedef struct { char paths[ML_PACKAGE_LIMIT][ML_PATH_SIZE]; char keys[ML_PACKAGE_LIMIT][ML_PATH_SIZE]; uint32_t count; } domains;
static uint32_t add_domain(const ml_sensor_io* io,domains* found,const char* path) {
    char file[ML_PATH_SIZE], name[128], key[ML_PATH_SIZE];
    if (!join(file,path,"name")) return ML_READ_FAILED;
    uint32_t code=text(io,file,name,sizeof(name));
    if (code==ML_NO_PROVIDER) return ML_VALID;
    if (code!=ML_VALID) return code;
    if (strncmp(name,"package-",8)) return ML_VALID;
    code=io->canonical(io->user,path,key,sizeof(key));
    if (code!=ML_VALID) return code;
    for (uint32_t i=0;i<found->count;i++) if (!strcmp(found->keys[i],key)) return ML_VALID;
    if (found->count==ML_PACKAGE_LIMIT) return ML_READ_FAILED;
    strcpy(found->paths[found->count],path); strcpy(found->keys[found->count],key); found->count++;
    return ML_VALID;
}
void ml_cpu_power(const ml_sensor_io* io,ml_sensor_state* state,ML_Metric* out) {
    domains found={0}; char roots[ML_LIST_LIMIT][ML_NAME_SIZE]; uint32_t count=0;
    uint32_t code=io->list(io->user,"/sys/class/powercap",roots,ML_LIST_LIMIT,&count);
    if (code!=ML_VALID) goto failed;
    for (uint32_t i=0;i<count;i++) {
        if (strncmp(roots[i],"intel-rapl",10)) continue;
        char path[ML_PATH_SIZE];
        if (!join(path,"/sys/class/powercap",roots[i])) { code=ML_READ_FAILED; goto failed; }
        code=add_domain(io,&found,path);
        if (code!=ML_VALID) goto failed;
        char children[ML_LIST_LIMIT][ML_NAME_SIZE]; uint32_t children_count=0;
        code=io->list(io->user,path,children,ML_LIST_LIMIT,&children_count);
        if (code==ML_NO_PROVIDER) continue;
        if (code!=ML_VALID) goto failed;
        for (uint32_t j=0;j<children_count;j++) {
            if (strncmp(children[j],"intel-rapl",10)) continue;
            char child[ML_PATH_SIZE];
            if (!join(child,path,children[j])) { code=ML_READ_FAILED; goto failed; }
            code=add_domain(io,&found,child);
            if (code!=ML_VALID) goto failed;
        }
    }
    if (!found.count) { code=ML_NO_PROVIDER; goto failed; }
    for (uint32_t i=0;i<state->count;i++) state->packages[i].seen=0;
    double watts=0; int warming=0; uint64_t oldest=UINT64_MAX;
    for (uint32_t i=0;i<found.count;i++) {
        char file[ML_PATH_SIZE]; uint64_t energy=0, maximum=0;
        if (!join(file,found.paths[i],"energy_uj")) { code=ML_READ_FAILED; goto failed; }
        code=numeric(io,file,&energy); if (code!=ML_VALID) goto failed;
        if (!join(file,found.paths[i],"max_energy_range_uj")) { code=ML_READ_FAILED; goto failed; }
        code=numeric(io,file,&maximum); if (code!=ML_VALID) goto failed;
        if (!maximum || energy>maximum) { code=ML_READ_FAILED; goto failed; }
        uint64_t now=io->now(io->user);
        if (!now) { code=ML_READ_FAILED; goto failed; }
        uint32_t index=0;
        while (index<state->count && strcmp(state->packages[index].path,found.keys[i])) ++index;
        if (index==state->count) {
            if (state->count==ML_PACKAGE_LIMIT) { code=ML_READ_FAILED; goto failed; }
            memset(&state->packages[index],0,sizeof(state->packages[index]));
            strcpy(state->packages[index].path,found.keys[i]); state->count++;
        }
        ml_package* previous=&state->packages[index];
        if (!previous->ready || previous->maximum!=maximum || now<=previous->timestamp || now-previous->timestamp>ML_BASELINE_GAP_NS) warming=1;
        else {
            uint64_t delta=energy>=previous->energy ? energy-previous->energy : maximum-previous->energy+energy;
            watts+=(double)delta*1000.0/(double)(now-previous->timestamp);
        }
        previous->energy=energy; previous->maximum=maximum; previous->timestamp=now; previous->ready=1; previous->seen=1;
        if (now<oldest) oldest=now;
    }
    for (uint32_t i=0;i<state->count;) {
        if (!state->packages[i].seen) state->packages[i]=state->packages[--state->count];
        else ++i;
    }
    ml_metric(out,warming ? ML_WARMING_UP : ML_VALID,ML_SOURCE_RAPL,oldest,watts);
    return;
failed:
    state->count=0; /* A failed reading cannot bridge a later differential. */
    ml_metric(out,code,ML_SOURCE_RAPL,io->now(io->user),0);
}
void ml_gpu_empty(ML_Gpu* out,const ML_GpuDescriptor* adapter,uint32_t state,uint64_t now) {
    memset(out,0,sizeof(*out)); out->adapter=*adapter;
    ml_metric(&out->temperature,state,ML_SOURCE_NONE,now,0);
    ml_metric(&out->power,state,ML_SOURCE_NONE,now,0);
    ml_metric(&out->usage,state,ML_SOURCE_NONE,now,0);
    ml_long_metric(&out->fan_percent,state,ML_SOURCE_NONE,now,0);
    ml_long_metric(&out->fan_rpm,state,ML_SOURCE_NONE,now,0);
    ml_long_metric(&out->memory_used,state,ML_SOURCE_NONE,now,0);
    ml_long_metric(&out->memory_total,state,ML_SOURCE_NONE,now,0);
}
void ml_gpu_hwmon(const ml_sensor_io* io,ML_Gpu* gpu) {
    char root[ML_PATH_SIZE];
    int n=snprintf(root,sizeof(root),"/sys/bus/pci/devices/%.31s/hwmon",gpu->adapter.pci);
    if (n<0 || (size_t)n>=sizeof(root)) return;
    char chips[ML_LIST_LIMIT][ML_NAME_SIZE]; uint32_t count=0;
    uint32_t code=io->list(io->user,root,chips,ML_LIST_LIMIT,&count);
    if (code!=ML_VALID) {
        if (code!=ML_NO_PROVIDER) {
            ml_metric(&gpu->temperature,code,ML_SOURCE_HWMON,io->now(io->user),0);
            ml_long_metric(&gpu->fan_rpm,code,ML_SOURCE_HWMON,io->now(io->user),0);
        }
        return;
    }
    for (uint32_t i=0;i<count;i++) {
        char chip[ML_PATH_SIZE], file[ML_PATH_SIZE];
        if (!join(chip,root,chips[i])) continue;
        ML_Metric candidate;
        code=temperature(io,chip,"temp1",&candidate);
        if (code==ML_VALID || (code!=ML_NO_PROVIDER && gpu->temperature.state!=ML_VALID)) gpu->temperature=candidate;
        if (!join(file,chip,"fan1_input")) continue;
        char fault_path[ML_PATH_SIZE]; uint64_t fault=0, rpm=0;
        if (!join(fault_path,chip,"fan1_fault")) continue;
        code=numeric(io,fault_path,&fault);
        if (code==ML_NO_PROVIDER || (code==ML_VALID && !fault)) code=numeric(io,file,&rpm);
        else if (code==ML_VALID) code=ML_READ_FAILED;
        if (code==ML_VALID || (code!=ML_NO_PROVIDER && gpu->fan_rpm.state!=ML_VALID))
            ml_long_metric(&gpu->fan_rpm,code,ML_SOURCE_HWMON,io->now(io->user),rpm);
    }
}
