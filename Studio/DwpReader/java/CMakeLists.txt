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

# The Digital Workprint Viewer, a Swing tool that reads a workprint with
# DwpReader. It builds the library from ../linux/DwpReader and needs no
# Eclipse. To build and run it:
#
#   cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
#   cmake --build build
#   cmake --build build --target run
#
# Set MLE_ROOT to where the Digital Workprint, math and utility libraries are
# installed. To open a workprint when the viewer starts, configure with
# -DDWP_FILE=<file>.

cmake_minimum_required(VERSION 3.14 FATAL_ERROR)

project(DwpViewer LANGUAGES CXX)

find_package(Java 17 REQUIRED COMPONENTS Development Runtime)
include(UseJava)

add_subdirectory(../linux/DwpReader DwpReader)

# The viewer uses the Studio's own DwpReader class. The classes that the native
# code creates for the table are small classes of its own, in model, so that no
# Eclipse jars are needed.
set(PLUGINS ${CMAKE_CURRENT_SOURCE_DIR}/../../plugins)
file(GLOB_RECURSE VIEWER_SOURCES CONFIGURE_DEPENDS src/*.java)
file(GLOB_RECURSE MODEL_SOURCES CONFIGURE_DEPENDS model/*.java)

set(CMAKE_JAVA_COMPILE_FLAGS -encoding utf-8)
add_jar(DwpViewer
  SOURCES
    ${PLUGINS}/com.wizzer.mle.studio.dwp/src/java/com/wizzer/mle/studio/dwp/DwpReader.java
    ${PLUGINS}/com.wizzer.mle.studio.framework/src/com/wizzer/mle/studio/framework/StringUtils.java
    ${MODEL_SOURCES}
    ${VIEWER_SOURCES}
  ENTRY_POINT com.wizzer.mle.studio.dwp.viewer.DwpViewer)

# Java loads the library as DwpReader, so a Debug library loses its "d".
add_custom_target(viewer_library ALL
  COMMAND ${CMAKE_COMMAND} -E copy $<TARGET_FILE:DwpReader>
    ${CMAKE_CURRENT_BINARY_DIR}/lib/libDwpReader.so
  VERBATIM)
add_dependencies(viewer_library DwpReader)

# Runs the viewer: cmake --build build --target run
set(DWP_FILE "" CACHE FILEPATH "A workprint for the run target to open")
add_custom_target(run
  COMMAND ${Java_JAVA_EXECUTABLE} --enable-native-access=ALL-UNNAMED
    -Djava.library.path=${CMAKE_CURRENT_BINARY_DIR}/lib
    -jar $<TARGET_PROPERTY:DwpViewer,JAR_FILE> ${DWP_FILE}
  DEPENDS DwpViewer viewer_library
  USES_TERMINAL)
