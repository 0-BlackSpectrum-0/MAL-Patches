#!/usr/bin/env python3
"""
Audit literal hex colors and Material dark theme color usage across an apktool dump.
Default target: Y:/AndroidStudioProjects/MAL_patches/decompiled_apks/v2.3.16/apktool
Outputs summary to stdout and optionally writes markdown inventory (--out PATH).
"""

import argparse
import os
import re
import xml.etree.ElementTree as ET
from collections import defaultdict

HEX_RE = re.compile(r"#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8}|[0-9a-fA-F]{3,4})\b")


def parse_hex_rgb(token: str):
    h = token.lstrip("#")
    if len(h) in (3, 4):
        if len(h) == 4:
            a_hex = h[0] * 2
            rgb_hex = "".join(c * 2 for c in h[1:])
        else:
            a_hex = "ff"
            rgb_hex = "".join(c * 2 for c in h)
    elif len(h) == 6:
        a_hex = "ff"
        rgb_hex = h
    elif len(h) == 8:
        a_hex = h[:2]
        rgb_hex = h[2:]
    else:
        return None
    alpha = int(a_hex, 16)
    r = int(rgb_hex[0:2], 16)
    g = int(rgb_hex[2:4], 16)
    b = int(rgb_hex[4:6], 16)
    return alpha, r, g, b


def is_dark_grey(alpha: int, r: int, g: int, b: int) -> bool:
    if alpha == 0:
        return False
    if r == 0 and g == 0 and b == 0:
        return False
    return max(r, g, b) <= 0x50 and (max(r, g, b) - min(r, g, b)) <= 10


def scan_literal_colors(res_dir: str):
    findings = []
    files_with_hex = set()
    scan_prefixes = ("layout", "drawable", "color", "values")
    for entry in sorted(os.listdir(res_dir)):
        if not any(entry == p or entry.startswith(p + "-") for p in scan_prefixes):
            continue
        subdir = os.path.join(res_dir, entry)
        if not os.path.isdir(subdir):
            continue
        for fn in sorted(os.listdir(subdir)):
            if not fn.endswith(".xml"):
                continue
            if entry in ("values", "values-night") and fn in ("public.xml", "ids.xml"):
                continue
            path = os.path.join(subdir, fn)
            rel = f"{entry}/{fn}"
            text = open(path, encoding="utf-8", errors="ignore").read()
            has_any_hex = False
            for idx, line in enumerate(text.splitlines(), 1):
                for m in HEX_RE.finditer(line):
                    has_any_hex = True
                    tok = m.group(0)
                    parsed = parse_hex_rgb(tok)
                    if not parsed:
                        continue
                    a, r, g, b = parsed
                    if is_dark_grey(a, r, g, b):
                        findings.append((rel, idx, tok.lower(), (a, r, g, b), line.strip()))
            if has_any_hex and not entry.startswith("values"):
                files_with_hex.add(rel)
    return findings, sorted(files_with_hex)


def resolve_colors(values_dir: str):
    p = os.path.join(values_dir, "colors.xml")
    if not os.path.isfile(p):
        return {}
    root = ET.parse(p).getroot()
    return {el.attrib["name"]: (el.text or "").strip() for el in root.findall("color")}


def resolve_styles(values_dir: str):
    p = os.path.join(values_dir, "styles.xml")
    if not os.path.isfile(p):
        return {}
    root = ET.parse(p).getroot()
    styles = {}
    for st in root.findall("style"):
        name = st.attrib["name"]
        parent = st.attrib.get("parent", "")
        items = {}
        for it in st.findall("item"):
            items[it.attrib["name"]] = (it.text or "").strip()
        styles[name] = (parent, items)
    return styles


