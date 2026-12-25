"""CLI: scan / clean / restore / trash-list / report.

Standaard is alles dry-run. Zonder --yes verplaatst clean niets.
Met --yes worden alleen SAFE-items verplaatst, tenzij --include-review.
Denylist wint altijd; NEVER-items zijn nooit selecteerbaar.
"""
import argparse
import json
import os
import sys
from pathlib import Path

from thorcleanup import report as report_mod
from thorcleanup import scanner as scanner_mod
from thorcleanup import trash as trash_mod
from thorcleanup.models import RiskLevel
from thorcleanup.rules import resolve_context


def _flatten_categories(args):
    cats = []
    for item in args or []:
        if isinstance(item, (list, tuple)):
            cats.extend(str(x) for x in item)
        else:
            # --category a b c wordt als één string uit nargs...? argparse met
            # nargs='+' levert lijst; kommagescheiden ook ondersteunen.
            cats.extend([p for p in str(item).split(",") if p])
    return cats


def _add_common(p):
    p.add_argument("--root", default=None,
                   help="Demo/test-root: home/cache/trash/log worden hieronder geschopt")
    p.add_argument("--min-age", type=float, default=None, dest="min_age",
                   help="Minimale leeftijd in dagen (overschrijft regel-drempels, nooit <7d-beleid voor exempt-categorieën)")
    p.add_argument("--min-size", type=float, default=None, dest="min_size_mb",
                   help="Minimale grootte in MiB voor bevindingen")


def _overrides(args):
    ov = {}
    if getattr(args, "min_age", None) is not None:
        ov["min_age_days"] = args.min_age
    if getattr(args, "min_size_mb", None) is not None:
        ov["min_size_bytes"] = int(args.min_size_mb * 1024 * 1024)
    return ov


def _apply_min_size(result, args):
    if getattr(args, "min_size_mb", None) is None:
        return result
    threshold = int(args.min_size_mb * 1024 * 1024)
    result.findings = [f for f in result.findings if f.size >= threshold or f.category == "empty_dirs"]
    return result


def _do_scan(args):
    ctx = resolve_context(args.root)
    result = scanner_mod.scan(ctx=ctx, overrides=_overrides(args))
    _apply_min_size(result, args)
    if getattr(args, "categories", None):
        wanted = set(_flatten_categories(args.categories))
        result.findings = [f for f in result.findings if f.category in wanted]
    return ctx, result


def _cmd_scan(args):
    ctx, result = _do_scan(args)
    if args.json:
        report_mod.print_json(result)
    else:
        report_mod.print_summary(result)
        count = len(result.findings)
        if count:
            print(f"\n{count} bevinding(en). Gebruik 'clean' voor een dry-run preview voordat er iets beweegt.")
    return 0


def _cmd_report(args):
    ctx, result = _do_scan(args)
    if getattr(args, "json", False):
        report_mod.print_json(result)
    else:
        report_mod.print_summary(result)
        print(f"\nLogbestand (JSONL): {trash_mod.log_path(ctx)}")
    return 0


def _select_for_clean(result, args):
    cats = set(_flatten_categories(getattr(args, "categories", None)))
    selected, skipped_never = [], 0
    for f in result.findings:
        if cats and f.category not in cats:
            continue
        if f.risk == RiskLevel.NEVER:
            skipped_never += 1
            continue
        if f.category in ("trash_contents", "external_suggestions"):
            continue  # alleen tonen; leegmaken/prullenbak is apart/expliciet
        if f.risk == RiskLevel.REVIEW and not args.include_review:
            continue
        selected.append(f)
    return selected, skipped_never


