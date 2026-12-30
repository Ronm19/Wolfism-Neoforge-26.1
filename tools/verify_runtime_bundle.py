#!/usr/bin/env python3
"""Audit the built, installed Wolfism runtime bundle; Python 3.11+, no dependencies."""
from __future__ import annotations

import argparse
from collections import Counter
import hashlib
from io import BytesIO
import json
import re
from pathlib import Path
import tomllib
import zipfile

BASE = "META-INF/licenses/wolfism-runtime/"
LIBRARY_VERSIONS = {"terrablender": "26.1.0.2"}
OPTIONAL_IDS = {"waystones", "balm", "shogi", "shogi_api"}

TERRA_FILE = "terrablender-neoforge-940057-7834071.jar"
TERRA_SHA = "6a802b85290265b70716615791bc70d8fbe507e083dd247a6c151bfa70825595"
TERRA_IDENTITY = {"group": "com.github.glitchfiend", "artifact": "TerraBlender-neoforge"}
TERRA_VERSION = {"range": "[26.1-26.1.0.2,)", "artifactVersion": "26.1-26.1.0.2"}
REQUIRED_LICENSE_SOURCES = {
    BASE + "TerraBlender-LGPL-3.0.txt": "a5681bf9b05db14d86776930017c647ad9e6e56ff6bbcfdf21e5848288dfaf1b",
    BASE + "GPL-3.0.txt": "3972dc9744f6499f0f9b2dbf76696f2ae7ad8af9b23dde66d6af86c9dfb36986",
}
SOURCE_DOWNLOAD = {
    "source_url": "https://codeload.github.com/Glitchfiend/TerraBlender/zip/f0992b3939d9617b0d6a5bc8d0a4be8660003d02",
    "git_commit": "f0992b3939d9617b0d6a5bc8d0a4be8660003d02",
    "sha256": "dbe0ac91f3e99df41d2da5caae1c05fd22d4fc27ca39a204e574615ddb35582e",
    "distribution": "upstream-pinned-download",
    "availability": "publisher-must-maintain-source-access",
}
BLOCKED_PUBLICATION_SUFFIXES = frozenset((
    ".exe", ".bat", ".cmd", ".com", ".scr", ".msi", ".msp", ".cpl",
    ".ps1", ".vbs", ".vbe", ".wsf", ".wsh", ".hta", ".lnk",
))
# These limits apply to the recursive publication scan, including non-runtime
# ZIPs; runtime-mod discovery below remains restricted to declared nested JARs.
PUBLICATION_LIMITS = {
    "maximum_depth": 6,
    "maximum_archives": 128,
    "maximum_entries": 50000,
    "maximum_entry_bytes": 128 * 1024 * 1024,
    "maximum_total_expanded_bytes": 512 * 1024 * 1024,
}


REMOVED_GRAPHICS_NAMES = ("photon", "ldlib2", "lowdraglib", "kilagraph", "kotlin", "taffy")
REMOVED_CLASS_REFERENCES = (b"com/lowdragmc/", b"com.lowdragmc.", b"kotlin/", b"kotlinx/",
                            b"org/vfyjxf/taffy/", b"org.vfyjxf.taffy.",
                            b"photon:", b"ldlib2:", b"kilagraph:", b"taffy:")
