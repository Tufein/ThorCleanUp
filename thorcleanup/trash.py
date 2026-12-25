"""Freedesktop Trash + quarantaine. Nooit direct rm, nooit overschrijven.

Trash-layout (freedesktop-spec):
  <XDG_DATA_HOME>/Trash/files/<naam>
  <XDG_DATA_HOME>/Trash/info/<naam>.trashinfo   met [Trash Info],
  Path=<uri-encoded absoluut>, DeletionDate=YYYY-MM-DDThh:mm:ss

Botsing -> naam.2.ext (oplopend). Cross-device -> quarantaine.
Restore overschrijft NOOIT (skip + melding, optioneel .2-suffix).
Alle acties worden als JSONL gelogd.
"""
import errno
import json
import os
import shutil
import time
from datetime import datetime
from pathlib import Path
from urllib.parse import quote, unquote

from thorcleanup import safety


def log_path(ctx):
    return ctx.logs / "thorcleanup.jsonl"


def append_log(ctx, record):
    rec = dict(record)
    rec.setdefault("ts", datetime.now().isoformat(timespec="seconds"))
    lp = log_path(ctx)
    try:
        lp.parent.mkdir(parents=True, exist_ok=True)
        with open(lp, "a", encoding="utf-8") as fh:
            fh.write(json.dumps(rec, ensure_ascii=False, default=str) + "\n")
    except OSError:
        pass
    return lp


def _size_of(path):
    p = Path(path)
    try:
        if p.is_dir() and not p.is_symlink():
            total = 0
            for dirpath, _d, files in os.walk(p, followlinks=False):
                for n in files:
                    try:
                        total += os.lstat(Path(dirpath) / n).st_size
                    except OSError:
                        pass
            return total
        return p.lstat().st_size
    except OSError:
        return 0


def _unique_name(base_dir, name):
    """Botsing -> naam.2.ext, naam.3.ext, ... (ook rekening houdend met .trashinfo)."""
    base_dir = Path(base_dir)
    if not (base_dir / name).exists() and not (base_dir / f"{name}.trashinfo").exists():
        # 'exists' volgt symlinks niet betrouwbaar; lexists dekt gebroken links.
        if not os.path.lexists(base_dir / name):
            return name
    stem, dot, ext = name.partition(".")
    # naam.2.ext patroon: splits op eerste punt alleen als er een extensie is.
    if dot:
        first, _, rest = name.partition(".")
        stem, suffix = first, "." + rest
    else:
        stem, suffix = name, ""
    n = 2
    while True:
        cand = f"{stem}.{n}{suffix}"
        if not os.path.lexists(base_dir / cand) and not os.path.lexists(base_dir / f"{cand}.trashinfo"):
            return cand
        n += 1


def _move(src, dst):
    """Rename; bij cross-device kopiëren + origineel verwijderen."""
    try:
        os.rename(src, dst)
        return
    except OSError as exc:
        if exc.errno != errno.EXDEV:
            raise
    src, dst = Path(src), Path(dst)
    if src.is_dir() and not src.is_symlink():
        shutil.copytree(src, dst, symlinks=True)
        shutil.rmtree(src)
    elif src.is_symlink():
        target = os.readlink(src)
        os.symlink(target, dst)
        src.unlink()
    else:
        shutil.copy2(src, dst)
        src.unlink()


def _check_movable(path, ctx):
    if safety.is_hard_denied(path, root=ctx.home):
        raise PermissionError(f"NOOIT: {safety.deny_reason(path, root=ctx.home)} — niet verplaatsbaar")
    parts = safety.relative_parts(path, ctx.home)
    if parts and parts[0] in {".ssh", ".gnupg"}:
        raise PermissionError("NOOIT: sleutelmap (.ssh/.gnupg) — niet verplaatsbaar")
    if not parts:
        # Buiten de home/root: alleen met expliciete ctx-root toegestaan als
        # het pad onder die root-ouder... conservatief: alleen onder home.
        # (Demo/tests werken altijd onder --root.) Absolute systeempaden zijn
        # hierboven al hard denied.
        p_ok = safety.under_allowed_root(path, [ctx.home])
        if not p_ok:
            raise PermissionError("NOOIT: buiten toegestane root — niet verplaatsbaar")


