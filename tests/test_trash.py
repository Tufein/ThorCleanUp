import json
import os
import re
import tempfile
import unittest
from pathlib import Path

from thorcleanup import trash as trash_mod
from thorcleanup.rules import resolve_context


class TestTrash(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.home = Path(self.tmp.name)
        self.ctx = resolve_context(self.home)

    def tearDown(self):
        self.tmp.cleanup()

    def _file(self, rel, content="data"):
        p = self.home / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(content, encoding="utf-8")
        return p

    def test_move_to_trash_and_info(self):
        src = self._file("map/bestand met spatie.txt", "hallo")
        result = trash_mod.move_to_trash(src, self.ctx, category="junk_editor")
        self.assertFalse(src.exists())
        trashed = Path(result["trashed"])
        self.assertTrue(trashed.is_file())
        self.assertEqual(trashed.read_text(encoding="utf-8"), "hallo")
        info_text = Path(result["info"]).read_text(encoding="utf-8")
        self.assertIn("[Trash Info]", info_text)
        self.assertIn("Path=", info_text)
        m = re.search(r"DeletionDate=(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2})", info_text)
        self.assertIsNotNone(m)
        entries = trash_mod.list_trash(self.ctx)
        self.assertEqual(len(entries), 1)
        # Uri-decoded origineel pad moet herkenbaar terugkomen.
        self.assertTrue(entries[0]["original_path"].endswith("bestand met spatie.txt"))
        self.assertEqual(entries[0]["size"], 5)

    def test_collision_gets_dot2_name(self):
        a = self._file("een/file.txt", "eerste")
        b = self._file("twee/file.txt", "tweede")
        r1 = trash_mod.move_to_trash(a, self.ctx)
        r2 = trash_mod.move_to_trash(b, self.ctx)
        self.assertNotEqual(r1["name"], r2["name"])
        self.assertEqual(r2["name"], "file.2.txt")
        entries = trash_mod.list_trash(self.ctx)
        self.assertEqual(len(entries), 2)

    def test_restore_roundtrip_removes_info_and_creates_parents(self):
        src = self._file("diep/nest/bestand.txt", "terug")
        result = trash_mod.move_to_trash(src, self.ctx)
        # Ouders weghalen, restore moet ze opnieuw aanmaken.
        nest = self.home / "diep"
        import shutil
        shutil.rmtree(nest)
        out = trash_mod.restore_entry(result["name"], self.ctx)
        self.assertEqual(out["status"], "restored")
        self.assertTrue(src.is_file())
        self.assertEqual(src.read_text(encoding="utf-8"), "terug")
        self.assertEqual(trash_mod.list_trash(self.ctx), [])

    def test_restore_never_overwrites(self):
        src = self._file("bestand.txt", "origineel")
        result = trash_mod.move_to_trash(src, self.ctx)
        src.write_text("nieuw bestand op dezelfde plek", encoding="utf-8")
        out = trash_mod.restore_entry(result["name"], self.ctx)
        self.assertEqual(out["status"], "skipped")
        self.assertEqual(src.read_text(encoding="utf-8"), "nieuw bestand op dezelfde plek")
        self.assertEqual(len(trash_mod.list_trash(self.ctx)), 1)

    def test_restore_last_and_all(self):
        a = self._file("a.txt", "a")
        b = self._file("b.txt", "b")
        trash_mod.move_to_trash(a, self.ctx)
        trash_mod.move_to_trash(b, self.ctx)
        results = trash_mod.restore_last(1, self.ctx)
        self.assertEqual(results[0]["status"], "restored")
        self.assertEqual(trash_mod.restore_all(self.ctx)[0]["status"], "restored")
        self.assertTrue(a.is_file() and b.is_file())

    def test_quarantine_manifest_and_restore(self):
        src = self._file("dev/node_modules/pakket.js", "js") if False else self._file("map/artefact.txt", "x")
        result = trash_mod.move_to_quarantine(src, self.ctx, category="dev_artifacts")
        self.assertFalse(src.exists())
        qdir = Path(result["manifest_dir"])
        manifest = qdir / "manifest.jsonl"
        self.assertTrue(manifest.is_file())
        record = json.loads(manifest.read_text(encoding="utf-8").splitlines()[0])
        self.assertEqual(record["category"], "dev_artifacts")
        self.assertEqual(record["orig"], str(src))
        out = trash_mod.restore_quarantine_entry(result["name"], self.ctx)
        self.assertEqual(out["status"], "restored")
        self.assertTrue(src.is_file())

    def test_denied_file_never_moved(self):
        secret = self._file("geheim.key", "sleutel")
        with self.assertRaises(PermissionError):
            trash_mod.move_to_trash(secret, self.ctx)
        self.assertTrue(secret.is_file())

    def test_broken_symlink_moves_link_itself(self):
        link = self.home / "kapotte-link"
        link.symlink_to(self.home / "bestaat-niet-xyz")
        result = trash_mod.move_to_trash(link, self.ctx)
        self.assertFalse(os.path.lexists(link))
        self.assertTrue(Path(result["trashed"]).is_symlink())
        out = trash_mod.restore_entry(result["name"], self.ctx)
        self.assertEqual(out["status"], "restored")
        self.assertTrue(link.is_symlink())

    def test_empty_trash_explicit(self):
        a = self._file("a.txt", "aa")
        trash_mod.move_to_trash(a, self.ctx)
        count, total = trash_mod.empty_trash(self.ctx)
        self.assertEqual(count, 1)
        self.assertGreater(total, 0)
        self.assertEqual(trash_mod.list_trash(self.ctx), [])


if __name__ == "__main__":
    unittest.main()
