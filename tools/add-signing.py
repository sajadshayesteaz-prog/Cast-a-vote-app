"""Teach the generated Gradle file about the release key.

Capacitor regenerates android/ on every CI run, so this cannot live in the repo
as a patched build.gradle - it has to be applied after `cap add`.

Order matters. The release buildType and the signingConfig this adds are both
written `release {`, so the buildTypes edit happens first, while there is still
only one of them to find.
"""
import pathlib, sys

p = pathlib.Path("android/app/build.gradle")
s = p.read_text(encoding="utf-8")

if "signingConfigs" in s:
    sys.exit("build.gradle already has a signingConfigs block; not touching it")

if s.count("    buildTypes {") != 1:
    sys.exit("expected exactly one buildTypes block in build.gradle")
if s.count("        release {") != 1:
    sys.exit("expected exactly one release buildType in build.gradle")

# 1 · point the release build at a key it does not have yet
s = s.replace("        release {",
              "        release {\n            signingConfig signingConfigs.release", 1)

# 2 · now declare it, reading the actual values from the environment so no
#     password is ever written into a file the build could leave behind
s = s.replace("    buildTypes {", '''    signingConfigs {
        release {
            storeFile file("release.keystore")
            storePassword System.getenv("KEYSTORE_PASSWORD")
            keyAlias System.getenv("KEY_ALIAS")
            keyPassword System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {''', 1)

if s.count("signingConfig signingConfigs.release") != 1:
    sys.exit("the signingConfig line did not land exactly once")

p.write_text(s, encoding="utf-8")
for i, line in enumerate(s.splitlines(), 1):
    if "signing" in line.lower() or "buildTypes" in line:
        print("%4d %s" % (i, line))
