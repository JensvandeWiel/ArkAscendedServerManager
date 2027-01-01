import importlib.util
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location(
    "check_licenses", Path(__file__).with_name("check-licenses.py")
)
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


class LicenseCheckTest(unittest.TestCase):
    def test_pom_names_are_recognised(self):
        self.assertEqual(check.normalize("The Apache Software License, Version 2.0"), "Apache-2.0")
        self.assertEqual(check.normalize("GNU Lesser General Public License"), "LGPL-2.1")
        self.assertEqual(check.normalize("Eclipse Public License 1.0"), "EPL-1.0")
        self.assertEqual(check.normalize("rui Compose License"), "rui")

    def test_gpl_and_unknown_licenses_are_refused(self):
        self.assertIsNotNone(
            check.jvm_problem("a.b:c:1", [check.normalize("GNU General Public License v2")])
        )
        self.assertIsNotNone(check.jvm_problem("a.b:c:1", []))

    def test_one_allowed_choice_is_enough(self):
        self.assertIsNone(
            check.jvm_problem("ch.qos.logback:logback-core:1", ["EPL-2.0", "LGPL-2.1"])
        )

    def test_exceptions_hold_only_for_their_library(self):
        self.assertIsNone(check.jvm_problem("com.rotaros:rui:0.3.0", ["rui"]))
        self.assertIsNone(check.jvm_problem("org.jetbrains.pty4j:pty4j:0.13.4", ["EPL-1.0"]))
        self.assertIsNotNone(check.jvm_problem("other:lib:1", ["EPL-1.0"]))
        self.assertIsNotNone(check.jvm_problem("com.rotarosx:rui:1", ["rui"]))

    def test_cargo_expressions(self):
        self.assertTrue(check.spdx_allowed("MIT OR Apache-2.0"))
        self.assertTrue(check.spdx_allowed("(MIT OR Apache-2.0) AND Unicode-3.0"))
        self.assertTrue(check.spdx_allowed("MIT/Apache-2.0"))
        self.assertFalse(check.spdx_allowed("GPL-2.0"))
        self.assertFalse(check.spdx_allowed("MIT AND GPL-2.0"))
        self.assertFalse(check.spdx_allowed(""))


if __name__ == "__main__":
    unittest.main()
