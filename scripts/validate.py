import json, sys
C = [47,72,43,42,29,47,30,28,34,42,55,20,34,27,20,24,28,78]
data = json.load(open(sys.argv[1], encoding="utf-8"))
ids = [(v.get("chapter"), v.get("verse")) for v in data]
want = {(c, n) for c, total in enumerate(C, 1) for n in range(1, total + 1)}
errors = []
if want - set(ids): errors.append(f"missing verses: {len(want - set(ids))}")
if set(ids) - want: errors.append(f"unexpected IDs: {len(set(ids) - want)}")
if len(ids) != len(set(ids)): errors.append("duplicate IDs")
for f in ("sanskrit", "pronunciation", "translation", "explanation", "source", "license"):
    bad = sum(not str(v.get(f, "")).strip() for v in data)
    if bad: errors.append(f"{bad} verses lack {f}")
print("\n".join(errors) or "OK: 18 chapters, 700 verses")
sys.exit(bool(errors))