def move_to_trash(path, ctx, category=""):
    """Verplaats naar freedesktop-Trash. Retour: dict met orig/trashed/info/quarantine."""
    src = Path(path)
    _check_movable(src, ctx)
    size = _size_of(src)
    files_dir = ctx.trash / "files"
    info_dir = ctx.trash / "info"
    files_dir.mkdir(parents=True, exist_ok=True)
    info_dir.mkdir(parents=True, exist_ok=True)
    name = _unique_name(files_dir, src.name or "onbenoemd")
    dst = files_dir / name
    absolute = str(src.resolve(strict=False)) if not src.is_symlink() else str(Path(os.path.abspath(src)))
    try:
        _move(str(src), str(dst))
    except OSError as exc:
        if exc.errno == errno.EXDEV:
            # Cross-device -> quarantaine (manifest + herstelbaar).
            q = move_to_quarantine(src, ctx, category=category)
            append_log(ctx, {"action": "trash-cross-device-quarantine", "path": str(src),
                             "dest": q["dest"], "category": category, "size": size,
                             "result": "quarantine"})
            return {"orig": str(src), "trashed": None, "info": None,
                    "quarantine": q["dest"], "name": q["name"], "size": size}
        raise
    info_path = info_dir / f"{dst.name}.trashinfo"
    deletion = datetime.now().strftime("%Y-%m-%dT%H:%M:%S")
    info_path.write_text(
        "[Trash Info]\n"
        f"Path={quote(absolute, safe='/')}\n"
        f"DeletionDate={deletion}\n",
        encoding="utf-8",
    )
    append_log(ctx, {"action": "trash", "path": str(src), "dest": str(dst),
                     "info": str(info_path), "category": category, "size": size,
                     "result": "ok"})
    return {"orig": str(src), "trashed": str(dst), "info": str(info_path),
            "quarantine": None, "name": dst.name, "size": size}


def move_to_quarantine(path, ctx, category=""):
    """Verplaats naar quarantaine/<timestamp>/ + manifest.jsonl (herstelbaar)."""
    src = Path(path)
    _check_movable(src, ctx)
    size = _size_of(src)
    ts = datetime.now().strftime("%Y%m%d-%H%M%S")
    qdir = ctx.quarantine / ts
    qdir.mkdir(parents=True, exist_ok=True)
    name = src.name or "onbenoemd"
    # Botsing binnen dezelfde batch vermijden.
    cand, n = name, 2
    while os.path.lexists(qdir / cand):
        stem, dot, ext = name.partition(".")
        cand = f"{stem}.{n}.{ext}" if dot else f"{name}.{n}"
        n += 1
    dst = qdir / cand
    _move(str(src), str(dst))
    record = {"orig": str(src), "quarantine_path": str(dst), "name": cand,
              "time": datetime.now().isoformat(timespec="seconds"),
              "category": category, "size": size}
    with open(qdir / "manifest.jsonl", "a", encoding="utf-8") as fh:
        fh.write(json.dumps(record, ensure_ascii=False) + "\n")
    append_log(ctx, {"action": "quarantine", "path": str(src), "dest": str(dst),
                     "category": category, "size": size, "result": "ok"})
    return {"orig": str(src), "dest": str(dst), "name": cand, "size": size, "manifest_dir": str(qdir)}


def list_trash(ctx):
    """Lees alle .trashinfo: naam, origineel pad, datum, grootte."""
    info_dir = ctx.trash / "info"
    files_dir = ctx.trash / "files"
    entries = []
    if not info_dir.is_dir():
        return entries
    for info in sorted(info_dir.glob("*.trashinfo"), key=lambda p: p.name):
        text = ""
        try:
            text = info.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        fields = {}
        for line in text.splitlines():
            if "=" in line and not line.startswith("["):
                k, _, v = line.partition("=")
                fields[k.strip()] = v.strip()
        name = info.name[: -len(".trashinfo")]
        trashed = files_dir / name
        entries.append({
            "name": name,
            "original_path": unquote(fields.get("Path", "")),
            "deletion_date": fields.get("DeletionDate", ""),
            "trashed_path": str(trashed),
            "info_path": str(info),
            "size": _size_of(trashed) if os.path.lexists(trashed) else 0,
            "exists": os.path.lexists(trashed),
        })
    # Nieuwste eerst.
    entries.sort(key=lambda e: (e["deletion_date"], e["name"]), reverse=True)
    return entries


