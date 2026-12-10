#include "core.h"
#include <ctype.h>
#include <errno.h>
#include <limits.h>
#include <math.h>
#include <stdlib.h>
#include <string.h>

static void spaces(const char** p) { while (**p==' ' || **p=='\t' || **p=='\r') ++*p; }
static int number(const char** p, uint64_t* out) {
    char* end;
    if (**p<'0' || **p>'9') return 0;
    errno=0;
    unsigned long long value=strtoull(*p,&end,10);
    if (errno==ERANGE || end==*p) return 0;
    *p=end; *out=(uint64_t)value; return 1;
}

int ml_parse_cpu(const char* text, ml_counters* out) {
    if (!text || !out || strncmp(text,"cpu",3) || (text[3]!=' ' && text[3]!='\t')) return 0;
    const char* p=text+3;
    uint64_t total=0, idle=0;
    unsigned count=0;
    /* guest/guest_nice are included in user/nice: use only user..steal. */
    while (count<8) {
        uint64_t value;
        spaces(&p);
        if (!*p || *p=='\n') break;
        if (!number(&p,&value) || (*p && !isspace((unsigned char)*p)) || UINT64_MAX-total<value) return 0;
        total+=value;
        if (count==3 || count==4) {
            if (UINT64_MAX-idle<value) return 0;
            idle+=value;
        }
        ++count;
    }
    if (count<4) return 0;
    *out=(ml_counters){total,idle}; return 1;
}

int ml_parse_memory(const char* text, uint64_t* total, uint64_t* available) {
    if (!text || !total || !available) return 0;
    unsigned found=0;
    uint64_t values[2]={0,0};
    for (const char* line=text; *line;) {
        int index=-1;
        const char* p=line;
        if (!strncmp(line,"MemTotal:",9)) { index=0; p+=9; }
        else if (!strncmp(line,"MemAvailable:",13)) { index=1; p+=13; }
        if (index>=0) {
            uint64_t value;
            if (found & (1u<<index)) return 0;
            spaces(&p);
            if (!number(&p,&value) || (*p!=' ' && *p!='\t') || value>(uint64_t)INT64_MAX/1024) return 0;
            spaces(&p);
            if (strncmp(p,"kB",2)) return 0;
            p+=2; spaces(&p);
            if (*p && *p!='\n') return 0;
            values[index]=value*1024; found|=1u<<index;
        }
        const char* end=strchr(line,'\n');
        if (!end) break;
        line=end+1;
    }
    if (found!=3 || values[0]==0 || values[1]>values[0]) return 0;
    *total=values[0]; *available=values[1]; return 1;
}

void ml_metric(ML_Metric* out, uint32_t state, uint32_t source, uint64_t now, double value) {
    memset(out,0,sizeof(*out));
    out->state=state; out->source=source; out->sample_boottime_ns=now;
    if (state==ML_VALID && isfinite(value)) out->value=value;
    else if (state==ML_VALID) out->state=ML_READ_FAILED;
}
void ml_long_metric(ML_LongMetric* out, uint32_t state, uint32_t source, uint64_t now, uint64_t value) {
    memset(out,0,sizeof(*out)); out->state=state; out->source=source; out->sample_boottime_ns=now;
    if (state==ML_VALID && value<=(uint64_t)INT64_MAX) out->value=value;
    else if (state==ML_VALID) out->state=ML_READ_FAILED;
}
void ml_cpu_update(ml_baseline* baseline, const ml_counters* next, uint64_t now, ML_Metric* out) {
    int warming=!baseline->ready || now<=baseline->timestamp || now-baseline->timestamp>ML_BASELINE_GAP_NS
        || next->total<baseline->counters.total || next->idle<baseline->counters.idle;
    uint64_t delta=next->total-baseline->counters.total, idle=next->idle-baseline->counters.idle;
    baseline->counters=*next; baseline->timestamp=now; baseline->ready=1;
    if (warming || delta==0) ml_metric(out,ML_WARMING_UP,ML_SOURCE_PROC,now,0);
    else if (idle>delta) ml_metric(out,ML_READ_FAILED,ML_SOURCE_PROC,now,0);
    else ml_metric(out,ML_VALID,ML_SOURCE_PROC,now,100.0*(double)(delta-idle)/(double)delta);
}
static int stale(uint64_t then, uint64_t now) { return !then || now<then || now-then>=ML_STALE_NS; }
void ml_expire_metric(ML_Metric* out, uint64_t now) {
    if (out->state==ML_VALID && stale(out->sample_boottime_ns,now)) { out->state=ML_READ_FAILED; out->value=0; }
}
void ml_expire_long(ML_LongMetric* out, uint64_t now) {
    if (out->state==ML_VALID && stale(out->sample_boottime_ns,now)) { out->state=ML_READ_FAILED; out->value=0; }
}
uint32_t ml_io_state(int error) {
    if (error==EACCES || error==EPERM) return ML_ACCESS_DENIED;
    if (error==ENOENT || error==ENOTDIR) return ML_NO_PROVIDER;
    return ML_READ_FAILED;
}
ML_AbiInfo ml_abi_info(void) {
    return (ML_AbiInfo){sizeof(ML_AbiInfo),ML_ABI_MAJOR,ML_ABI_MINOR,8*sizeof(void*),
        sizeof(ML_Metric),sizeof(ML_LongMetric),sizeof(ML_Cpu),sizeof(ML_Memory),
        sizeof(ML_GpuDescriptor),sizeof(ML_Gpu)};
}
