#include <stdlib.h>

#include "demo.h"

int demo_count(int value) {
    // Valid C but invalid C++: `new` is an identifier and the result of malloc is not cast
    int* new = malloc(sizeof(int));
    *new = value * 2;

    int count = *new;
    free(new);

    return count;
}
