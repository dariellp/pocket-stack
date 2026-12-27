"""Check local artifacts and prepare a version-specific upload sheet. Never publish."""
import argparse
import csv
import hashlib
import re
import shutil
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile

from check_release import ROOT, TAG, MANIFEST, ICON, check, source_jar, targets


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview", action="store_true", help="Allow a non-publishable beta rehearsal")
    parser.add_argument("--output", type=Path, required=True, help="New, empty destination path")
    args = parser.parse_args()
    if not re.fullmatch(r"\d+\.\d+\.\d+(-beta\.[1-9]\d*)?", TAG):
        raise ValueError(f"Unexpected build version {TAG}")
    if "-" in TAG and not args.preview:
        raise ValueError("Beta builds are for testing only. Use --preview to rehearse packaging.")
    out = args.output.resolve()
    if out.exists():
        raise FileExistsError(f"Preserving existing folder {out}")
    notes = ROOT / "publishing" / TAG.split("-")[0]
    base = ROOT / "outputs"
    clean = base / "no-icon"
    out.parent.mkdir(exist_ok=True, parents=True)
    with TemporaryDirectory(dir=out.parent) as tmp:
        stage = Path(tmp) / "package"
        stage.mkdir()
        for file in ("summary.txt", "description.md", "changelog.md", "README.md"):
            shutil.copyfile(notes / file, stage / file)
        rows, hashes = [], []
        for game, loader, port in targets():
            built = source_jar(game, loader, port)
            main_file = base / game / built.name
            dist = clean / game / built.name
            check(main_file, game, loader)
            check(dist, game, loader, icon=False)
            if built.read_bytes() != main_file.read_bytes():
                raise ValueError(f"Stale distribution for {built.name}")
            with ZipFile(main_file) as original, ZipFile(dist) as stripped:
                if set(original.namelist()) - {ICON} != set(stripped.namelist()):
                    raise ValueError(f"Unexpected files in {dist}")
                for name in stripped.namelist():
                    if name != MANIFEST[loader] and original.read(name) != stripped.read(name):
                        raise ValueError(f"Unexpected difference in {dist.name} / {name}")
            sha = hashlib.sha256(dist.read_bytes()).hexdigest()
            hashes.append(f"{sha}  {built.name}\n")
            labels = {"fabric": "Fabric", "neoforge": "NeoForge", "forge": "Forge"}[loader]
            if game == "1.20.1" and loader == "forge":
                labels = "Forge + NeoForge"
            title = f"Pocket Stack {TAG} | {game} | {labels}"
            status = "TEST ONLY" if args.preview else "Release"
            rows.append([dist.name, game, labels, TAG, title, "Client", status, sha])
            shutil.copyfile(dist, stage / dist.name)
        if len(rows) != 11 or len(set(row[0] for row in rows)) != 11:
            raise ValueError("Expected 11 unique files")
        if sorted(hashes) != sorted((clean / "SHA256SUMS.txt").read_text().splitlines(True)):
            raise ValueError("Icon-free checksums do not match")
        (stage / "SHA256SUMS.txt").write_text("".join(hashes), encoding="ascii")
        with (stage / "files.csv").open("w", encoding="utf-8", newline="") as table:
            writer = csv.writer(table)
            writer.writerow(["File", "Minecraft", "Loaders", "Version", "Display name", "Side", "Channel", "SHA256"])
            writer.writerows(rows)
        if args.preview:
            (stage / "TEST-ONLY.txt").write_text("Preview only. Do not upload beta files to a stable channel.\n")
        stage.rename(out)
    print(f"Verified {len(rows)} files for {TAG} at {out}. Nothing uploaded.")


if __name__ == "__main__":
    main()
