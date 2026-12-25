"""Zonder (sub)commando: GUI. Met argumenten: CLI. Nooit een traceback voor ontbrekende Tkinter.

``--root <pad>`` mag vóór het subcommando staan (``--root <pad> scan``)
en ook alleen (``--root <pad>`` = GUI met die root, via THORCLEANUP_ROOT).
"""
import os
import sys


def _leading_root(argv):
    root, i = None, 0
    while i < len(argv):
        if argv[i] == "--root" and i + 1 < len(argv):
            root = argv[i + 1]
            i += 2
        elif argv[i].startswith("--root="):
            root = argv[i].split("=", 1)[1]
            i += 1
        else:
            break
    return root, argv[i:]


def _launch_gui(root=None):
    if root:
        os.environ["THORCLEANUP_ROOT"] = root
    try:
        from thorcleanup.gui.app import launch
    except Exception as exc:  # pragma: no cover - importpad
        print(f"Tkinter niet beschikbaar ({exc}).")
        print("Gebruik de CLI: python3 -m thorcleanup scan")
        return 2
    return launch()


def main(argv=None):
    argv = list(sys.argv[1:] if argv is None else argv)
    root, rest = _leading_root(argv)
    if not rest:
        # GUI pas hier, lazy, importeren (ook bij alleen --root).
        return _launch_gui(root)
    from thorcleanup.cli import main as cli_main
    return cli_main(argv)


if __name__ == "__main__":
    raise SystemExit(main())
