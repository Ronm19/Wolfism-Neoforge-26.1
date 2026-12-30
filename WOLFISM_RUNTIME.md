# Wolfism 1.0.0 runtime package

## Installation

Use Minecraft **26.1.2**, NeoForge **26.1.2.94 or later**, and Java **25**.
The Survival Lab profile uses NeoForge **26.1.2.109**. Install the single
`wolfism-1.0.0.jar` in the client and server `mods` folders. NeoForge discovers its
unchanged embedded TerraBlender library automatically. No separate effects library is
needed: Wolfism renders its own effects through Minecraft's particle system. Modpacks
that select another TerraBlender version need their own compatibility check.

Public Wolfism 1.0.0 uses the Minecraft/NeoForge family introduced during the
internal builds after Wolfism 1.1.1. The supported Waystones release needs this newer
family. Public release numbering starts at 1.0.0; older 1.2.x test reports retain their
original build numbers. Back up a world before opening it in a newer Minecraft installation.

Waystones is optional and remains a separate user choice. For the tested combination,
install Waystones **26.1.2.16**, Balm **26.1.2.14**, and Shogi **26.1.2.8** on both sides.
Their official Modrinth version identifiers are `VaeMtOuU`, `XfUUh0yW`, and `LVd3JsbR`.
None of those optional mods, their sources, or their API classes are bundled with Wolfism.

Both client and server need the same Wolfism build. Public 1.0.0 retains version 3
of the custom effects channel, introduced in internal test builds starting at 1.2.1
for emergency rescue cues.

## Companion controls and Waystones

Right-click with the Wolf Staff to open the non-pausing command menu. Right-click
an owned Wolfism wolf with the Staff to open with that individual selected. Opening,
selecting or searching issues no command. Choose All nearby for pack orders or one
wolf for its orders and manual ability cards. Automatic Brain AI remains active;
manual requests share its existing cooldowns, resources, target checks and windups.
See the [Staff menu guide](docs/WOLF_STAFF_MENU.md) for the full controls and scope.

Without the Staff, right-click an owned wolf normally to sit it down or stand it up. That individual
order releases its previous Staff command, including Staff SIT, so the Staff no
longer immediately reverses the manual order. Use the Staff again to give it a new
pack command. Feeding, dyeing and armor interactions keep the current Staff order.

With Waystones installed, completing an ordinary trip automatically brings owned,
standing Wolfism companions within 24 blocks. Wolves ordered to sit stay behind.
Waystones prepares destination chunks and waits briefly for their entity data before
companion transfer. A safe landing area is required; a blocked or canceled transfer
leaves the original wolf in its source dimension. A short message reports the number
that arrived and any eligible companions that could not travel. Another player's
wolves are not enrolled. Recovery, NoAI, riding and vehicle states are excluded.

The server's `wolfism-server.toml` provides `waystonesCompanions` (default `true`)
and `waystonesCompanionRange` (default `24`, allowed `4` to `48`). This Wolfism feature
works independently of Waystones' general pet-transport toggle. It respects actual
Waystones trip checks, cancellation and entity teleport denial rules. Turning the
Wolfism feature off leaves Waystones' own generic pet and leash rules in charge.
Waystones may separately carry leashed pets; its native leash transport is not
controlled by Wolfism's automatic standing-companion enrollment.

For a newly loaded Waystones destination,companion travel waits within the same Waystones transaction until its entity data is ready. If readiness cannot be established within the bounded wait, the trip reports failure before charging or moving the owner. Temporary loading requests expire and are released on completion or cancellation. A third-party mod using the direct synchronous teleport API can leave a companion home when a destination is still cold; the normal asynchronous Waystones route performs the readiness wait.

## Aquatic companions

When ordered to stand, Water and Drowned Wolves can follow their owner underwater
and toward a reachable shore. When the owner steps onto land, they keep swimming toward the
shore route's waypoints until they can walk out. Water Wolf's idle underwater
patrol yields at the existing 3.5-block owner-follow distance. Sitting commands,
combat/rescue priorities, movement speeds and the normal quadruped pose are preserved.

The aquatic regression checks cover flowing-water resistance, submerged breathing
and gravity, upward owner following, and entry/exit over a stepped shore. Controlled
pools and an ordinary-wolf movement comparison do not replace extended Survival play over
varied natural terrain or compatibility checks with third-party fluids.

## Temporary terrain and Halloween lighting

Magma's obsidian crossings and eruption magma remember the exact lava they replaced.
Cleanup continues independently of the creating wolf and survives a normal save and
restart. Unloaded terrain waits until its surrounding chunks are loaded; the cleanup
does not load chunks itself. Occupied crossings wait for travelers to leave. Claim
denials postpone restoration without discarding its saved record, and turning off
mob griefing stops new terrain creation without stranding previously authorized work.

Mining or replacing a temporary block relinquishes Wolfism's ownership, including a
successful player placement of the same block state. Harvesting does not also recreate
the original lava. The repair applies to newly recorded terrain: untracked blocks from
older builds cannot safely be identified and are not guessed or migrated.

Halloween's level-10 personal light ignores other recorded Halloween lights when
checking a daytime dark room, while still respecting sunlight, torches and other
external light sources. Daytime combat presentation remains active, and the coat
remains non-emissive. Shared lights keep their remaining owners; saved, expired lights
can be cleaned up without their original wolf after the surrounding terrain reloads.
Changed blocks and successful player replacements are preserved.

These records support ordinary saved-world restarts. They do not promise crash-atomic
transactions across Minecraft's independently written chunk and saved-data files.

