cmake_minimum_required(VERSION 3.28)

project(AasmRcon LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

set(ASA_API_DIR "${CMAKE_CURRENT_SOURCE_DIR}/ServerAPI" CACHE PATH "Path to ServersHub/ServerAPI checkout (containing AsaApi/ and out_lib/AsaApi.lib)")

# Pure C++20 protocol core (no AsaApi / Unreal headers required).
add_library(aasm_rcon_core STATIC
    Core/protocol.hpp
    Core/protocol.cpp
)
target_include_directories(aasm_rcon_core PUBLIC
    "${CMAKE_CURRENT_SOURCE_DIR}/Core"
)
if(MSVC)
    target_compile_options(aasm_rcon_core PRIVATE /W4 /WX /permissive- /utf-8)
else()
    target_compile_options(aasm_rcon_core PRIVATE -Wall -Wextra -Wpedantic -Werror)
endif()

option(AASM_BUILD_TESTS "Build standalone C++ tests for aasm_rcon_core" ON)
if(AASM_BUILD_TESTS)
    enable_testing()
    add_executable(aasm_rcon_core_tests
        Tests/protocol_test.cpp
    )
    target_link_libraries(aasm_rcon_core_tests PRIVATE aasm_rcon_core)
    if(MSVC)
        target_compile_options(aasm_rcon_core_tests PRIVATE /W4 /WX /permissive- /utf-8)
    else()
        target_compile_options(aasm_rcon_core_tests PRIVATE -Wall -Wextra -Wpedantic -Werror)
    endif()
    add_test(NAME aasm_rcon_core_tests COMMAND aasm_rcon_core_tests)
endif()

# AsaApi plugin DLL (matches JensvandeWiel/ASA-ServerAPI-cmake-example layout).
# Built only on Windows when ASA_API_DIR contains AsaApi headers and AsaApi.lib.
set(ASA_API_HEADER "${ASA_API_DIR}/AsaApi/Core/Public/IApiUtils.h")
set(ASA_API_LIB "${ASA_API_DIR}/out_lib/AsaApi.lib")

if(WIN32 AND EXISTS "${ASA_API_HEADER}" AND EXISTS "${ASA_API_LIB}")
    message(STATUS "AsaApi SDK found at ${ASA_API_DIR}; enabling AasmRcon plugin DLL target.")

    add_library(AasmRcon SHARED
        Plugin/main.cpp
    )

    target_include_directories(AasmRcon PUBLIC
        "${ASA_API_DIR}/AsaApi/Core/Public"
        "${ASA_API_DIR}/AsaApi/Core/Public/API"
        "${ASA_API_DIR}/AsaApi/Core/Public/API/ARK"
        "${ASA_API_DIR}/AsaApi/Core/Public/API/UE"
        "${ASA_API_DIR}/AsaApi/Core/Public/Logger"
        "${ASA_API_DIR}/AsaApi/vcpkg_installed/x64-windows-static-md/x64-windows-static-md/include"
        "${CMAKE_CURRENT_SOURCE_DIR}"
        "${CMAKE_CURRENT_SOURCE_DIR}/Plugin"
        "${CMAKE_CURRENT_SOURCE_DIR}/Core"
    )

    target_compile_definitions(AasmRcon PRIVATE
        "$<$<CONFIG:Debug>:DEBUG_PLUGIN>"
        "$<$<NOT:$<CONFIG:Debug>>:NDEBUG>"
        "AasmRcon_EXPORTS"
        "_WINDOWS"
        "_USRDLL"
        "UNICODE"
        "_UNICODE"
    )

    target_link_libraries(AasmRcon PUBLIC
        aasm_rcon_core
        "${ASA_API_LIB}"
    )

    add_custom_command(TARGET AasmRcon POST_BUILD
        COMMAND ${CMAKE_COMMAND} -E copy_if_different
            "${CMAKE_CURRENT_SOURCE_DIR}/PluginInfo.json"
            "$<TARGET_FILE_DIR:AasmRcon>/PluginInfo.json"
        COMMENT "Copying PluginInfo.json next to AasmRcon.dll"
    )
else()
    message(STATUS "AsaApi SDK not found at ${ASA_API_DIR}; building aasm_rcon_core and tests only. Pass -DASA_API_DIR=<path> on Windows to build AasmRcon.dll.")
endif()
