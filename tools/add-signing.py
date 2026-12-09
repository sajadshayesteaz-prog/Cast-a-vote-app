"""Teach the generated Gradle file about the release key.

Capacitor regenerates android/ on every CI run, so this edit cannot live in the
repo as a patched build.gradle - it has to be applied after `cap add`.
"""
import pathlib, sys

p = pathlib.Path("android/app/build.gradle")
s = p.read_text(encoding="utf-8")

if "signingConfigs" in s:
    sys.exit("build.gradle already has a signingConfigs block; not touching it")

signing = '''
    signingConfigs {
        release {
            storeFile file("release.keystore")
            storePassword System.getenv("KEYSTORE_PASSWORD")
            keyAlias System.getenv("KEY_ALIAS")
            keyPassword System.getenv("KEY_PASSWORD")
        }
    }
'''

anchor = "    buildTypes {"
if anchor not in s:
    sys.exit("could not find buildTypes in build.gradle")
s = s.replace(anchor, signing + anchor, 1)

rel = "        release {"
if rel not in s:
    sys.exit("could not find the release buildType in build.gradle")
s = s.replace(rel, rel + "\n            signingConfig signingConfigs.release", 1)

p.write_text(s, encoding="utf-8")
print(s)
