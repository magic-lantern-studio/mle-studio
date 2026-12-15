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

# Tests of the DwpReader library, in Java with JUnit. They build the library
# from ../linux/DwpReader and need no Eclipse. To run them:
#
#   cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
#   cmake --build build
#   ctest --test-dir build --output-on-failure

cmake_minimum_required(VERSION 3.14 FATAL_ERROR)

project(DwpReaderTest LANGUAGES CXX)

find_package(Java 17 REQUIRED COMPONENTS Development)
include(UseJava)

add_subdirectory(../linux/DwpReader DwpReader)

# JUnit, downloaded from Maven Central unless a copy is given.
set(DWPREADER_JUNIT_JAR "" CACHE FILEPATH "junit-platform-console-standalone jar")
set(JUNIT_JAR ${DWPREADER_JUNIT_JAR})
if (NOT JUNIT_JAR)
  set(JUNIT_VERSION 1.14.5)
  set(JUNIT_JAR ${CMAKE_CURRENT_BINARY_DIR}/junit-platform-console-standalone-${JUNIT_VERSION}.jar)
  set(JUNIT_SHA256 beab16fb1a3e7d474e5831a9d6411f31c2e6f58b3b3330e4fd6dd84a296211fb)
  # Maven Central sometimes answers with an HTTP error, so try again, a little
  # longer each time, and with its other addresses. The hash is checked
  # whichever address the file comes from.
  set(JUNIT_PATH org/junit/platform/junit-platform-console-standalone/${JUNIT_VERSION}/junit-platform-console-standalone-${JUNIT_VERSION}.jar)
  set(JUNIT_MIRRORS
    https://repo1.maven.org/maven2
    https://repo.maven.apache.org/maven2
    https://maven-central.storage-download.googleapis.com/maven2)
  list(LENGTH JUNIT_MIRRORS JUNIT_MIRROR_COUNT)
  set(JUNIT_ATTEMPTS 6)
  foreach(attempt RANGE 1 ${JUNIT_ATTEMPTS})
    math(EXPR mirror "(${attempt} - 1) % ${JUNIT_MIRROR_COUNT}")
    list(GET JUNIT_MIRRORS ${mirror} JUNIT_MIRROR)
    file(DOWNLOAD ${JUNIT_MIRROR}/${JUNIT_PATH} ${JUNIT_JAR}
      EXPECTED_HASH SHA256=${JUNIT_SHA256}
      STATUS JUNIT_STATUS)
    list(GET JUNIT_STATUS 0 JUNIT_CODE)
    if (JUNIT_CODE EQUAL 0)
      break()
    endif()
    message(STATUS "Download of JUnit from ${JUNIT_MIRROR} failed (attempt ${attempt} of ${JUNIT_ATTEMPTS}): ${JUNIT_STATUS}")
    file(REMOVE ${JUNIT_JAR})
    if (attempt LESS ${JUNIT_ATTEMPTS})
      math(EXPR wait "5 * ${attempt}")
      execute_process(COMMAND ${CMAKE_COMMAND} -E sleep ${wait})
    endif()
  endforeach()
  if (NOT JUNIT_CODE EQUAL 0)
    message(FATAL_ERROR "Could not download JUnit: ${JUNIT_STATUS}")
  endif()
endif()

# The tests use the Studio's own DwpReader class. The classes that the native
# code creates are small stand-ins, so that no Eclipse jars are needed.
set(PLUGINS ${CMAKE_CURRENT_SOURCE_DIR}/../../plugins)
file(GLOB_RECURSE STANDINS CONFIGURE_DEPENDS standins/*.java)

set(CMAKE_JAVA_COMPILE_FLAGS -encoding utf-8)
add_jar(DwpReaderTests
  SOURCES
    ${PLUGINS}/com.wizzer.mle.studio.dwp/src/java/com/wizzer/mle/studio/dwp/DwpReader.java
    ${PLUGINS}/com.wizzer.mle.studio.framework/src/com/wizzer/mle/studio/framework/StringUtils.java
    ${STANDINS}
    src/com/wizzer/mle/studio/dwp/DwpReaderTest.java
    src/com/wizzer/mle/studio/dwp/TableSupport.java
    src/com/wizzer/mle/studio/dwp/DwpTableTest.java
    src/com/wizzer/mle/studio/dwp/DwpCorpusTest.java
    src/com/wizzer/mle/studio/dwp/StandInsTest.java
    src/com/wizzer/mle/studio/dwp/DwpRobustnessTest.java
  INCLUDE_JARS ${JUNIT_JAR})

# Java loads the library as DwpReader, so a Debug library loses its "d".
add_custom_target(test_library ALL
  COMMAND ${CMAKE_COMMAND} -E copy $<TARGET_FILE:DwpReader>
    ${CMAKE_CURRENT_BINARY_DIR}/lib/libDwpReader.so
  VERBATIM)
add_dependencies(test_library DwpReader)

enable_testing()

# One CTest test per method of DwpReaderTest, so each runs in a new Java virtual
# machine; and one for each of the other test classes. Each also runs a second
# time with the JNI checks on, and a JNI error or warning fails a test.
get_target_property(TESTS_JAR DwpReaderTests JAR_FILE)
set(selections
  DwpTableTest
  DwpCorpusTest
  StandInsTest)
# Each of these runs alone, so that its memory use is its own.
foreach(method
    aTruncatedWorkprintDoesNotCrash noiseDoesNotCrash unbalancedItemsDoNotCrash
    aMissingIncludeIsReportedAndTheRestIsRead filesThatIncludeEachOtherDoNotLoopForever
    readsFromSeveralThreadsGiveTheSameTables readOnBytesOfALargeWorkprintIsQuick aWorkprintWithManyItemsIsRead
    manyReadsDoNotGrowMemoryByFile manyReadsDoNotGrowMemoryByBytes manyReadsDoNotGrowMemoryToBytes)
  list(APPEND selections "DwpRobustnessTest#${method}")
endforeach()
foreach(method
    loadsAndFindsAllThreeMethods
    readsAWorkprintToBytes
    theBytesReadBackToTheSameItems
    eachFileGivesItsOwnContents
    aChangedFileIsReadAgain
    nullGivesNull
    anyFilenameIsRead
    aLongPathIsRead
    dumpOfAReaderMadeFromBytesIsRefused
    dataEndingWithAnItemIsReadAndLeftUnchanged
    aMissingFileGivesNull
    anEmptyFileGivesNull
    aFileThatIsNotAWorkprintGivesNull
    anUnreadableFileGivesNull)
  list(APPEND selections "DwpReaderTest#${method}")
endforeach()

foreach(selection ${selections})
  foreach(check "" -Xcheck:jni)
    # -Xcheck:jni makes the tests of many items and many reads far too slow.
    if (check AND selection MATCHES "ManyItems|manyReads")
      continue()
    endif()
    string(REPLACE "#" "." id ${selection})
    set(name ${id}${check})
    if (selection MATCHES "#")
      set(select --select-method "com.wizzer.mle.studio.dwp.${selection}")
    else()
      set(select --select-class "com.wizzer.mle.studio.dwp.${selection}")
    endif()
    # A small heap, so that what grows is not the Java garbage of the reads.
    set(heap "")
    if (selection MATCHES "manyReads")
      set(heap -Xmx64m -Xms64m)
    endif()
    add_test(NAME ${name}
      COMMAND ${Java_JAVA_EXECUTABLE} ${check} ${heap}
        --enable-native-access=ALL-UNNAMED
        -Djava.library.path=${CMAKE_CURRENT_BINARY_DIR}/lib
        -Dworkprints.dir=${CMAKE_CURRENT_SOURCE_DIR}/workprints
        -Dstudio.plugins=${PLUGINS}
        -jar ${JUNIT_JAR} execute --fail-if-no-tests
        --class-path ${TESTS_JAR}
        ${select})
    set_tests_properties(${name} PROPERTIES
      FAIL_REGULAR_EXPRESSION "FATAL ERROR in native|WARNING in native method"
      # So that Java can name files with any characters.
      ENVIRONMENT LC_ALL=C.UTF-8)
  endforeach()
endforeach()
