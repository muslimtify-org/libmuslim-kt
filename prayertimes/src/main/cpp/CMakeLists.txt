cmake_minimum_required(VERSION 3.22)
project(muslim_jni C)

add_library(muslim_jni SHARED prayertimes_jni.c)
set_target_properties(muslim_jni PROPERTIES C_STANDARD 11 C_STANDARD_REQUIRED ON)
target_link_libraries(muslim_jni m)

# The NDK toolchain provides jni.h. A host build for the JVM unit tests takes
# it from the JDK.
if(NOT ANDROID)
  find_package(JNI REQUIRED)
  target_include_directories(muslim_jni PRIVATE ${JNI_INCLUDE_DIRS})
endif()
