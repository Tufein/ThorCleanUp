import os
import tempfile
import time
import unittest
from pathlib import Path

from thorcleanup import duplicates


def _write(path, content, age_days=20):
    path.write_bytes(content)
    t = time.time() - age_days * 86400
    os.utime(path, (t, t))
    return path


class TestDuplicates(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def test_identical_files_grouped_keeper_oldest(self):
        a = _write(self.root / "a.txt", b"zelfde inhoud", age_days=30)
        b = _write(self.root / "b.txt", b"zelfde inhoud", age_days=10)
        _write(self.root / "c.txt", b"anders", age_days=10)
        groups = duplicates.find_duplicate_groups(
            [(a, a.stat().st_size), (b, b.stat().st_size),
             (self.root / "c.txt", (self.root / "c.txt").stat().st_size)])
        self.assertEqual(len(groups), 1)
        self.assertEqual(groups[0]["keeper"], a)
        self.assertEqual(groups[0]["copies"], [b])
        self.assertTrue(groups[0]["sha256"])

    def test_different_content_not_duplicate(self):
        a = _write(self.root / "a.txt", b"een")
        b = _write(self.root / "b.txt", b"twee")
        self.assertEqual(duplicates.find_duplicate_groups(
            [(a, a.stat().st_size), (b, b.stat().st_size)]), [])

    def test_zero_size_excluded(self):
        a = _write(self.root / "a.txt", b"")
        b = _write(self.root / "b.txt", b"")
        self.assertEqual(duplicates.find_duplicate_groups([(a, 0), (b, 0)]), [])

    def test_hardlinks_not_removable_duplicates(self):
        a = _write(self.root / "a.txt", b"inhoud")
        link = self.root / "hardlink.txt"
        os.link(a, link)
        groups = duplicates.find_duplicate_groups(
            [(a, a.stat().st_size), (link, link.stat().st_size)])
        self.assertEqual(groups, [])


if __name__ == "__main__":
    unittest.main()
