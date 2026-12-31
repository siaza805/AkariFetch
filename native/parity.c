/* Feeds the vectors written by OutputStreamTest.writeParityVectors to the Blood parser. */
#include <inttypes.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "akari.h"

int main(int argc, char **argv) {
    FILE *file = argc > 1 ? fopen(argv[1], "r") : NULL;
    if (!file) { fprintf(stderr, "usage: parity vectors.txt\n"); return 2; }
    static char text[1 << 16];
    static uint8_t bytes[1 << 15];
    long total = 0, failed = 0;
    while (fgets(text, sizeof(text), file)) {
        char *space = strchr(text, ' ');
        if (!space) return 2;
        size_t length = (size_t) (space - text) / 2;
        for (size_t i = 0; i < length; i++) {
            unsigned value;
            sscanf(text + 2 * i, "%2x", &value);
            bytes[i] = (uint8_t) value;
        }
        uint64_t expected = strtoull(space + 1, NULL, 16);
        uint64_t actual = akari_parse_line(bytes, length);
        int trap = blood_last_trap_code();
        total++;
        if (trap || actual != expected) {
            if (failed++ < 10)
                printf("mismatch: %.*s expected %" PRIx64 " got %" PRIx64 " trap %d\n",
                       (int) (2 * length), text, expected, actual, trap);
        }
    }
    printf("parity: %ld vectors, %ld mismatches\n", total, failed);
    return failed || !total;
}
