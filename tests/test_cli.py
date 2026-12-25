import io
import json
import os
import tempfile
import time
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

from thorcleanup.cli import main as cli_main


def _run(argv):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = cli_main(argv)
        except SystemExit as exc:
            code = exc.code
    return code, out.getvalue() + err.getvalue()


def _old(path, days=40, content="x"):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    t = time.time() - days * 86400
    os.utime(path, (t, t))
    return path


class TestCliWithFakeHome(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.home = Path(self.tmp.name)
        h = self.home
        self.thumb = _old(h / ".cache/thumbnails/thumb1.png", 40, "thumb-oud")
        self.thumb_recent = _old(h / ".cache/thumbnails/recent.png", 2, "thumb-nieuw")
        self.ds_store = _old(h / ".DS_Store", 1, "junk")
        self.log_current = _old(h / "huidig.log", 40, "lopende log")
        self.log_rotated = _old(h / "oud.log.1", 40, "geroteerd")
        self.backup = _old(h / "backup.bak", 20, "bak")
        self.broken = h / "kapotte-link"
        self.broken.symlink_to(h / "bestaat-niet")
        self.empty_dir = h / "lege-map"
        self.empty_dir.mkdir()
        t = time.time() - 40 * 86400
        os.utime(self.empty_dir, (t, t))
        self.dupe_old = _old(h / "zelfde1.txt", 30, "identiek")
        self.dupe_new = _old(h / "zelfde2.txt", 20, "identiek")
        _old(h / "verschillend.txt", 20, "anders")
        self.partial = _old(h / "download.deel.crdownload", 10, "deel")
        self.core = _old(h / "core.1234", 10, "core")
        self.iso = _old(h / "Downloads/install.iso", 100, "iso")
        self.secret = _old(h / "etc/secret.bak", 60, "NOOIT")
        self.dead_pid = _old(h / "dood.pid", 10, "4194303\n")
        self.alive_pid = _old(h / "leeft.pid", 10, f"{os.getpid()}\n")

    def tearDown(self):
        self.tmp.cleanup()

    def _scan_json(self):
        code, out = _run(["scan", "--json", "--root", str(self.home)])
        self.assertEqual(code, 0)
        return json.loads(out)

    def test_scan_json_categories_and_never(self):
        data = self._scan_json()
        by_cat = {}
        for f in data["findings"]:
            by_cat.setdefault(f["category"], []).append(f["path"])
        self.assertIn(str(self.thumb), by_cat.get("thumbnails", []))
        self.assertNotIn(str(self.thumb_recent), by_cat.get("thumbnails", []))
        self.assertIn(str(self.ds_store), by_cat.get("junk_cross_os", []))
        self.assertIn(str(self.log_rotated), by_cat.get("rotated_logs_home", []))
        self.assertNotIn(str(self.log_current),
                         [p for ps in by_cat.values() for p in ps])
        self.assertIn(str(self.backup), by_cat.get("junk_editor", []))
        self.assertIn(str(self.broken), by_cat.get("broken_symlinks", []))
        self.assertIn(str(self.empty_dir), by_cat.get("empty_dirs", []))
        self.assertIn(str(self.dupe_new), by_cat.get("duplicates", []))
        self.assertNotIn(str(self.dupe_old), by_cat.get("duplicates", []))
        self.assertIn(str(self.iso), by_cat.get("downloads_installers", []))
        self.assertIn(str(self.core), by_cat.get("core_dumps_home", []))
        self.assertIn(str(self.partial), by_cat.get("download_partials", []))
        self.assertIn(str(self.dead_pid), by_cat.get("stale_locks", []))
        # NEVER-denylist: secret.bak onder etc/ mag nooit een bevinding zijn.
        alle_paden = [f["path"] for f in data["findings"]]
        self.assertNotIn(str(self.secret), alle_paden)
        self.assertGreaterEqual(data["denied_count"], 1)
        summary_ids = [r["id"] for r in data["summary"]]
        self.assertIn("never", summary_ids)
        sugg = {s["id"]: s["command"] for s in data["external_suggestions"]}
        self.assertEqual(sugg["pip"], "pip cache purge")
        self.assertEqual(sugg["journal"], "journalctl --vacuum-time=14d")

    def test_scan_text_table(self):
        code, out = _run(["scan", "--root", str(self.home)])
        self.assertEqual(code, 0)
        self.assertIn("✓VEILIG", out)
        self.assertIn("⛔NOOIT", out)
        self.assertIn("Thumbnails", out)

    def test_clean_without_yes_is_dry_run_and_touches_nothing(self):
        code, out = _run(["clean", "--root", str(self.home),
                          "--category", "thumbnails"])
        self.assertEqual(code, 0)
        self.assertIn("DRY-RUN", out)
        self.assertTrue(self.thumb.is_file())
        files = self.home / ".local/share/Trash/files"
        self.assertFalse(files.is_dir() and any(files.iterdir()))

    def test_clean_yes_thumbnails_then_trash_list_and_restore(self):
        code, out = _run(["clean", "--yes", "--root", str(self.home),
                          "--category", "thumbnails"])
        self.assertEqual(code, 0)
        self.assertFalse(self.thumb.exists())
        self.assertTrue(self.thumb_recent.is_file())  # te jong: onaangeroerd
        info_dir = self.home / ".local/share/Trash/info"
        infos = list(info_dir.glob("*.trashinfo"))
        self.assertEqual(len(infos), 1)
        self.assertIn("thumb1.png", infos[0].read_text(encoding="utf-8"))

        code, out = _run(["trash-list", "--root", str(self.home)])
        self.assertIn("thumb1.png", out)
        code, out = _run(["restore", "--root", str(self.home), "--last", "1"])
        self.assertEqual(code, 0)
        self.assertTrue(self.thumb.is_file())
        self.assertEqual(list(info_dir.glob("*.trashinfo")), [])

    def test_review_requires_include_review(self):
        code, out = _run(["clean", "--yes", "--root", str(self.home),
                          "--category", "junk_editor"])
        self.assertTrue(self.backup.is_file())  # REVIEW niet automatisch mee
        code, out = _run(["clean", "--yes", "--include-review", "--root",
                          str(self.home), "--category", "junk_editor"])
        self.assertFalse(self.backup.exists())

    def test_denylist_secret_never_moved_even_with_include_review(self):
        code, out = _run(["clean", "--yes", "--include-review",
                          "--root", str(self.home)])
        self.assertTrue(self.secret.is_file())
        self.assertEqual(self.secret.read_text(encoding="utf-8"), "NOOIT")

    def test_root_before_subcommand_scan(self):
        # python3 -m thorcleanup --root <pad> scan (geen argparse-fout)
        code, out = _run(["--root", str(self.home), "scan", "--json"])
        self.assertEqual(code, 0, out)
        data = json.loads(out)
        paths = [f["path"] for f in data["findings"]]
        self.assertIn(str(self.thumb), paths)
        # ook via het pakket-entrypoint (__main__)
        from thorcleanup.__main__ import main as pkg_main
        out2, err2 = io.StringIO(), io.StringIO()
        with redirect_stdout(out2), redirect_stderr(err2):
            code2 = pkg_main(["--root", str(self.home), "scan", "--json"])
        self.assertEqual(code2, 0, out2.getvalue() + err2.getvalue())
        data2 = json.loads(out2.getvalue())
        self.assertIn(str(self.thumb), [f["path"] for f in data2["findings"]])

    def test_root_only_no_subcommand_launches_gui_no_argparse_error(self):
        # python3 -m thorcleanup --root <pad>  ->  GUI/start, geen traceback
        from unittest.mock import patch
        from thorcleanup.__main__ import main as pkg_main
        old = os.environ.pop("THORCLEANUP_ROOT", None)
        try:
            with patch("thorcleanup.gui.app.launch", return_value=0) as launch:
                code, out = _run(["--root", str(self.home)])
            self.assertEqual(code, 0, out)
            launch.assert_called_once()
            self.assertEqual(os.environ.get("THORCLEANUP_ROOT"), str(self.home))
            self.assertNotIn("Traceback", out)
            self.assertNotIn("usage:", out)
            # idem via __main__
            with patch("thorcleanup.gui.app.launch", return_value=0) as launch:
                out2, err2 = io.StringIO(), io.StringIO()
                with redirect_stdout(out2), redirect_stderr(err2):
                    code2 = pkg_main(["--root=" + str(self.home)])
            self.assertEqual(code2, 0, out2.getvalue() + err2.getvalue())
            launch.assert_called_once()
        finally:
            if old is None:
                os.environ.pop("THORCLEANUP_ROOT", None)
            else:
                os.environ["THORCLEANUP_ROOT"] = old

    def test_no_args_gui_fallback_no_traceback(self):
        import importlib.util
        if importlib.util.find_spec("tkinter") is not None:
            self.skipTest("tkinter aanwezig in deze omgeving")
        from thorcleanup.__main__ import main as pkg_main
        out, err = io.StringIO(), io.StringIO()
        with redirect_stdout(out), redirect_stderr(err):
            code = pkg_main([])
        combined = out.getvalue() + err.getvalue()
        self.assertNotEqual(code, 0)
        self.assertIn("Tkinter", combined)
        self.assertNotIn("Traceback", combined)


if __name__ == "__main__":
    unittest.main()
