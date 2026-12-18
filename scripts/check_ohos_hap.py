"""Check the debug GearUI HAP against the local Kotlin/Native build."""
import hashlib
import json
import sys
import zipfile
from pathlib import Path


def check(hap, shared):
    with zipfile.ZipFile(hap) as archive:
        app = json.loads(archive.read("module.json"))["app"]
        if app["bundleName"] != "com.gearui.kit.sample":
            raise ValueError("Unexpected bundle name")
        for path in ("ets/modules.abc", "resources/resfile/avatars/gearui.png",
                     "resources/resfile/icons/app_folder.png"):
            if not archive.getinfo(path).file_size:
                raise ValueError(f"Empty {path}")
        for lib in ("shared", "kuikly_entry", "kuikly", "knoi", "pag", "c++_shared"):
            path = f"libs/arm64-v8a/lib{lib}.so"
            with archive.open(path) as stream:
                header = stream.read(20)
            # ELF64, little-endian, ET_DYN, EM_AARCH64.
            if header[:6] != b"\x7fELF\x02\x01" or header[16:20] != b"\x03\x00\xb7\x00":
                raise ValueError(f"Invalid arm64 shared object: {path}")
        if archive.read("libs/arm64-v8a/libshared.so") != Path(shared).read_bytes():
            raise ValueError("Packaged Kotlin library differs from the local build")
        if any(path.endswith(".ets") for path in archive.namelist()):
            raise ValueError("Unexpected ArkTS source packaged in the HAP")
        bad = archive.testzip()
        if bad:
            raise ValueError(f"Bad CRC: {bad}")
    print(app["compileSdkType"], app["compileSdkVersion"], hashlib.sha256(Path(hap).read_bytes()).hexdigest())


if __name__ == "__main__":
    check(*sys.argv[1:])
