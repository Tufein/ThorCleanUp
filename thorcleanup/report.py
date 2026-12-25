"""Rapportage: console-tabel, --json en JSONL-log."""
import json
import time
from collections import defaultdict
from datetime import datetime

from thorcleanup.models import RiskLevel
from thorcleanup.rules import RULES

BADGES = {
    RiskLevel.SAFE: "✓VEILIG",
    RiskLevel.REVIEW: "⚠REVIEW",
    RiskLevel.NEVER: "⛔NOOIT",
}


def human_size(n):
    n = int(n or 0)
    for unit in ("B", "KiB", "MiB", "GiB", "TiB"):
        if abs(n) < 1024 or unit == "TiB":
            return f"{n:.0f} {unit}" if unit == "B" else f"{n:.1f} {unit}"
        n /= 1024.0
    return f"{n:.1f} TiB"  # pragma: no cover


def summarize(result):
    """Per categorie: label, risk, aantal, grootte, oudste datum. Altijd alle categorieën."""
    by_cat = defaultdict(list)
    for f in result.findings:
        by_cat[f.category].append(f)
    rows = []
    for rule in RULES:
        items = by_cat.get(rule.id, [])
        oldest = min((f.mtime for f in items), default=None)
        if rule.risk == RiskLevel.NEVER:
            rows.append({
                "id": rule.id, "label": rule.label, "risk": rule.risk.value,
                "badge": BADGES[RiskLevel.NEVER], "count": result.denied_count,
                "size": result.denied_size,
                "oldest": datetime.fromtimestamp(oldest).strftime("%Y-%m-%d") if oldest else "—",
                "note": rule.note,
            })
            continue
        rows.append({
            "id": rule.id, "label": rule.label, "risk": rule.risk.value,
            "badge": BADGES[rule.risk], "count": len(items),
            "size": sum(f.size for f in items),
            "oldest": datetime.fromtimestamp(oldest).strftime("%Y-%m-%d") if oldest else "—",
            "note": rule.note,
        })
    return rows


def print_summary(result, out=print):
    out("ThorCleanUp — scanoverzicht (dry-run is standaard; er is niets verplaatst)")
    out(f"{'Categorie':<58} {'Risico':<10} {'Aantal':>7} {'Grootte':>12}  Oudste")
    out("-" * 104)
    for r in summarize(result):
        out(f"{r['label'][:57]:<58} {r['badge']:<10} {r['count']:>7} "
            f"{human_size(r['size']):>12}  {r['oldest']}")
    total = sum(f.size for f in result.findings)
    out("-" * 104)
    out(f"Totaal gevonden: {len(result.findings)} item(s), {human_size(total)} vindbaar; "
        f"{result.denied_count} item(s) NOOIT/overgeslagen.")
    if result.skipped:
        top = ", ".join(f"{k}: {v}" for k, v in sorted(result.skipped.items(), key=lambda kv: -kv[1])[:6])
        out(f"Overgeslagen redenen (top): {top}")
    if result.errors:
        out(f"Waarschuwingen: {len(result.errors)} pad(en) onleesbaar/overslagen (zie --json).")
    sugg = result.external_suggestions or []
    if sugg:
        out("")
        out("Externe suggesties (REVIEW — ThorCleanUp voert ze NOOIT zelf uit):")
        for s in sugg:
            flag = "tool gevonden" if s.get("tool_installed") else "tool niet gevonden"
            size = human_size(s.get("cache_size", 0)) if s.get("cache_size") else "—"
            out(f"  [{s['id']}] {s['command']}  ({flag}, cache: {s.get('cache_path','')}, {size})")


def to_json_dict(result):
    return {
        "scanned_at": datetime.fromtimestamp(result.scanned_at).isoformat(timespec="seconds")
        if result.scanned_at else None,
        "roots": result.roots,
        "summary": summarize(result),
        "findings": [
            {"path": str(f.path), "category": f.category, "label": f.label,
             "risk": f.risk.value, "size": f.size, "mtime": f.mtime,
             "mtime_iso": datetime.fromtimestamp(f.mtime).isoformat(timespec="seconds") if f.mtime else None,
             "age_days": round(f.age_days, 2), "reason": f.reason}
            for f in result.findings
        ],
        "denied_count": result.denied_count,
        "denied_size": result.denied_size,
        "skipped": result.skipped,
        "errors": result.errors,
        "external_suggestions": result.external_suggestions,
        "total_size": result.total_size(),
    }


def print_json(result, out=print):
    out(json.dumps(to_json_dict(result), ensure_ascii=False, indent=2))
