"""Copies the core modules (by layer) of a reference app (ArtisanPlay) into artisan's templates.

    python ai/src/main/java/ai/scripts/import_core.py D:/add_ons/projects/me/ArtisanPlay [module ...]

With module names (common, prefs, theme, anim, base, bootstrap, playstore, analytics, ads) only those are imported.
The managed modules (analytics, ads) are usually merged by hand instead: artisan's copy can be newer than the app's
(the app keeps an edited file and gets a `.new`), so a blind import would undo artisan's own changes.

Per module, src/main/resources/templates/<dir>/ gets:
  - <File>.kt.stub        every Kotlin file of the module's package (flat: base names are unique)
  - test/<File>.kt.stub   its unit tests
  - res/<type>/<file>     its resources
  - <name>.stub           README.md, consumer-rules.pro, debug_config.gradle, AndroidManifest.xml
  - files.txt             one line per file: `src|test|res|root <path>`; artisan writes what it lists

The app's package becomes {{APP}}, the module's own namespace ({{APP}}.core.<m>) {{R}}. The managed markers are
dropped (artisan adds its own). Build files are not copied: artisan writes them in the app's own style.
After an import, re-trim the files the app owns (see skill/core_templates.md) and run ./gradlew test.
"""
import pathlib
import re
import shutil
import sys

# demo folder under core/ -> template folder. The module's leaf name is its package suffix and namespace (core.<leaf>).
MODULES = {
    "foundation/common": "common", "foundation/prefs": "prefs", "foundation/theme": "theme", "foundation/anim": "anim",
    "integration/firebase": "analytics", "integration/ads": "ads", "integration/playstore": "playstore",
    "platform/base": "base", "platform/bootstrap": "bootstrap",
}
SKIP = {"build.gradle.kts", "build.gradle", ".gitignore"}
MARKER = re.compile(r"^(?://|#) artisan:managed [0-9a-f]{12}\r?\n|^<!-- artisan:managed [0-9a-f]{12} -->\r?\n")


def package_of(root: pathlib.Path) -> str:
    text = (root / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    return re.search(r'namespace\s*=\s*"([\w.]+)"', text).group(1)


# the reference app's name in comments: a template says "the app"
NAME = [("ArtisanPlay colour scheme", "The app colour scheme")]


def fill(text: str, app: str, module: str) -> str:
    text = MARKER.sub("", text.replace("\r\n", "\n"), count=1)
    text = text.replace(f"{app}.core.{module}", "{{R}}")
    for old, new in NAME:
        text = text.replace(old, new)
    return text.replace(app, "{{APP}}")


def used_text(mod: pathlib.Path) -> str:
    """The module's Kotlin and the XML of the layouts in use, to find which layouts are in use. A layout only another
    unused layout includes is unused too, so it repeats until nothing more drops out."""
    files = [p for p in mod.rglob("*") if p.is_file() and p.suffix in (".kt", ".xml") and "build" not in p.parts]
    layouts = {p for p in files if p.parent.name == "layout"}
    while True:
        text = "\n".join(p.read_text(encoding="utf-8") for p in files)
        unused = {p for p in layouts if not layout_used(p.stem, text.replace(p.read_text(encoding="utf-8"), ""))}
        if not unused:
            return text
        files = [p for p in files if p not in unused]
        layouts -= unused


def layout_used(name: str, text: str) -> bool:
    """A layout is used through R.layout.x, @layout/x or its ViewBinding class (x_y → XYBinding)."""
    binding = "".join(w.capitalize() for w in name.split("_")) + "Binding"
    return bool(re.search(rf"R\.layout\.{name}\b|@layout/{name}\b|\b{binding}\b", text))


def main(src: str, only: list[str]) -> None:
    root = pathlib.Path(src)
    app = package_of(root)
    pkg_path = app.replace(".", "/")
    dest_root = pathlib.Path(__file__).resolve().parents[6] / "src/main/resources/templates"
    for folder, dir_name in MODULES.items():
        if only and dir_name not in only:
            continue
        module = folder.rsplit("/", 1)[-1]
        mod = root / "core" / folder
        dest = dest_root / dir_name
        if dest.exists():
            shutil.rmtree(dest)
        dest.mkdir(parents=True)
        lines = []
        used = used_text(mod)
        for f in sorted(p for p in mod.rglob("*") if p.is_file()):
            rel = f.relative_to(mod).as_posix()
            if rel.startswith("build/") or f.name in SKIP or f.suffix == ".new":
                continue
            if rel.startswith("src/main/res/layout/") and not layout_used(f.stem, used):
                print(f"  skipped {rel}: nothing in the module uses it")
                continue
            text = fill(f.read_text(encoding="utf-8"), app, module)
            main_pkg = f"src/main/java/{pkg_path}/{module}/"
            test_pkg = f"src/test/java/{pkg_path}/{module}/"
            if rel.startswith(main_pkg):
                kind, path, out = "src", rel[len(main_pkg):], f.name + ".stub"
            elif rel.startswith(test_pkg):
                kind, path, out = "test", rel[len(test_pkg):], "test/" + f.name + ".stub"
            elif rel.startswith("src/main/res/"):
                kind, path, out = "res", rel[len("src/main/res/"):], "res/" + rel[len("src/main/res/"):]
            else:
                kind, path, out = "root", rel, f.name + ".stub"
            target = dest / out
            if target.exists():
                sys.exit(f"Two files named {f.name} in core/{module}: rename one (templates are flat).")
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(text, encoding="utf-8", newline="\n")
            lines.append(f"{kind} {path}")
        (dest / "files.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
        print(f"core/{folder} -> templates/{dir_name}: {len(lines)} files")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "D:/add_ons/projects/me/ArtisanPlay", sys.argv[2:])
