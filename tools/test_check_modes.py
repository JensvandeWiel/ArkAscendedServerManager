import contextlib
import importlib.util
import io
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parents[1]


def load(name: str, script: str):
    spec = importlib.util.spec_from_file_location(name, ROOT / "tools" / script)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


INDEX = load("build_option_search_index", "build-option-search-index.py")
AUDIT = load("audit_options", "audit-options.py")


class SearchIndexCheckTest(unittest.TestCase):
    def run_check(self, out: Path) -> int:
        with (
            mock.patch.object(INDEX, "OUT", out),
            mock.patch.object(sys, "argv", ["x", "--check"]),
            contextlib.redirect_stdout(io.StringIO()),
        ):
            return INDEX.main()

    def test_check_fails_on_missing_or_stale_file_without_writing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "index.json"
            self.assertEqual(1, self.run_check(out))
            self.assertFalse(out.exists())
            out.write_text("[]\n", encoding="utf-8")
            self.assertEqual(1, self.run_check(out))
            self.assertEqual("[]\n", out.read_text(encoding="utf-8"))

    def test_committed_index_is_current(self) -> None:
        self.assertEqual(0, self.run_check(INDEX.OUT))


class AuditStaleOutputTest(unittest.TestCase):
    def test_detects_missing_and_stale_outputs_without_writing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "audit.md"
            self.assertEqual([report], AUDIT.stale_outputs({report: "new\n"}, True))
            self.assertFalse(report.exists())
            report.write_text("old\n", encoding="utf-8")
            self.assertEqual([report], AUDIT.stale_outputs({report: "new\n"}, True))
            self.assertEqual("old\n", report.read_text(encoding="utf-8"))

    def test_legacy_content_is_ignored_when_legacy_checkout_is_absent(self) -> None:
        committed = "- Legacy ARK Server Manager: 3\n## Legacy manager comparison\nrows\n## Next\n"
        generated = (
            "- Legacy ARK Server Manager: not found\n## Legacy manager comparison\nnone\n## Next\n"
        )
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "audit.md"
            report.write_text(committed, encoding="utf-8")
            self.assertEqual([], AUDIT.stale_outputs({report: generated}, False))


if __name__ == "__main__":
    unittest.main()
