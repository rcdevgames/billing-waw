cmake_minimum_required(VERSION 3.22.1)

project("billingwaw")

add_library(
        billingwaw
        SHARED
        native-lib.cpp)

find_library(
        log-lib
        log)

target_link_libraries(
        billingwaw
        ${log-lib})
