# COPYRIGHT_BEGIN
#
# The MIT License (MIT)
#
# Copyright (c) 2026 Wizzer Works
#
# Permission is hereby granted, free of charge, to any person obtaining a copy
# of this software and associated documentation files (the "Software"), to deal
# in the Software without restriction, including without limitation the rights
# to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
# copies of the Software, and to permit persons to whom the Software is
# furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all
# copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
# IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
# FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
# AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
# LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
# OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
# SOFTWARE.
#
#  For information concerning this header file, contact Mark S. Millard,
#  of Wizzer Works at msm@wizzerworks.com.
#
#  More information concerning Wizzer Works may be found at
#
#      http://www.wizzerworks.com
#
# COPYRIGHT_END

# The DwpReader library: the native methods that the Magic Lantern Studio uses
# to read Digital Workprints. Build it out of source, for example:
#
#   cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
#   cmake --build build
#   cmake --install build

cmake_minimum_required(VERSION 3.10 FATAL_ERROR)

project(DwpReader VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_DEBUG_POSTFIX "d")

if (DEFINED ENV{MLE_ROOT})
  message(STATUS "MLE_ROOT=" $ENV{MLE_ROOT})
else()
  message(STATUS "MLE_ROOT NOT SET")
  set(ENV{MLE_ROOT} "/opt/MagicLantern")
  message(STATUS "Using " $ENV{MLE_ROOT})
endif()

# The install_plugin target copies the library under MLE_HOME.
if (NOT DEFINED ENV{MLE_HOME} OR "$ENV{MLE_HOME}" STREQUAL "")
  message(FATAL_ERROR "MLE_HOME is not set. Set it and configure again.")
endif()
message(STATUS "MLE_HOME=" $ENV{MLE_HOME})

# Install into MLE_ROOT unless a prefix is given.
if (CMAKE_INSTALL_PREFIX_INITIALIZED_TO_DEFAULT)
  set(CMAKE_INSTALL_PREFIX $ENV{MLE_ROOT} CACHE PATH "Install prefix" FORCE)
endif()

# The Java Native Interface headers; JAVA_HOME selects the JDK.
find_package(JNI REQUIRED)

# The Magic Lantern libraries, installed by mle-core-util, mle-core-math and
# mle-core-dwp.
if (CMAKE_BUILD_TYPE STREQUAL "Debug")
  set(POSTFIX d)
else()
  set(POSTFIX "")
endif()
foreach(lib dwp mlmath mlutil)
  find_library(${lib}_LIBRARY NAMES ${lib}${POSTFIX}
    HINTS $ENV{MLE_ROOT}/lib NO_DEFAULT_PATH)
  if (NOT ${lib}_LIBRARY)
    message(FATAL_ERROR "Could not find lib${lib}${POSTFIX} in $ENV{MLE_ROOT}/lib.")
  endif()
  message(STATUS "Using ${${lib}_LIBRARY}")
  list(APPEND MLE_LIBRARIES ${${lib}_LIBRARY})
endforeach()

set(COMMON ${CMAKE_CURRENT_SOURCE_DIR}/../../common)

add_library(DwpReader SHARED
  ${COMMON}/jni/CDwpJNIRegistry.cpp
  ${COMMON}/jni/CDwpTableBuilder.cpp
  ${COMMON}/jni/CDwpReader.cpp
  ${COMMON}/jni/DwpReader.cpp)

set_target_properties(DwpReader PROPERTIES
  VERSION ${PROJECT_VERSION}
  SOVERSION ${PROJECT_VERSION_MAJOR}
  INSTALL_RPATH_USE_LINK_PATH TRUE)

target_include_directories(DwpReader PRIVATE
  ${COMMON}/include
  ${JNI_INCLUDE_DIRS}
  $ENV{MLE_ROOT}/include)

target_compile_definitions(DwpReader PRIVATE
  MLE_NOT_DLL
  MLE_NOT_UTIL_DLL
  MLE_NOT_MATH_DLL
  MLE_NOT_DWP_DLL
  $<$<CONFIG:Debug>:MLE_DEBUG>)

target_compile_options(DwpReader PRIVATE $<$<CONFIG:Debug>:-O0>)

target_link_libraries(DwpReader PRIVATE ${MLE_LIBRARIES})

install(TARGETS DwpReader LIBRARY DESTINATION lib)
install(FILES ${COMMON}/include/com_wizzer_mle_studio_dwp_DwpReader.h
  DESTINATION include)

# Copy the library into the Studio's plugin, under MLE_HOME. Java loads it by
# the name DwpReader, so a Debug library loses its "d".
add_custom_target(install_plugin
  COMMAND ${CMAKE_COMMAND} -E copy $<TARGET_FILE:DwpReader>
    "$ENV{MLE_HOME}/Studio/plugins/com.wizzer.mle.studio.dwp.reader.linux/os/linux/x86_64/libDwpReader.so"
  VERBATIM)
add_dependencies(install_plugin DwpReader)

# Uninstall libraries and header files
add_custom_target("uninstall" COMMENT "Uninstall installed files")
add_custom_command(
  TARGET "uninstall"
  POST_BUILD
  COMMENT "Uninstall files with install_manifest.txt"
  COMMAND xargs rm -vf < install_manifest.txt || echo Nothing in
          install_manifest.txt to be uninstalled!)
