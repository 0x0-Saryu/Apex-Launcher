# NDK_TOOLCHAIN_VERSION := 4.9
APP_PLATFORM := android-21
APP_STL := c++_shared
# APP_ABI := armeabi-v7a arm64-v8a x86 x86_64
# Binary hardening and 16 KB page-size ELF alignment for Android 15+ devices
APP_CFLAGS += -fstack-protector-strong -D_FORTIFY_SOURCE=2
APP_CPPFLAGS += -fstack-protector-strong -D_FORTIFY_SOURCE=2
APP_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,relro -Wl,-z,now
