#!/usr/bin/env python3
"""Boots a real 1.20.1 Forge or NeoForge server with the built mod and a set of CurseForge files, and uses the dungeon.

usage: boot_server.py <forge|neoforge>:<loader version> <mod jar> [<curseforge file id>/<file name> ...]

Passes when the server starts, the landing area and an extraction zone generate, a manual reset
archives the dimension on the next start, nothing crashes on the way, and the world still opens
after Dungeon World is removed.
EXTRA_BIOMES (comma separated ids or #tags) goes into the extraBiomes config list.
PORT moves the server to another port (default 25565), so several can run side by side.
"""
import os
import pathlib
import re
import shutil
import socket
import struct
import subprocess
import sys
import time
import urllib.parse
import urllib.request

PORT = int(os.environ.get("PORT", "25565"))
RCON_PORT, RCON_PASSWORD = PORT + 10, "ci"
INSTALLERS = {
    "forge": "https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-{0}/forge-1.20.1-{0}-installer.jar",
    "neoforge": "https://maven.neoforged.net/releases/net/neoforged/forge/1.20.1-{0}/forge-1.20.1-{0}-installer.jar",
}
FATAL = re.compile(r"Preparing crash report|Failed to start the minecraft server|Feature order cycle|Mixin apply .*failed|Mod loading has failed|Encountered an unexpected exception|requires .* or above|Missing or unsupported")
BROKEN = re.compile(r"^.*(?:ERROR|WARN|Couldn't|Failed|Exception).*dungeonworld.*$", re.M)
HARMLESS = re.compile(r"extra biome|Dungeon World:|is not correct. Correcting|moved too quickly")


def download(url, target):
    if not target.exists():
        request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
        with urllib.request.urlopen(request, timeout=120) as response, open(target, "wb") as out:
            shutil.copyfileobj(response, out)
    return target


def rcon(command):
    with socket.create_connection(("127.0.0.1", RCON_PORT), timeout=120) as s:
        def exchange(kind, body):
            data = struct.pack("<ii", 1, kind) + body.encode() + b"\0\0"
            s.sendall(struct.pack("<i", len(data)) + data)
            size = struct.unpack("<i", read(4))[0]
            return read(size)[8:-2].decode(errors="replace")

        def read(n):
            data = b""
            while len(data) < n:
                chunk = s.recv(n - len(data))
                if not chunk:
                    raise EOFError
                data += chunk
            return data

        exchange(3, RCON_PASSWORD)
        return exchange(2, command)


class Server:
    def __init__(self, folder):
        self.folder, self.log = folder, folder / "ci.log"
        self.process = subprocess.Popen(["bash", "run.sh", "nogui"], cwd=folder, stdin=subprocess.PIPE, stdout=open(self.log, "w"), stderr=subprocess.STDOUT, text=True)

    def text(self):
        return self.log.read_text(errors="replace")

    def wait_for(self, pattern, seconds, poke=None):
        end = time.time() + seconds
        while time.time() < end:
            text = self.text()
            fatal = FATAL.search(text)
            if fatal or self.process.poll() is not None:
                self.fail(f"server died: {fatal.group(0) if fatal else 'exited'}")
            if re.search(pattern, text):
                return
            if poke:
                self.command(poke)
            time.sleep(3)
        self.fail(f"timed out waiting for: {pattern}")

    def command(self, line):
        self.process.stdin.write(line + "\n")
        self.process.stdin.flush()

    def stop(self):
        self.command("stop")
        if self.process.wait(timeout=180) != 0:
            self.fail("server did not stop cleanly")

    def fail(self, why):
        self.process.kill()
        print("\n".join(self.text().splitlines()[-150:]))
        sys.exit(f"FAILED: {why}")


def main():
    (loader, version), jar, files = sys.argv[1].split(":"), pathlib.Path(sys.argv[2]).resolve(), sys.argv[3:]
    folder = pathlib.Path(os.environ.get("SERVER_DIR", "ci-server")).resolve()
    (folder / "mods").mkdir(parents=True, exist_ok=True)
    if not (folder / "run.sh").exists():
        installer = download(INSTALLERS[loader].format(version), folder / "installer.jar")
        subprocess.run(["java", "-jar", str(installer), "--installServer"], cwd=folder, check=True, stdout=subprocess.DEVNULL)
    shutil.copy(jar, folder / "mods")
    for entry in files:
        file_id, name = entry.split("/", 1)
        number = int(file_id)
        download(f"https://edge.forgecdn.net/files/{number // 1000}/{number % 1000}/{urllib.parse.quote(name)}", folder / "mods" / name)
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "user_jvm_args.txt").write_text("-Xmx4G\n")
    (folder / "server.properties").write_text("online-mode=false\nmax-tick-time=60000\nlevel-seed=12345\nview-distance=6\n" f"server-port={PORT}\nenable-rcon=true\nrcon.port={RCON_PORT}\nrcon.password={RCON_PASSWORD}\n")
    extra = [e for e in os.environ.get("EXTRA_BIOMES", "").split(",") if e]
    if extra:
        (folder / "config").mkdir(exist_ok=True)
        (folder / "config/dungeonworld-common.toml").write_text("[biomes]\nextraBiomes = [%s]\nextraBiomeChance = 100\n" % ", ".join(f'"{e}"' for e in extra))

    server = Server(folder)
    server.wait_for(r"Done \(", 400)
    server.wait_for(r"landing platform rebuilt", 300, poke="dungeonworld repair")
    server.command("dungeonworld nearest 256")
    server.wait_for(r"Nearest extraction zone", 120)
    x, _, z = re.search(r"Nearest extraction zone: \[(-?\d+) (-?\d+) (-?\d+)\]", server.text()).groups()
    server.command(f"execute in dungeonworld:dungeon run forceload add {int(x) - 48} {int(z) - 48} {int(x) + 48} {int(z) + 48}")
    end = time.time() + 300
    while "passed" not in rcon(f"execute in dungeonworld:dungeon if loaded {x} 100 {z}"):
        if time.time() > end:
            server.fail("the extraction zone never generated")
        server.wait_for(r"Done \(", 5)
        time.sleep(2)
    server.command("dungeonworld reset now")
    server.wait_for(r"Dungeon reset scheduled", 30)
    server.stop()
    broken = [line for line in BROKEN.findall(server.text()) if not HARMLESS.search(line)]
    if broken:
        sys.exit("FAILED: the log blames Dungeon World:\n" + "\n".join(broken[:20]))
    skipped = [line for line in server.text().splitlines() if "Dungeon World:" in line]
    print("\n".join(skipped))

    server = Server(folder)
    server.wait_for(r"Dungeon reset completed", 400)
    server.wait_for(r"Done \(", 400)
    server.stop()
    if not any((folder / "world/dungeon-world-backups").iterdir()):
        sys.exit("FAILED: the reset kept no backup")

    (folder / "mods" / jar.name).unlink()
    server = Server(folder)
    server.wait_for(r"Done \(", 400)
    server.stop()
    print("PASSED")


main()
