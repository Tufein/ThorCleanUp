"""Datamodellen: RiskLevel, Finding, Rule, ScanResult."""
from dataclasses import dataclass, field
from enum import Enum
from pathlib import Path


class RiskLevel(str, Enum):
    SAFE = "SAFE"
    REVIEW = "REVIEW"
    NEVER = "NEVER"


@dataclass
class Finding:
    path: Path
    category: str
    label: str
    risk: RiskLevel
    size: int = 0
    mtime: float = 0.0
    reason: str = ""

    @property
    def age_days(self):
        import time
        return max(0.0, (time.time() - self.mtime) / 86400.0) if self.mtime else 0.0


@dataclass
class Rule:
    id: str
    label: str
    risk: RiskLevel
    min_age_days: float = 0
    min_size_bytes: int = 0
    note: str = ""
    # Glob-/patroonhints als data (documenterend + bruikbaar voor GUI/report).
    patterns: tuple = ()


@dataclass
class ScanResult:
    findings: list = field(default_factory=list)
    denied_count: int = 0
    denied_size: int = 0
    skipped: dict = field(default_factory=dict)  # reden -> aantal
    errors: list = field(default_factory=list)    # waarschuwingen (onleesbaar e.d.)
    external_suggestions: list = field(default_factory=list)
    roots: list = field(default_factory=list)
    scanned_at: float = 0.0

    def by_category(self, category):
        return [f for f in self.findings if f.category == category]

    def total_size(self):
        return sum(f.size for f in self.findings)
