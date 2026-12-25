"""Duplicaten: groeperen op grootte (>0), dan SHA-256. Altijd REVIEW.

De oudste/originele kopie wordt als te-behouden voorgesteld; de gebruiker
selecteert zelf wat weg mag. Hardlinks (zelfde inode) tellen NOOIT als
dubbel te verwijderen: meerdere namen voor één inode kosten geen ruimte.
"""
import hashlib
from collections import defaultdict
from pathlib import Path


def sha256_of(path, chunk=1024 * 1024):
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        while True:
            block = fh.read(chunk)
            if not block:
                break
            h.update(block)
    return h.hexdigest()


def group_by_size(paths_with_sizes):
    """paths_with_sizes: iterable van (Path, size). Alleen size>0 en groepen>1."""
    groups = defaultdict(list)
    for path, size in paths_with_sizes:
        if size and size > 0:
            groups[size].append(Path(path))
    return {s: ps for s, ps in groups.items() if len(ps) > 1}


def unique_inodes(paths):
    """Eén pad per (device, inode); retourneert (uniek, hardlink_paden)."""
    seen = {}
    unique, hardlinks = [], []
    for p in paths:
        try:
            st = p.lstat()
            key = (st.st_dev, st.st_ino)
        except OSError:
            continue
        if key in seen:
            hardlinks.append(p)
        else:
            seen[key] = p
            unique.append(p)
    return unique, hardlinks


def find_duplicate_groups(paths_with_sizes, hash_fn=None):
    """Retourneert lijst van groepen dicts: {size, sha256, keeper, copies, hardlinks}."""
    hash_fn = hash_fn or sha256_of
    results = []
    for size, paths in group_by_size(paths_with_sizes).items():
        unique, hardlinks = unique_inodes(paths)
        if len(unique) < 2:
            continue  # alleen hardlinks naar dezelfde inode: niets te verwijderen
        by_hash = defaultdict(list)
        for p in unique:
            try:
                by_hash[hash_fn(p)].append(p)
            except OSError:
                continue
        for digest, group in by_hash.items():
            if len(group) < 2:
                continue
            # Keeper: oudste mtime, dan kleinste pad (string) ter tie-break.
            def keeper_key(p):
                try:
                    mt = p.lstat().st_mtime
                except OSError:
                    mt = 0.0
                return (mt, str(p))
            ordered = sorted(group, key=keeper_key)
            results.append({
                "size": size,
                "sha256": digest,
                "keeper": ordered[0],
                "copies": ordered[1:],
                "hardlinks": hardlinks,
            })
    return results
