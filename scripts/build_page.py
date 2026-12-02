"""Rebuild index.html (web page) and the Android app's bundled page from page.template.html + deals.json.
Run from the repo root: python3 scripts/build_page.py"""
import json, time, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
data = json.loads((root / "deals.json").read_text(encoding="utf-8"))
assert isinstance(data.get("deals"), list) and data["deals"], "deals.json has no deals"
data["builtAt"] = int(time.time() * 1000)
data["rev"] = data["builtAt"]  # the app never replaces a list with one that has a lower rev
(root / "deals.json").write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
snap = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
tpl = (root / "page.template.html").read_text(encoding="utf-8")
assert "/*SNAP*/{}" in tpl
html = tpl.replace("/*SNAP*/{}", snap)
(root / "index.html").write_text(html, encoding="utf-8")
asset = root / "android/app/src/main/assets/index.html"
asset.parent.mkdir(parents=True, exist_ok=True)
asset.write_text(html, encoding="utf-8")
print(f"built index.html with {len(data['deals'])} deals ({len(html)//1024} KB)")
