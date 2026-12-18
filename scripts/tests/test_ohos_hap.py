import json
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from check_ohos_hap import check  # noqa: E402


class HapTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.hap = Path(tmp.name) / "sample.hap"
        self.lib = self.hap.with_suffix(".so")
        self.lib.write_bytes(b"\x7fELF\x02\x01" + bytes(10) + b"\x03\x00\xb7\x00")
        self.files = {
            "module.json": json.dumps({"app": {"bundleName": "com.gearui.kit.sample",
                                              "compileSdkType": "OpenHarmony", "compileSdkVersion": "26"}}),
            "ets/modules.abc": b"abc",
            "resources/resfile/avatars/gearui.png": b"avatar",
            "resources/resfile/icons/app_folder.png": b"folder",
        }
        for lib in ("shared", "knoi", "kuikly_entry", "kuikly", "pag", "c++_shared"):
            self.files[f"libs/arm64-v8a/lib{lib}.so"] = self.lib.read_bytes()

    def verify(self):
        with ZipFile(self.hap, "w") as archive:
            for name, data in self.files.items():
                archive.writestr(name, data)
        check(self.hap, self.lib)

    def test_complete(self):
        self.verify()

    def test_stale_library(self):
        self.lib.write_bytes(self.lib.read_bytes() + b"new")
        with self.assertRaisesRegex(ValueError, "differs"):
            self.verify()

    def test_wrong_machine(self):
        self.files["libs/arm64-v8a/libkuikly_entry.so"] = self.lib.read_bytes()[:-2] + b"\x3e\x00"
        with self.assertRaisesRegex(ValueError, "arm64"):
            self.verify()

    def test_missing_asset(self):
        del self.files["resources/resfile/icons/app_folder.png"]
        with self.assertRaises(KeyError):
            self.verify()

    def test_source_in_media(self):
        self.files["resources/base/media/PicResource.ets"] = b"source"
        with self.assertRaisesRegex(ValueError, "ArkTS"):
            self.verify()
