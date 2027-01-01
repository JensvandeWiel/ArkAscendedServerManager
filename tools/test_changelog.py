import unittest

import changelog

TAGS = ["v0.8.0", "v0.8.1-rc1", "v0.8.1", "v0.9.0", "v0.10.0-rc2", "v0.10.0-rc10", "nightly"]


class ChangelogTest(unittest.TestCase):
    def test_a_final_version_compares_with_the_previous_final_one(self):
        self.assertEqual("v0.9.0", changelog.previous_tag("v0.10.0", TAGS))
        self.assertEqual("v0.8.0", changelog.previous_tag("v0.8.1", TAGS))

    def test_a_candidate_compares_with_the_one_before_it(self):
        self.assertEqual("v0.10.0-rc10", changelog.previous_tag("v0.10.0-rc11", TAGS))
        self.assertEqual("v0.9.0", changelog.previous_tag("v0.10.0-rc1", TAGS))

    def test_the_first_version_has_nothing_to_compare_with(self):
        self.assertIsNone(changelog.previous_tag("v0.1.0", TAGS))

    def test_a_section_is_not_found_by_the_start_of_its_name(self):
        text = "## v0.8.1-rc1\n\ncandidate\n\n## v0.8.0\n\nfinal\n"

        self.assertIsNone(changelog.extract_section(text, "v0.8.1"))
        self.assertEqual("## v0.8.0\n\nfinal\n", changelog.extract_section(text, "v0.8.0"))

    def test_commits_are_grouped_by_what_users_notice(self):
        section = changelog.render_section(
            "v1.0.0",
            [
                ("a1", "feat(ui): server metrics", ""),
                ("b2", "fix: a crash", ""),
                ("c3", "feat!: relicense", ""),
                ("d4", "chore: tidy up", ""),
                ("e5", "docs: explain", ""),
                ("f6", "fix: a crash", ""),
                ("g7", "refactor: move settings", "BREAKING CHANGE: new folder"),
            ],
            "v0.9.0",
        )

        self.assertEqual(
            ["### Breaking changes", "### New", "### Fixed"],
            [line for line in section.splitlines() if line.startswith("###")],
        )
        self.assertIn("- Server metrics ([a1](", section)
        self.assertIn("- Move settings ([g7](", section)
        self.assertEqual(1, section.count("- A crash"))
        self.assertNotIn("Tidy up", section)
        self.assertIn("/compare/v0.9.0...v1.0.0)", section)

    def test_a_release_without_such_commits_says_so(self):
        section = changelog.render_section("v1.0.1", [("a1", "chore: bump", "")], None)

        self.assertEqual("## v1.0.1\n\nMaintenance release.\n", section)

    def test_a_commit_without_a_body_is_read(self):
        log = "a1\x1ffix: a crash\x1f\x1e\nb2\x1ffeat: a thing\x1fwhy\n\x1e\n"

        self.assertEqual(
            [("a1", "fix: a crash", ""), ("b2", "feat: a thing", "why")],
            changelog.parse_log(log),
        )

    def test_releases_missing_from_the_file_are_filled_in(self):
        text = "## v0.8.1\n\nnotes\n"

        self.assertEqual(["v0.10.0", "v0.9.0"], changelog.missing_tags("v0.10.0", text, TAGS))
        self.assertEqual(
            ["v0.10.0-rc2", "v0.9.0"], changelog.missing_tags("v0.10.0-rc2", text, TAGS)
        )
        self.assertEqual([], changelog.missing_tags("v0.8.1", text, TAGS))

    def test_anything_but_a_version_is_refused(self):
        with self.assertRaises(ValueError):
            changelog.version_key("v1.0; rm -rf /")


if __name__ == "__main__":
    unittest.main()
