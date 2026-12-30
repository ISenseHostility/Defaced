"""Puts the finished jars on real dedicated servers, and has a real game join and play on them. Run from the project root:

    ./gradlew release && python3 tools/servertest.py --accept-eula --build
    python3 tools/servertest.py --accept-eula --only 26.1.2-neoforge

With --accept-eula you agree to Minecraft's EULA (https://aka.ms/MinecraftEULA) for these servers. The player is VisitorDemo in
src/testmod, and on the newest patch of each version CompanyDemo joins in. The server only has the finished jar, plus Fabric API
on Fabric. Everything is kept in build/servertest, and the games themselves are installed by playtest.py.
"""
import argparse
import concurrent.futures
import json
import re
import shutil
import signal
import socket
import struct
import subprocess
import sys
import threading
import time
import xml.etree.ElementTree as xml
import zlib
from collections import Counter
from pathlib import Path

sys.dont_write_bytecode = True
import playtest  # noqa: E402
from playtest import NEOFORGE_1_20, ROOT, built_for, fetch, java, mod_jar, prepare, targets  # noqa: E402

WORK = ROOT / "build/servertest"
CHECKS = {"visitor": 42, "company": 7}
FABRIC, FORGE, NEOFORGE = "https://maven.fabricmc.net/net/fabricmc", "https://maven.minecraftforge.net/net/minecraftforge/forge", "https://maven.neoforged.net/releases/net/neoforged"


def newest(target):
    """The newest loader there is for this target."""
    minecraft, loader = target.split("-")
    if loader == "fabric":
        return next(it["loader"]["version"] for it in json.loads(fetch(f"https://meta.fabricmc.net/v2/versions/loader/{minecraft}")) if it["loader"]["stable"])
    if loader == "forge":
        promos = json.loads(fetch("https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json"))["promos"]
        return f"{minecraft}-{promos[f'{minecraft}-latest']}"
    name = "forge" if target == NEOFORGE_1_20 else "neoforge"
    versions = json.loads(fetch(f"https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/{name}"))["versions"]
    start = "1.20.1-" if target == NEOFORGE_1_20 else minecraft.removeprefix("1.") + "."
    return max((it for it in versions if it.startswith(start)), key=lambda it: [int(part) for part in re.findall(r"\d+", it)])


