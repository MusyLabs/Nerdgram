#!/usr/bin/env python3
"""Tap a UI node by text/content-desc from a uiautomator dump.
Usage: ui-tap.py <dump.xml> <search>
Special searches:
  __TOPROW__ : topmost clickable node with non-empty text, y1 < 1000
  __EDIT__   : first EditText node
Matching order: exact text > exact content-desc > contains text >
contains content-desc. A matching node is tapped via its own bounds if
clickable, else via its nearest clickable ancestor. Prints tapped
coordinates, exit 0. Exit 1 if nothing found."""
import sys, subprocess, xml.etree.ElementTree as ET


def parse_bounds(b):
    try:
        parts = b.replace("][", ",").strip("[]").split(",")
        vals = tuple(int(x) for x in parts)
        return vals if len(vals) == 4 else None
    except Exception:
        return None


def main():
    dump, search = sys.argv[1], sys.argv[2]
    tree = ET.parse(dump)
    root = tree.getroot()
    parent = {}
    nodes = []

    def walk(node, par=None):
        parent[node] = par
        nodes.append(node)
        for ch in node:
            walk(ch, node)

    walk(root)

    def clickable_target(node):
        n = node
        while n is not None:
            if n.get("clickable") == "true":
                return n
            n = parent.get(n)
        return None

    def tap(node):
        t = clickable_target(node)
        if t is None:
            return False
        b = parse_bounds(t.get("bounds", ""))
        if b is None:
            return False
        x, y = (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
        subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)], check=False)
        print(f"tapped {x},{y}")
        return True

    if search == "__EDIT__":
        for n in nodes:
            if "EditText" in (n.get("class") or ""):
                if tap(n):
                    return 0
        return 1
    if search == "__TOPROW__":
        best = None
        for n in nodes:
            txt = (n.get("text") or "").strip()
            if not txt:
                continue
            b = parse_bounds(n.get("bounds", ""))
            if b is None or b[1] >= 1000:
                continue
            if clickable_target(n) is None:
                continue
            if best is None or b[1] < best[0]:
                best = (b[1], n)
        if best is not None and tap(best[1]):
            return 0
        return 1
    for n in nodes:
        if (n.get("text") or "") == search and tap(n):
            return 0
    for n in nodes:
        if (n.get("content-desc") or "") == search and tap(n):
            return 0
    for n in nodes:
        if search in (n.get("text") or "") and tap(n):
            return 0
    for n in nodes:
        if search in (n.get("content-desc") or "") and tap(n):
            return 0
    return 1


if __name__ == "__main__":
    sys.exit(main())