def _cmd_clean(args):
    ctx, result = _do_scan(args)
    selected, skipped_never = _select_for_clean(result, args)
    dry = args.dry_run or not args.yes
    quarantine = getattr(args, "quarantine", False)
    if dry:
        print("DRY-RUN preview — er wordt niets verplaatst.")
        if args.dry_run and not args.yes:
            print("(aanvraag: --dry-run zonder --yes)")
        if not selected:
            print("Niets geselecteerd om te verplaatsen. "
                  "Tip: SAFE is standaard; REVIEW alleen met --include-review.")
        for f in selected:
            dest_kind = "quarantaine" if (quarantine or f.category == "dev_artifacts") else "prullenbak"
            print(f"  [{f.risk.value}] {f.category}: {f.path} "
                  f"({report_mod.human_size(f.size)}) -> {dest_kind} :: {f.reason}")
        if skipped_never:
            print(f"{skipped_never} NEVER-item(s) overgeslagen (denylist wint altijd).")
        if args.include_review:
            print("REVIEW-items meegenomen via --include-review (alleen preview; bevestig met --yes).")
        else:
            print("REVIEW-items zijn uitgesloten; gebruik --include-review om ze mee te nemen.")
        return 0

    # --yes: echt verplaatsen (alleen naar trash/quarantine, nooit direct rm).
    moved = []
    for f in selected:
        to_quarantine = quarantine or f.category == "dev_artifacts"
        try:
            if to_quarantine:
                r = trash_mod.move_to_quarantine(f.path, ctx, category=f.category)
                moved.append((f, f"quarantaine: {r['dest']}"))
            else:
                r = trash_mod.move_to_trash(f.path, ctx, category=f.category)
                where = r.get("trashed") or f"quarantaine (cross-device): {r.get('quarantine')}"
                moved.append((f, f"prullenbak: {where}"))
        except (PermissionError, OSError) as exc:
            print(f"OVERGESLAGEN (fout/denylist): {f.path} — {exc}")
    print(f"{len(moved)} item(s) verplaatst naar prullenbak/quarantaine.")
    for f, where in moved:
        print(f"  {f.path} -> {where}")
    if not quarantine:
        print("Herstellen kan met: python3 -m thorcleanup restore "
              + (f"--root {args.root} " if args.root else "")
              + f"--last {len(moved) if moved else 1}")
        print("Of bekijk met: python3 -m thorcleanup trash-list"
              + (f" --root {args.root}" if args.root else ""))
    return 0


def _cmd_restore(args):
    ctx = resolve_context(args.root)
    if args.all:
        results = trash_mod.restore_all(ctx)
    elif args.entry:
        results = [trash_mod.restore_entry(args.entry, ctx)]
    else:
        n = args.last if args.last is not None else 1
        results = trash_mod.restore_last(n, ctx)
    for r in results:
        if r["status"] == "restored":
            print(f"Hersteld: {r['name']} -> {r.get('dest','')}")
        elif r["status"] == "skipped":
            print(f"OVERGESLAGEN (overschrijft nooit): {r['name']} — {r.get('message','')}")
        else:
            print(f"FOUT: {r['name']} — {r.get('message','')}")
    if not results:
        print("Niets om te herstellen (prullenbak is leeg).")
    return 0


def _cmd_trash_list(args):
    ctx = resolve_context(args.root)
    entries = trash_mod.list_trash(ctx)
    if not entries:
        print("Prullenbak is leeg.")
        return 0
    print(f"{'Naam':<40} {'Datum':<20} {'Grootte':>12}  Origineel pad")
    print("-" * 110)
    for e in entries:
        print(f"{e['name']:<40} {e['deletion_date']:<20} "
              f"{report_mod.human_size(e['size']):>12}  {e['original_path']}")
    print(f"\n{len(entries)} item(s) in prullenbak (Trash: {ctx.trash}). "
          f"Herstel: restore --entry NAAM | --last N | --all")
    return 0