def search_color_refs(res_dir: str, color_names):
    refs = defaultdict(list)
    for entry in sorted(os.listdir(res_dir)):
        subdir = os.path.join(res_dir, entry)
        if not os.path.isdir(subdir):
            continue
        for fn in sorted(os.listdir(subdir)):
            if not fn.endswith(".xml") or fn == "public.xml":
                continue
            rel = f"{entry}/{fn}"
            text = open(os.path.join(subdir, fn), encoding="utf-8", errors="ignore").read()
            for cn in color_names:
                pat = f"@color/{cn}"
                if pat in text:
                    for idx, line in enumerate(text.splitlines(), 1):
                        if pat in line:
                            refs[cn].append((rel, idx, line.strip()))
    return refs


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument(
        "--apktool",
        default=r"Y:\AndroidStudioProjects\MAL_patches\decompiled_apks\v2.3.16\apktool",
    )
    ap.add_argument("--out", default=None)
    args = ap.parse_args()

    res_dir = os.path.join(args.apktool, "res")
    findings, non_values_hex_files = scan_literal_colors(res_dir)
    base_colors = resolve_colors(os.path.join(res_dir, "values"))
    night_colors = resolve_colors(os.path.join(res_dir, "values-night"))
    styles = resolve_styles(os.path.join(res_dir, "values"))
    night_styles = resolve_styles(os.path.join(res_dir, "values-night"))

    candidate_colors = [
        "design_dark_default_color_background",
        "design_dark_default_color_surface",
        "design_default_color_background",
        "design_default_color_surface",
        "mtrl_dark_on_surface_emphasis_high_type",
        "cardview_dark_background",
        "list_score_background",
        "black87",
        "design_snackbar_background_color",
        "profile_edit_icon_background",
        "immutableBlack",
        "background_material_dark",
        "background_floating_material_dark",
    ]
    refs = search_color_refs(res_dir, candidate_colors)

    lines = []
    lines.append("# Dark Grey Inventory (`v2.3.16`)\n")
    lines.append(
        f"- Non-`values` XML files containing literal `#hex`: **{len(non_values_hex_files)}**"
    )
    lines.append(
        f"- Dark-grey literal `#hex` hits (`alpha > 0`, non-black, grey channel delta <= 10, max <= `0x50`): **{len(findings)}**\n"
    )

    lines.append("## 1. Literal Dark-Grey `#hex` Hits Across `res/`\n")
    lines.append("| Resource | Line | Color | RGBA | Snippet |")
    lines.append("|---|---:|---|---|---|")
    for rel, ln, tok, rgba, snip in findings:
        safe_snip = snip.replace("|", "\\|")[:120]
        lines.append(f"| `{rel}` | {ln} | `{tok}` | `{rgba}` | `{safe_snip}` |")

    lines.append("\n## 2. Candidate `values/` Dark Greys Without `values-night/` Override\n")
    lines.append("| Color name | `values/` | `values-night/` | XML reference count & locations |")
    lines.append("|---|---|---|---|")
    for cn in candidate_colors:
        v = base_colors.get(cn, "*(absent)*")
        nv = night_colors.get(cn, "*(absent)*")
        rlist = refs.get(cn, [])
        loc_str = "; ".join(f"`{r[0]}:{r[1]}`" for r in rlist[:8])
        if len(rlist) > 8:
            loc_str += f" (+{len(rlist)-8} more)"
        lines.append(f"| `{cn}` | `{v}` | `{nv}` | {len(rlist)}: {loc_str} |")

    lines.append("\n## 3. Theme & Widget Surface Inheritance Check\n")
    for st_name in sorted(styles):
        if any(
            k in st_name
            for k in (
                "AppTheme",
                "DialogTheme",
                "DrawerLessTheme",
                "ClubroomTheme",
                "LoginInputTheme",
                "MaterialComponents.Dark",
                "MaterialComponents.DayNight",
                "Widget.MaterialComponents.BottomSheet",
                "Widget.MaterialComponents.CardView",
                "Widget.MaterialComponents.Snackbar",
                "Widget.Design.Snackbar",
                "CardView",
            )
        ):
            parent, items = styles[st_name]
            interesting = {
                k: v
                for k, v in items.items()
                if any(
                    a in k.lower()
                    for a in ("background", "surface", "status", "navigation", "divider")
                )
            }
            if interesting or st_name in ("AppTheme", "DialogTheme", "DrawerLessTheme", "ClubroomTheme"):
                lines.append(f"- **`{st_name}`** (parent=`{parent}`): `{interesting}`")

    lines.append("\n### `values-night/styles.xml` entries\n")
    for st_name, (parent, items) in sorted(night_styles.items()):
        lines.append(f"- **`{st_name}`** (parent=`{parent}`): `{items}`")

    out_text = "\n".join(lines) + "\n"
    if args.out:
        os.makedirs(os.path.dirname(args.out), exist_ok=True)
        open(args.out, "w", encoding="utf-8").write(out_text)
    print(f"Scanned {len(non_values_hex_files)} non-values hex files; {len(findings)} dark-grey literal hits.")
    for rel, ln, tok, _, snip in findings:
        print(f"  {rel}:{ln} {tok} -> {snip[:100]}")


if __name__ == "__main__":
    main()