COMMON_MIXINS = ["HolidayWolfSpawnMixin", "HolidayWolfChunkGenerationMixin", "WolfTemporaryBlockPlacementMixin", "GoalSelectorAccessor"]
CLIENT_MIXINS = ["client.WolfSurfaceMixin"]
NATIVE_EFFECT_ENTRIES = (
    *("net/ronm19/wolfism/client/vfx/" + name + ".class" for name in
      ("WolfVfxClient", "WolfGeometryShape", "WolfVfxRuntime", "WolfVfxParticle", "WolfVfxRender")),
    *("assets/wolfism/textures/particle/native_" + name + ".png" for name in
      ("glint", "ring", "mist", "fleck", "streak")),
    "assets/wolfism/shaders/core/native_particle.fsh",
)
STAFF_MENU_ENTRIES = (
    "net/ronm19/wolfism/staff/StaffAbility.class",
    "net/ronm19/wolfism/staff/StaffAbilities.class",
    "net/ronm19/wolfism/staff/StaffGoalControl.class",
    "net/ronm19/wolfism/staff/StaffGoalControl$Tracked.class",
    "net/ronm19/wolfism/staff/StaffMenuAction.class",
    "net/ronm19/wolfism/staff/StaffMenuAction$Action.class",
    "net/ronm19/wolfism/staff/StaffMenuServer.class",
    "net/ronm19/wolfism/staff/StaffMenuServer$Session.class",
    "net/ronm19/wolfism/staff/StaffMenuSnapshot.class",
    "net/ronm19/wolfism/staff/StaffMenuSnapshot$WolfRow.class",
    "net/ronm19/wolfism/staff/StaffMenuSnapshot$AbilityRow.class",
    "net/ronm19/wolfism/registry/custom/item/WolfStaffItem.class",
    "net/ronm19/wolfism/registry/custom/item/WolfStaffItem$MenuCommandResult.class",
    "net/ronm19/wolfism/client/staff/WolfStaffClient.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$AbilityEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$CommandsEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$DetailEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$DetailsList.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$SectionEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$SummaryEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$TargetEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$TextEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$WolfEntry.class",
    "net/ronm19/wolfism/client/staff/WolfStaffScreen$WolfList.class",
)
WOLF_CODEX_ENTRIES = (
    "net/ronm19/wolfism/registry/custom/item/WolfCodexItem.class",
    "net/ronm19/wolfism/client/staff/WolfCodexClient.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$AbilityEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$GuideEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$GuideList.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$HeadingEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$SectionEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$TextEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$WolfEntry.class",
    "net/ronm19/wolfism/client/staff/WolfCodexScreen$WolfList.class",
    "net/ronm19/wolfism/client/staff/WolfStaffPortrait.class",
    "net/ronm19/wolfism/client/staff/WolfStaffPresentation.class",
    "net/ronm19/wolfism/client/staff/WolfStaffPresentation$AbilityKey.class",
    "net/ronm19/wolfism/client/staff/WolfStaffPresentation$GuideAbility.class",
    "assets/wolfism/items/wolf_codex.json",
    "assets/wolfism/models/item/wolf_codex.json",
    "assets/wolfism/textures/item/wolf_codex.png",
    "data/wolfism/recipe/wolf_codex.json",
    "net/ronm19/wolfism/client/staff/WolfCodexRecipes.class",
    "net/ronm19/wolfism/event/WolfCodexGiftEvents.class",
    "data/wolfism/advancement/recipes/misc/wolf_codex.json",
    "data/wolfism/advancement/recipes/tools/wolf_staff.json",
    "data/wolfism/recipe/wolf_staff.json",
)
REMOVED_INTEGRATION_CLASSES = {
    "net/ronm19/wolfism/mixin/WolfismMixinPlugin.class",
    "net/ronm19/wolfism/mixin/compat/PhotonServerRegistryMixin.class",
}


