"""Validate every release, then stage exactly one JAR per distinct build."""
import argparse
import hashlib
import json
import re
import shutil
import tempfile
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PORTS = ROOT / "versions"
ICON = "pocket-stack.png"
TAG = json.loads((PORTS / "26.3/port/resources/fabric.mod.json").read_bytes())["version"]
REPO = "https://github.com/dariellp/pocket-stack"
HOME = "https://www.curseforge.com/minecraft/mc-mods/pocket-stack"
MODRINTH = "https://modrinth.com/mod/pocket-stack"
MANIFEST = {
    "fabric": "fabric.mod.json",
    "forge": "META-INF/mods.toml",
    "neoforge": "META-INF/neoforge.mods.toml"
}
CONFIG = "pocketstack.mixins.json"
DEEP_FREEZE = ("26.4", "26.4.1")


def source_dir(game, port):
    return PORTS / ("26.4" if game in DEEP_FREEZE else game) / port


def release_tag(game):
    if game in DEEP_FREEZE:
        return json.loads((source_dir(game, "port") / "resources/fabric.mod.json").read_bytes())["version"]
    return TAG


def targets():
    for loader in MANIFEST:
        yield "26.3", loader, "port"
        yield "1.21.11", loader, "v12111" if loader == "fabric" else "fml"
        yield "1.21.1", loader, loader
        if loader != "neoforge":  # Same Forge file for NeoForge 47.1
            yield "1.20.1", loader, "v120" if loader == "fabric" else "forge120"


def source_jar(game, loader, port):
    src = source_dir(game, port)
    dest = src / "build"
    if port == "port":
        dest = src
    if port == "fml":
        dest = ROOT / "work/newloaders/build"
    jar = dest / f"pocket-stack-{release_tag(game)}-{loader}-{game}.jar"
    built = jar.stat().st_mtime_ns
    inputs = [src / "src", src / "resources", src / loader]
    if loader == "fabric":
        inputs.append(PORTS / "modmenu")
    for folder in inputs:
        for item in folder.rglob("*"):
            if item.is_file() and item.stat().st_mtime_ns > built:
                raise ValueError(f"Rebuild {jar.name}, newer input {item.name}")
    return jar


def check(path, game, loader, icon=True):
    def require(ok, label):
        if not ok:
            raise ValueError(f"{path.name}: {label}")

    with zipfile.ZipFile(path) as jar:
        names = set(jar.namelist())
        require(len(names) == len(jar.infolist()) and jar.testzip() is None, "duplicate or corrupt entries")
        require(names.intersection(MANIFEST.values()) == {MANIFEST[loader]}, "wrong loader metadata")
        require(not any(re.search(r'fixture|Smoke|^pocket/(?:GuestCase|GuestDelay|SurvivalCase|CreativeCase)|^net/|\.jar$|\.java$|^test/', n, re.I) for n in names),
                "fixture, source or bundled dependency found")
        classes = {n for n in names if n.endswith(".class")}
        require(not any(n.startswith("com/terraformersmc/") for n in classes), "Mod Menu API bundled")
        require(("pocket/PocketMenu.class" in classes) == (loader == "fabric"), "Mod Menu adapter")
        required = {"Pocket", "Prefs", "Deposit", "Remote", "Actions", "Exclusions", "OptionsPage"}
        require(all(f"pocket/{name}.class" in classes for name in required), "missing gameplay classes")
        java = 17 if game == "1.20.1" else 25 if game.startswith("26.") and loader != "forge" else 21
        for name in classes:
            head = jar.read(name)[:8]
            require(name.startswith("pocket/") and head[:4] == b"\xca\xfe\xba\xbe" and
                    int.from_bytes(head[6:], "big") == java + 44, f"unexpected Java class {name}")
        mix = json.loads(jar.read(CONFIG))
        require(mix["required"] and mix["package"] == "pocket.mixin" and
                mix["compatibilityLevel"] == f"JAVA_{java}", "mixin runtime")
        require({"Clicks", "CreativeInput", "InventoryInput", "PlayerDrop"} <= set(mix["client"]),
                "missing interaction hooks")
        require(all(f"pocket/mixin/{k}.class" in classes for k in mix["client"]), "missing mixin class")
        lang = json.loads(jar.read("assets/pocketstack/lang/en_us.json"))
        require(lang["key.pocketstack.stack"] and lang["key.pocketstack.options"], "key labels")
        raw = jar.read(MANIFEST[loader])
        if game in DEEP_FREEZE:
            require(not re.search(rb"@[A-Z]+@", raw), "unresolved metadata token")
        if loader == "fabric":
            meta = json.loads(raw)
            require(meta["id"] == "pocketstack" and meta["name"] == "Pocket Stack" and
                    meta["environment"] == "client" and meta["depends"]["minecraft"] == game,
                    "Fabric identity or compatibility")
            require(meta["entrypoints"]["modmenu"] == ["pocket.PocketMenu"], "Mod Menu entry point")
            require("modmenu" not in meta["depends"], "Mod Menu must remain optional")
            require(meta["mixins"] == [CONFIG] and "Keys" in mix["client"], "Fabric entry point")
            contact = meta["contact"]
            require(contact["homepage"] == HOME and contact["issues"] == REPO + "/issues" and
                    contact["sources"] == REPO and "dariellp" in meta["authors"], "Fabric links or author")
            key = "pocketstack.link.modrinth"
            require(meta["custom"]["modmenu"]["links"][key] == MODRINTH and lang[key] == "Modrinth",
                    "Mod Menu link")
            license_name = meta["license"]
            art = meta.get("icon")
        else:
            doc = tomllib.loads(raw.decode("utf-8"))
            (meta,) = doc["mods"]
            require(meta["modId"] == "pocketstack" and meta["displayName"] == "Pocket Stack" and
                    "pocket/PocketStackMod.class" in classes, "FML identity or entry point")
            deps = {d["modId"]: d for d in doc["dependencies"]["pocketstack"]}
            require(loader in deps and deps["minecraft"]["versionRange"] == f"[{game}]" and
                    all(d["side"] == "CLIENT" for d in deps.values()), "FML compatibility")
            if game in DEEP_FREEZE:
                if loader == "forge":
                    expected_range = "[67,68)" if game == "26.4" else "[68,69)"
                    require(doc["loaderVersion"] == expected_range, "Forge loader major")
                    pack = json.loads(jar.read("pack.mcmeta"))["pack"]
                    require(pack["min_format"] == pack["max_format"] == [104, 0], "resource pack format")
                else:
                    series = "26.4.0" if game == "26.4" else "26.4.1"
                    expected_range = f"[{series}-beta,26.5)"
                require(deps[loader]["versionRange"] == expected_range, "loader dependency")
            require(meta["authors"] == "dariellp" and meta["displayURL"] == HOME and
                    meta["modUrl"] == MODRINTH and doc["issueTrackerURL"] == REPO + "/issues", "FML links")
            if loader == "forge":
                require(b"MixinConfigs: pocketstack.mixins.json" in jar.read("META-INF/MANIFEST.MF"), "Forge mixins")
            else:
                require(doc["mixins"] == [{"config": CONFIG}], "NeoForge mixins")
            license_name = doc["license"]
            art = meta.get("logoFile")
        require(license_name == "All Rights Reserved" and meta["version"] == release_tag(game), "license or version")
        require(all(s in meta["description"] for s in ("Press K", "Alt", "F8", "normal reach")), "instructions")
        require(art == (ICON if icon else None) and (ICON in names) == icon, "icon declaration")
        if icon:
            data = jar.read(ICON)
            require(data == (ROOT / "publishing" / ICON).read_bytes() and
                    data.startswith(b"\x89PNG\r\n\x1a\n") and data[16:20] == data[20:24], "icon data")


