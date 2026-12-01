#define _GNU_SOURCE
#include "sensors.h"
#include <dirent.h>
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

static uint32_t read_file(void* unused,const char* path,char* out,size_t size) {
    (void)unused;
    FILE* file=fopen(path,"r");
    if (!file) return ml_io_state(errno);
    size_t count=fread(out,1,size-1,file);
    int extra=count==size-1 ? fgetc(file) : EOF;
    int failed=ferror(file) || extra!=EOF;
    fclose(file); out[count]='\0';
    return failed ? ML_READ_FAILED : ML_VALID;
}
static int compare_name(const void* a,const void* b) { return strcmp(a,b); }
static uint32_t list_files(void* unused,const char* path,char names[][ML_NAME_SIZE],uint32_t capacity,uint32_t* count) {
    (void)unused; *count=0;
    DIR* dir=opendir(path);
    if (!dir) return ml_io_state(errno);
    uint32_t code=ML_VALID;
    for (;;) {
        errno=0; struct dirent* entry=readdir(dir);
        if (!entry) { if (errno) code=ml_io_state(errno); break; }
        if (!strcmp(entry->d_name,".") || !strcmp(entry->d_name,"..")) continue;
        if (*count==capacity || strlen(entry->d_name)>=ML_NAME_SIZE) { code=ML_READ_FAILED; break; }
        strcpy(names[(*count)++],entry->d_name);
    }
    closedir(dir);
    if (code==ML_VALID) qsort(names,*count,ML_NAME_SIZE,compare_name);
    return code;
}
static uint32_t canonical(void* unused,const char* path,char* out,size_t size) {
    (void)unused;
    char* resolved=realpath(path,NULL);
    if (!resolved) return ml_io_state(errno);
    uint32_t code=strlen(resolved)<size ? ML_VALID : ML_READ_FAILED;
    if (code==ML_VALID) strcpy(out,resolved);
    free(resolved); return code;
}
static uint64_t now(void* unused) {
    (void)unused; struct timespec time;
    if (clock_gettime(CLOCK_BOOTTIME,&time)) return 0;
    return (uint64_t)time.tv_sec*UINT64_C(1000000000)+(uint64_t)time.tv_nsec;
}
ml_sensor_io ml_linux_sensor_io(void) { return (ml_sensor_io){NULL,read_file,list_files,canonical,now}; }
