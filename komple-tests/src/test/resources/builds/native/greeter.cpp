#include <cstring>
#include <string>
#include <string_view>

#include "demo.h"

size_t demo_greet(const char* name, char* buffer, size_t size) {
    try {
        std::string greeting = "Hello " + std::string(name);

        // starts_with requires C++20
        if (!std::string_view(greeting).starts_with("Hello")) {
            return 0;
        }

        std::strncpy(buffer, greeting.c_str(), size - 1);
        buffer[size - 1] = '\0';

        return greeting.size();
    } catch (...) {
        // Exceptions must not cross the C boundary
        return 0;
    }
}
