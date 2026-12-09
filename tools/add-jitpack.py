"""Let Gradle see JitPack, where Poolakey is published.

Capacitor regenerates android/ on every CI run, so this cannot be a patched
file in the repo. Where the declaration belongs depends on what Capacitor
generated: a settings.gradle with dependencyResolutionManagement bans
project-level repositories outright, so the line has to go there instead.
Handle both rather than guess, and say which one was taken.
"""
import pathlib, re, sys

LINE = "        maven { url 'https://jitpack.io' }\n"
settings = pathlib.Path("android/settings.gradle")
project = pathlib.Path("android/build.gradle")

if not project.exists():
    sys.exit("android/build.gradle is missing; run `cap add android` first")

st = settings.read_text(encoding="utf-8") if settings.exists() else ""
if "jitpack.io" in st or "jitpack.io" in project.read_text(encoding="utf-8"):
    print("jitpack is already declared; nothing to do")
    sys.exit(0)

if "dependencyResolutionManagement" in st:
    m = re.search(r"(dependencyResolutionManagement\s*\{.*?repositories\s*\{\n)", st, re.S)
    if not m:
        sys.exit("dependencyResolutionManagement has no repositories block to add to")
    st = st[:m.end()] + LINE + st[m.end():]
    settings.write_text(st, encoding="utf-8")
    where = "android/settings.gradle (dependencyResolutionManagement)"
else:
    s = project.read_text(encoding="utf-8")
    m = re.search(r"(allprojects\s*\{\s*repositories\s*\{\n)", s)
    if not m:
        sys.exit("android/build.gradle has no allprojects repositories block")
    s = s[:m.end()] + LINE + s[m.end():]
    project.write_text(s, encoding="utf-8")
    where = "android/build.gradle (allprojects)"

print("jitpack added to " + where)
