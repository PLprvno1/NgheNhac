# LAME 4.0 for NgheNhac

The upstream source archive comes from the [LAME 4.0 release](https://sourceforge.net/projects/lame/files/lame/4.0/). The build script checks SHA-256 before using it. The library is distributed under the GNU Library General Public License, version 2 or later, as stated in the upstream encoder source. The corresponding upstream source is included here. The license is included in Android assets.

The separate shared library `libmp3lame.so` is dynamically linked by `libnghenhac_encoder.so`. Use `python tools/build_android_mp3.py <Android-NDK-r28c>` to rebuild both libraries for Android API 24 and both shipped ABIs. This is a development command. The APK runs the compiled Android libraries directly.

