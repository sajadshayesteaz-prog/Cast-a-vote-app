"""Put the Kotlin Gradle plugin on the generated project's classpath.

Poolakey's API is Kotlin lambdas with receivers, so the bridge is Kotlin too,
and `cap add android` generates a build that knows only about Java. Without
this the build stops at `Plugin with id 'kotlin-android' not found` before it
reaches a single line of our code.
"""
import pathlib, re, sys

KOTLIN = "1.9.24"
LINE = '        classpath "org.jetbrains.kotlin:kotlin-gradle-plugin:%s"\n' % KOTLIN

p = pathlib.Path("android/build.gradle")
if not p.exists():
    sys.exit("android/build.gradle is missing; run `cap add android` first")

s = p.read_text(encoding="utf-8")
if "kotlin-gradle-plugin" in s:
    print("the kotlin plugin is already on the classpath; nothing to do")
    sys.exit(0)

m = re.search(r"(buildscript\s*\{.*?dependencies\s*\{\n)", s, re.S)
if not m:
    sys.exit("android/build.gradle has no buildscript dependencies block")

s = s[:m.end()] + LINE + s[m.end():]
p.write_text(s, encoding="utf-8")
print("kotlin %s added to the buildscript classpath" % KOTLIN)
for i, line in enumerate(s.splitlines(), 1):
    if "classpath" in line:
        print("%4d %s" % (i, line))
