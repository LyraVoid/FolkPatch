"""Exercise the FolkPatch package_config parser on the host without Android.

The parser in zygiskd/src/root_impl/folkpatch.c is extracted verbatim and
compiled against stubs for the Android logging macros and the package UID
lookup, the same technique used by test_status.py.
"""
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def parser_source():
    source = (ROOT / "zygiskd/src/root_impl/folkpatch.c").read_text()
    start = source.index("struct package_config {")
    end = source.index("bool folkpatch_uid_is_manager(uid_t uid) {")
    end = source.index("\n}\n", end) + 3
    return source[start:end]


class FolkPatchConfigTest(unittest.TestCase):
    def harness(self, directory, config, manager_uid=0, manager_pkg=None):
        (directory / "package_config").write_text(config)
        if manager_pkg is not None:
            (directory / "manager_package").write_text(manager_pkg)
        program = directory / "config.c"
        program.write_text(
            "#include <stdio.h>\n"
            "#include <stdlib.h>\n"
            "#include <string.h>\n"
            "#include <stdbool.h>\n"
            "#include <stdint.h>\n"
            "#include <sys/types.h>\n"
            "#include <unistd.h>\n"
            "#include <errno.h>\n"
            "#define LOGE(...) ((void)0)\n"
            "#define LOGW(...) ((void)0)\n"
            "#define LOGI(...) ((void)0)\n"
            "#define APP_ID(uid) ((uid) % 100000)\n"
            "#define IS_ISOLATED_SERVICE(uid) ((APP_ID(uid)) >= 90000)\n"
            "#define FOLKPATCH_PACKAGE_CONFIG \"package_config\"\n"
            "#define FOLKPATCH_MANAGER_PACKAGE_FILE \"manager_package\"\n"
            "#define FOLKPATCH_MANAGER_PACKAGE \"me.yuki.folk\"\n"
            f"static uid_t uid_from_pkg(const char *pkg) {{\n"
            f"  (void)pkg; return (uid_t){manager_uid};\n"
            f"}}\n"
            + parser_source()
            + "\nint main(int argc, char **argv) {\n"
            "  if (argc < 3) return 2;\n"
            "  uid_t uid = (uid_t)strtoul(argv[2], NULL, 10);\n"
            "  if (strcmp(argv[1], \"root\") == 0) printf(\"%d\\n\", folkpatch_uid_granted_root(uid));\n"
            "  else if (strcmp(argv[1], \"umount\") == 0) printf(\"%d\\n\", folkpatch_uid_should_umount(uid, argc > 3 ? argv[3] : \"\"));\n"
            "  else if (strcmp(argv[1], \"manager\") == 0) printf(\"%d\\n\", folkpatch_uid_is_manager(uid));\n"
            "  else return 3;\n"
            "  return 0;\n"
            "}\n"
        )
        binary = directory / "config"
        subprocess.run(
            ["cc", "-std=c99", "-D_GNU_SOURCE", "-Wall", "-Wextra", "-Werror",
             str(program), "-o", str(binary)],
            check=True,
        )
        return binary, directory

    def run_query(self, harness, *args):
        binary, directory = harness
        return subprocess.run(
            [str(binary), *args], cwd=directory, check=True, capture_output=True, text=True
        ).stdout.strip()

    def test_header_csv_root_and_denylist(self):
        with tempfile.TemporaryDirectory(prefix="folkzygisk-config-") as temporary:
            directory = Path(temporary)
            binary = self.harness(
                directory,
                "pkg,exclude,allow,uid,to_uid,sctx\n"
                "com.example.app,0,1,10047,0,u:r:untrusted_app:s0\n"
                "com.example.other,1,0,1010047,0,u:r:untrusted_app:s0\n",
            )
            self.assertEqual(self.run_query(binary, "root", "10047"), "1")
            self.assertEqual(self.run_query(binary, "root", "1010047"), "0")
            self.assertEqual(self.run_query(binary, "umount", "1010047"), "1")
            self.assertEqual(self.run_query(binary, "root", "10099"), "0")

    def test_empty_missing_and_malformed_files_are_safe(self):
        with tempfile.TemporaryDirectory(prefix="folkzygisk-config-") as temporary:
            directory = Path(temporary)
            binary = self.harness(directory, "")
            self.assertEqual(self.run_query(binary, "root", "10047"), "0")
            (directory / "package_config").unlink()
            self.assertEqual(self.run_query(binary, "root", "10047"), "0")
            binary = self.harness(
                directory,
                "pkg,exclude,allow,uid,to_uid,sctx\n"
                "broken-line\n"
                "com.example.app,0,1,10047\n",
            )
            self.assertEqual(self.run_query(binary, "root", "10047"), "1")

    def test_isolated_service_falls_back_to_process_name(self):
        with tempfile.TemporaryDirectory(prefix="folkzygisk-config-") as temporary:
            directory = Path(temporary)
            binary = self.harness(
                directory,
                "pkg,exclude,allow,uid,to_uid,sctx\n"
                "com.example.app,1,0,10047,0,u:r:untrusted_app:s0\n",
            )
            self.assertEqual(
                self.run_query(binary, "umount", "99001", "com.example.app:remote"),
                "1",
            )

    def test_manager_package_file_overrides_default(self):
        with tempfile.TemporaryDirectory(prefix="folkzygisk-config-") as temporary:
            directory = Path(temporary)
            binary = self.harness(directory, "", manager_uid=10234,
                                   manager_pkg="com.example.manager\n")
            self.assertEqual(self.run_query(binary, "manager", "10234"), "1")
            self.assertEqual(self.run_query(binary, "manager", "10047"), "0")


if __name__ == "__main__":
    unittest.main()
