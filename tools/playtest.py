"""Plays the scripts in src/testmod with the finished jars, in real installed copies of the game. Run from the project root:

    ./gradlew release && python3 tools/playtest.py --build      builds the test mod too, then plays everything
    python3 tools/playtest.py --only 1.21.1-forge --script tests,drawing
    python3 tools/playtest.py --with sodium --script drawing,blocks
    python3 tools/playtest.py --with iris --script shaders
    python3 tools/playtest.py --mod open-parties-and-claims --mod forge-config-api-port --script claims

Needs portablemc, Xvfb and Java 17, 21 and 25. Everything is kept in build/playtest: the log and screenshots of each game are
in games/<target>/<script>. A target is a folder in versions/, or 1.20.1-neoforge for the Forge jar on NeoForge.
"""
import argparse
import concurrent.futures
import json
import os
import re
import shutil
import signal
import subprocess
import sys
import threading
import time
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "build/playtest"
SHARED = WORK / "minecraft"
NEOFORGE_1_20 = "1.20.1-neoforge"
NEOFORGE_1_20_LOADER = "1.20.1-47.1.106"
# How many checks each script has. Fewer means that some were skipped, even if none failed.
CHECKS = {"tests": 55, "blocks": 34, "mobs": 45, "blank": 23, "workshop": 44, "saving": 4, "drawing": 11, "host": 31, "guest": 35, "shaders": 16, "upgrade": 51, "speed": 2, "claims": 11}
MADE = 4
# Older versions have fewer mobs, and nothing older to be upgraded from.
FEWER = {"1.20.1": {"tests": 51, "mobs": 36, "upgrade": 50}, "1.21.1": {"tests": 53, "mobs": 39}, "26.1.2": {"mobs": 42}}
SCRIPTS = ["tests", "blocks", "mobs", "blank", "workshop", "saving", "drawing", "host"]
MINUTES = {"shaders": 25}
PACKS = {"complementary": "complementary-reimagined", "bsl": "bsl-shaders"}


def properties(path):
    return dict(line.split("=", 1) for line in path.read_text().splitlines() if "=" in line)


VERSION = properties(ROOT / "gradle.properties")["mod_version"]


def targets():
    names = sorted((path.name for path in (ROOT / "versions").iterdir() if (path / "gradle.properties").exists()),
                   key=lambda name: ([int(part) for part in name.split("-")[0].split(".")], name))
    names.insert(names.index("1.20.1-forge") + 1, NEOFORGE_1_20)
    return names


def built_for(target):
    """The target whose jar this one uses."""
    return "1.20.1-forge" if target == NEOFORGE_1_20 else target


def loader_version(target):
    minecraft, loader = target.split("-")
    if target == NEOFORGE_1_20:
        return f"neoforge::{NEOFORGE_1_20_LOADER}"
    has = properties(ROOT / "versions" / target / "gradle.properties")
    return {"fabric": lambda: f"fabric:{minecraft}:{has['loader_version']}", "forge": lambda: f"forge::{minecraft}-{has['forge_version']}",
            "neoforge": lambda: f"neoforge::{has['neoforge_version']}"}[loader]()


def java(target):
    minecraft = target.split("-")[0]
    number = 17 if minecraft == "1.20.1" else 21 if minecraft.startswith("1.") else 25
    for folder in sorted(Path("/usr/lib/jvm").glob(f"*{number}*")):
        if (folder / "bin/java").exists():
            return folder / "bin/java"
    sys.exit(f"There is no Java {number} in /usr/lib/jvm")


# ---- downloads ----

LOCK = threading.Lock()


def fetch(url, path=None):
    for attempt in range(5):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "mod-playtest"}), timeout=120) as answer:
                data = answer.read()
            if path is None:
                return data
            path.parent.mkdir(parents=True, exist_ok=True)
            path.with_suffix(".part").write_bytes(data)
            path.with_suffix(".part").rename(path)
            return path
        except OSError as error:
            if attempt == 4:
                raise
            print(f"{url}: {error}. Trying again.", flush=True)
            time.sleep(20 * (attempt + 1))