def strip_icon(src, dest, loader):
    # Only touch a new distribution copy. The build and local test JARs keep their icon.
    with zipfile.ZipFile(src) as before, zipfile.ZipFile(dest, "w") as after:
        for item in before.infolist():
            if item.filename == ICON:
                continue
            data = before.read(item)
            if item.filename == MANIFEST[loader]:
                if loader == "fabric":
                    meta = json.loads(data)
                    del meta["icon"]
                    data = json.dumps(meta, indent=2).encode()
                else:
                    data = re.sub(rb'(?m)^logo(?:Blur|File)=.*\n', b'', data)
            after.writestr(item, data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--no-icon", action="store_true")
    parser.add_argument("--deep-freeze", action="store_true", help="Stage only the six 26.4 and 26.4.1 builds")
    args = parser.parse_args()
    out = ROOT / "outputs"
    builds = list(targets())
    expected = 11
    if args.deep_freeze:
        builds = [(game, loader, "port") for game in DEEP_FREEZE for loader in MANIFEST]
        expected = 6
        out /= "deep-freeze"
    if args.no_icon:
        out /= "no-icon"
    out.mkdir(exist_ok=True, parents=True)
    sums = []
    with tempfile.TemporaryDirectory(dir=out) as tmp:
        for game, loader, port in builds:
            src = source_jar(game, loader, port)
            dest = Path(tmp) / game / src.name
            dest.parent.mkdir(exist_ok=True)
            if args.no_icon:
                check(src, game, loader)
                strip_icon(src, dest, loader)
            else:
                shutil.copyfile(src, dest)
            check(dest, game, loader, icon=not args.no_icon)
            sums.append(f"{hashlib.sha256(dest.read_bytes()).hexdigest()}  {dest.name}\n")
            print(f"PASS {dest.name}")
        if len(sums) != expected:
            raise ValueError("Wrong release count")
        for path in Path(tmp).glob("*/*.jar"):
            (out / path.parent.name).mkdir(exist_ok=True)
            path.replace(out / path.parent.name / path.name)
        report = Path(tmp) / "SHA256SUMS.txt"
        report.write_text("".join(sorted(sums)), encoding="ascii", newline="\n")
        report.replace(out / report.name)
    print(f"{expected} verified JARs for {6 if args.deep_freeze else 12} game and loader combinations in {out}")


if __name__ == "__main__":
    main()