def strict_json(data: bytes) -> dict:
    def unique_object(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("Duplicate JSON key: " + key)
            result[key] = value
        return result
    return json.loads(data, object_pairs_hook=unique_object)



# These twelve unreferenced, undocumented recordings were explicitly retired
# for publication. Keep their exact paths blocked even if later re-referenced.
RETIRED_SOUND_FILES = frozenset(
    f"assets/wolfism/sounds/entity/{species}/{kind}_{index}.ogg"
    for species, kinds in (("creator_wolf", ("growl", "howl")),
                           ("primordial_wolf", ("howl",)), ("wolf_king", ("howl",)))
    for kind in kinds for index in range(1, 4)
)
SOUND_MAP = "assets/wolfism/sounds.json"
SOUND_PREFIX = "assets/wolfism/sounds/"


def audit_sound_resources(archive: zipfile.ZipFile, errors: list[str]) -> dict:
    """Validate this archive's Wolfism sounds; external namespaces need their own resource packs."""
    names = set(archive.namelist())
    present = {name for name in names if name.startswith(SOUND_PREFIX) and name.endswith(".ogg")}
    references: set[str] = set()
    aliases: dict[str, set[str]] = {}
    external: set[tuple[str, str, str]] = set()
    retired = present.intersection(RETIRED_SOUND_FILES)
    invalid: list[str] = []

    def unique_object(pairs):
        value = {}
        for key, entry in pairs:
            if key in value:
                raise ValueError("Duplicate JSON key: " + key)
            value[key] = entry
        return value

    try:
        events = json.loads(archive.read(SOUND_MAP), object_pairs_hook=unique_object)
        if not isinstance(events, dict) or not events:
            raise ValueError("Expected a nonempty sound-event object")
    except (KeyError, ValueError, UnicodeError) as error:
        invalid.append("Invalid Wolfism sounds.json: " + str(error))
        events = {}

    for event, definition in events.items():
        if not re.fullmatch(r"[a-z0-9/._-]+", event):
            invalid.append("Invalid local sound event ID: " + event)
            continue
        aliases[event] = set()
        if not isinstance(definition, dict) or not isinstance(definition.get("sounds", []), list):
            invalid.append("Invalid sound event definition: " + event)
            continue
        for index, entry in enumerate(definition.get("sounds", [])):
            label = f"{event}[{index}]"
            if isinstance(entry, str):
                sound, kind = entry, "file"
            elif isinstance(entry, dict):
                sound, kind = entry.get("name"), entry.get("type", "file")
            else:
                invalid.append("Invalid sound entry: " + label)
                continue
            if kind not in ("file", "event") or not isinstance(sound, str):
                invalid.append("Invalid sound name/type: " + label)
                continue
            # Minecraft Identifier.parse defaults an unqualified name to minecraft,
            # including entries inside another namespace's sounds.json.
            qualified = sound if ":" in sound else "minecraft:" + sound
            if not re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9/._-]+", qualified):
                invalid.append("Invalid sound reference ID: " + label + " -> " + sound)
                continue
            namespace, resource = qualified.split(":", 1)
            if namespace != "wolfism":
                external.add((event, kind, qualified))
                continue
            if resource.startswith("/") or any(part in ("", ".", "..") for part in resource.split("/")):
                invalid.append("Unsafe local sound reference path: " + label + " -> " + sound)
                continue
            file = SOUND_PREFIX + resource + ".ogg"
            if file in RETIRED_SOUND_FILES:
                retired.add(file)
            if kind == "file":
                references.add(file)
            else:
                aliases[event].add(resource)

    missing_aliases = sorted((event, target) for event, targets in aliases.items()
                             for target in targets if target not in aliases)
    # Iterative DFS keeps long alias chains bounded by the map size, without a
    # Python recursion limit or Minecraft's recursive sound selection looping.
    colors: dict[str, int] = {}
    cycles: list[list[str]] = []
    for event in sorted(aliases):
        if colors.get(event):
            continue
        colors[event] = 1
        stack = [(event, iter(sorted(aliases[event])))]
        while stack:
            current, targets = stack[-1]
            target = next(targets, None)
            if target is None:
                colors[current] = 2
                stack.pop()
            elif target not in aliases:
                continue
            elif colors.get(target) == 1:
                chain = [item[0] for item in stack]
                cycles.append(chain[chain.index(target):] + [target])
            elif not colors.get(target):
                colors[target] = 1
                stack.append((target, iter(sorted(aliases[target]))))

    missing = sorted(references - present)
    unused = sorted(present - references)
    errors.extend(invalid)
    for description, values in (("Retired legacy sound files are forbidden", sorted(retired)),
                                ("Missing local sound files", missing),
                                ("Unused local sound files", unused),
                                ("Missing local sound event aliases", missing_aliases),
                                ("Cyclic local sound event aliases", cycles)):
        if values:
            errors.append(description + ": " + repr(values))
    if not references:
        errors.append("No local Wolfism sound files are referenced")
    return {"event_count": len(events), "local_ogg_count": len(present),
            "referenced_local_ogg_count": len(references),
            "local_event_alias_count": sum(map(len, aliases.values())),
            "missing_files": missing, "unused_files": unused,
            "retired_legacy_files": sorted(retired),
            "missing_event_aliases": [list(pair) for pair in missing_aliases],
            "event_alias_cycles": cycles, "invalid_definitions": invalid,
            "external_references": [dict(zip(("event", "type", "name"), row)) for row in sorted(external)],
            "scope": "Wolfism file and event references in the outer archive; other namespaces are recorded, not resolved."}


def project_properties() -> dict[str, str]:
    path = Path(__file__).resolve().parents[1] / "gradle.properties"
    if not path.is_file():
        return {}
    return {key.strip(): value.strip() for line in path.read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.lstrip().startswith(("#", "!")) and "=" in line
            for key, value in [line.split("=", 1)]}


