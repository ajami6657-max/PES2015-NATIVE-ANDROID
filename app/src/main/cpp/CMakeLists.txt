cmake_minimum_required(VERSION 3.22.1)
project(pes2015_native LANGUAGES CXX)

add_library(
    pes2015_native
    SHARED
    native_engine.cpp
)

target_compile_features(pes2015_native PRIVATE cxx_std_17)
target_compile_options(pes2015_native PRIVATE -Wall -Wextra -Wpedantic)
find_library(log-lib log)
target_link_libraries(pes2015_native PRIVATE ${log-lib})