## Contents and provenance

| Component | Release | Location in the package | License |
| --- | --- | --- | --- |
| TerraBlender | 26.1.0.2 | Wolfism's Jar-in-Jar directory | LGPLv3 |

TerraBlender is the only nested runtime library. Its binary remains byte-for-byte
unchanged. Its SHA-256 hash, official source URL, source commit and license/source
archive hashes are recorded in
`src/main/resources/META-INF/licenses/wolfism-runtime/PROVENANCE.json`; the same entry
is included inside the built JAR. `NOTICE.txt` beside it supplies credit and replacement
instructions. Complete matching source, including its original build scripts, is
available from the exact upstream download recorded in NOTICE and PROVENANCE.
The development-source archive is excluded from runtime resources because it
contains Windows batch launchers. The LGPL and accompanying GPL texts remain
included. Keep the source directions from [upload notes](docs/CURSEFORGE_UPLOAD.md)
beside the public binary and maintain corresponding-source availability.

Wolfism's own license applies to its own work. It does not remove the LGPL rights to
modify, replace, or reverse engineer TerraBlender to debug modifications. An
interface-compatible modified library can replace its separate nested ZIP entry;
there is no proprietary signature or encryption check. Update Jar-in-Jar and dependency
metadata if choosing a different compatible version. See the bundled NOTICE for full
instructions. The archive verifier identifies the distributed release bytes for QA;
it is not an installation or runtime restriction on modified libraries.

Photon, LowDragLib2, KilaGraph, Kotlin and Taffy are no longer bundled or required.
Their copied runtime/source/license resources and the old dedicated-server graphics
compatibility hook are absent from this package. The replacement particle renderer
and textures are Wolfism-authored; no former graphics texture is copied or referenced.

The 480 active custom wolf clips and their source attributions are unchanged.
Twelve unused legacy recordings with undocumented provenance were intentionally
excluded from the current source and release JAR: Creator's three underscore-named
growls and three howls, Primordial's three howls, and Wolf King's three howls.
They are retained only in a private backup outside publication and resource folders.
The current sound registry and dynamic voice lookup do not use them. The release
verifier rejects their return, missing active files, and unreferenced audio.

The chosen distribution remains free and without monetization. Preserve the retained
licenses and credits. The graphics-library removal does not guarantee CurseForge
approval; see [Publishing notes](PUBLISHING.md) for release and source-export guidance.

TerraBlender resolves from fixed CurseMaven file `7834071`, but a component-metadata
rule advertises its official `com.github.glitchfiend:TerraBlender-neoforge:26.1-26.1.0.2`
identity to Jar-in-Jar. This lets NeoForge recognize the same library when another mod
bundles it from the author's Maven publication. The upstream POM and every class/resource
were compared: only manifest build timestamps differ between those published binaries.
Wolfism keeps the original pinned binary unchanged. This mapping is specific to that
file/release and must be reverified when updating TerraBlender.

## Native effects and compatibility

The dedicated server sends the same bounded Wolfism effect descriptions; clients
render them using Wolfism's native particle implementation. The former graphics
library and its server-discovery workaround are removed. The three common gameplay
mixins for holiday spawn filtering and temporary block ownership, plus the client
wolf-surface mixin, remain registered. A fourth common accessor mixin exposes the
existing GoalSelector admission predicates and flag ownership so manual multi-tick
casts use their registered goals, original windups, priorities and cancellation.

The authored shapes, palettes and admission limits are retained, with new textures
and Minecraft-native blending. Visual similarity does not mean pixel-identical output.
A fresh 1.0.0 client/server check is needed before attaching runtime claims to this
artifact; earlier reports remain evidence for their original builds.

## Rebuilding

With a Java 25 JDK:

```text
gradlew.bat build
python tools/verify_runtime_bundle.py build/libs/wolfism-1.0.0.jar --report build/runtime-bundle-audit.json
```

Optional compile dependencies resolve from the official restricted Modrinth Maven
repository even without the runtime flag. Shogi's unchanged nested API is extracted
by `extractShogiApi` into a compile-only build directory. `-PwithWaystones` adds the
three optional mods to the local development runtime, for example:

```text
gradlew.bat -PwithWaystones runClient
```

The archive verifier checks exactly one unchanged nested TerraBlender library, one
copy of each required mod, exact version metadata, retained license integrity and pinned corresponding-source download metadata,
both-side dependency declarations and the gameplay/surface mixins. It recursively
rejects removed graphics libraries, code, resource namespaces and metadata references,
Windows executables/scripts inside any nested ZIP/JAR, unlisted JARs, and bundled optional Waystones/Balm/Shogi code. Sound-reference,
retired-audio and own-project license checks remain active. It verifies package contents; it is not a runtime restriction
on modified libraries.

## Optional Iris and Sodium pairing

For Iris 1.11.3 on Minecraft 26.1.2, use Sodium 0.9.1. Sodium 0.9.2 changes a rendering call used by this Iris release and can crash when entering a world. The Iris 1.11.3 / Sodium 0.9.1 pair passed a world-connection check with Wolfism 1.2.1, Waystones, Balm, Shogi, JEI and Jade. No shader pack was enabled during this check. Neither Iris nor Sodium is required by Wolfism.

See the [Iris rendering integration](https://github.com/IrisShaders/Iris/blob/26.1/common/src/main/java/net/irisshaders/iris/compat/sodium/mixin/MixinRenderRegionManager.java) and [official Sodium 0.9.1 release](https://modrinth.com/mod/sodium/version/UETw0GTI).
