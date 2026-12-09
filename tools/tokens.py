#!/usr/bin/env python3
"""Estimate the plugin's size the way the Plugin Hub review bot counts it.

The bot skips comments, resources, test sources and the README, so this reads
only src/main/java, strips comments, collapses whitespace outside string
literals, and takes chars/4. That raw figure runs low against the bot, so it is
scaled by CALIBRATION, measured once: the bot reported 204k tokens on
runelite/plugin-hub#20149 for main at baff100, where the raw estimate was
RAW_AT_BOT_COUNT.

Usage:
  python3 tools/tokens.py              # working tree, delta vs origin/main
  python3 tools/tokens.py --base REF   # delta vs another git ref
  python3 tools/tokens.py --top 30     # also list the biggest files with lit%
  python3 tools/tokens.py --max 190000 # exit non-zero if estimate >= 190,000
"""
import argparse
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = "src/main/java"
BOT_COUNT = 204_000
RAW_AT_BOT_COUNT = 178_162
CALIBRATION = BOT_COUNT / RAW_AT_BOT_COUNT


def strip(src):
    """Drop comments and collapse whitespace runs outside literals.

    Returns (stripped_source, literal_char_count).
    """
    out = []
    lit = 0
    i, n = 0, len(src)
    pending_space = False
    while i < n:
        c = src[i]
        if src.startswith("//", i):
            j = src.find("\n", i)
            i = n if j < 0 else j
            pending_space = True
            continue
        if src.startswith("/*", i):
            j = src.find("*/", i + 2)
            i = n if j < 0 else j + 2
            pending_space = True
            continue
        if c.isspace():
            pending_space = True
            i += 1
            continue
        if pending_space and out:
            out.append(" ")
        pending_space = False
        if src.startswith('"""', i):
            j = src.find('"""', i + 3)
            j = n if j < 0 else j + 3
            lit += j - i
            out.append(src[i:j])
            i = j
            continue
        if c in "\"'":
            j = i + 1
            while j < n and src[j] != c:
                j += 2 if src[j] == "\\" else 1
            end = min(j + 1, n)
            lit += end - i
            out.append(src[i:end])
            i = end
            continue
        out.append(c)
        i += 1
    return "".join(out), lit


def worktree_files():
    files = {}
    for dirpath, _, names in os.walk(os.path.join(ROOT, SRC)):
        for name in names:
            if name.endswith(".java"):
                path = os.path.join(dirpath, name)
                with open(path, encoding="utf-8") as f:
                    files[os.path.relpath(path, ROOT)] = f.read()
    return files


def ref_files(ref):
    names = subprocess.run(
        ["git", "ls-tree", "-r", "--name-only", ref, SRC],
        cwd=ROOT, capture_output=True, text=True, check=True).stdout.split()
    files = {}
    for name in names:
        if name.endswith(".java"):
            files[name] = subprocess.run(
                ["git", "show", f"{ref}:{name}"],
                cwd=ROOT, capture_output=True, text=True, check=True).stdout
    return files


def measure(files):
    res = {}
    for name, src in files.items():
        s, lit = strip(src)
        res[name] = (len(s) / 4, len(s), lit)
    return res


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="origin/main")
    parser.add_argument("--top", type=int, default=0)
    parser.add_argument("--max", type=int, default=0)
    args = parser.parse_args()

    now = measure(worktree_files())
    total_raw = sum(v[0] for v in now.values())
    total_est = total_raw * CALIBRATION
    total_chars = sum(v[1] for v in now.values())
    total_lit = sum(v[2] for v in now.values())
    print(f"raw chars/4:     {total_raw:,.0f}")
    print(f"bot estimate:    {total_est:,.0f}  (limit 200,000, target < 190,000)")
    print(f"literal share:   {total_lit:,} / {total_chars:,} chars ({100 * total_lit / total_chars:.1f}%)")
    try:
        base_raw = sum(v[0] for v in measure(ref_files(args.base)).values())
        delta = (total_raw - base_raw) * CALIBRATION
        print(f"vs {args.base}: {base_raw * CALIBRATION:,.0f} -> delta {delta:+,.0f}")
    except subprocess.CalledProcessError:
        print(f"(no base ref {args.base})", file=sys.stderr)
    if args.top:
        print()
        print(f"{'file':38} {'tokens':>8} {'litchars':>9} {'lit%':>5}")
        for name, (tok, chars, lit) in sorted(now.items(), key=lambda kv: -kv[1][0])[:args.top]:
            pct = 100 * lit / chars if chars else 0.0
            print(f"{os.path.basename(name):38} {tok * CALIBRATION:8,.0f} {lit:9,} {pct:5.1f}")
    if args.max and total_est >= args.max:
        print(f"FAIL: bot estimate {total_est:,.0f} >= max {args.max:,}", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