def audit_publication_contents(blob: bytes, label: str, errors: list[str]) -> dict:
    """Reject launchers/scripts and inspect every ZIP/JAR, not just runtime mods.

    Nested archives are never extracted or executed. Bounded reads also detect
    ZIPs with disguised names; PE/NE/LE/LX executable signatures are checked even
    when a Windows executable has no extension.
    """
    result = {"archives_scanned": 0, "entries_scanned": 0,
              "uncompressed_bytes_scanned": 0, "blocked_paths": [],
              "native_executable_paths": [], "limits": dict(PUBLICATION_LIMITS),
              "safe_to_continue": True}

    def fail(message: str, unsafe: bool = False) -> None:
        errors.append(message)
        if unsafe:
            result["safe_to_continue"] = False

    def native_windows_executable(data: bytes) -> bool:
        if len(data) < 64 or data[:2] != b"MZ":
            return False
        offset = int.from_bytes(data[0x3c:0x40], "little")
        return (64 <= offset <= len(data) - 2 and
                (data[offset:offset + 4] == b"PE\0\0"
                 or data[offset:offset + 2] in (b"NE", b"LE", b"LX")))

    def visit(data: bytes, chain: str, depth: int) -> None:
        if depth > PUBLICATION_LIMITS["maximum_depth"]:
            fail("Publication archive depth limit exceeded: " + chain, True)
            return
        if result["archives_scanned"] >= PUBLICATION_LIMITS["maximum_archives"]:
            fail("Publication archive count limit exceeded: " + chain, True)
            return
        result["archives_scanned"] += 1
        try:
            with zipfile.ZipFile(BytesIO(data)) as archive:
                entries = archive.infolist()
                if result["entries_scanned"] + len(entries) > PUBLICATION_LIMITS["maximum_entries"]:
                    fail("Publication archive entry limit exceeded: " + chain, True)
                    return
                result["entries_scanned"] += len(entries)
                duplicates = [name for name, count in Counter(entry.filename for entry in entries).items() if count > 1]
                if duplicates:
                    fail("Duplicate publication archive entries in " + chain + ": " + repr(duplicates))
                for entry in entries:
                    if entry.is_dir():
                        continue
                    path = chain + "!" + entry.filename
                    normalized = entry.filename.replace("\\", "/")
                    if (normalized.startswith("/") or "\\" in entry.filename
                            or ":" in normalized or ".." in normalized.split("/")):
                        fail("Unsafe publication archive path: " + path)
                    if Path(normalized).suffix.lower() in BLOCKED_PUBLICATION_SUFFIXES:
                        result["blocked_paths"].append(path)
                        fail("Forbidden executable/script in publication archive: " + path)
                    if entry.file_size > PUBLICATION_LIMITS["maximum_entry_bytes"]:
                        fail("Publication archive entry size limit exceeded: " + path, True)
                        continue
                    if (result["uncompressed_bytes_scanned"] + entry.file_size
                            > PUBLICATION_LIMITS["maximum_total_expanded_bytes"]):
                        fail("Publication archive expanded size limit exceeded: " + path, True)
                        return
                    # ZipFile validates CRC while reading the bounded entry.
                    content = archive.read(entry)
                    result["uncompressed_bytes_scanned"] += len(content)
                    if native_windows_executable(content):
                        result["native_executable_paths"].append(path)
                        fail("Native Windows executable content in publication archive: " + path)
                    if (normalized.lower().endswith((".jar", ".zip"))
                            or content[:4] in (b"PK\3\4", b"PK\5\6", b"PK\7\10")):
                        visit(content, path, depth + 1)
        except (zipfile.BadZipFile, OSError, ValueError, RuntimeError, NotImplementedError) as exc:
            fail("Invalid nested publication archive " + chain + ": " + str(exc), True)

    visit(blob, label, 0)
    result["passed"] = not any("publication archive" in error.lower() for error in errors)
    return result


