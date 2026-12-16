"""Tests for tools/build-verification-matrix.py.

Run with:  python -m unittest discover -s tools -p "test_*.py"
"""

from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).with_name("build-verification-matrix.py")
_spec = importlib.util.spec_from_file_location("build_verification_matrix", MODULE_PATH)
matrix = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(matrix)


class VerificationMatrixTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.audit = matrix.load_audit_module()
        cls.rows = matrix.build_rows(cls.audit)
        cls.by_name = {}
        for row in cls.rows:
            cls.by_name.setdefault(row["name"], row)

    def test_all_modelled_options_are_present_once(self):
        modelled = self.audit.parse_ini_models() + self.audit.parse_cli_models()
        self.assertEqual(len(self.rows), len(modelled))
        keys = [(row["Location"], row["name"], row["model_field"]) for row in self.rows]
        self.assertEqual(len(keys), len(set(keys)))
        self.assertGreater(len(self.rows), 250)

    def test_cli_options_are_launch_only(self):
        row = self.by_name["NoDinos"]
        self.assertEqual(row["category"], "launch-only")
        self.assertEqual(row["target_levels"], "V1,V2,V3")
        self.assertIn("cmdline", row["probe_kind"])

    def test_baby_setting_is_server_effective(self):
        row = self.by_name["BabyMatureSpeedMultiplier"]
        self.assertEqual(row["category"], "server-effective")
        self.assertEqual(row["target_levels"], "V1,V2,V3")
        self.assertEqual(row["status"], "planned")

    def test_external_and_client_overrides(self):
        self.assertEqual(self.by_name["BanListURL"]["category"], "external-service")
        self.assertEqual(self.by_name["ServerCrosshair"]["category"], "client-only")
        self.assertEqual(self.by_name["AllowThirdPersonPlayer"]["category"], "client-only")
        self.assertEqual(self.by_name["CustomNotificationURL"]["category"], "external-service")

    def test_render_is_deterministic_and_has_categories(self):
        first = matrix.render_csv(self.rows)
        second = matrix.render_csv(matrix.build_rows(self.audit))
        self.assertEqual(first, second)
        markdown = matrix.render_markdown(self.rows)
        for category in matrix.CATEGORIES:
            self.assertIn(f"`{category}`", markdown)
        self.assertIn(f"Modelled options: **{len(self.rows)}**", markdown)


if __name__ == "__main__":
    unittest.main()
