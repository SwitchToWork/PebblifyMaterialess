"""Render GitHub release notes from the changelog bundled with the app."""
import argparse
import re
from pathlib import Path

from revision_notes import curated_notes


CHANGELOG_DIR = Path(__file__).resolve().parents[2] / "TMessagesProj/src/main/assets/changelog"
VERSION_HEADING = re.compile(r"## (\d+\.\d+\.\d+)")


def section(path: Path, version: str) -> str:
    lines = []
    active = False
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        heading = VERSION_HEADING.fullmatch(line.strip())
        if heading:
            if active:
                break
            active = heading[1] == version
        elif active:
            lines.append(line)
    return "\n".join(lines).strip()


def render(version_label: str, short_commit: str, commits: list[str]) -> str:
    version = version_label.split(maxsplit=1)[0].removeprefix("v")
    curated_ru = curated_notes(version_label, "ru")
    curated_en = curated_notes(version_label, "en")
    russian = curated_ru or section(CHANGELOG_DIR / "ru.md", version)
    english = curated_en or section(CHANGELOG_DIR / "en.md", version)
    heading = version_label if curated_ru or curated_en else version
    if russian and english:
        return f"## Что нового в {heading}\n\n{russian}\n\n<details>\n<summary>English</summary>\n\n{english}\n\n</details>"
    if russian or english:
        return f"## {heading}\n\n{russian or english}"
    changes = [f"- {line.strip()}" for line in commits if line.strip()]
    return "\n".join(changes) or f"CI build {short_commit}"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version_label")
    parser.add_argument("short_commit")
    parser.add_argument("--commits", type=Path)
    args = parser.parse_args()
    commits = args.commits.read_text(encoding="utf-8").splitlines() if args.commits else []
    print(render(args.version_label, args.short_commit, commits))


if __name__ == "__main__":
    main()
