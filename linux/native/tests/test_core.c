#include "core.h"
#include <errno.h>
#include <math.h>
#include <stdio.h>
#include <string.h>

#define CHECK(test) do { if (!(test)) { fprintf(stderr,"FAIL line=%d\n",__LINE__); return 1; } } while(0)
int main(int argc, char** argv) {
    if (argc!=2) return 2;
    const char* name=argv[1];
    ml_counters value={0}; ml_baseline baseline={0}; ML_Metric metric={0};
    uint64_t total=0, available=0;
    if (!strcmp(name,"cpu_guest")) {
        CHECK(ml_parse_cpu("cpu 10 20 30 40 5 6 7 8 999999 888888\n",&value));
        CHECK(value.total==126 && value.idle==45);
    } else if (!strcmp(name,"cpu_short")) {
        CHECK(ml_parse_cpu("cpu 1 2 3 4\n",&value)); CHECK(value.total==10 && value.idle==4);
        CHECK(!ml_parse_cpu("cpu 1 2 3\n",&value));
    } else if (!strcmp(name,"cpu_invalid")) {
        CHECK(!ml_parse_cpu("cpu 1 -2 3 4\n",&value));
        CHECK(!ml_parse_cpu("cpu0 1 2 3 4\n",&value));
        CHECK(!ml_parse_cpu("cpu 1x 2 3 4\n",&value));
    } else if (!strcmp(name,"cpu_overflow")) {
        CHECK(!ml_parse_cpu("cpu 18446744073709551616 0 0 0\n",&value));
        CHECK(!ml_parse_cpu("cpu 18446744073709551615 1 0 0\n",&value));
    } else if (!strcmp(name,"cpu_first")) {
        value=(ml_counters){100,50}; ml_cpu_update(&baseline,&value,100,&metric);
        CHECK(metric.state==ML_WARMING_UP && metric.value==0);
    } else if (!strcmp(name,"cpu_zero")) {
        value=(ml_counters){100,50}; ml_cpu_update(&baseline,&value,100,&metric);
        value=(ml_counters){200,150}; ml_cpu_update(&baseline,&value,200,&metric);
        CHECK(metric.state==ML_VALID && metric.value==0);
    } else if (!strcmp(name,"cpu_delta")) {
        value=(ml_counters){100,50}; ml_cpu_update(&baseline,&value,100,&metric);
        value=(ml_counters){200,75}; ml_cpu_update(&baseline,&value,200,&metric);
        CHECK(metric.state==ML_VALID && metric.value==75 && metric.source==ML_SOURCE_PROC);
    } else if (!strcmp(name,"cpu_reset")) {
        baseline=(ml_baseline){{100,50},100,1}; value=(ml_counters){90,40};
        ml_cpu_update(&baseline,&value,200,&metric); CHECK(metric.state==ML_WARMING_UP);
    } else if (!strcmp(name,"cpu_gap")) {
        baseline=(ml_baseline){{100,50},100,1}; value=(ml_counters){200,75};
        ml_cpu_update(&baseline,&value,ML_BASELINE_GAP_NS+101,&metric); CHECK(metric.state==ML_WARMING_UP);
    } else if (!strcmp(name,"cpu_bad_idle")) {
        baseline=(ml_baseline){{100,50},100,1}; value=(ml_counters){110,70};
        ml_cpu_update(&baseline,&value,200,&metric); CHECK(metric.state==ML_READ_FAILED && metric.value==0);
    } else if (!strcmp(name,"memory_good")) {
        CHECK(ml_parse_memory("Cached: 800 kB\nMemAvailable: 30 kB\nMemTotal: 100 kB\n",&total,&available));
        CHECK(total==102400 && available==30720);
    } else if (!strcmp(name,"memory_zero")) {
        CHECK(ml_parse_memory("MemTotal: 100 kB\nMemAvailable: 0 kB\n",&total,&available)); CHECK(available==0);
    } else if (!strcmp(name,"memory_missing")) {
        CHECK(!ml_parse_memory("MemTotal: 100 kB\nMemFree: 20 kB\n",&total,&available));
    } else if (!strcmp(name,"memory_invalid")) {
        CHECK(!ml_parse_memory("MemTotal: 1 MB\nMemAvailable: 0 kB\n",&total,&available));
        CHECK(!ml_parse_memory("MemTotal: 1 kB\nMemAvailable: 2 kB\n",&total,&available));
        CHECK(!ml_parse_memory("MemTotal: -1 kB\nMemAvailable: 0 kB\n",&total,&available));
    } else if (!strcmp(name,"memory_overflow")) {
        CHECK(!ml_parse_memory("MemTotal: 9007199254740992 kB\nMemAvailable: 1 kB\n",&total,&available));
    } else if (!strcmp(name,"memory_duplicate")) {
        CHECK(!ml_parse_memory("MemTotal: 1 kB\nMemTotal: 2 kB\nMemAvailable: 0 kB\n",&total,&available));
    } else if (!strcmp(name,"stale_boundary")) {
        ml_metric(&metric,ML_VALID,ML_SOURCE_PROC,100,50);
        ml_expire_metric(&metric,100+ML_STALE_NS-1); CHECK(metric.state==ML_VALID);
        ml_expire_metric(&metric,100+ML_STALE_NS); CHECK(metric.state==ML_READ_FAILED && metric.value==0);
        CHECK(metric.sample_boottime_ns==100);
    } else if (!strcmp(name,"stale_clock")) {
        ML_LongMetric integer;
        ml_long_metric(&integer,ML_VALID,ML_SOURCE_PROC,100,1);
        ml_expire_long(&integer,99); CHECK(integer.state==ML_READ_FAILED && integer.value==0);
    } else if (!strcmp(name,"errors")) {
        CHECK(ml_io_state(EACCES)==ML_ACCESS_DENIED && ml_io_state(EPERM)==ML_ACCESS_DENIED);
        CHECK(ml_io_state(ENOENT)==ML_NO_PROVIDER && ml_io_state(EIO)==ML_READ_FAILED);
    } else if (!strcmp(name,"invalid_zero")) {
        ml_metric(&metric,ML_ACCESS_DENIED,ML_SOURCE_PROC,100,50); CHECK(metric.value==0);
        ml_metric(&metric,ML_VALID,ML_SOURCE_PROC,100,NAN); CHECK(metric.state==ML_READ_FAILED && metric.value==0);
    } else if (!strcmp(name,"abi")) {
        ML_AbiInfo info=ml_abi_info(); CHECK(info.major==1 && info.minor==0 && info.cpu_size==80 && info.memory_size==48);
        CHECK(info.gpu_size==344 && info.gpu_descriptor_size==168 && info.pointer_bits==64);
    } else return 2;
    printf("PASS %s simulated=1\n",name); return 0;
}
