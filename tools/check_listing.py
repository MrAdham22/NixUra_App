#!/usr/bin/env python3
"""Counts the Google Play listing fields in docs/store/LISTING.md against Play's limits:
app name 30, short description 80, full description 4000.  python3 tools/check_listing.py"""
import pathlib, re, sys

sys.stdout.reconfigure(encoding="utf-8")

ROOT = pathlib.Path(__file__).resolve().parent.parent
text = (ROOT / "docs/store/LISTING.md").read_text(encoding="utf-8")
LIMITS = {0: 30, 1: 80, 2: 4000}  # order of the ### fields inside each language section
failed = False
for lang in re.split(r"\n## ", text)[1:3]:
    name = lang.splitlines()[0]
    fields = re.split(r"\n### [^\n]+\n", lang)[1:4]
    for index, field in enumerate(fields):
        body = field.split("\n---")[0].strip()
        ok = len(body) <= LIMITS[index]
        failed |= not ok
        print(f"{name[:12]:12} field {index + 1}: {len(body):4} / {LIMITS[index]} {'ok' if ok else 'TOO LONG'}")
sys.exit(1 if failed else 0)
