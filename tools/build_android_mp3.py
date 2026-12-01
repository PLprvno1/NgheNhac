"""Rebuild the bundled encoder libraries using the Android NDK. Build-time only."""
import argparse
import hashlib
from pathlib import Path
import platform
import subprocess
import tarfile
import tempfile

ROOT = Path(__file__).resolve().parents[1]
ARCHIVE = ROOT / "third_party/lame/lame-4.0.tar.gz"
SHA256 = "3df5124d5ad3a98312ffd7ba6a9b36230e4f8a3e66d3ce0f425e336c32d216eb"
ABIS = {"x86_64": "x86_64-linux-android24", "arm64-v8a": "aarch64-linux-android24"}
SOURCES = """
VbrTag bitstream encoder fft gain_analysis id3tag lame newmdct presets
psymodel quantize quantize_pvt reservoir set_get tables takehiro util
vbrquantize version mpglib_interface
""".split()

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("ndk", type=Path, help="NDK r28c directory")
    ndk = parser.parse_args().ndk.resolve()
    assert hashlib.sha256(ARCHIVE.read_bytes()).hexdigest() == SHA256, "LAME checksum mismatch"
    host = {"Windows": "windows", "Linux": "linux", "Darwin": "darwin"}[platform.system()]
    bin_dir = ndk / "toolchains/llvm/prebuilt" / (host + "-x86_64") / "bin"
    extension = ".exe" if host == "windows" else ""
    clang = str(bin_dir / ("clang" + extension))
    cpp = ROOT / "app/src/main/cpp"
    with tempfile.TemporaryDirectory(prefix="nghenhac-lame-") as working:
        work = Path(working)
        with tarfile.open(ARCHIVE) as source:
            source.extractall(work, filter="data")
        src = work / "lame-4.0"
        for abi, target in ABIS.items():
            out = work / abi
            out.mkdir()
            build(clang, target, src, cpp, out)
            dest = ROOT / "app/src/main/jniLibs" / abi
            dest.mkdir(parents=True, exist_ok=True)
            for library in out.glob("*.so"):
                (dest / library.name).write_bytes(library.read_bytes())

def build(clang, target, src, cpp, out):
    common = [clang, "--target=" + target, "-O2", "-fPIC", "-shared", "-DNDEBUG",
              "-Wl,--no-undefined", "-Wl,-z,max-page-size=16384", "-Wl,-z,common-page-size=16384",
              "-Wl,--build-id=sha1", "-Wl,--strip-debug", "-I" + str(src / "include")]
    subprocess.run(common + ["-DHAVE_CONFIG_H", "-I" + str(cpp / "lame"),
                              "-I" + str(src), "-Wl,-soname,libmp3lame.so",
                              *(str(src / "libmp3lame" / (name + ".c")) for name in SOURCES),
                              "-lm", "-o", str(out / "libmp3lame.so")], check=True)
    subprocess.run(common + [str(cpp / "mp3_encoder_jni.c"), "-L" + str(out), "-lmp3lame",
                              "-Wl,-soname,libnghenhac_encoder.so",
                              "-o", str(out / "libnghenhac_encoder.so")], check=True)

if __name__ == "__main__":
    main()