def audit(jar_path: Path, expected_version: str | None = None) -> dict:
    properties = project_properties()
    version = expected_version or properties.get("mod_version")
    if not version or any(c.isspace() or c in "/\\" for c in version):
        raise ValueError("Supply --expected-version or a valid project mod_version")
    mod_versions = {"wolfism": version, **LIBRARY_VERSIONS}
    errors: list[str] = []
    nested: list[dict] = []
    mods: dict[str, list[dict]] = {}
    root_bytes = jar_path.read_bytes()
    publication_scan = audit_publication_contents(root_bytes, jar_path.name, errors)
    if not publication_scan["safe_to_continue"]:
        return {"passed": False, "artifact": str(jar_path.resolve()),
                "sha256": hashlib.sha256(root_bytes).hexdigest(), "bytes": len(root_bytes),
                "expected_wolfism_version": version, "publication_scan": publication_scan,
                "errors": errors, "scope": "Archive scan stopped after invalid or oversized nested content."}
    with zipfile.ZipFile(BytesIO(root_bytes)) as root:
        names = root.namelist()
        sound_resources = audit_sound_resources(root, errors)
        if jar_path.name != f"wolfism-{version}.jar":
            errors.append("Unexpected release filename: " + jar_path.name)
        forbidden_parts = {".cache", ".git", ".gradle", ".idea", ".vscode", "__pycache__"}
        debris = [name for name in names if forbidden_parts.intersection(name.split("/"))
                  or name.startswith(("build/", "run/", "logs/", "crash-reports/", "wolfism/qa/",
                                       "net/ronm19/wolfism/test/"))
                  or name.lower().endswith((".log", ".iml", ".bbmodel", ".pyc"))]
        if debris:
            errors.append("Development debris in release: " + repr(debris))
        provenance = strict_json(root.read(BASE + "PROVENANCE.json"))
        expected = provenance["unmodified_runtime_artifacts"]
        if (len(expected) != 1 or expected[0].get("filename") != TERRA_FILE
                or expected[0].get("sha256") != TERRA_SHA
                or expected[0].get("modified") is not False or expected[0].get("nested_in")):
            errors.append("Provenance must contain exactly the unchanged TerraBlender runtime")
        recorded_sources = provenance["licenses_and_sources"]
        packaged_sources = [entry for entry in recorded_sources if "jar_entry" in entry]
        download_sources = [entry for entry in recorded_sources if "jar_entry" not in entry]
        if (len(recorded_sources) != len(REQUIRED_LICENSE_SOURCES) + 1
                or len(packaged_sources) != len(REQUIRED_LICENSE_SOURCES)
                or {entry["jar_entry"]: entry["sha256"] for entry in packaged_sources} != REQUIRED_LICENSE_SOURCES
                or download_sources != [SOURCE_DOWNLOAD]):
            errors.append("Provenance must retain exactly the pinned TerraBlender license and source records")
        for name, expected_sha in REQUIRED_LICENSE_SOURCES.items():
            if name not in names:
                errors.append("Missing license/source: " + name)
            elif hashlib.sha256(root.read(name)).hexdigest() != expected_sha:
                errors.append("Altered license/source: " + name)
        for name in (BASE + "NOTICE.txt", "wolfism.mixins.json",
                     *("net/ronm19/wolfism/mixin/" + mixin.replace(".", "/") + ".class"
                       for mixin in COMMON_MIXINS + CLIENT_MIXINS)):
            if name not in names:
                errors.append("Missing required integration entry: " + name)
        for name in NATIVE_EFFECT_ENTRIES:
            if name not in names or not root.read(name):
                errors.append("Missing or empty native effect entry: " + name)
        for description, required_entries in (("Staff menu", STAFF_MENU_ENTRIES), ("Wolf Codex", WOLF_CODEX_ENTRIES)):
            for name in required_entries:
                if name not in names or not root.read(name):
                    errors.append("Missing or empty " + description + " entry: " + name)
        root_metadata = tomllib.loads(root.read("META-INF/neoforge.mods.toml").decode("utf-8"))
        own_license = "META-INF/licenses/wolfism/LICENSE.txt"
        if own_license not in names:
            errors.append("Missing own-project license: " + own_license)
        else:
            project_license = Path(__file__).resolve().parents[1] / "LICENSE"
            if project_license.is_file() and root.read(own_license) != project_license.read_bytes():
                errors.append("Packaged own-project license differs from project LICENSE")
            if properties.get("mod_license") == "MIT" and b"MIT License" not in root.read(own_license):
                errors.append("Own-project license does not contain the declared MIT text")
        if properties.get("mod_license") and root_metadata.get("license", "").split(";", 1)[0] != properties["mod_license"]:
            errors.append("Own-project license metadata differs from gradle.properties")
        wolf_metadata = next((m for m in root_metadata.get("mods", []) if m["modId"] == "wolfism"), {})
        if properties.get("mod_authors") and wolf_metadata.get("authors") != properties["mod_authors"]:
            errors.append("Author metadata differs from gradle.properties")
        for key in ("issueTrackerURL", "displayURL", "updateJSONURL"):
            if key in root_metadata or key in wolf_metadata:
                errors.append("Unexpected URL metadata; this release supplies no support/homepage URL: " + key)
        dep_rows = root_metadata["dependencies"]["wolfism"]
        deps = {d["modId"]: d for d in dep_rows}
        if len(dep_rows) != len(deps):
            errors.append("Duplicate Wolfism dependency declarations")
        if set(deps) != {"minecraft", "neoforge", "terrablender", "waystones"}:
            errors.append("Unexpected Wolfism dependency set: " + repr(sorted(deps)))
        for mod_id in LIBRARY_VERSIONS:
            if deps.get(mod_id, {}).get("type") != "required" or deps.get(mod_id, {}).get("side") != "BOTH":
                errors.append("Required both-side dependency metadata missing: " + mod_id)
        waystones = deps.get("waystones", {})
        if any(waystones.get(key) != value for key, value in {
                "type": "optional", "versionRange": "[26.1.2.16,26.1.3)",
                "ordering": "AFTER", "side": "BOTH"}.items()):
            errors.append("Optional Waystones compatibility metadata is missing or unexpected")
        if deps.get("minecraft", {}).get("versionRange") != "[26.1.2]":
            errors.append("Unexpected Minecraft version range")
        if deps.get("neoforge", {}).get("versionRange") != "[26.1.2.94,)":
            errors.append("Unexpected NeoForge minimum version")
        mixins = strict_json(root.read("wolfism.mixins.json"))
        if (mixins.get("package") != "net.ronm19.wolfism.mixin" or mixins.get("required") is not True
                or mixins.get("compatibilityLevel") != "JAVA_25"
                or mixins.get("mixins") != COMMON_MIXINS or mixins.get("client") != CLIENT_MIXINS
                or mixins.get("injectors", {}).get("defaultRequire") != 1
                or mixins.get("overwrites", {}).get("requireAnnotations") is not True):
            errors.append("Required gameplay/surface mixin registration is missing or unexpected")
        if "plugin" in mixins or mixins.get("server"):
            errors.append("Native effects must not retain the old graphics mixin plugin or server hook")
        for name in names:
            if name.lower().endswith(".zip"):
                errors.append("Unexpected source/resource ZIP in release: " + name)

    def walk(blob: bytes, chain: str, depth: int = 0) -> None:
        if depth > 5:
            errors.append("Unexpected excessive nesting: " + chain)
            return
        with zipfile.ZipFile(BytesIO(blob)) as archive:
            names = archive.namelist()
            duplicates = [name for name, count in Counter(names).items() if count > 1]
            if duplicates:
                errors.append("Duplicate ZIP entries in " + chain + ": " + repr(duplicates))
            bad_crc = archive.testzip()
            if bad_crc:
                errors.append("Corrupt ZIP entry in " + chain + ": " + bad_crc)
            unsafe = [name for name in names if name.startswith(("/", "\\")) or "\\" in name
                      or ":" in name or ".." in name.split("/")]
            if unsafe:
                errors.append("Unsafe archive paths in " + chain + ": " + repr(unsafe))
            graphics = [name for name in names if name in REMOVED_INTEGRATION_CLASSES or "com/lowdragmc/" in name.lower()
                        or any(token in name.lower() for token in REMOVED_GRAPHICS_NAMES)]
            if graphics:
                errors.append("Removed graphics code/resources in " + chain + ": " + repr(graphics))
            for name in names:
                if name.endswith(".class"):
                    code = archive.read(name)
                    if any(token in code for token in REMOVED_CLASS_REFERENCES):
                        errors.append("Removed graphics reference in class: " + chain + "!" + name)
                if name.lower().endswith((".json", ".mcmeta", ".fsh", ".vsh", ".glsl")):
                    resource = archive.read(name).lower()
                    if any(token in resource for token in REMOVED_CLASS_REFERENCES):
                        errors.append("Removed graphics namespace/code reference in resource: " + chain + "!" + name)
                if name.startswith("net/blay09/"):
                    errors.append("Optional upstream class must not be embedded: " + chain + "!" + name)
            for metadata in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "fabric.mod.json",
                             "quilt.mod.json", "META-INF/jarjar/metadata.json", "wolfism.mixins.json",
                             BASE + "PROVENANCE.json", BASE + "NOTICE.txt"):
                if metadata not in names:
                    continue
                text = archive.read(metadata).decode("utf-8").lower()
                if any(token in text for token in REMOVED_GRAPHICS_NAMES) or "com.lowdragmc" in text:
                    errors.append("Removed graphics metadata/reference in " + chain + "!" + metadata)
            metadata = "META-INF/neoforge.mods.toml"
            if metadata in names:
                info = tomllib.loads(archive.read(metadata).decode("utf-8"))
                for mod in info.get("mods", []):
                    mods.setdefault(mod["modId"], []).append({"version": mod["version"], "archive": chain})
            manifest = "META-INF/jarjar/metadata.json"
            entries = strict_json(archive.read(manifest))["jars"] if manifest in names else []
            manifest_paths = [entry["path"] for entry in entries]
            if len(set(manifest_paths)) != len(manifest_paths):
                errors.append("Duplicate Jar-in-Jar manifest paths in " + chain)
            actual_jars = {name for name in names if name.lower().endswith(".jar")}
            if actual_jars != set(manifest_paths):
                errors.append("Unlisted or missing nested JARs in " + chain + ": " + repr(sorted(actual_jars ^ set(manifest_paths))))
            for name in sorted(actual_jars):
                matching = [entry for entry in entries if entry["path"] == name]
                if not name.startswith("META-INF/jarjar/") or len(matching) != 1:
                    errors.append("Invalid nested jar declaration: " + chain + "!" + name)
                entry = matching[0] if len(matching) == 1 else {}
                data = archive.read(name)
                nested.append({"archive": chain + "!" + name, "filename": Path(name).name,
                               "sha256": hashlib.sha256(data).hexdigest(), "depth": depth + 1,
                               "identifier": entry.get("identifier"), "version": entry.get("version")})
                walk(data, chain + "!" + name, depth + 1)

    walk(root_bytes, jar_path.name)
    if len(nested) != 1:
        errors.append("Expected exactly one nested library (TerraBlender), found " + str(len(nested)))
    terra = next((entry for entry in nested if entry["sha256"] == TERRA_SHA), None)
    if terra is None:
        errors.append("Expected one unmodified copy of " + TERRA_FILE + ", found 0")
    elif (terra["filename"] != TERRA_FILE or terra["depth"] != 1
          or terra["identifier"] != TERRA_IDENTITY or terra["version"] != TERRA_VERSION):
        errors.append("TerraBlender must retain its pinned binary, nesting and official Maven identity")
    for mod_id, expected_mod_version in mod_versions.items():
        found = mods.get(mod_id, [])
        if len(found) != 1 or found[0]["version"] != expected_mod_version:
            errors.append("Unexpected mod/version: " + mod_id + " " + repr(found))
    for mod_id in set(mods) - set(mod_versions):
        errors.append("Unexpected embedded mod: " + mod_id)
    for mod_id in OPTIONAL_IDS.intersection(mods):
        errors.append("Optional mod must not be embedded: " + mod_id)
    return {"passed": not errors, "artifact": str(jar_path.resolve()),
            "sha256": hashlib.sha256(root_bytes).hexdigest(), "bytes": len(root_bytes),
            "expected_wolfism_version": mod_versions["wolfism"], "nested_library_count": len(nested),
            "mods": mods, "nested_libraries": nested,
            "license_source_files_checked": len(REQUIRED_LICENSE_SOURCES),
            "source_download_record_checked": True, "publication_scan": publication_scan,
            "graphics_backend": "Wolfism native Minecraft particles; no bundled graphics library",
            "removed_graphics_checked_recursively": True, "sound_resources": sound_resources, "errors": errors,
            "scope": "Archive integrity and metadata only; actual installed client/server startup is a separate test."}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    parser.add_argument("--report", type=Path)
    parser.add_argument("--expected-version", help="Defaults to mod_version in this project\'s gradle.properties")
    args = parser.parse_args()
    try:
        report = audit(args.jar, args.expected_version)
    except (OSError, KeyError, ValueError, TypeError, IndexError, zipfile.BadZipFile) as exc:
        report = {"passed": False, "artifact": str(args.jar), "errors": [str(exc)]}
    text = json.dumps(report, indent=2) + "\n"
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(text, encoding="utf-8")
    print(text, end="")
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
