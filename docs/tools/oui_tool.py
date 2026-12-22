"""Builds NetPilot's OUI asset (PREFIX<TAB>Vendor) from Wireshark's manuf file (MA-L /24 blocks)."""
import sys, re
src, out = sys.argv[1], sys.argv[2]
SUFFIX = re.compile(r"[\s,.]*\b(co\.?,?\s*ltd\.?|company,?\s*limited|co\.?|ltd\.?|limited|inc\.?|incorporated|corp\.?|corporation|llc|l\.l\.c\.|gmbh|s\.?a\.?|ag|b\.?v\.?|pte|pty|plc|s\.?r\.?l\.?|oy|ab|a/s|kk)\b\.?$", re.I)
def clean(name):
    name = re.sub(r"\s+", " ", name).strip().strip(",")
    for _ in range(4):
        new = SUFFIX.sub("", name).strip().strip(",").strip()
        if new == name or not new: break
        name = new
    return name
rows = {}
for line in open(src, encoding="utf-8"):
    if line.startswith("#") or not line.strip(): continue
    parts = [p.strip() for p in line.rstrip("\n").split("\t")]
    if len(parts) < 2 or "/" in parts[0] or len(parts[0]) != 8: continue
    full = parts[2] if len(parts) > 2 and parts[2] else parts[1]
    rows[parts[0].replace(":", "").upper()] = clean(full)
with open(out, "w", encoding="utf-8", newline="\n") as f:
    f.write("# Source: Wireshark manuf (IEEE MA-L registry). Regenerate with docs/tools/oui_tool.py\n")
    for k in sorted(rows):
        f.write(f"{k}\t{rows[k]}\n")
print(len(rows))
