"""Uploads the jars in build/release to CurseForge. Used by .github/workflows/publish.yml.

Needs CURSEFORGE_TOKEN and CURSEFORGE_PROJECT_ID in the environment. With --dry-run it does everything except uploading, and
without a token it leaves out looking up CurseForge's own names for versions.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

API = "https://minecraft.curseforge.com/api"
# How CurseForge files the things that a jar can be marked with. Names are only unique within one of these.
LOADERS, JAVA, ENVIRONMENT = "modloader", "java", "environment"
JAVA_FOR = {"1.20.1": "Java 17", "1.21.1": "Java 21"}
NEWER_JAVA = "Java 25"
NAMES = {"fabric": "Fabric", "forge": "Forge", "neoforge": "NeoForge"}


def call(path, token, data=None, kind=None):
    headers = {"X-Api-Token": token, "User-Agent": "skin-deep-publisher", "Accept": "application/json"}
    if kind:
        headers["Content-Type"] = kind
    try:
        with urllib.request.urlopen(urllib.request.Request(API + path, data, headers), timeout=120) as answer:
            return json.load(answer)
    except urllib.error.HTTPError as error:
        text = error.read().decode(errors="replace")[:500]
        hint = {401: " Is the CURSEFORGE_TOKEN secret right?", 403: " Does the token's owner have access to the project?",
                404: " Is the project ID right?"}.get(error.code, "")
        sys.exit(f"CurseForge answered {error.code} to {path}.{hint}\n{text}")


def what_is_in(jar, version):
    match = re.fullmatch(rf"skin-deep-(fabric|forge|neoforge)-([\d.]+)-{re.escape(version)}\.jar", jar.name)
    if not match:
        sys.exit(f"Don't know what {jar.name} is for. Is it from another version?")
    loader, minecraft = match.groups()
    # NeoForge for 1.20.1 is Forge under another name, and runs the same jar.
    loaders = ["forge", "neoforge"] if (loader, minecraft) == ("forge", "1.20.1") else [loader]
    return loader, minecraft, loaders


def ids(names, token):
    """Looks up the number CurseForge has for each (category, name)."""
    kinds = {kind["id"]: kind["slug"] for kind in call("/game/version-types", token)}
    found = {}
    for entry in call("/game/versions", token):
        slug = kinds.get(entry["gameVersionTypeID"], "")
        category = "minecraft" if slug.startswith("minecraft-") else slug
        found[category, entry["name"]] = entry["id"]
    missing = [f"{name} ({category})" for category, name in names if (category, name) not in found]
    if missing:
        sys.exit(f"CurseForge doesn't have: {', '.join(missing)}")
    return found


def changes(version):
    text = Path("CHANGELOG.md").read_text(encoding="utf-8")
    match = re.search(rf"^## {re.escape(version)}\n(.*?)(?=^## |\Z)", text, re.M | re.S)
    if not match or not match[1].strip():
        sys.exit(f"CHANGELOG.md has nothing about {version}.")
    return match[1].strip()


def form(metadata, jar):
    line = uuid.uuid4().hex
    parts = [f'--{line}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n'.encode(), json.dumps(metadata).encode(),
             f'\r\n--{line}\r\nContent-Disposition: form-data; name="file"; filename="{jar.name}"\r\nContent-Type: application/java-archive\r\n\r\n'.encode(),
             jar.read_bytes(), f"\r\n--{line}--\r\n".encode()]
    return b"".join(parts), f"multipart/form-data; boundary={line}"


def report(line):
    print(line, flush=True)
    if "GITHUB_STEP_SUMMARY" in os.environ:
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            summary.write(line + "\n")


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--version", required=True)
    options.add_argument("--type", choices=["release", "beta", "alpha"], default="release")
    options.add_argument("--only", default="all", help="all, or some of them, such as 1.21.1-fabric,26.1.2-neoforge")
    options.add_argument("--expect", type=int, default=0, help="stop if there aren't this many jars before --only is applied")
    options.add_argument("--dry-run", action="store_true")
    options.add_argument("--folder", type=Path, default=Path("build/release"))
    options = options.parse_args()

    token, project = os.environ.get("CURSEFORGE_TOKEN", "").strip(), os.environ.get("CURSEFORGE_PROJECT_ID", "").strip()
    if not options.dry_run:
        if not token:
            sys.exit("There is no CURSEFORGE_TOKEN. Add it under Settings > Secrets and variables > Actions > Secrets.")
        if not re.fullmatch(r"\d+", project):
            sys.exit("CURSEFORGE_PROJECT_ID has to be the number on the project's page. Add it under Settings > Secrets and variables > Actions > Variables.")

    jars = sorted(options.folder.glob("*.jar"))
    if not jars or options.expect and len(jars) != options.expect:
        sys.exit(f"Expected {options.expect or 'some'} jars in {options.folder}, but there are {len(jars)}.")
    uploads = []
    for jar in jars:
        loader, minecraft, loaders = what_is_in(jar, options.version)
        marks = [("minecraft", minecraft), (JAVA, JAVA_FOR.get(minecraft, NEWER_JAVA)), (ENVIRONMENT, "Client"), (ENVIRONMENT, "Server")]
        uploads.append((f"{minecraft}-{loader}", jar, marks + [(LOADERS, NAMES[name]) for name in loaders], {
            "displayName": f"Skin Deep {options.version} for {' and '.join(NAMES[name] for name in loaders)} {minecraft} (LTS)",
            "changelog": changes(options.version), "changelogType": "markdown", "releaseType": options.type,
            **({"relations": {"projects": [{"slug": "fabric-api", "type": "requiredDependency"}]}} if loader == "fabric" else {}),
        }))
    if options.only.strip() not in ("", "all"):
        wanted = [name.strip() for name in options.only.split(",") if name.strip()]
        unknown = set(wanted) - {upload[0] for upload in uploads}
        if unknown or not wanted:
            sys.exit(f"No such target: {', '.join(sorted(unknown)) or options.only}. There are: {', '.join(upload[0] for upload in uploads)}")
        uploads = [upload for upload in uploads if upload[0] in wanted]

    # Everything that can go wrong before the first upload should.
    known = ids({mark for upload in uploads for mark in upload[2]}, token) if token else None
    report(f"### Skin Deep {options.version} ({options.type}){', dry run: nothing is uploaded' if options.dry_run else ''}\n")
    report("| File | Marked as | |\n|---|---|---|")
    done = []
    for name, jar, marks, metadata in uploads:
        metadata["gameVersions"] = [known[mark] for mark in marks] if known else []
        if options.dry_run:
            result = f"ids {metadata['gameVersions']}" if known else "ids not looked up"
        else:
            try:
                result = f"file {call(f'/projects/{project}/upload-file', token, *form(metadata, jar))['id']}"
            except (SystemExit, OSError) as error:
                left = [upload[0] for upload in uploads if upload[0] not in done]
                report(f"| {jar.name} | | failed |\n")
                report(f"Uploaded: {', '.join(done) or 'nothing'}. To go on, run this again with only: `{','.join(left)}`")
                sys.exit(str(error))
        done.append(name)
        report(f"| {jar.name} | {', '.join(mark[1] for mark in marks)} | {result} |")


if __name__ == "__main__":
    main()
