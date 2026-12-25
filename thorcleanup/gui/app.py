"""ThorCleanUp GUI (Tkinter/ttk clam).

Lazy tkinter-import: ontbreekt Tkinter, dan alleen een nette melding —
nooit een traceback, en het thorcleanup-pakket zelf importeert deze module
niet bij een gewone import.

GUI draait scan in een thread + queue.Queue + after(); Esc = stop.
Statuspil: Klaar / Scannen % / Niets gevonden / Onvolledig.
"""
import json
import os
import queue
import threading
import time
from datetime import datetime
from pathlib import Path

try:
    import tkinter as tk
    from tkinter import filedialog, messagebox, ttk
except Exception:  # ModuleNotFoundError / TclError bij import
    tk = None

PAGE_SIZE = 500
TK_MISSING_MSG = ("Tkinter niet geïnstalleerd — installeer python3-tk "
                  "of gebruik CLI: python3 -m thorcleanup scan")


def launch():
    """Startpunt voor `python3 -m thorcleanup` zonder argumenten."""
    if tk is None:
        print(TK_MISSING_MSG)
        return 2
    try:
        app = App()
        app.mainloop()
        return 0
    except tk.TclError as exc:  # geen display / geen DISPLAY
        print("Geen display beschikbaar voor de GUI "
              f"({exc}). Gebruik de CLI: python3 -m thorcleanup scan")
        return 2


class _StopScan(Exception):
    pass


