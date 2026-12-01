#define _POSIX_C_SOURCE 200809L
#include "mace_linux.h"
#include <stdio.h>
#include <string.h>
#include <time.h>

#define CHECK(test) do { if (!(test)) { fprintf(stderr,"FAIL line=%d\n",__LINE__); return 1; } } while(0)
int main(void) {
    ML_Context* ctx=NULL; uint32_t required=0;
    CHECK(ML_GetAbiInfo(NULL,0,&required)==ML_BUFFER_TOO_SMALL && required==40);
    _Alignas(8) unsigned char guard[80]; memset(guard,0xa5,sizeof(guard));
    CHECK(ML_GetAbiInfo((ML_AbiInfo*)guard,1,&required)==ML_BUFFER_TOO_SMALL);
    for (unsigned i=0;i<sizeof(guard);i++) CHECK(guard[i]==0xa5);
    CHECK(ML_Create(&ctx)==ML_OK && ctx);
    CHECK(ML_PollCpu(ctx,(ML_Cpu*)guard,79)==ML_BUFFER_TOO_SMALL);
    for (unsigned i=0;i<sizeof(guard);i++) CHECK(guard[i]==0xa5);
    ML_Cpu cpu; ML_Memory memory; int ready=0;
    for (unsigned i=0;i<60;i++) {
        int cpu_code=ML_PollCpu(ctx,&cpu,sizeof(cpu));
        int mem_code=ML_PollMemory(ctx,&memory,sizeof(memory));
        if (cpu_code==ML_OK && mem_code==ML_OK && cpu.usage.state==ML_VALID && memory.total.state==ML_VALID) { ready=1; break; }
        struct timespec pause={0,100000000}; nanosleep(&pause,NULL);
    }
    CHECK(ready && cpu.usage.value>=0 && cpu.usage.value<=100);
    CHECK(memory.available.state==ML_VALID && memory.total.value>0 && memory.available.value<=memory.total.value);
    CHECK(cpu.temperature.state==ML_VALID || cpu.temperature.value==0);
    CHECK(cpu.power.state==ML_VALID || cpu.power.value==0);
    if (cpu.power.state==ML_VALID) CHECK(cpu.power_scope==ML_POWER_CPU_PACKAGE);
    CHECK(ML_Close(ctx,1001)==ML_INVALID_ARGUMENT);
    CHECK(ML_RequestStop(ctx)==ML_OK && ML_RequestStop(ctx)==ML_OK);
    CHECK(ML_PollCpu(ctx,&cpu,sizeof(cpu))==ML_NOT_INITIALIZED);
    CHECK(ML_Close(ctx,1000)==ML_OK);
    CHECK(ML_Create(&ctx)==ML_OK); /* close while worker may still be warming */
    CHECK(ML_Close(ctx,1000)==ML_OK);
    puts("PASS runtime_proc_cpu_ram=1 gpu_sensors_tested=0"); return 0;
}