def modrinth(project, minecraft=None, loader=None, which="newest"):
    """The newest version of a mod for this target, the oldest that starts with something ("oldest:0.6"), or one by its number."""
    query = {}
    if minecraft:
        query["game_versions"] = json.dumps([minecraft])
    if loader:
        query["loaders"] = json.dumps([loader])
    with LOCK:
        cache = WORK / "downloads" / re.sub(r"\W+", "_", f"{project} {minecraft} {loader}.json")
        if not cache.exists() or time.time() - cache.stat().st_mtime > 6 * 3600:
            fetch(f"https://api.modrinth.com/v2/project/{project}/version?{urllib.parse.urlencode(query)}", cache)
        found = json.loads(cache.read_text())
        found.sort(key=lambda it: it["date_published"], reverse=True)
        releases = [it for it in found if it["version_type"] == "release"] or found
        if which.startswith("oldest"):
            wanted = which.partition(":")[2]
            releases = [it for it in releases if re.search(rf"(^|[-+]){re.escape(wanted)}", it["version_number"])][-1:]
        elif which != "newest":
            releases = [it for it in found if it["version_number"] == which or which in it["version_number"]]
        if not releases:
            sys.exit(f"Modrinth has no {project} {which} for {minecraft} on {loader}")
        file = next((it for it in releases[0]["files"] if it["primary"]), releases[0]["files"][0])
        path = WORK / "downloads" / file["filename"]
        return path if path.exists() else fetch(file["url"], path)