if tk is not None:
    from thorcleanup.gui.theme import FONTS, tokens
    from thorcleanup import report as report_mod
    from thorcleanup import scanner as scanner_mod
    from thorcleanup import trash as trash_mod
    from thorcleanup.models import RiskLevel
    from thorcleanup.rules import RULES, resolve_context

    class App(tk.Tk):
        def __init__(self):
            super().__init__()
            self.title("ThorCleanUp")
            self.geometry("920x640")
            self.minsize(720, 480)
            try:
                self.tk.call("ttk::style", "theme", "use", "clam")
            except tk.TclError:
                pass
            self._load_icon()
            self.ctx = resolve_context(os.environ.get("THORCLEANUP_ROOT") or None)
            self.settings = self._load_settings()
            self.tk_theme = tokens(self.settings.get("theme", "Licht"))
            self.queue = queue.Queue()
            self.stop_event = threading.Event()
            self.result = None
            self.findings = []          # alle bevindingen van laatste scan
            self.visible = []           # na filter/paginering getoonde rijen
            self.selected_paths = set()  # str pad
            self.limit = PAGE_SIZE
            self.last_action_count = 0
            self._cat_vars = {}
            self._cat_count_labels = {}
            self._build()
            self.bind("<Escape>", lambda _e: self._stop_scan())
            self.after(80, self._poll_queue)

        # ---------- instellingen ----------
        def _settings_path(self):
            return self.ctx.config / "thorcleanup" / "settings.json"

        def _load_settings(self):
            try:
                p = self._settings_path()
                if p.is_file():
                    data = json.loads(p.read_text(encoding="utf-8"))
                    if isinstance(data, dict):
                        return data
            except (OSError, json.JSONDecodeError):
                pass
            return {"min_age_days": 0, "min_size_mb": 0, "excluded_dirs": "",
                    "confirm_before_trash": True, "theme": "Licht"}

        def _save_settings(self):
            p = self._settings_path()
            try:
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_text(json.dumps(self.settings, indent=2), encoding="utf-8")
            except OSError as exc:
                messagebox.showwarning("Instellingen", f"Kon instellingen niet bewaren:\n{exc}")

        def _load_icon(self):
            try:
                here = Path(__file__).resolve().parent.parent.parent
                for cand in (here / "assets/icons/32x32/apps/thorcleanup.png",
                             here / "assets/icons/48x48/apps/thorcleanup.png"):
                    if cand.is_file():
                        img = tk.PhotoImage(file=str(cand))
                        self.iconphoto(True, img)
                        self._icon_img = img
                        break
            except Exception:
                pass  # icoon is cosmetisch; nooit crashen

        # ---------- opbouw ----------
        def _build(self):
            t = self.tk_theme
            self.configure(bg=t["bg"])
            # Header
            head = tk.Frame(self, bg=t["surface"])
            head.pack(fill="x", padx=10, pady=(10, 4))
            tk.Label(head, text="🧹 ThorCleanUp  — nooit direct rm, altijd herstelbaar",
                     bg=t["surface"], fg=t["text"], font=FONTS["title"]).pack(side="left", padx=8, pady=8)
            self.status_dot = tk.Label(head, text="●", bg=t["surface"], fg="#137333", font=FONTS["sans"])
            self.status_dot.pack(side="right", padx=2)
            self.status_lbl = tk.Label(head, text="Klaar", bg=t["surface"], fg=t["text"], font=FONTS["sans"])
            self.status_lbl.pack(side="right", padx=4)

            # Waarschuwingsbanner (gedeeltelijk/onleesbaar)
            self.banner = tk.Label(self, text="", bg="#FEF3C7", fg="#7A4A00",
                                   font=FONTS["small"], anchor="w")
            # Scan-blok
            scan_frame = tk.LabelFrame(self, text="Scannen — dry-run is standaard; er beweegt niets",
                                       bg=t["bg"], fg=t["text"], font=FONTS["small"])
            scan_frame.pack(fill="x", padx=10, pady=4)
            self.loc_home = tk.BooleanVar(value=True)
            self.loc_downloads = tk.BooleanVar(value=True)
            self.loc_cache = tk.BooleanVar(value=True)
            for var, txt in ((self.loc_home, "Thuismap"), (self.loc_downloads, "Downloads"),
                             (self.loc_cache, "Cache")):
                tk.Checkbutton(scan_frame, text=txt, variable=var, bg=t["bg"], fg=t["text"],
                               font=FONTS["small"]).pack(side="left", padx=6, pady=4)
            tk.Label(scan_frame, text="Min. leeftijd (dagen)", bg=t["bg"], fg=t["text"],
                     font=FONTS["small"]).pack(side="left", padx=(10, 2))
            self.age_var = tk.StringVar(value=str(self.settings.get("min_age_days", 0) or 0))
            tk.Entry(scan_frame, textvariable=self.age_var, width=6, font=FONTS["small"]).pack(side="left")
            tk.Label(scan_frame, text="Min. grootte (MiB)", bg=t["bg"], fg=t["text"],
                     font=FONTS["small"]).pack(side="left", padx=(10, 2))
            self.size_var = tk.StringVar(value=str(self.settings.get("min_size_mb", 0) or 0))
            tk.Entry(scan_frame, textvariable=self.size_var, width=6, font=FONTS["small"]).pack(side="left")
            self.scan_btn = ttk.Button(scan_frame, text="Scannen", command=self._start_scan)
            self.scan_btn.pack(side="left", padx=8)
            self.stop_btn = ttk.Button(scan_frame, text="Stop (Esc)", command=self._stop_scan, state="disabled")
            self.stop_btn.pack(side="left", padx=2)
            self.progress = ttk.Progressbar(scan_frame, mode="determinate", maximum=100)
            self.progress.pack(side="left", fill="x", expand=True, padx=8)
            self.current_path_lbl = tk.Label(scan_frame, text="", bg=t["bg"],
                                             fg=t["muted"], font=FONTS["mono"])
            self.current_path_lbl.pack(side="bottom", anchor="w", padx=8, pady=(0, 4))

            # Categorieën + detail (boven/onder)
            pane = tk.Frame(self, bg=t["bg"])
            pane.pack(fill="both", expand=True, padx=10, pady=4)
            cat_frame = tk.LabelFrame(pane, text="Resultaten per categorie",
                                      bg=t["surface"], fg=t["text"], font=FONTS["small"])
            cat_frame.pack(fill="x", pady=(0, 4))
            tk.Button(cat_frame, text="Selecteer veilige", command=self._select_safe,
                      font=FONTS["small"]).pack(side="right", padx=6, pady=2)
            self._cat_rows_frame = tk.Frame(cat_frame, bg=t["surface"])
            self._cat_rows_frame.pack(fill="x")
            self._build_category_rows(t)

            # Detail-lijst
            detail_frame = tk.LabelFrame(pane, text="Details (spatie toggelt rij; NEVER nooit selecteerbaar)",
                                         bg=t["surface"], fg=t["text"], font=FONTS["small"])
            detail_frame.pack(fill="both", expand=True)
            top = tk.Frame(detail_frame, bg=t["surface"])
            top.pack(fill="x")
            tk.Label(top, text="Filter:", bg=t["surface"], fg=t["text"], font=FONTS["small"]).pack(side="left", padx=4)
            self.filter_var = tk.StringVar()
            self.filter_var.trace_add("write", lambda *_: self._refresh_details())
            tk.Entry(top, textvariable=self.filter_var, font=FONTS["small"]).pack(side="left", fill="x", expand=True, padx=4)
            self.counter_lbl = tk.Label(top, text="0 van 0", bg=t["surface"],
                                        fg=t["muted"], font=FONTS["small"])
            self.counter_lbl.pack(side="left", padx=6)
            cols = ("sel", "naam", "pad", "grootte", "datum", "leeftijd", "reden", "risico")
            self.tree = ttk.Treeview(detail_frame, columns=cols, show="headings", selectmode="extended")
            headings = {"sel": "✓", "naam": "Naam", "pad": "Pad", "grootte": "Grootte",
                        "datum": "Datum", "leeftijd": "Leeftijd", "reden": "Reden", "risico": "Risico"}
            widths = {"sel": 28, "naam": 150, "pad": 260, "grootte": 90, "datum": 100,
                      "leeftijd": 80, "reden": 260, "risico": 90}
            for c in cols:
                self.tree.heading(c, text=headings[c])
                self.tree.column(c, width=widths[c], anchor="w")
            vsb = ttk.Scrollbar(detail_frame, orient="vertical", command=self.tree.yview)
            self.tree.configure(yscrollcommand=vsb.set)
            self.tree.pack(side="left", fill="both", expand=True)
            vsb.pack(side="right", fill="y")
            self.tree.bind("<space>", self._toggle_focused)
            self.tree.bind("<<TreeviewSelect>>", lambda _e: self._update_action_state())
            self.more_btn = ttk.Button(detail_frame, text="Toon meer", command=self._show_more)
            self.empty_lbl = tk.Label(detail_frame, text="", bg=t["surface"], fg=t["muted"],
                                      font=FONTS["small"], justify="left", anchor="nw")

            # Actiebalk (sticky onderaan)
            bar = tk.Frame(self, bg=t["surface"], bd=1, relief="sunken")
            bar.pack(fill="x", side="bottom", padx=10, pady=(4, 10))
            tk.Label(bar, text="Dry-run is standaard: eerst rapport, pas daarna echt verplaatsen "
                               "naar prullenbak/quarantaine. Alles is te herstellen.",
                     bg=t["surface"], fg=t["muted"], font=FONTS["small"]).pack(side="top", anchor="w", padx=8, pady=(4, 0))
            self.hint_lbl = tk.Label(bar, text="", bg=t["surface"], fg=t["review_text"], font=FONTS["small"])
            self.hint_lbl.pack(side="top", anchor="w", padx=8)
            row = tk.Frame(bar, bg=t["surface"])
            row.pack(side="top", fill="x", padx=8, pady=6)
            ttk.Button(row, text="Dry-run rapport", command=self._dry_run).pack(side="left", padx=3)
            self.trash_btn = ttk.Button(row, text="Naar prullenbak", command=lambda: self._act("trash"), state="disabled")
            self.trash_btn.pack(side="left", padx=3)
            self.quar_btn = ttk.Button(row, text="Naar quarantaine", command=lambda: self._act("quarantine"), state="disabled")
            self.quar_btn.pack(side="left", padx=3)
            self.restore_btn = ttk.Button(row, text="Herstellen", command=self._restore_last, state="disabled")
            self.restore_btn.pack(side="left", padx=3)
            self.last_action_lbl = tk.Label(row, text="", bg=t["surface"], fg=t["muted"], font=FONTS["small"])
            self.last_action_lbl.pack(side="left", padx=6)
            ttk.Button(row, text="Log", command=self._show_log).pack(side="right", padx=3)
            ttk.Button(row, text="Instellingen", command=self._show_settings).pack(side="right", padx=3)

        def _build_category_rows(self, t):
            badge_style = {RiskLevel.SAFE: (t["safe_bg"], t["safe_text"], "✓VEILIG"),
                           RiskLevel.REVIEW: (t["review_bg"], t["review_text"], "⚠REVIEW"),
                           RiskLevel.NEVER: (t["never_bg"], t["never_text"], "⛔NOOIT")}
            for rule in RULES:
                var = tk.BooleanVar(value=(rule.risk == RiskLevel.SAFE))
                self._cat_vars[rule.id] = var
                row = tk.Frame(self._cat_rows_frame, bg=t["surface"])
                row.pack(fill="x", padx=4, pady=1)
                cb = tk.Checkbutton(row, variable=var, bg=t["surface"], fg=t["text"],
                                    font=FONTS["small"],
                                    state="disabled" if rule.risk == RiskLevel.NEVER else "normal",
                                    command=lambda r=rule: self._category_toggled(r))
                cb.pack(side="left")
                bg, fg, badge = badge_style[rule.risk]
                tk.Label(row, text=badge, bg=bg, fg=fg, font=FONTS["small"], width=10).pack(side="left", padx=4)
                tk.Label(row, text=rule.label, bg=t["surface"], fg=t["text"],
                         font=FONTS["small"]).pack(side="left", padx=4)
                cnt = tk.Label(row, text="0 · 0 B · —", bg=t["surface"], fg=t["muted"], font=FONTS["small"])
                cnt.pack(side="right", padx=6)
                self._cat_count_labels[rule.id] = cnt

        def _category_toggled(self, rule):
            on = self._cat_vars[rule.id].get()
            for f in self.findings:
                if f.category == rule.id and f.risk != RiskLevel.NEVER:
                    (self.selected_paths.add if on else self.selected_paths.discard)(str(f.path))
            self._refresh_details()
            self._update_action_state()

        def _select_safe(self):
            for f in self.findings:
                if f.risk == RiskLevel.SAFE:
                    self.selected_paths.add(str(f.path))
            if self._cat_vars.get("junk_cross_os") is not None:
                pass
            self._refresh_details()
            self._update_action_state()

        def _set_status(self, text, color="#137333"):
            self.status_lbl.configure(text=text)
            self.status_dot.configure(fg=color)

        # ---------- scannen (thread + queue) ----------
        def _start_scan(self):
            if self.scan_btn["state"] == "disabled":
                return
            try:
                min_age = float(self.age_var.get() or 0)
                min_size_mb = float(self.size_var.get() or 0)
            except ValueError:
                messagebox.showwarning("Scannen", "Leeftijd/grootte moet een getal zijn.")
                return
            overrides = {}
            if min_age > 0:
                overrides["min_age_days"] = min_age
            if min_size_mb > 0:
                overrides["min_size_bytes"] = int(min_size_mb * 1024 * 1024)
            excluded = [x.strip() for x in str(self.settings.get("excluded_dirs", "")).splitlines() if x.strip()]
            self.stop_event.clear()
            self.scan_btn.configure(state="disabled")
            self.stop_btn.configure(state="normal")
            self.progress.configure(value=0)
            self._set_status("Scannen 0%", "#7A4A00")
            self.banner.pack_forget()
            ctx = self.ctx

            def progress(path):
                if self.stop_event.is_set():
                    raise _StopScan()
                self.queue.put(("progress", path))

            def worker():
                try:
                    result = scanner_mod.scan(ctx=ctx, progress_cb=progress, overrides=overrides)
                    self.queue.put(("done", result))
                except _StopScan:
                    self.queue.put(("stopped", None))
                except Exception as exc:  # nooit crashen in thread
                    self.queue.put(("error", f"{type(exc).__name__}: {exc}"))

            threading.Thread(target=worker, daemon=True).start()
            self._excluded_dirs = excluded  # toegepast bij weergave (zie _apply_excluded)

        def _stop_scan(self):
            self.stop_event.set()

        def _poll_queue(self):
            try:
                while True:
                    kind, payload = self.queue.get_nowait()
                    if kind == "progress":
                        self.current_path_lbl.configure(text=str(payload)[:110])
                        val = min(99, int(self.progress["value"]) + 1)
                        self.progress.configure(value=val)
                        self._set_status(f"Scannen {val}%", "#7A4A00")
                    elif kind == "done":
                        self._scan_done(payload)
                    elif kind == "stopped":
                        self.scan_btn.configure(state="normal")
                        self.stop_btn.configure(state="disabled")
                        self._set_status("Gestopt — resultaten onvolledig", "#7A4A00")
                        self._show_banner("Scannen gestopt: resultaten kunnen onvolledig zijn.")
                    elif kind == "error":
                        self.scan_btn.configure(state="normal")
                        self.stop_btn.configure(state="disabled")
                        self._set_status("Fout bij scannen", "#B42318")
                        messagebox.showerror("Scannen", f"Er ging iets mis:\n{payload}\n\nBekijk het log voor details.")
            except queue.Empty:
                pass
            self.after(80, self._poll_queue)

        def _scan_done(self, result):
            self.scan_btn.configure(state="normal")
            self.stop_btn.configure(state="disabled")
            self.progress.configure(value=100)
            self.result = result
            findings = list(result.findings)
            excluded = getattr(self, "_excluded_dirs", [])
            if excluded:
                findings = [f for f in findings
                            if not any(str(f.path).endswith(x) or x in str(f.path).split(os.sep) for x in excluded)]
            self.findings = findings
            self.selected_paths = {str(f.path) for f in findings if f.risk == RiskLevel.SAFE}
            self.limit = PAGE_SIZE
            rows = {r["id"]: r for r in report_mod.summarize(result)}
            for cid, lbl in self._cat_count_labels.items():
                r = rows.get(cid)
                if r:
                    lbl.configure(text=f"{r['count']} · {report_mod.human_size(r['size'])} · oudste {r['oldest']}")
            if not findings:
                self._set_status("Niets gevonden", "#4A5A73")
                self.empty_lbl.configure(
                    text="Niets gevonden 🎉\nGeen veilige opruimkandidaten in de gescande mappen.\n"
                         "Tip: verlaag de drempels in Instellingen of vink REVIEW-categorieën aan "
                         "en scan opnieuw.")
                self.empty_lbl.pack(fill="both", expand=True, padx=10, pady=10)
            else:
                self.empty_lbl.pack_forget()
                self._set_status("Klaar", "#137333")
            if result.errors:
                self._show_banner(f"Let op: {len(result.errors)} pad(en) waren onleesbaar en zijn "
                                  "overgeslagen — resultaten kunnen onvolledig zijn. Zie het log.")
                self._set_status("Onvolledig (onleesbare paden)", "#7A4A00")
            self._refresh_details()
            self._update_action_state()

        def _show_banner(self, text):
            self.banner.configure(text=f"⚠ {text}")
            self.banner.pack(fill="x", padx=10, pady=2)

        # ---------- details ----------
        def _filtered(self):
            q = self.filter_var.get().strip().lower()
            items = self.findings
            if q:
                items = [f for f in items if q in str(f.path).lower() or q in f.category.lower()]
            return items

        def _refresh_details(self):
            if not hasattr(self, "tree"):
                return
            for iid in self.tree.get_children():
                self.tree.delete(iid)
            items = self._filtered()
            self.visible = items[: self.limit]
            for f in self.visible:
                selected = str(f.path) in self.selected_paths
                datum = datetime.fromtimestamp(f.mtime).strftime("%Y-%m-%d") if f.mtime else "—"
                self.tree.insert("", "end", iid=str(f.path), values=(
                    "☑" if selected else "☐", f.path.name, str(f.path),
                    report_mod.human_size(f.size), datum, f"{f.age_days:.0f} d",
                    f.reason, report_mod.BADGES.get(f.risk, f.risk.value)))
            total_size = sum(f.size for f in items)
            self.counter_lbl.configure(
                text=f"{len(self.visible)} van {len(items)} · {report_mod.human_size(total_size)}")
            if len(items) > self.limit:
                self.more_btn.pack(side="bottom", pady=2)
            else:
                self.more_btn.pack_forget()
            take = "eerste"
            _ = take

        def _show_more(self):
            self.limit += PAGE_SIZE
            self._refresh_details()

        def _toggle_focused(self, _event=None):
            sel = self.tree.selection()
            if not sel:
                return
            for iid in sel:
                finding = next((f for f in self.findings if str(f.path) == iid), None)
                if finding is None or finding.risk == RiskLevel.NEVER:
                    continue
                key = str(finding.path)
                if key in self.selected_paths:
                    self.selected_paths.discard(key)
                else:
                    self.selected_paths.add(key)
            self._refresh_details()
            self._update_action_state()

        def _selected_findings(self):
            return [f for f in self.findings
                    if str(f.path) in self.selected_paths and f.risk != RiskLevel.NEVER]

        def _update_action_state(self):
            chosen = self._selected_findings()
            enabled = "normal" if chosen else "disabled"
            self.trash_btn.configure(state=enabled)
            self.quar_btn.configure(state=enabled)
            if not chosen and self.findings:
                self.hint_lbl.configure(text="Niets geselecteerd — vink rijen aan of gebruik "
                                              "“Selecteer veilige”. (Geen popup nodig.)")
            elif chosen:
                review_n = sum(1 for f in chosen if f.risk == RiskLevel.REVIEW)
                self.hint_lbl.configure(
                    text=f"{len(chosen)} geselecteerd ({report_mod.human_size(sum(f.size for f in chosen))})"
                         + (f" — waarvan {review_n} REVIEW: extra bevestiging vereist." if review_n else "."))
            else:
                self.hint_lbl.configure(text="")

        # ---------- acties ----------
        def _confirm_danger(self, title, body):
            """Modaal dialoog met focus op Annuleren (veiligste keuze eerst)."""
            win = tk.Toplevel(self)
            win.title(title)
            win.geometry("440x200")
            win.transient(self)
            win.grab_set()
            result = {"v": False}
            tk.Label(win, text=body, font=FONTS["small"], justify="left", wraplength=400).pack(padx=14, pady=12)
            row = tk.Frame(win)
            row.pack(side="bottom", pady=10)
            cancel = ttk.Button(row, text="Annuleren",
                                command=lambda: (result.update(v=False), win.destroy()))
            ok = ttk.Button(row, text="Toch doorgaan",
                            command=lambda: (result.update(v=True), win.destroy()))
            cancel.pack(side="left", padx=6)
            ok.pack(side="left", padx=6)
            cancel.focus_force()  # focus default = Annuleren
            win.wait_window()
            return result["v"]

        def _dry_run(self):
            chosen = self._selected_findings()
            if not chosen:
                self.hint_lbl.configure(text="Niets geselecteerd voor dry-run rapport.")
                return
            lines = ["DRY-RUN rapport — niets is verplaatst."] + [
                f"[{f.risk.value}] {f.category}: {f.path} ({report_mod.human_size(f.size)}) — {f.reason}"
                for f in chosen]
            self._show_text_window("Dry-run rapport", "\n".join(lines))
            trash_mod.append_log(self.ctx, {"action": "gui-dry-run", "count": len(chosen),
                                            "size": sum(f.size for f in chosen)})

        def _act(self, kind):
            chosen = self._selected_findings()
            if not chosen:
                self.hint_lbl.configure(text="Niets geselecteerd — geen actie uitgevoerd.")
                return
            has_review = any(f.risk == RiskLevel.REVIEW for f in chosen)
            never_n = sum(1 for f in self.findings
                          if str(f.path) in self.selected_paths and f.risk == RiskLevel.NEVER)
            dest = "prullenbak" if kind == "trash" else "quarantaine"
            if has_review:
                if not self._confirm_danger(
                        "REVIEW-selectie bevestigen",
                        f"Je hebt {len(chosen)} item(s) geselecteerd, waaronder REVIEW-items.\n"
                        f"Deze gaan naar de {dest}. Alles is te herstellen.\n"
                        "Weet je het zeker?"):
                    return
            elif self.settings.get("confirm_before_trash", True):
                if not self._confirm_danger(
                        "Bevestigen",
                        f"{len(chosen)} item(s) naar de {dest} verplaatsen?\n"
                        "Alles blijft herstelbaar via Herstellen/trash-list."):
                    return
            moved = 0
            errors = []
            for f in chosen:
                try:
                    if kind == "trash":
                        trash_mod.move_to_trash(f.path, self.ctx, category=f.category)
                    else:
                        trash_mod.move_to_quarantine(f.path, self.ctx, category=f.category)
                    moved += 1
                except Exception as exc:
                    errors.append(f"{f.path}: {exc}")
            self.last_action_count = moved
            self.last_action_lbl.configure(text=f"Laatste actie: {moved} naar {dest} "
                                                f"({datetime.now():%H:%M:%S})")
            self.restore_btn.configure(state="normal" if moved else "disabled")
            if errors:
                messagebox.showerror("Actie deels mislukt",
                                     f"{moved} verplaatst, {len(errors)} mislukt:\n"
                                     + "\n".join(errors[:8]) + "\n\nBekijk het log voor details.")
            if never_n:
                messagebox.showwarning("NOOIT-items overgeslagen",
                                       f"{never_n} NEVER-item(s) zijn overgeslagen en nooit verplaatst "
                                       "(denylist wint altijd).")
            self._start_scan()

        def _restore_last(self):
            n = max(1, self.last_action_count or 1)
            results = trash_mod.restore_last(n, self.ctx)
            ok = [r for r in results if r["status"] == "restored"]
            skipped = [r for r in results if r["status"] == "skipped"]
            msg = f"{len(ok)} hersteld."
            if skipped:
                msg += f"\n{len(skipped)} overgeslagen (doel bestaat; nooit overschrijven)."
            errors = [r for r in results if r["status"] == "error"]
            if errors:
                msg += "\nFouten: " + "; ".join(r.get("message", "") for r in errors[:3])
            messagebox.showinfo("Herstellen", msg)
            self.last_action_lbl.configure(text=f"Laatste actie: {len(ok)} hersteld "
                                                f"({datetime.now():%H:%M:%S})")
            self._start_scan()

        # ---------- log / instellingen ----------
        def _show_text_window(self, title, text):
            win = tk.Toplevel(self)
            win.title(title)
            win.geometry("720x420")
            txt = tk.Text(win, font=FONTS["mono"], wrap="word")
            txt.insert("1.0", text)
            txt.pack(fill="both", expand=True)
            return txt

        def _show_log(self):
            lp = trash_mod.log_path(self.ctx)
            content = lp.read_text(encoding="utf-8", errors="replace") if lp.is_file() else "(log is nog leeg)"
            win = tk.Toplevel(self)
            win.title(f"Log — {lp}")
            win.geometry("760x440")
            txt = tk.Text(win, font=FONTS["mono"], wrap="word")
            txt.insert("1.0", content)
            txt.pack(fill="both", expand=True, padx=6, pady=6)
            row = tk.Frame(win)
            row.pack(fill="x", pady=4)

            def copy_all():
                self.clipboard_clear()
                self.clipboard_append(txt.get("1.0", "end"))

            def open_folder():
                folder = str(lp.parent)
                try:
                    import subprocess
                    if os.name == "posix" and _which("xdg-open"):
                        subprocess.Popen(["xdg-open", folder])
                    else:
                        messagebox.showinfo("Logmap", folder)
                except Exception:
                    messagebox.showinfo("Logmap", folder)

            ttk.Button(row, text="Kopieer alles", command=copy_all).pack(side="left", padx=4)
            ttk.Button(row, text="Open logmap", command=open_folder).pack(side="left", padx=4)
            ttk.Button(row, text="Sluiten", command=win.destroy).pack(side="right", padx=4)

        def _show_settings(self):
            win = tk.Toplevel(self)
            win.title("Instellingen — ThorCleanUp")
            win.geometry("520x380")
            win.transient(self)
            age_v = tk.StringVar(value=str(self.settings.get("min_age_days", 0) or 0))
            size_v = tk.StringVar(value=str(self.settings.get("min_size_mb", 0) or 0))
            excl_v = tk.StringVar(value=str(self.settings.get("excluded_dirs", "")))
            confirm_v = tk.BooleanVar(value=bool(self.settings.get("confirm_before_trash", True)))
            theme_v = tk.StringVar(value=str(self.settings.get("theme", "Licht")))
            for label, var in (("Minimale leeftijd (dagen, 0 = regelstandaard)", age_v),
                               ("Minimale grootte (MiB, 0 = uit)", size_v)):
                tk.Label(win, text=label, font=FONTS["small"]).pack(anchor="w", padx=10, pady=(8, 0))
                tk.Entry(win, textvariable=var, font=FONTS["small"]).pack(fill="x", padx=10)
            tk.Label(win, text="Uitgesloten mappen (één per regel, naam of padfragment)",
                     font=FONTS["small"]).pack(anchor="w", padx=10, pady=(8, 0))
            tk.Entry(win, textvariable=excl_v, font=FONTS["small"]).pack(fill="x", padx=10)
            tk.Checkbutton(win, text="Bevestig vóór prullenbak (aanbevolen)",
                           variable=confirm_v, font=FONTS["small"]).pack(anchor="w", padx=10, pady=6)
            tk.Label(win, text="Thema (Systeem = licht-terugval, eerlijk gelabeld)",
                     font=FONTS["small"]).pack(anchor="w", padx=10)
            ttk.Combobox(win, textvariable=theme_v, values=("Licht", "Donker", "Systeem"),
                         state="readonly").pack(fill="x", padx=10)

            def save():
                try:
                    self.settings = {
                        "min_age_days": float(age_v.get() or 0),
                        "min_size_mb": float(size_v.get() or 0),
                        "excluded_dirs": excl_v.get(),
                        "confirm_before_trash": bool(confirm_v.get()),
                        "theme": theme_v.get(),
                    }
                except ValueError:
                    messagebox.showwarning("Instellingen", "Leeftijd/grootte moet een getal zijn.")
                    return
                self._save_settings()
                self.age_var.set(str(self.settings["min_age_days"]))
                self.size_var.set(str(self.settings["min_size_mb"]))
                self.tk_theme = tokens(self.settings["theme"])
                self.configure(bg=self.tk_theme["bg"])
                win.destroy()
                if self.settings["theme"] == "Systeem":
                    messagebox.showinfo("Thema", "‘Systeem’ gebruikt hier licht als terugval "
                                                 "(geen automatische OS-detectie).")

            row = tk.Frame(win)
            row.pack(side="bottom", pady=10)
            ttk.Button(row, text="Bewaren", command=save).pack(side="left", padx=4)
            ttk.Button(row, text="Annuleren", command=win.destroy).pack(side="left", padx=4)

    def _which(name):
        import shutil
        return shutil.which(name)
else:
    App = None  # type: ignore
