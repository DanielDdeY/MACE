#ifndef ML_CORE_H
#define ML_CORE_H
#include "mace_linux.h"

typedef struct { uint64_t total, idle; } ml_counters;
typedef struct { ml_counters counters; uint64_t timestamp; int ready; } ml_baseline;
int ml_parse_cpu(const char*, ml_counters*);
int ml_parse_memory(const char*, uint64_t* total, uint64_t* available);
void ml_cpu_update(ml_baseline*, const ml_counters*, uint64_t now, ML_Metric*);
void ml_metric(ML_Metric*, uint32_t state, uint32_t source, uint64_t now, double value);
void ml_long_metric(ML_LongMetric*, uint32_t state, uint32_t source, uint64_t now, uint64_t value);
void ml_expire_metric(ML_Metric*, uint64_t now);
void ml_expire_long(ML_LongMetric*, uint64_t now);
uint32_t ml_io_state(int error);
ML_AbiInfo ml_abi_info(void);
#endif