def restore_entry(name, ctx, on_conflict="skip"):
    """Herstel één item op naam. Overschrijft NOOIT.

    on_conflict: 'skip' (melding, item blijft in trash) of 'suffix' (.2-naam).
    Retour: dict met status restored/skipped/error/conflict.
    """
    entry = None
    for e in list_trash(ctx):
        if e["name"] == name:
            entry = e
            break
    if entry is None:
        return {"name": name, "status": "error", "message": f"Niets gevonden in prullenbak: {name}"}
    trashed = Path(entry["trashed_path"])
    dest = Path(entry["original_path"])
    if not os.path.lexists(trashed):
        return {"name": name, "status": "error", "message": f"Trash-bestand ontbreekt: {trashed}"}
    if not str(dest):
        return {"name": name, "status": "error", "message": "Geen origineel pad in .trashinfo"}
    if os.path.lexists(dest):
        if on_conflict == "suffix":
            stem, dot, ext = dest.name.partition(".")
            cand = dest.with_name(f"{stem}.2.{ext}" if dot else f"{dest.name}.2")
            n = 3
            while os.path.lexists(cand):
                cand = dest.with_name(f"{stem}.{n}.{ext}" if dot else f"{dest.name}.{n}")
                n += 1
            dest = cand
        else:
            msg = f"Doel bestaat al, niet overschreven (skip): {dest}"
            append_log(ctx, {"action": "restore", "name": name, "dest": str(dest),
                             "result": "skipped-conflict"})
            return {"name": name, "status": "skipped", "message": msg, "dest": str(dest)}
    try:
        dest.parent.mkdir(parents=True, exist_ok=True)
        _move(str(trashed), str(dest))
    except OSError as exc:
        return {"name": name, "status": "error", "message": f"Herstel mislukt: {exc}"}
    try:
        Path(entry["info_path"]).unlink()
    except OSError:
        pass
    append_log(ctx, {"action": "restore", "name": name, "dest": str(dest), "result": "ok"})
    return {"name": name, "status": "restored", "dest": str(dest), "message": f"Hersteld naar {dest}"}


def restore_last(n, ctx, on_conflict="skip"):
    entries = list_trash(ctx)[: max(0, int(n))]
    return [restore_entry(e["name"], ctx, on_conflict=on_conflict) for e in entries]


def restore_all(ctx, on_conflict="skip"):
    return [restore_entry(e["name"], ctx, on_conflict=on_conflict) for e in list_trash(ctx)]


def list_quarantine(ctx):
    entries = []
    if not ctx.quarantine.is_dir():
        return entries
    for manifest in sorted(ctx.quarantine.glob("*/manifest.jsonl")):
        try:
            for line in manifest.read_text(encoding="utf-8").splitlines():
                if line.strip():
                    entries.append(json.loads(line))
        except (OSError, json.JSONDecodeError):
            continue
    return entries


def restore_quarantine_entry(name, ctx):
    for e in list_quarantine(ctx):
        if e.get("name") == name:
            src = Path(e["quarantine_path"])
            dest = Path(e["orig"])
            if os.path.lexists(dest):
                return {"name": name, "status": "skipped",
                        "message": f"Doel bestaat al, niet overschreven (skip): {dest}"}
            if not os.path.lexists(src):
                return {"name": name, "status": "error", "message": f"Quarantainebestand ontbreekt: {src}"}
            dest.parent.mkdir(parents=True, exist_ok=True)
            try:
                _move(str(src), str(dest))
            except OSError as exc:
                return {"name": name, "status": "error", "message": str(exc)}
            append_log(ctx, {"action": "restore-quarantine", "name": name,
                             "dest": str(dest), "result": "ok"})
            return {"name": name, "status": "restored", "dest": str(dest)}
    return {"name": name, "status": "error", "message": f"Niet in quarantaine gevonden: {name}"}


def empty_trash(ctx):
    """Alleen expliciet! Verwijdert trash-inhoud permanent. Retour (aantal, bytes)."""
    count, total = 0, 0
    for e in list_trash(ctx):
        p = Path(e["trashed_path"])
        total += e["size"]
        try:
            if p.is_dir() and not p.is_symlink():
                shutil.rmtree(p)
            elif os.path.lexists(p):
                p.unlink()
            Path(e["info_path"]).unlink(missing_ok=True)
            count += 1
        except OSError:
            pass
    append_log(ctx, {"action": "empty-trash", "count": count, "size": total, "result": "ok"})
    return count, total
