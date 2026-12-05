cmake_minimum_required(VERSION 3.22.1)
project("universalanc")

add_library(
    universalanc
    SHARED
    native-lib.cpp
)

find_library(log-lib log)

target_link_libraries(
    universalanc
    ${log-lib}
)