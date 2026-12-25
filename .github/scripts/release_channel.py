"""Resolve the release channel, version and tag for a workflow run."""
import os
import re
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
BUILD = ROOT / "TMessagesProj/build.gradle"
APP_VERSION = re.compile(r"^def appVersionName = '(\d+\.\d+\.\d+)'$", re.M)
STABLE_TAG = re.compile(r"^v(\d+)\.(\d+)\.(\d+)$")
BETA_TAG = re.compile(r"^v?(\d+)\.(\d+)\.(\d+)-beta\.(\d+)$")


def version_key(text):
    parts = [int(part) for part in text.split(".")]
    return tuple(parts)


def version_text(key):
    return ".".join(str(part) for part in key)


def next_patch(key):
    return key[0], key[1], key[2] + 1


def git_tags():
    result = subprocess.run(
        ["git", "tag", "--list"], cwd=ROOT, capture_output=True, text=True, check=False
    )
    return result.stdout.splitlines() if result.returncode == 0 else []


def beta_number(base, tags):
    prefix = f"{base}-beta."
    highest = 0
    for tag in tags:
        match = BETA_TAG.fullmatch(tag)
        if not match:
            continue
        candidate = f"{match.group(1)}.{match.group(2)}.{match.group(3)}"
        if candidate == base:
            highest = max(highest, int(match.group(4)))
    return highest + 1


def resolve(event, ref, ref_name, input_beta, input_publish, input_beta_base, app_version, tags):
    app_key = version_key(app_version)
    stable_keys = [version_key(f"{m.group(1)}.{m.group(2)}.{m.group(3)}")
                   for tag in tags if (m := STABLE_TAG.fullmatch(tag))]
    latest_stable = max(stable_keys + [app_key])

    if event == "pull_request":
        base = input_beta_base.strip() or version_text(next_patch(latest_stable))
        return {
            "channel": "beta",
            "tag": "",
            "version_base": base,
            "version_suffix": "-beta.0",
            "publish": "false",
        }

    if event == "push" and ref.startswith("refs/tags/"):
        match = STABLE_TAG.fullmatch(ref_name)
        if not match:
            raise SystemExit(
                f"Only stable tags like v1.9.1 can publish a release; got {ref_name}. "
                "Beta releases are built from the beta branch."
            )
        tag_version = f"{match.group(1)}.{match.group(2)}.{match.group(3)}"
        return {
            "channel": "stable",
            "tag": ref_name,
            "version_base": tag_version,
            "version_suffix": "",
            "publish": "true",
        }

    beta = (event == "push" and ref == "refs/heads/beta") or (
        event == "workflow_dispatch" and input_beta.lower() == "true"
    )
    publish = "true" if event == "push" else input_publish.lower()
    if beta:
        base = input_beta_base.strip() or version_text(next_patch(latest_stable))
        if not re.fullmatch(r"\d+\.\d+\.\d+", base):
            raise SystemExit(f"Invalid beta base version: {base}")
        number = beta_number(base, tags) if event != "pull_request" else 0
        tag = f"{base}-beta.{number}"
        return {
            "channel": "beta",
            "tag": tag,
            "version_base": base,
            "version_suffix": f"-beta.{number}",
            "publish": publish,
        }

    if event == "workflow_dispatch":
        tag = f"v{app_version}"
        return {
            "channel": "stable",
            "tag": tag,
            "version_base": app_version,
            "version_suffix": "",
            "publish": publish,
        }

    raise SystemExit(f"Unsupported release trigger: event={event}, ref={ref}")


def main():
    text = BUILD.read_text(encoding="utf-8")
    match = APP_VERSION.search(text)
    if not match:
        raise SystemExit("Cannot read appVersionName from TMessagesProj/build.gradle")
    input_beta = os.environ.get("INPUT_BETA", "").strip().lower() or "false"
    input_publish = os.environ.get("INPUT_PUBLISH", "").strip().lower() or "true"
    values = resolve(
        os.environ.get("EVENT_NAME", ""),
        os.environ.get("REF", ""),
        os.environ.get("REF_NAME", ""),
        input_beta,
        input_publish,
        os.environ.get("INPUT_BETA_BASE", ""),
        match.group(1),
        git_tags(),
    )
    values["is_beta"] = "true" if values["channel"] == "beta" else "false"
    lines = [f"{key}={value}" for key, value in values.items()]
    output = os.environ.get("GITHUB_OUTPUT")
    if output:
        with open(output, "a", encoding="utf-8") as handle:
            handle.write("\n".join(lines) + "\n")
    else:
        print("\n".join(lines))


if __name__ == "__main__":
    main()
