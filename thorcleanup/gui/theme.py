"""Designtokens (licht/donker) volgens designer §b/§d. Badge-tekst, niet alleen kleur."""

LIGHT = {
    "bg": "#F4F6F9", "surface": "#FFFFFF", "border": "#C9D2DE",
    "text": "#17233B", "muted": "#4A5A73", "primary": "#24457E",
    "accent": "#FFC61A",  # nooit gele tekst op wit; alleen als vulling/icoon
    "safe_bg": "#E6F4EA", "safe_text": "#137333",
    "review_bg": "#FEF3C7", "review_text": "#7A4A00",
    "never_bg": "#FDECEA", "never_text": "#A4262C",
    "destructive": "#B42318",
}

DARK = {
    "bg": "#121A2C", "surface": "#1B2740", "border": "#33496E",
    "text": "#EAF0FA", "muted": "#A9B8CC", "primary": "#24457E",
    "accent": "#FFC61A",
    "safe_bg": "#14301F", "safe_text": "#7ED491",
    "review_bg": "#3A2E08", "review_text": "#FFD97A",
    "never_bg": "#351417", "never_text": "#FF9A9A",
    "destructive": "#FF6B5E",
}

FONTS = {"sans": ("DejaVu Sans", 10), "title": ("DejaVu Sans", 16),
         "mono": ("DejaVu Sans Mono", 9), "small": ("DejaVu Sans", 9)}


def tokens(theme_name):
    """'Systeem' valt eerlijk terug op licht (geen OS-detectie in stdlib zonder extra's)."""
    return DARK if theme_name == "Donker" else LIGHT
