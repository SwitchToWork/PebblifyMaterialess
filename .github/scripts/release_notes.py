"""Render GitHub release notes from the changelog bundled with the app."""
import argparse
import re
from pathlib import Path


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
    russian = section(CHANGELOG_DIR / "ru.md", version)
    english = section(CHANGELOG_DIR / "en.md", version)
    if russian and english:
        return f"## Что нового в {version}\n\n{russian}\n\n<details>\n<summary>English</summary>\n\n{english}\n\n</details>"
    if russian or english:
        return f"## {version}\n\n{russian or english}"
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
