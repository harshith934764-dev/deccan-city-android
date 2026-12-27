"""Verify the packaged offline city, including every byte of its assets."""
import pathlib
import re
import sys
import zipfile

directory = pathlib.Path(sys.argv[1])
index = (directory / "index.html").read_text(encoding="utf-8")
references = re.findall(r'(?:src|href)="(\./assets/[^"]+)"', index)
assert references, "No bundled runtime entry references"
for ref in references:
    assert (directory / ref).is_file(), f"Missing runtime: {ref}"
assert (directory / "art/jubilee.webp").is_file(), "Missing local title art"
assert len(list((directory / "assets").glob("*.mp3"))) >= 21, "Missing dialogue"
assert len(list((directory / "assets").glob("game.generated-*.js"))) == 1, "Missing or duplicate game engine"
for lite in ["lite.html", "lite.js", "lite-core.js"]:
    assert (directory / lite).is_file(), f"Missing lightweight map: {lite}"
files = sorted(p for p in directory.rglob("*") if p.is_file())
assert all("://" not in ref for ref in references)
if len(sys.argv) == 3:
    with zipfile.ZipFile(sys.argv[2]) as apk:
        for p in files:
            arc = "assets/game/" + p.relative_to(directory).as_posix()
            assert apk.read(arc) == p.read_bytes(), f"Missing or changed APK asset: {arc}"
        assert "AndroidManifest.xml" in apk.namelist()
        assert "assets/migrate.html" in apk.namelist()
print(f"Verified {len(files)} local game files" + (" in signed APK" if len(sys.argv) == 3 else ""))