def build_parser():
    p = argparse.ArgumentParser(
        prog="thorcleanup",
        description="ThorCleanUp — nooit direct rm. Dry-run standaard; alles naar trash/quarantaine en herstelbaar.")
    sub = p.add_subparsers(dest="command")

    ps = sub.add_parser("scan", help="Scannen en tonen (verplaatst niets)")
    ps.add_argument("--json", action="store_true", help="JSON-uitvoer")
    ps.add_argument("--category", nargs="+", action="append", default=None, dest="categories", metavar="ID",
                    help="Alleen deze categorieën (meerdere keren of meerdere ids)")
    _add_common(ps)
    ps.set_defaults(func=_cmd_scan)

    pc = sub.add_parser("clean", help="Opruimen (zonder --yes = dry-run preview)")
    pc.add_argument("--yes", action="store_true", help="Bevestig: verplaats echt naar trash/quarantaine")
    pc.add_argument("--dry-run", action="store_true", help="Alleen preview, niets verplaatsen (standaard)")
    pc.add_argument("--include-review", action="store_true", help="Neem REVIEW-items ook mee")
    pc.add_argument("--quarantine", action="store_true", help="Naar quarantaine i.p.v. prullenbak")
    pc.add_argument("--category", nargs="+", action="append", default=None, dest="categories", metavar="ID")
    _add_common(pc)
    pc.set_defaults(func=_cmd_clean)

    pr = sub.add_parser("restore", help="Herstellen uit prullenbak")
    pr.add_argument("--last", type=int, default=None, help="Laatste N items herstellen")
    pr.add_argument("--entry", default=None, help="Herstel item op naam (zoals in trash-list)")
    pr.add_argument("--all", action="store_true", help="Alles herstellen")
    pr.add_argument("--root", default=None)
    pr.set_defaults(func=_cmd_restore)

    pt = sub.add_parser("trash-list", help="Inhoud van prullenbak tonen")
    pt.add_argument("--root", default=None)
    pt.set_defaults(func=_cmd_trash_list)

    prep = sub.add_parser("report", help="Rapport per categorie (+ externe suggesties)")
    prep.add_argument("--json", action="store_true")
    prep.add_argument("--category", nargs="+", action="append", default=None, dest="categories", metavar="ID")
    _add_common(prep)
    prep.set_defaults(func=_cmd_report)
    return p


COMMANDS = ("scan", "clean", "restore", "trash-list", "report")


def _extract_leading_root(argv):
    """Haal een leidende --root (vóór het subcommando) uit argv.

    Retourneert (root_of_None, rest). Een --root bij het subcommando zelf
    blijft staan en wint zo van een leidende --root.
    """
    argv = list(argv)
    root = None
    i = 0
    while i < len(argv):
        tok = argv[i]
        if tok == "--root":
            if i + 1 >= len(argv):
                break  # ontbrekende waarde: laat argparse de fout geven
            root = argv[i + 1]
            i += 2
        elif tok.startswith("--root="):
            root = tok.split("=", 1)[1]
            i += 1
        else:
            break
    return root, argv[i:]


def _launch_gui(root=None):
    if root:
        os.environ["THORCLEANUP_ROOT"] = root
    try:
        from thorcleanup.gui.app import launch
    except Exception as exc:  # nooit een traceback voor ontbrekende Tkinter
        print(f"Tkinter niet beschikbaar ({exc}).")
        print("Gebruik de CLI: python3 -m thorcleanup scan")
        return 2
    return launch()


def main(argv=None):
    if argv is None:
        argv = sys.argv[1:]
    root_top, rest = _extract_leading_root(argv)
    if not rest:
        # Geen subcommando (leeg of alleen --root): GUI/start, geen argparse-fout.
        return _launch_gui(root_top)
    if (root_top is not None and rest[0] in COMMANDS
            and "--root" not in rest
            and not any(t.startswith("--root=") for t in rest)):
        rest = rest + ["--root", root_top]
    parser = build_parser()
    args = parser.parse_args(rest)
    if not getattr(args, "func", None):
        parser.print_help()
        return 2
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
