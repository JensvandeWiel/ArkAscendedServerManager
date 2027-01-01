import importlib.util
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("check_cla", Path(__file__).with_name("check-cla.py"))
cla = importlib.util.module_from_spec(spec)
spec.loader.exec_module(cla)


def commit(login, kind="User"):
    return {"author": {"login": login, "type": kind}, "commit": {"author": {"name": login}}}


def comment(login, body):
    return {"user": {"login": login}, "body": body}


class ClaCheckTest(unittest.TestCase):
    def test_maintainer_and_bots_need_nothing(self):
        commits = [commit("JensvandeWiel"), commit("renovate[bot]", "Bot")]
        self.assertEqual(cla.missing(commits, [], set()), [])

    def test_a_new_author_has_to_accept(self):
        self.assertEqual(cla.missing([commit("ada")], [], set()), ["ada"])

    def test_a_signature_or_own_comment_clears_an_author(self):
        self.assertEqual(
            cla.missing([commit("Ada")], [], cla.signed_logins("# who\nada 2027-01-01\n")), []
        )
        self.assertEqual(
            cla.missing([commit("ada")], [comment("ada", cla.STATEMENT + "\n")], set()), []
        )

    def test_someone_else_cannot_accept_for_an_author(self):
        self.assertEqual(
            cla.missing([commit("ada")], [comment("grace", cla.STATEMENT)], set()), ["ada"]
        )

    def test_an_unlinked_email_is_not_accepted(self):
        unlinked = {"author": None, "commit": {"author": {"name": "Anon"}}}
        self.assertEqual(len(cla.missing([unlinked], [], set())), 1)


if __name__ == "__main__":
    unittest.main()
