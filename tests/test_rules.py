import tempfile
import unittest
from pathlib import Path

from thorcleanup.models import RiskLevel
from thorcleanup.rules import RULE_BY_ID, RULES, resolve_context


class TestRules(unittest.TestCase):
    def test_ids_unique_and_categories_present(self):
        ids = [r.id for r in RULES]
        self.assertEqual(len(ids), len(set(ids)))
        for required in ("thumbnails", "browser_cache", "junk_cross_os",
                         "rotated_logs_home", "cargo_registry", "download_partials",
                         "cache_unknown", "broken_symlinks", "empty_dirs",
                         "junk_editor", "desktop_ini", "duplicates", "large_old",
                         "dev_artifacts", "downloads_installers", "orphaned_appdata",
                         "core_dumps_home", "trash_contents", "external_suggestions",
                         "stale_locks", "never"):
            self.assertIn(required, RULE_BY_ID)

    def test_risk_levels(self):
        self.assertEqual(RULE_BY_ID["thumbnails"].risk, RiskLevel.SAFE)
        self.assertEqual(RULE_BY_ID["thumbnails"].min_age_days, 30)
        self.assertEqual(RULE_BY_ID["browser_cache"].risk, RiskLevel.SAFE)
        self.assertEqual(RULE_BY_ID["browser_cache"].min_age_days, 7)
        self.assertEqual(RULE_BY_ID["junk_cross_os"].min_age_days, 0)
        self.assertEqual(RULE_BY_ID["duplicates"].risk, RiskLevel.REVIEW)
        self.assertEqual(RULE_BY_ID["never"].risk, RiskLevel.NEVER)

    def test_root_overrides_all_locations_under_demo(self):
        with tempfile.TemporaryDirectory() as td:
            ctx = resolve_context(td)
            home = Path(td).resolve()
            self.assertEqual(ctx.home, home)
            self.assertEqual(ctx.cache, home / ".cache")
            self.assertEqual(ctx.data, home / ".local" / "share")
            self.assertEqual(ctx.config, home / ".config")
            self.assertEqual(ctx.downloads, home / "Downloads")
            self.assertEqual(ctx.trash, home / ".local" / "share" / "Trash")
            self.assertTrue(str(ctx.quarantine).startswith(str(home)))
            self.assertTrue(str(ctx.logs).startswith(str(home)))
            self.assertTrue(ctx.root_override)


if __name__ == "__main__":
    unittest.main()
