"""Build per-revision notes from the same first-parent history used for APK revisions."""
import argparse
import re
import subprocess
from collections import defaultdict
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
BUILD = 'TMessagesProj/build.gradle'
VERSION = re.compile(r"^def appVersionName = '([\d.]+)'$", re.M)
CURATED_DIR = ROOT / ".github/changelog"
HEADING = re.compile(r'##\s+(\d+\.\d+\.\d+)\s*')


def curated_notes(version_label, lang):
    path = CURATED_DIR / f"{lang}.md"
    if not path.is_file():
        return ""
    marker = f"## {version_label}"
    lines = []
    active = False
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.startswith("## "):
            if active:
                break
            active = line == marker
        elif active:
            lines.append(line)
    return "\n".join(lines).strip()


def git(*args):
    result = subprocess.run(['git', *args], cwd=ROOT, capture_output=True, text=True, encoding='utf-8', errors='replace')
    return result.stdout if result.returncode == 0 else ''


def section(markdown, version):
    active = False
    lines = []
    for line in markdown.splitlines():
        heading = HEADING.fullmatch(line.strip())
        if heading:
            if active:
                break
            active = heading[1] == version
        elif active:
            lines.append(line)
    return '\n'.join(lines).strip()


def entries(notes):
    heading = ''
    result = []
    for line in notes.splitlines():
        line = line.strip()
        if not line:
            continue
        if line.startswith('**') and line.endswith('**') or line.startswith('### '):
            heading = line
        elif line.startswith(('- ', '* ', '• ')) or not result:
            result.append((heading, line))
        else:
            title, text = result[-1]
            result[-1] = (title, text + '\n' + line)
    return result


def changes(previous, current):
    old = set(entries(previous))
    added = [(heading, note) for heading, note in entries(current) if (heading, note) not in old]
    result, last = [], None
    for heading, note in added:
        if heading != last:
            result.extend(['', heading] if heading else [''])
            last = heading
        result.append(note)
    return '\n'.join(result).strip()


def generate(output):
    transitions = git('log', '--first-parent', '--reverse', '--format=%H', '-G', '^def appVersionName', '--', BUILD).splitlines()
    output.mkdir(parents=True, exist_ok=True)
    if not transitions:
        for lang in ('en', 'ru'):
            (output / f'revisions-{lang}.md').write_text('', encoding='utf-8')
        return
    initial = transitions[0]
    transition_set = set(transitions)
    reused = set(git('log', '--first-parent', '--format=%H', '--grep=^Release-Revision: reuse$').splitlines())
    paths = {lang: f'TMessagesProj/src/main/assets/changelog/{lang}.md' for lang in ('en', 'ru')}
    changed = {lang: set(git('log', '--first-parent', '--format=%H', f'{initial}..HEAD', '--', path).splitlines())
               for lang, path in paths.items()}
    snapshots = {lang: git('show', f'{initial}:{path}') for lang, path in paths.items()}
    counts = defaultdict(int)
    previous = {lang: {} for lang in ('en', 'ru')}
    revisions = {lang: {} for lang in previous}
    current = None
    # Sections beyond the first explicit appVersionName have no recoverable revision numbering.
    history = git('show', '-s', '--format=%H%x09%s', initial) + git('log', '--first-parent', '--reverse', '--format=%H%x09%s', f'{initial}..HEAD')
    for line in history.splitlines():
        sha, _, subject = line.partition('\t')
        if sha in transition_set:
            match = VERSION.search(git('show', f'{sha}:{BUILD}'))
            current = match[1] if match else None
        if current is None:
            continue
        if sha in transition_set or sha not in reused:
            counts[current] += 1
        revision = counts[current]
        for lang in previous:
            if sha in changed[lang]:
                snapshots[lang] = git('show', f'{sha}:{paths[lang]}')
            notes = section(snapshots[lang], current)
            delta = changes(previous[lang].get(current, ''), notes)
            previous[lang][current] = notes
            if not delta:
                heading = 'Изменения в сборке' if lang == 'ru' else 'Build changes'
                delta = f'**{heading}**\n- {subject}'
            label = f"{current} v{revision}"
            existing = revisions[lang].get(label)
            revisions[lang][label] = f'{existing}\n\n{delta}' if existing else delta
    output.mkdir(parents=True, exist_ok=True)
    for lang, notes in revisions.items():
        sections = [f'## {label}\n{curated_notes(label, lang) or notes[label]}' for label in reversed(notes)]
        (output / f'revisions-{lang}.md').write_text('\n\n'.join(sections) + '\n', encoding='utf-8')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    generate(parser.parse_args().output)
