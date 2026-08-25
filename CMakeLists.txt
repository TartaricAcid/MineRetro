cmake_minimum_required(VERSION 3.8)
project(mineretro LANGUAGES CXX C)

set(CMAKE_CXX_STANDARD 20)

add_library(Mineretro SHARED src/mineretro.cc)
target_include_directories(Mineretro PRIVATE src)
set_target_properties(Mineretro PROPERTIES OUTPUT_NAME "Mineretro")

add_library(CoinTestCore SHARED src/coin_test_core.cc)
target_include_directories(CoinTestCore PRIVATE src)
set_target_properties(CoinTestCore PROPERTIES OUTPUT_NAME "coin_test_libretro")
