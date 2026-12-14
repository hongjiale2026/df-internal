cmake_minimum_required(VERSION 3.22.1)
project("dfinternal")

add_library(dfinternal SHARED internal.cpp)
target_link_libraries(dfinternal log)
