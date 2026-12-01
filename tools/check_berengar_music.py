"""Verify the approved Berengar V1 OGG bytes in the actual packaged game JAR."""
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile

EXPECTED = {
    "berengar_phase1_intro.ogg": "3a1dd8ebf1aab2ffd0b9a8bf37b5b57434cc20df4509c4ee9520fb6ffd6095a8",
    "berengar_phase1_loop.ogg": "bf09814b847e08d8756883f92c1648e1b13cdef4d026a39b07850051ce41840c",
    "berengar_phase2_intro.ogg": "8ac7b06dee63df4f22b319f74c7c2a9b029985fd1c5852cfcec3d99a8a325bd4",
    "berengar_phase2_loop.ogg": "f9ef777706cbdcfb69d5db22dafd69fd3fdb3f4ba35c069f965f0c517bbabc84",
}
PREFIX = "assets/tears-of-ink/sounds/"
jars = [p for p in Path("build/libs").glob("*.jar")
        if not p.stem.endswith(("-sources", "-dev", "-javadoc"))]
if not jars:
    raise SystemExit("No game JAR in build/libs")
for jar in sorted(jars):
    with ZipFile(jar) as archive:
        for name, expected in EXPECTED.items():
            path = PREFIX + name
            if archive.namelist().count(path) != 1:
                raise SystemExit(f"{jar}: missing or duplicate {path}")
            actual = sha256(archive.read(path)).hexdigest()
            if actual != expected:
                raise SystemExit(f"{jar}: {name}: expected {expected}, got {actual}")
            print(f"{jar.name}: {name}: SHA-256 OK")
