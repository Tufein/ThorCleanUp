import os
import tempfile
import unittest
from pathlib import Path

from thorcleanup import safety


class TestSafety(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)

    def tearDown(self):
        self.tmp.cleanup()

    def test_system_paths_always_denied(self):
        for p in ("/etc/passwd", "/usr/bin/python3", "/proc/self/cmdline",
                  "/var/lib/dpkg/status", "/var/log/journal/x.journal",
                  "/boot/vmlinuz", "/tmp/afval.txt"):
            self.assertTrue(safety.is_hard_denied(p), p)
            self.assertTrue(safety.is_denied(p))

    def test_secrets_under_demo_root_denied(self):
        for rel in (".ssh/id_rsa", ".gnupg/private-keys-v1.d/key.gpg",
                    ".cargo/credentials.toml", ".cargo/config.toml",
                    ".cargo/bin/cargo", "etc/secret.bak", "var/lib/dpkg/status",
                    "sleutel.pem", "priv.key", "id_ed25519"):
            p = self.root / rel
            self.assertTrue(safety.is_denied(p, root=self.root), rel)

    def test_config_and_local_share_wholly_denied_unless_explicit(self):
        p = self.root / ".config/someapp/instellingen.txt"
        self.assertTrue(safety.is_denied(p, root=self.root))
        self.assertFalse(safety.is_denied(p, root=self.root, explicit_allow=True))
        q = self.root / ".local/share/someapp/data.txt"
        self.assertTrue(safety.is_denied(q, root=self.root))
        self.assertFalse(safety.is_denied(q, root=self.root, explicit_allow=True))
        # Maar zelfs expliciet wint de harde denylist voor geheimen/DB's:
        secret = self.root / ".config/someapp/key.pem"
        self.assertTrue(safety.is_denied(secret, root=self.root, explicit_allow=True))
        db = self.root / ".config/someapp/app.db"
        self.assertTrue(safety.is_denied(db, root=self.root, explicit_allow=True))

    def test_browser_private_files_denied(self):
        for name in ("History", "Cookies", "Login Data"):
            p = self.root / ".mozilla/firefox/profiel" / name
            self.assertTrue(safety.is_hard_denied(p, root=self.root), name)

    def test_under_allowed_root(self):
        inside = self.root / "sub" / "bestand.txt"
        self.assertTrue(safety.under_allowed_root(inside, [self.root]))
        self.assertTrue(safety.under_allowed_root(self.root, [self.root]))
        self.assertFalse(safety.under_allowed_root("/etc/passwd", [self.root]))

    def test_process_alive(self):
        self.assertTrue(safety.process_alive(os.getpid()))
        self.assertFalse(safety.process_alive(4194303))
        self.assertFalse(safety.process_alive("geen-getal"))
        self.assertFalse(safety.process_alive(0))

    def test_broken_symlink(self):
        doel = self.root / "echt.txt"
        doel.write_text("x", encoding="utf-8")
        goed = self.root / "link-goed"
        goed.symlink_to(doel)
        kapot = self.root / "link-kapot"
        kapot.symlink_to(self.root / "bestaat-niet.txt")
        self.assertFalse(safety.is_broken_symlink(doel))
        self.assertFalse(safety.is_broken_symlink(goed))
        self.assertTrue(safety.is_broken_symlink(kapot))


if __name__ == "__main__":
    unittest.main()
