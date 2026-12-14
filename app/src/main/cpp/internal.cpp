#include <jni.h>
#include <android/log.h>
#include <dirent.h>
#include <fcntl.h>
#include <unistd.h>
#include <cstdio>
#include <cstring>
#include <cstdint>
#include <string>
#include <fstream>
#include <sstream>

#define TAG "DFInternal"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static volatile bool gEsp = false;
static volatile bool gAimbot = false;
static volatile bool gAttached = false;
static int gPid = -1;
static uintptr_t gBase = 0;

static const uintptr_t OFF_GWORLD  = 0x0;
static const uintptr_t OFF_ULEVEL  = 0x0;
static const uintptr_t OFF_ACTORS  = 0x0;

static int find_pid_by_name(const char* name) {
    DIR* d = opendir("/proc");
    if (!d) return -1;
    dirent* e;
    while ((e = readdir(d)) != nullptr) {
        if (e->d_name[0] < '0' || e->d_name[0] > '9') continue;
        char path[256], cmd[256] = {0};
        snprintf(path, sizeof(path), "/proc/%s/cmdline", e->d_name);
        std::ifstream f(path);
        if (!f) continue;
        std::getline(f, std::string(cmd, 0), '\0');
        f.read(cmd, sizeof(cmd) - 1);
        std::string s(cmd);
        if (s.find(name) != std::string::npos) {
            closedir(d);
            return atoi(e->d_name);
        }
    }
    closedir(d);
    return -1;
}

static uintptr_t find_module_base(int pid, const char* libname) {
    char path[64];
    snprintf(path, sizeof(path), "/proc/%d/maps", pid);
    std::ifstream f(path);
    std::string line;
    while (std::getline(f, line)) {
        if (line.find(libname) == std::string::npos) continue;
        uintptr_t start = std::strtoull(line.c_str(), nullptr, 16);
        if (start) return start;
    }
    return 0;
}

static bool read_mem(int pid, uintptr_t addr, void* buf, size_t len) {
    char path[64];
    snprintf(path, sizeof(path), "/proc/%d/mem", pid);
    int fd = open(path, O_RDONLY);
    if (fd < 0) return false;
    ssize_t n = pread(fd, buf, len, addr);
    close(fd);
    return n == (ssize_t)len;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_df_internal_FloatMenuService_nativeAttach(
        JNIEnv* env, jobject, jstring pkg) {
    if (!pkg) return JNI_FALSE;
    const char* name = env->GetStringUTFChars(pkg, nullptr);
    if (!name) return JNI_FALSE;

    gPid = find_pid_by_name(name);
    env->ReleaseStringUTFChars(pkg, name);

    if (gPid <= 0) {
        LOGE("pid not found");
        return JNI_FALSE;
    }

    gBase = find_module_base(gPid, "libUE4.so");
    if (!gBase) {
        LOGE("libUE4.so not found in pid %d", gPid);
        return JNI_FALSE;
    }

    LOGI("attached pid=%d base=0x%lx", gPid, gBase);
    gAttached = true;
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_df_internal_FloatMenuService_nativeSetEsp(
        JNIEnv*, jobject, jboolean on) {
    gEsp = on;
}

extern "C" JNIEXPORT void JNICALL
Java_com_df_internal_FloatMenuService_nativeSetAimbot(
        JNIEnv*, jobject, jboolean on) {
    gAimbot = on;
}

extern "C" JNIEXPORT void JNICALL
Java_com_df_internal_FloatMenuService_nativeTick(
        JNIEnv*, jobject) {
    if (!gAttached) return;
}
