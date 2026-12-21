cmake_minimum_required(VERSION 3.22.1)
project("worshiphim_dsp")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    worshiphim_dsp
    SHARED
    kissfft/kiss_fft.c
    kissfft/kiss_fftr.c
    StftProcessor.cpp
    native-lib.cpp
)

target_include_directories(
    worshiphim_dsp
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/kissfft
)

target_compile_options(
    worshiphim_dsp
    PRIVATE
    -O3
    -ffast-math
)

target_link_options(
    worshiphim_dsp
    PRIVATE
    "-Wl,-z,max-page-size=16384"
)

find_library(log-lib log)

target_link_libraries(
    worshiphim_dsp
    ${log-lib}
    m
)