def install(target):
    """Makes a server in the way that its loader's own website says. Returns its folder, which is only used as an example to copy."""
    minecraft, loader = target.split("-")
    version = newest(target)
    folder = WORK / "installed" / f"{target}-{version}"
    if (folder / "done").exists():
        return folder, version
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir(parents=True)
    if loader == "fabric":
        installer = xml.fromstring(fetch(f"{FABRIC}/fabric-installer/maven-metadata.xml")).findtext("versioning/release")
        url, options = f"{FABRIC}/fabric-installer/{installer}/fabric-installer-{installer}.jar", ["server", "-mcversion", minecraft, "-loader", version, "-downloadMinecraft"]
    elif loader == "forge":
        url, options = f"{FORGE}/{version}/forge-{version}-installer.jar", ["--installServer"]
    else:
        name = "forge" if target == NEOFORGE_1_20 else "neoforge"
        url, options = f"{NEOFORGE}/{name}/{version}/{name}-{version}-installer.jar", ["--installServer"]
    jar = fetch(url, WORK / "downloads" / url.rsplit("/", 1)[1])
    for attempt in range(4):
        done = subprocess.run([str(java(target)), "-jar", str(jar), *options], cwd=folder, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        if done.returncode == 0:
            (folder / "done").write_text("")
            return folder, version
        print(f"Installing {target} {version} failed:\n{done.stdout[-1500:]}", flush=True)
        time.sleep(60)
    sys.exit(f"Couldn't install a server for {target}")


class Rcon:
    """The way in for commands from outside. NeoForge doesn't listen to the console on newer versions."""
    def __init__(self, port):
        self.socket = socket.create_connection(("127.0.0.1", port), timeout=60)
        self.number = 1
        self.send(3, "test")
        if self.receive()[0] == -1:
            raise OSError("wrong password")

    def send(self, kind, text):
        data = struct.pack("<ii", self.number, kind) + text.encode() + b"\0\0"
        self.socket.sendall(struct.pack("<i", len(data)) + data)

    def read(self, count):
        data = b""
        while len(data) < count:
            more = self.socket.recv(count - len(data))
            if not more:
                raise OSError("the server hung up")
            data += more
        return data

    def receive(self):
        data = self.read(struct.unpack("<i", self.read(4))[0])
        return struct.unpack("<i", data[:4])[0], data[8:-2].decode(errors="replace")

    def run(self, command):
        self.number += 1
        self.send(2, command)
        # Long answers come in pieces of this many characters. Older versions hang up when they are asked for two things at
        # once, and newer ones say nothing at all about a command that changed nothing.
        answer, piece = "", None
        self.socket.settimeout(15)
        while piece is None or len(piece) >= 4096:
            try:
                number, text = self.receive()
            except TimeoutError:
                return answer
            if number == self.number:
                piece = text
                answer += piece
        return answer


class Server:
    def __init__(self, target, port):
        self.target, self.port = target, port
        self.folder = WORK / "servers" / target
        self.process = self.rcon = None
        self.logs = []

    def make(self):
        shutil.rmtree(self.folder, ignore_errors=True)
        installed, self.version = install(self.target)
        shutil.copytree(installed, self.folder)
        minecraft, loader = self.target.split("-")
        (self.folder / "mods").mkdir(exist_ok=True)
        shutil.copy(mod_jar(self.target), self.folder / "mods")
        if loader == "fabric":
            shutil.copy(playtest.modrinth("fabric-api", minecraft, "fabric"), self.folder / "mods")
        (self.folder / "eula.txt").write_text("eula=true\n")
        (self.folder / "server.properties").write_text("\n".join([
            "online-mode=false", "enforce-secure-profile=false", "spawn-protection=0", "white-list=false", "pause-when-empty-seconds=-1", f"server-port={self.port}", "level-seed=1",
            "enable-rcon=true", "rcon.password=test", f"rcon.port={self.port + 100}", "view-distance=6", "simulation-distance=6", "difficulty=normal", "gamemode=survival",
            "broadcast-rcon-to-ops=false", "max-tick-time=-1", "sync-chunk-writes=false"]) + "\n")

    def start(self):
        options = ["-Xmx2g"]
        if self.target.endswith("-fabric"):
            options += ["-jar", "fabric-server-launch.jar"]
        elif found := next(iter(self.folder.glob("libraries/net/*/*/*/unix_args.txt")), None):
            options += [f"@{found.relative_to(self.folder)}"]
        else:
            options += ["-jar", next(self.folder.glob("*forge*shim*.jar")).name]
        log = self.folder / f"output-{len(self.logs) + 1}.log"
        self.logs.append(log)
        with open(log, "wb") as output:
            self.process = subprocess.Popen([str(java(self.target)), *options, "nogui"], cwd=self.folder, stdin=subprocess.PIPE, stdout=output, stderr=subprocess.STDOUT, start_new_session=True)
        until = time.time() + 400
        while time.time() < until and self.process.poll() is None:
            if re.search(r"Done \([\d.,]+s\)!", log.read_text(errors="replace")):
                self.rcon = Rcon(self.port + 100)
                return
            time.sleep(1)
        self.kill()
        raise RuntimeError("the server didn't start, see " + str(log))

    def stop(self):
        self.rcon.send(2, "stop")
        try:
            self.process.wait(120)
        except subprocess.TimeoutExpired:
            self.kill()
            raise RuntimeError("the server didn't stop")
        self.rcon = None

    def kill(self):
        if self.process and self.process.poll() is None:
            self.process.kill()
            self.process.wait()

    def complaints(self):
        """Errors and warnings in the log that have to do with this mod, along with anything below them."""
        found = []
        for log in self.logs:
            for entry in re.split(r"\n(?=\[)", log.read_text(errors="replace")):
                if re.search(r"/(WARN|ERROR|FATAL)\]|\b(WARN|ERROR|FATAL)\b", entry.split("\n", 1)[0]) and "defaced" in entry.replace(str(ROOT), "").lower():
                    found.append(entry[:400])
        return found

    def saved(self):
        """How many chunks on disk have faces in them."""
        count = 0
        for region in self.folder.glob("world/**/region/*.mca"):
            data = region.read_bytes()
            for i in range(1024):
                at = int.from_bytes(data[i * 4:i * 4 + 3], "big") * 4096 if len(data) >= 8192 else 0
                if at:
                    length = int.from_bytes(data[at:at + 4], "big")
                    if data[at + 4] == 2:
                        count += b"defaced:faces" in zlib.decompress(data[at + 5:at + 4 + length])
        return count


def night(server):
    """Waits for The Blank to turn up. Clears away everything else, which makes room for new mobs."""
    started, others = time.time(), Counter()
    while time.time() - started < 420:
        if "Test passed" in server.rcon.run("execute if entity @e[type=defaced:the_blank]"):
            return f"one came after {time.time() - started:.0f} s, and {sum(others.values())} other mobs"
        for kind in ("zombie", "skeleton", "spider", "creeper", "enderman", "bat", "squid", "cow", "item"):
            count = re.search(r"Count: (\d+)|Test passed", server.rcon.run(f"execute if entity @e[type=minecraft:{kind},tag=!peeled]"))
            others[kind] += int(count[1] or 1) if count else 0
        server.rcon.run("kill @e[type=!minecraft:player,type=!defaced:the_blank,tag=!peeled]")
        time.sleep(3)
    return f"none came, but these did: {dict(others)}"


def answer(server, question):
    if question == "restart":
        server.stop()
        server.start()
        return "started again"
    if question == "wait for a blank":
        return night(server)
    if question.startswith("until "):
        _, pattern, command = question.split(" ", 2)
        until, said = time.time() + 30, ""
        while time.time() < until:
            said = server.rcon.run(command)
            if re.search(pattern.replace("_", " "), said):
                break
            time.sleep(0.5)
        return said
    return server.rcon.run(question)


def play(target, port, company):
    minecraft, loader = target.split("-")
    server = Server(target, port)
    games, problems, passed = [], [], 0
    folder = WORK / "games" / target
    shutil.rmtree(folder, ignore_errors=True)
    signals = folder / "signals"
    signals.mkdir(parents=True)

    def join(script, name):
        prepare(folder / script, target, [mod_jar(target), playtest.test_jar(target)])
        more = [f"-Ddefaced.signals={signals}", f"-Ddefaced.server=localhost:{port}", f"-Ddefaced.company={'true' if company else 'false'}"]
        games.append(playtest.Game(target, script, folder / script, name, more))

    try:
        server.make()
        server.start()
        join("visitor", "Visitor")
        until = time.time() + 60 * 20
        while time.time() < until and games[0].process.poll() is None and "[DEMO] finished with" not in games[0].text():
            if company and len(games) == 1 and (signals / "ready for company").exists():
                join("company", "Company")
            for question in sorted(signals.glob("*.ask")):
                said = answer(server, question.read_text())
                question.unlink()
                part = question.with_suffix(".half")
                part.write_text(said)
                part.rename(question.with_suffix(".answer"))
            time.sleep(0.05)
        for game in games:
            game.wait(time.time() + 40)
        server.stop()
        if not server.saved():
            problems.append("there are no faces in the saved world")
    except Exception as error:
        problems.append(f"{type(error).__name__}: {error}")
        if server.process and server.process.poll() is None:
            # Has it write down what all of its threads are doing, in case it is stuck.
            server.process.send_signal(signal.SIGQUIT)
            time.sleep(3)
    finally:
        for game in games:
            game.stop()
        server.kill()
    if company and len(games) < 2:
        problems.append("the second player never joined")
    for game in games:
        count, wrong = game.problems(CHECKS[game.script] + (2 if company and game.script == "visitor" else 0))
        passed += count
        problems += [f"{game.script}: {problem}" for problem in wrong]
    problems += [f"in the server's log: {it}" for it in server.complaints()]
    return passed, problems, getattr(server, "version", "?")


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--accept-eula", action="store_true", help="agree to Minecraft's EULA for these servers")
    options.add_argument("--only", help="targets, separated by commas")
    options.add_argument("--games", type=int, default=3, help="how many games and servers may run at the same time")
    options.add_argument("--build", action="store_true", help="build the test mod first")
    options = options.parse_args()
    if not options.accept_eula:
        sys.exit("Minecraft servers only run if you agree to https://aka.ms/MinecraftEULA. If you do, add --accept-eula.")
    names = options.only.split(",") if options.only else targets()
    unknown = set(names) - set(targets())
    if unknown:
        sys.exit(f"No such target: {', '.join(unknown)}. There are: {', '.join(targets())}")
    if options.build:
        playtest.build_test_mods(names)
    for name in names:
        playtest.install(name)
        install(name)
    newest_minecraft = targets()[-1].split("-")[0]
    # A server and two games at once take all there is, so those go one at a time.
    with_company = [name for name in names if name.split("-")[0] in ("1.20.1", "1.21.1", newest_minecraft)]
    room, free, failed = threading.Condition(), [max(options.games, 3)], []

    def run(index, name):
        size = 3 if name in with_company else 2
        with room:
            room.wait_for(lambda: free[0] >= size)
            free[0] -= size
        started = time.time()
        try:
            passed, problems, version = play(name, 25610 + index, name in with_company)
        finally:
            with room:
                free[0] += size
                room.notify_all()
        print(f"{'FAIL' if problems else 'ok  '} {name:16} on {version:20} {passed:3} checks, {time.time() - started:4.0f} s", flush=True)
        for problem in problems:
            print(f"       {problem}", flush=True)
        if problems:
            failed.append(name)

    with concurrent.futures.ThreadPoolExecutor(max_workers=len(names)) as pool:
        for future in [pool.submit(run, index, name) for index, name in enumerate(names)]:
            future.result()
    print(f"\n{len(names) - len(failed)} of {len(names)} passed." + (f" Failed: {', '.join(failed)}" if failed else ""))
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
