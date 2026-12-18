"""Assemble Luma with separately supplied native runtime and compiler assets."""
from pathlib import Path
from struct import pack
from sys import argv
from zipfile import ZIP_DEFLATED, ZIP_STORED, ZipFile, ZipInfo

stage, runtime = map(Path, argv[1:])

with (
    ZipFile(runtime) as base,
    ZipFile(stage / "resources.apk") as resources,
    ZipFile(stage / "generated.apk") as generated,
    ZipFile(stage / "unsigned.apk", "w") as apk,
):
    def add(name, data, compression=ZIP_DEFLATED):
        info = ZipInfo(name)
        info.compress_type = compression
        if compression == ZIP_STORED:
            alignment = 16384 if name.endswith(".so") else 4
            padding = -(apk.fp.tell() + 30 + len(name.encode()) + 6) % alignment
            info.extra = pack("<HHH", 0xD935, padding + 2, alignment) + bytes(padding)
        apk.writestr(info, data)

    for entry in base.infolist():
        name = entry.filename
        if name.startswith(("assets/", "lib/", "org/")) or name == "classes2.dex":
            add(name, base.read(entry), entry.compress_type)

    add("AndroidManifest.xml", (stage / "auto.axml").read_bytes())
    add("classes.dex", (stage / "classes.dex").read_bytes())
    for index, dex in enumerate(sorted((stage / "apk-tools").glob("classes*.dex")), 3):
        add(f"classes{index}.dex", dex.read_bytes())
    for entry in resources.infolist():
        if entry.filename.startswith("res/") or entry.filename == "resources.arsc":
            compression = ZIP_STORED if entry.filename == "resources.arsc" else entry.compress_type
            add(entry.filename, resources.read(entry), compression)
    add("assets/luma-generated-manifest.axml", generated.read("AndroidManifest.xml"))
