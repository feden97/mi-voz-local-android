"""Build CosyVoice for ARM64 without linking to Qwen's GGML."""
from pathlib import Path
import hashlib
import os
import shutil
import subprocess
import sys
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
SDK = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
NDK = SDK / "ndk/27.2.12479018"
host = "windows-x86_64" if os.name == "nt" else ("darwin-x86_64" if sys.platform == "darwin" else "linux-x86_64")
exe = ".exe" if os.name == "nt" else ""
cmake = SDK / "cmake/3.22.1/bin"
os.environ["PATH"] = str(cmake) + os.pathsep + os.environ["PATH"]
binary = Path(tempfile.gettempdir()) / ("mv-cpu-" + hashlib.sha256(str(ROOT).encode()).hexdigest()[:12])
out = ROOT / "app/build/generated/voicesCpu/arm64-v8a"


def run(*args):
    subprocess.run(args, check=True)


def checkout(name, repo, revision):
    path = ROOT / "external" / name
    if not (path / ".git").exists():
        run("git", "init", path)
        run("git", "-C", path, "remote", "add", "origin", f"https://github.com/{repo}.git")
    if subprocess.run(["git", "-C", path, "cat-file", "-e", revision], stderr=subprocess.DEVNULL).returncode:
        run("git", "-C", path, "fetch", "--depth=1", "origin", revision)
    run("git", "-C", path, "checkout", "--detach", revision)
    return path


checkout("llama", "ggml-org/llama.cpp", "b8cf501a3b19f7c474770e1af8dc87d58af4f9de")
cosy = checkout("cosy", "Lourdle/cosyvoice.cpp", "c474ae59c11b6da54577e0268f140347ec7476ff")
run("git", "-C", cosy, "submodule", "update", "--init", "--depth=1", "vendor/pcre2")
aar = ROOT / "build/ort.aar"
aar.parent.mkdir(exist_ok=True)
if not aar.exists():
    urllib.request.urlretrieve(
        "https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.24.3/onnxruntime-android-1.24.3.aar",
        aar)
if hashlib.sha256(aar.read_bytes()).hexdigest() != "67397e4a970e75617f765d2015ceaf911917e1d822276cfb5792744e8085cbce":
    raise RuntimeError("Unexpected ONNX Runtime package")
with zipfile.ZipFile(aar) as archive:
    for name in archive.namelist():
        if name.startswith("headers/") or name == "jni/arm64-v8a/libonnxruntime.so":
            archive.extract(name, "build/ort")
run("cmake", "-G", "Ninja", "-S", "scripts/voices_cpu", "-B", binary,
    f"-DCMAKE_TOOLCHAIN_FILE={NDK}/build/cmake/android.toolchain.cmake",
    "-DANDROID_ABI=arm64-v8a", "-DANDROID_PLATFORM=android-31", "-DANDROID_STL=c++_static",
    "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON", "-DCMAKE_BUILD_TYPE=Release")
run("cmake", "--build", binary, "--target", "voices_cpu", "llama_tts_cpu", "-j", "3")
out.mkdir(parents=True, exist_ok=True)
for library in ("libvoices_cpu.so", "libllama_tts_cpu.so"):
    run(NDK / f"toolchains/llvm/prebuilt/{host}/bin/llvm-strip{exe}", "--strip-unneeded",
        binary / library, "-o", out / library)
shutil.copyfile("build/ort/jni/arm64-v8a/libonnxruntime.so", out / "libonnxruntime.so")
