cmake_minimum_required(VERSION 3.22.1)
project("universalanc")

# Real RNNoise sources (xiph/rnnoise v0.1.1, built-in model)
set(RNNOISE_SOURCES
    rnnoise/denoise.c
    rnnoise/kiss_fft.c
    rnnoise/celt_lpc.c
    rnnoise/pitch.c
    rnnoise/rnn.c
    rnnoise/rnn_data.c
)

add_library(
    universalanc
    SHARED
    native-lib.cpp
    ${RNNOISE_SOURCES}
)

target_include_directories(universalanc PRIVATE rnnoise)

find_library(log-lib log)

target_link_libraries(
    universalanc
    ${log-lib}
)