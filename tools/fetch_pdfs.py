#!/usr/bin/env python3
"""Downloads the 30 Quran chapter PDFs (one per para) into the app's assets and
records the real page count of every PDF in assets/chapters.json.

Usage (from the project root):
    pip install pypdf
    python tools/fetch_pdfs.py                 # download + count
    python tools/fetch_pdfs.py --check-only    # count PDFs that are already in assets/pdf

Exit code: 0 = all 30 chapters present, 2 = some chapters are missing (the app can still download them at runtime).
"""
import argparse
import json
import os
import sys
import time
import urllib.request

from pypdf import PdfReader

DEFAULT_BASE = "https://quran-online.ca/wp-content/uploads/2021/07/"
LAST_CHAPTER_TEXT_PAGES = 30  # the 30th PDF has 30 pages of Quran text, followed by appendix pages


def is_pdf(path):
    try:
        with open(path, "rb") as f:
            return f.read(5) == b"%PDF-" and os.path.getsize(path) > 1024
    except OSError:
        return False


def download(url, dest, tries=4):
    for attempt in range(1, tries + 1):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (X11; Linux x86_64) QuranBookBuild"})
            with urllib.request.urlopen(req, timeout=90) as resp, open(dest + ".part", "wb") as out:
                while True:
                    chunk = resp.read(1 << 16)
                    if not chunk:
                        break
                    out.write(chunk)
            os.replace(dest + ".part", dest)
            if is_pdf(dest):
                return True
            print(f"  {url} did not return a PDF")
            os.remove(dest)
        except Exception as exc:  # network errors, HTTP errors, timeouts
            print(f"  attempt {attempt} failed: {exc}")
        time.sleep(2 * attempt)
    return False


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-url", default=DEFAULT_BASE)
    ap.add_argument("--out", default="app/src/main/assets/pdf")
    ap.add_argument("--chapters", default="app/src/main/assets/chapters.json")
    ap.add_argument("--check-only", action="store_true")
    args = ap.parse_args()

    os.makedirs(args.out, exist_ok=True)
    with open(args.chapters, encoding="utf-8") as f:
        chapters = json.load(f)
    assert len(chapters) == 30, "chapters.json must list 30 chapters"

    found, missing, changed = [], [], []
    total_bytes = 0
    for ch in chapters:
        n = ch["n"]
        name = "Chapter%02d.pdf" % n
        path = os.path.join(args.out, name)
        if not is_pdf(path) and not args.check_only:
            print(f"Downloading {name} ...")
            download(args.base_url + name, path)
        if not is_pdf(path):
            missing.append(n)
            continue
        pages = len(PdfReader(path).pages)
        total_bytes += os.path.getsize(path)
        found.append(n)
        if pages != ch["pages"]:
            changed.append((n, ch["pages"], pages))
        ch["pages"] = pages
        ch["text"] = pages if n < 30 else min(LAST_CHAPTER_TEXT_PAGES, pages)

    start = 1
    for ch in chapters:
        ch["start"] = start
        start += ch["text"]

    with open(args.chapters, "w", encoding="utf-8") as f:
        json.dump(chapters, f, separators=(",", ":"))

    lines = [
        f"Chapters found: {len(found)}/30, total size {total_bytes / 1e6:.1f} MB",
        "Pages per chapter: " + ", ".join(f"{c['n']}:{c['pages']}" for c in chapters),
        f"Quran text pages: {sum(c['text'] for c in chapters)}   all pages: {sum(c['pages'] for c in chapters)}",
    ]
    if missing:
        lines.append("MISSING chapters (the app will download them on first use): " + ", ".join(map(str, missing)))
    if changed:
        lines.append(
            "NOTE: page counts differ from the built-in defaults for: "
            + ", ".join(f"para {n}: {a} -> {b}" for n, a, b in changed)
            + ". Surah start pages in assets/surah_pages.json were estimated for the default sizes - please re-check them."
        )
    print("\n".join(lines))
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as f:
            f.write("### Quran PDFs\n\n" + "\n\n".join(lines) + "\n")
    return 2 if missing else 0


if __name__ == "__main__":
    sys.exit(main())
