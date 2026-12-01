#ifndef ML_SENSORS_H
#define ML_SENSORS_H
#include "core.h"

#define ML_PATH_SIZE 512u
#define ML_NAME_SIZE 64u
#define ML_LIST_LIMIT 512u
#define ML_PACKAGE_LIMIT 32u
/* Private I/O boundary. Production supplies fixed Linux operations; fixtures
 * supply in-memory operations. No public root override or environment hook. */
typedef struct {
    void* user;
    uint32_t (*read)(void*,const char*,char*,size_t);
    uint32_t (*list)(void*,const char*,char names[][ML_NAME_SIZE],uint32_t,uint32_t*);
    uint32_t (*canonical)(void*,const char*,char*,size_t);
    uint64_t (*now)(void*);
} ml_sensor_io;
typedef struct {
    char path[ML_PATH_SIZE];
    uint64_t energy, maximum, timestamp;
    int ready, seen;
} ml_package;
typedef struct { ml_package packages[ML_PACKAGE_LIMIT]; uint32_t count; } ml_sensor_state;

void ml_cpu_temperature(const ml_sensor_io*,ML_Metric*);
void ml_cpu_power(const ml_sensor_io*,ml_sensor_state*,ML_Metric*);
void ml_gpu_empty(ML_Gpu*,const ML_GpuDescriptor*,uint32_t state,uint64_t now);
void ml_gpu_hwmon(const ml_sensor_io*,ML_Gpu*);
/* Linux-only implementation, not linked into portable fixture tests. */
ml_sensor_io ml_linux_sensor_io(void);
#endif
