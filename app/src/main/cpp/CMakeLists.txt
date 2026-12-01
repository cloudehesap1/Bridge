cmake_minimum_required(VERSION 3.22.1)
project(bridgecore LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Fizik/yapisal cozucu (Asama 4) bu kutuphanede olacak; goruntuleme motorundan (Filament) bagimsiz.
add_library(bridgecore SHARED
        native-lib.cpp)

find_library(log-lib log)
target_link_libraries(bridgecore ${log-lib})

# Android 15+ 16 KB sayfa boyutu uyumlulugu
target_link_options(bridgecore PRIVATE -Wl,-z,max-page-size=16384)
