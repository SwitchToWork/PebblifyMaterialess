"""Resolve the project's cached Kotlin toolchain for JVM harnesses."""
import os
import shutil
from pathlib import Path

import pytest


def cached_jar(cache, group, artifact, version=None):
    directory = cache / group / artifact
    candidates = sorted(directory.glob(f"{version or '*'}/*/{artifact}-[0-9]*.jar"))
    return next((jar for jar in reversed(candidates) if jar.name == f"{artifact}-{jar.parent.parent.name}.jar"), None)


def kotlin_toolchain():
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    cache = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches/modules-2/files-2.1"
    compiler = cached_jar(cache, "org.jetbrains.kotlin", "kotlin-compiler-embeddable")
    if not compiler:
        pytest.skip("Kotlin compiler from the project Gradle cache required")
    version = compiler.parent.parent.name
    dependencies = [compiler]
    for group, artifact, release in [
        ("org.jetbrains.kotlin", "kotlin-stdlib", version),
        ("org.jetbrains.kotlin", "kotlin-script-runtime", version),
        ("org.jetbrains.kotlin", "kotlin-reflect", None),
        ("org.jetbrains.kotlin", "kotlin-build-tools-api", version),
        ("org.jetbrains.kotlin", "kotlin-daemon-embeddable", version),
        ("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", None),
        ("org.jetbrains.intellij.deps", "trove4j", None),
        ("org.jetbrains", "annotations", None),
    ]:
        jar = cached_jar(cache, group, artifact, release)
        if jar:
            dependencies.append(jar)
    stdlib = cached_jar(cache, "org.jetbrains.kotlin", "kotlin-stdlib", version)
    if not stdlib:
        pytest.skip("Matching Kotlin standard library required")
    return cache, dependencies, stdlib
