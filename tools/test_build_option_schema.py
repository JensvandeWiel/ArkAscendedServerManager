import importlib.util
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location(
    "build_option_schema", ROOT / "tools/build-option-schema.py"
)
MOD = importlib.util.module_from_spec(SPEC)
sys.modules["build_option_schema"] = MOD
SPEC.loader.exec_module(MOD)


class BuildOptionSchemaTest(unittest.TestCase):
    def test_build_schema_contains_ini_and_launch_options(self) -> None:
        schema = MOD.build_schema()
        self.assertEqual(1, schema["version"])
        options = schema["options"]
        self.assertGreater(len(options), 250)

        files = {o["file"] for o in options}
        self.assertEqual({"GameUserSettings.ini", "Game.ini", "LaunchArgs"}, files)

        keys = {(o["file"], o["section"], o["key"]) for o in options}
        self.assertEqual(len(options), len(keys), "duplicate (file, section, key) in schema")

        by_key = {(o["file"], o["key"]): o for o in options}
        self.assertIn(("GameUserSettings.ini", "AutoSavePeriodMinutes"), by_key)
        self.assertEqual(
            "15", by_key[("GameUserSettings.ini", "AutoSavePeriodMinutes")]["defaultValue"]
        )
        self.assertIn(("Game.ini", "GenericXPMultiplier"), by_key)
        self.assertIn(("LaunchArgs", "Port"), by_key)
        self.assertTrue(by_key[("LaunchArgs", "QueryPort")]["unsure"])

    def test_maps_and_repeated_structs_are_present(self) -> None:
        by_field = {o["field"]: o for o in MOD.build_schema()["options"]}
        for field in ("playerBaseStatMultipliers", "perLevelStatsMultiplierDinoWild"):
            self.assertEqual("Map<Int, Float>?", by_field[field]["type"])
        for field in ("itemStatClamps", "mutagenLevelBoost", "mutagenLevelBoostBred"):
            self.assertEqual("Map<Int, Int>?", by_field[field]["type"])
        self.assertEqual("List<EngramOverride>", by_field["overrideNamedEngramEntries"]["type"])
        self.assertEqual("ARRAY", by_field["overrideNamedEngramEntries"]["kind"])

    def test_reordered_and_multiline_declarations(self) -> None:
        source = """
data class Options(
    @field:ArgOption(
        order = 1,
        kind = ArgKind.FLAG,
        name = "Reordered",
    )
    val reordered:
        Map<Int, List<Int>>? =
        null,
)
"""
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "Settings.kt"
            path.write_text(source, encoding="utf-8")
            (option,) = MOD.parse_cli_file(path)
        self.assertEqual(("Reordered", "FLAG"), (option["key"], option["kind"]))
        self.assertEqual("Map<Int, List<Int>>?", option["type"])
        self.assertIsNone(option["defaultValue"])


if __name__ == "__main__":
    unittest.main()
