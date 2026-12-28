#include <stdio.h>

#include "demo.h"

int main(void) {
    char buffer[32];

    demo_greet("Komple", buffer, sizeof buffer);
    printf("%s %d\n", buffer, demo_count(3));

    return 0;
}