def fabric_api(target):
    version = properties(ROOT / "versions" / target / "gradle.properties")["fabric_api_version"]
    path = WORK / "downloads" / f"fabric-api-{version}.jar"
    with LOCK:
        quoted = urllib.parse.quote(version, safe="+")
        return path if path.exists() else fetch(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{quoted}/fabric-api-{quoted}.jar", path)


# ---- one game ----

def mod_jar(target, folder=None):
    minecraft, loader = built_for(target).split("-")
    jars = sorted((folder or ROOT / "build/release").glob(f"defaced-{loader}-{minecraft}-*.jar"))
    jars = [jar for jar in jars if "-tests" not in jar.name]
    if len(jars) != 1:
        sys.exit(f"Expected one jar for {target} in {folder or 'build/release'}, found {len(jars)}. Run ./gradlew release first.")
    return jars[0]


def test_jar(target, folder=None):
    built = built_for(target)
    minecraft, loader = built.split("-")
    remapped = "-remapped" if minecraft.startswith("1.") and loader == "fabric" or built == "1.20.1-forge" else ""
    jars = sorted((folder or ROOT / "versions" / built / "build/libs").glob(f"defaced-{loader}-{minecraft}-*-tests{remapped}.jar"))
    if not folder:
        jars = [jar for jar in jars if f"-{VERSION}-" in jar.name]
    if len(jars) != 1:
        sys.exit(f"Expected one test mod for {target}, found {len(jars)}. Run this with --build first.")
    return jars[0]


def build_test_mods(names):
    tasks = []
    for name in sorted({built_for(name) for name in names}):
        minecraft, loader = name.split("-")
        task = "remapTestmodJar" if minecraft.startswith("1.") and loader == "fabric" else "reobfTestmodJar" if name == "1.20.1-forge" else "testmodJar"
        tasks.append(f":{name}:{task}")
    subprocess.run(["./gradlew", *tasks], cwd=ROOT, check=True)
    subprocess.run(["./gradlew", "--stop"], cwd=ROOT, check=True)


def extra_mods(target, kind, which, iris):
    """Sodium or Iris, under whatever name this target knows them."""
    minecraft, loader = target.split("-")
    if minecraft == "1.20.1" and loader != "fabric":
        mods = [modrinth("embeddium", minecraft, "forge", which)]
        return mods + [modrinth("oculus", minecraft, "forge", iris)] if kind == "iris" else mods
    mods = [modrinth("sodium", minecraft, loader, which)]
    return mods + [modrinth("iris", minecraft, loader, iris)] if kind == "iris" else mods


def prepare(folder, target, mods, pack=None):
    (folder / "mods").mkdir(parents=True)
    for mod in mods:
        shutil.copy(mod, folder / "mods")
    if target.endswith("-fabric"):
        shutil.copy(fabric_api(target), folder / "mods")
    if pack:
        (folder / "shaderpacks").mkdir()
        (folder / "config").mkdir()
        shutil.copy(pack, folder / "shaderpacks")
        for name in ("iris", "oculus"):
            (folder / "config" / f"{name}.properties").write_text(f"enableShaders=true\nshaderPack={pack.name}\n")


def command(target, folder, script=None, name="Tester", more=()):
    options = ["-Xmx2500m", *([f"-Ddefaced.demo={script}"] if script else []), *more]
    return ["portablemc", "--main-dir", str(SHARED), "start", loader_version(target), "--mc-dir", str(folder), "--bin-dir", str(folder / "bin"),
            "--jvm", str(java(target)), f"--jvm-arg={','.join(options)}", "--resolution", "1280x720", "--username", name]


def environment(folder):
    runtime = folder / "runtime"
    runtime.mkdir(mode=0o700, exist_ok=True)
    return {**os.environ, "LIBGL_ALWAYS_SOFTWARE": "1", "SDL_VIDEO_FORCE_EGL": "1", "SDL_VIDEO_X11_FORCE_EGL": "1", "XDG_RUNTIME_DIR": str(runtime)}


INSTALLED = WORK / "installed"


def install(target):
    """The first start of a version downloads it, which can only be done one at a time."""
    mark = INSTALLED / re.sub(r"\W+", "_", loader_version(target))
    if mark.exists():
        return
    folder = WORK / "install"
    folder.mkdir(parents=True, exist_ok=True)
    for attempt in range(4):
        print(f"Installing {loader_version(target)}", flush=True)
        line = command(target, folder)
        line.insert(line.index("start") + 1, "--dry")
        done = subprocess.run(line, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, env=environment(folder))
        if done.returncode == 0:
            mark.parent.mkdir(exist_ok=True)
            mark.write_text("")
            return
        print("\n".join(re.split(r"[\r\n]+", done.stdout)[-15:]), flush=True)
        time.sleep(60)
    sys.exit(f"Couldn't install {loader_version(target)}")


DISPLAY = iter(range(120, 10000))


class Game:
    def __init__(self, target, script, folder, name="Tester", more=()):
        self.target, self.script, self.folder = target, script, folder
        self.log = folder / "output.log"
        with LOCK:
            display = next(DISPLAY)
        with open(self.log, "wb") as log:
            self.process = subprocess.Popen(["xvfb-run", "-a", "-n", str(display), "-s", "-screen 0 1600x900x24", *command(target, folder, script, name, more)],
                                            stdout=log, stderr=subprocess.STDOUT, env=environment(folder), start_new_session=True)

    def text(self):
        return self.log.read_text(errors="replace")

    def wait(self, until):
        ended = None
        while time.time() < until:
            if self.process.poll() is not None:
                return
            # Some versions hang on their way out, which isn't what this is testing.
            if ended is None and "[DEMO] finished with" in self.text():
                ended = time.time()
            if ended and time.time() - ended > 30:
                break
            time.sleep(1)
        self.stop()

    def stop(self):
        if self.process.poll() is None:
            os.killpg(self.process.pid, signal.SIGTERM)
            try:
                self.process.wait(10)
            except subprocess.TimeoutExpired:
                os.killpg(self.process.pid, signal.SIGKILL)
                self.process.wait()

    def problems(self, expected):
        text = self.text()
        passed = len(re.findall(r"\[DEMO\] PASS", text))
        problems = re.findall(r"\[DEMO\] (FAIL .*)", text)
        if "[DEMO] finished with 0 failures" not in text and not problems:
            problems.append("it never got to the end")
        if passed < expected:
            problems.append(f"only {passed} checks passed out of {expected}")
        return passed, problems


def shader_problem(text, pack):
    """Whether the log says that the shader pack was really used."""
    return None if re.search(rf"Using shaderpack: .*{re.escape(pack.name)}", text) and not re.search(r"Failed to create shader|Shaders are disabled", text) else "the shader pack wasn't in use"


# ---- everything there is to play ----

class Job:
    """One script, or two for a game with two players."""
    def __init__(self, target, script, label, mods=lambda target: [], pack=None, world=None, jar=None, tests=None, expected=None, more=()):
        self.target, self.script, self.label, self.mods, self.pack, self.world = target, script, label, mods, pack, world
        self.jar, self.tests, self.expected, self.more = jar, tests, expected, list(more)
        self.size = 2 if script == "host" else 1

    @property
    def folder(self):
        return WORK / "games" / self.target / self.label

    def play(self):
        shutil.rmtree(self.folder, ignore_errors=True)
        mods = [self.jar or mod_jar(self.target), self.tests or test_jar(self.target), *self.mods(self.target)]
        pack = self.pack() if self.pack else None
        counts = {**CHECKS, **FEWER.get(self.target.split("-")[0], {})}
        until = time.time() + 60 * MINUTES.get(self.script, 8)
        if self.script == "host":
            signals = f"-Ddefaced.signals={self.folder / 'signals'}"
            (self.folder / "signals").mkdir(parents=True)
            games = []
            for name, script in (("Host", "host"), ("Guest", "guest")):
                folder = self.folder / script
                prepare(folder, self.target, mods)
                games.append(Game(self.target, script, folder, name, [signals]))
        else:
            prepare(self.folder, self.target, mods, pack)
            if self.world:
                shutil.copytree(self.world, self.folder / "saves/defaced-upgrade")
            games = [Game(self.target, self.script, self.folder, more=self.more)]
        try:
            for game in games:
                game.wait(until)
        finally:
            for game in games:
                game.stop()
        passed, problems = 0, []
        for game in games:
            more, wrong = game.problems(self.expected or counts[game.script])
            passed += more
            problems += [f"{game.script}: {problem}" if len(games) > 1 else problem for problem in wrong]
            if pack and shader_problem(game.text(), pack):
                problems.append(shader_problem(game.text(), pack))
        return passed, problems


def upgrades(names, last_release):
    """Chains of worlds that move from one version to the next. Each is a list of jobs that have to be played in order."""
    minecrafts = sorted({name.split("-")[0] for name in names}, key=lambda it: [int(part) for part in it.split(".")])
    chains = []

    def then(chain, target, label):
        world = chain[-1].folder / "saves/defaced-upgrade"
        chain.append(Job(target, "upgrade", label, world=world))

    for loader in ("fabric", "forge", "neoforge"):
        along = [f"{minecraft}-{loader}" for minecraft in minecrafts if f"{minecraft}-{loader}" in names]
        if len(along) > 1:
            chain = [Job(along[0], "upgrade", "upgrade-made", expected=MADE)]
            for target in along:
                then(chain, target, "upgrade")
            chains.append(chain)
        if len(along) > 2:
            chain = [Job(along[0], "upgrade", "upgrade-straight-made", expected=MADE)]
            then(chain, along[-1], "upgrade-straight")
            chains.append(chain)
        elif len(along) == 1:
            chain = [Job(along[0], "upgrade", "upgrade-made", expected=MADE)]
            then(chain, along[0], "upgrade")
            chains.append(chain)
    if last_release:
        for target in names:
            try:
                jar, tests = mod_jar(target, last_release), test_jar(target, last_release)
            except SystemExit:
                print(f"{target} wasn't in the last release", flush=True)
                continue
            chain = [Job(target, "upgrade", "upgrade-release-made", jar=jar, tests=tests, expected=MADE)]
            then(chain, target, "upgrade-release")
            newest = f"{minecrafts[-1]}-{target.split('-')[1]}"
            if newest != target and newest in names:
                then(chain, newest, f"upgrade-release-from-{target}")
            chains.append(chain)
    return chains


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--only", help="targets, separated by commas")
    options.add_argument("--script", help=f"scripts, separated by commas: {', '.join(SCRIPTS)} (with guest), upgrade, shaders, speed, claims")
    options.add_argument("--with", dest="extra", choices=["sodium", "iris"], help="also install Sodium or Embeddium, and Iris or Oculus")
    options.add_argument("--sodium", default="newest", help="newest, oldest:<start of its number>, or its number")
    options.add_argument("--iris", default="newest", help="the same for Iris")
    options.add_argument("--pack", choices=list(PACKS), default="complementary", help="the shader pack for the script shaders")
    options.add_argument("--mod", action="append", default=[], help="a jar, or a name on Modrinth, of another mod to play along")
    options.add_argument("--last-release", type=Path, help="a folder with the jars and test mods of the last release, to upgrade worlds from")
    options.add_argument("--property", action="append", default=[], help="a system property for the game, such as defaced.only=ice")
    options.add_argument("--label", default="", help="added to the names of the folders, to keep the results of different runs apart")
    options.add_argument("--games", type=int, default=3, help="how many may run at the same time")
    options.add_argument("--build", action="store_true", help="build the test mod first")
    options = options.parse_args()

    names = options.only.split(",") if options.only else targets()
    unknown = set(names) - set(targets())
    if unknown:
        sys.exit(f"No such target: {', '.join(unknown)}. There are: {', '.join(targets())}")
    if options.extra:
        names = [name for name in names if name.startswith("1.20.1") or not name.endswith("-forge")]
    scripts = options.script.split(",") if options.script else [*SCRIPTS, "upgrade"]
    scripts = ["host" if script == "guest" else script for script in scripts]
    if options.build:
        build_test_mods(names)
    for name in names:
        install(name)

    def mods(target):
        minecraft, loader = target.split("-")
        found = extra_mods(target, options.extra, options.sodium, options.iris) if options.extra else []
        for mod in options.mod:
            found.append(Path(mod) if mod.endswith(".jar") else modrinth(mod, minecraft, "forge" if target == NEOFORGE_1_20 else loader))
        return found

    label = f"-{options.label}" if options.label else f"-{options.extra}" if options.extra else ""
    pack = (lambda: modrinth(PACKS[options.pack])) if "shaders" in scripts else None
    if pack:
        label += f"-{options.pack}"
        pack()
    chains = [[Job(name, script, script + label, mods, pack if script == "shaders" else None, more=[f"-D{it}" for it in options.property])]
              for script in scripts if script != "upgrade" for name in names]
    if "upgrade" in scripts:
        chains += upgrades(names, options.last_release)
    # Two players take the place of two games, and there is only one port for them.
    chains.sort(key=lambda chain: -chain[0].size * 100 - len(chain))

    results, room, free, pairs = [], threading.Condition(), [options.games], [sum(job.size == 2 for chain in chains for job in chain)]
    pair, pair_playing = threading.Lock(), [False]

    def play(chain):
        for job in chain:
            if job.size == 2:
                pair.acquire()
            with room:
                # Leaves room for two players for as long as there are any to come.
                room.wait_for(lambda: free[0] >= job.size + (2 if job.size == 1 and pairs[0] and options.games > 2 and not pair_playing[0] else 0))
                free[0] -= job.size
                pair_playing[0] |= job.size == 2
            try:
                started = time.time()
                passed, problems = job.play()
            except Exception as error:
                passed, problems = 0, [f"{type(error).__name__}: {error}"]
            finally:
                with room:
                    free[0] += job.size
                    if job.size == 2:
                        pairs[0] -= 1
                        pair_playing[0] = False
                    room.notify_all()
                if job.size == 2:
                    pair.release()
            results.append((job, problems))
            print(f"{'FAIL' if problems else 'ok  '} {job.target:16} {job.label:32} {passed:3} checks, {time.time() - started:4.0f} s", flush=True)
            for problem in problems:
                print(f"       {problem}", flush=True)
            if problems and job.script == "upgrade":
                break

    with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, len(chains))) as pool:
        for future in [pool.submit(play, chain) for chain in chains]:
            future.result()
    failed = [f"{job.target} {job.label}" for job, problems in results if problems]
    print(f"\n{len(results) - len(failed)} of {len(results)} passed." + (f" Failed: {', '.join(failed)}" if failed else ""))
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
