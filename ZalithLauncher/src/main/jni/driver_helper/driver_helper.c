//
// Created by Vera-Firefly on 17.01.2025.
//
#include <EGL/egl.h>
#include <stdbool.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <unistd.h>
#include <dlfcn.h>
#include <android/api-level.h>
#include <android/dlext.h>
#include "nsbypass.h"
#include "GL/gl.h"

//#define ADRENO_POSSIBLE
#ifdef ADRENO_POSSIBLE

static bool containsIgnoreCase(const char* haystack, const char* needle) {
    if (!haystack || !needle || !*needle) return false;
    size_t needleLen = strlen(needle);
    for (const char* p = haystack; *p; p++) {
        if (strncasecmp(p, needle, needleLen) == 0) {
            return true;
        }
    }
    return false;
}

static bool dirContainsFile(const char* search_paths, const char* filename) {
    if (!search_paths || !filename || !*filename) return false;
    if (filename[0] == '/') {
        return access(filename, R_OK) == 0;
    }
    size_t len = strlen(search_paths);
    char* copy = (char*)malloc(len + 1);
    if (!copy) return false;
    memcpy(copy, search_paths, len + 1);

    bool found = false;
    char* saveptr = NULL;
    for (char* token = strtok_r(copy, ":", &saveptr); token != NULL; token = strtok_r(NULL, ":", &saveptr)) {
        if (!*token) continue;
        size_t fullLen = strlen(token) + 1 + strlen(filename) + 1;
        char* fullPath = (char*)malloc(fullLen);
        if (!fullPath) continue;
        snprintf(fullPath, fullLen, "%s/%s", token, filename);
        if (access(fullPath, R_OK) == 0) {
            found = true;
            free(fullPath);
            break;
        }
        free(fullPath);
    }
    free(copy);
    return found;
}

static void probeEglGpuVendor(bool* outAdreno, bool* outMali) {
    *outAdreno = false;
    *outMali = access("/dev/mali0", F_OK) == 0;

    EGLDisplay eglDisplay = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (eglDisplay == EGL_NO_DISPLAY || eglInitialize(eglDisplay, NULL, NULL) != EGL_TRUE)
        return;

    EGLint egl_attributes[] = {
        EGL_BLUE_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_RED_SIZE, 8,
        EGL_ALPHA_SIZE, 8, EGL_DEPTH_SIZE, 24, EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_NONE
    };

    EGLint num_configs = 0;
    if (eglChooseConfig(eglDisplay, egl_attributes, NULL, 0, &num_configs) != EGL_TRUE || num_configs == 0) {
        return;
    }

    EGLConfig eglConfig;
    eglChooseConfig(eglDisplay, egl_attributes, &eglConfig, 1, &num_configs);

    const EGLint egl_context_attributes[] = { EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE };
    EGLContext context = eglCreateContext(eglDisplay, eglConfig, EGL_NO_CONTEXT, egl_context_attributes);
    if (context == EGL_NO_CONTEXT) {
        return;
    }

    if (eglMakeCurrent(eglDisplay, EGL_NO_SURFACE, EGL_NO_SURFACE, context) != EGL_TRUE) {
        eglDestroyContext(eglDisplay, context);
        return;
    }

    const char* vendor = (const char*)glGetString(GL_VENDOR);
    const char* renderer = (const char*)glGetString(GL_RENDERER);

    *outAdreno = (vendor && renderer && strcmp(vendor, "Qualcomm") == 0 && strstr(renderer, "Adreno") != NULL);
    if ((vendor && containsIgnoreCase(vendor, "ARM")) ||
        (renderer && (containsIgnoreCase(renderer, "Mali") ||
                      containsIgnoreCase(renderer, "Immortalis") ||
                      containsIgnoreCase(renderer, "PanVK")))) {
        *outMali = true;
    }

    eglMakeCurrent(eglDisplay, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroyContext(eglDisplay, context);
    // Do NOT call eglTerminate(EGL_DEFAULT_DISPLAY): HWUI RenderThread shares it process-wide.
}

bool checkAdrenoGraphics() {
    bool isAdreno = false;
    bool isMali = false;
    probeEglGpuVendor(&isAdreno, &isMali);
    return isAdreno;
}

bool checkMaliGraphics() {
    bool isAdreno = false;
    bool isMali = false;
    probeEglGpuVendor(&isAdreno, &isMali);
    return isMali;
}

void* loadCustomVulkanDriver(const char* driver_path, const char* native_dir, const char* cache_dir) {
    if (!native_dir || !cache_dir) return NULL;

    bool isAdreno = false;
    bool isMali = false;
    probeEglGpuVendor(&isAdreno, &isMali);

    const char* target_driver = NULL;
    if (driver_path && strlen(driver_path) > 0) {
        if (isAdreno || isMali || dirContainsFile(native_dir, driver_path)) {
            target_driver = driver_path;
        }
    } else if (isAdreno) {
        target_driver = "libvulkan_freedreno.so";
    } else if (isMali && android_get_device_api_level() >= 31 &&
               dirContainsFile(native_dir, "libvulkan_panfrost.so")) {
        target_driver = "libvulkan_panfrost.so";
    }

    if (!target_driver) return NULL;
    if (!linker_ns_load(native_dir)) return NULL;

    void* linkerhook = linker_ns_dlopen("liblinkerhook.so", RTLD_LOCAL | RTLD_NOW);
    if (!linkerhook) return NULL;

    void* custom_driver_handle = linker_ns_dlopen(target_driver, RTLD_LOCAL | RTLD_NOW);

    if (!custom_driver_handle) {
        dlclose(linkerhook);
        return NULL;
    }

    void* dl_android = linker_ns_dlopen("libdl_android.so", RTLD_LOCAL | RTLD_LAZY);
    if (!dl_android) {
        dlclose(linkerhook);
        dlclose(custom_driver_handle);
        return NULL;
    }

    void* android_get_exported_namespace = dlsym(dl_android, "android_get_exported_namespace");
    void (*linkerhookPassHandles)(void*, void*, void*) = dlsym(linkerhook, "linker_hook_set_handles");

    if (!linkerhookPassHandles || !android_get_exported_namespace) {
        dlclose(dl_android);
        dlclose(linkerhook);
        dlclose(custom_driver_handle);
        return NULL;
    }

    linkerhookPassHandles(custom_driver_handle, android_dlopen_ext, android_get_exported_namespace);

    void* libvulkan = linker_ns_dlopen_unique(cache_dir, "libvulkan.so", RTLD_LOCAL | RTLD_NOW);
    if (!libvulkan) {
        dlclose(dl_android);
        dlclose(linkerhook);
        dlclose(custom_driver_handle);
        return NULL;
    }

    return libvulkan;
}

void* loadTurnipVulkan(const char* driver_path, const char* native_dir, const char* cache_dir) {
    return loadCustomVulkanDriver(driver_path, native_dir, cache_dir);
}

#endif