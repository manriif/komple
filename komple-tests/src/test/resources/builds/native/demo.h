#ifndef DEMO_H
#define DEMO_H

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

int demo_count(int value);

size_t demo_greet(const char* name, char* buffer, size_t size);

#ifdef __cplusplus
}
#endif

#endif
