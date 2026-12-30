# Wolfism visual effects

The detailed Minecraft style pass replaces the first pass's twelve generic burst recipes with **60 named wolf palettes and 14 contour motifs** rendered by Wolfism through Minecraft's native particle system. Identity still comes from the existing wolf and ability: frost forms crystal fans, storm uses broken lightning strokes, celestial wolves use halos/crescents, roots branch along the ground, magic draws angular runes, fire rises in cinder strands, and physical wolves produce brief claw/fang/shard marks. Existing damage, targeting, cooldowns, beam renderers and ability duration remain authoritative.

The contour appears first, a smaller accent follows two ticks later, and a few individual flecks disperse. Glow is restrained and restricted to magical profiles; smoke is translucent. Natural wolves do not acquire permanent magic auras. Primordial remains a physical instinct-driven hunter: earthy claw marks, without supernatural glow or root spells.

## Installing and building

Wolfism **1.0.0** targets Minecraft **26.1.2**, NeoForge **26.1.2.94 or later**, and Java **25**.
Run `gradlew.bat build` with a Java 25 JDK. Install the resulting
`build/libs/wolfism-1.0.0.jar` on both the client and dedicated server.

The effects renderer and its textures are authored for Wolfism. No Photon, LowDragLib2,
KilaGraph, Kotlin or Taffy graphics runtime is packaged or required. TerraBlender
**26.1.0.2** remains bundled for world generation; Waystones remains optional and
separate. See [runtime details](WOLFISM_RUNTIME.md).

The native renderer preserves the authored palettes, contour motifs, network budgets
and gameplay triggers. New textures and Minecraft's particle rendering can change
softness, glow and blending; the migration does not promise pixel-identical results.
The dedicated server sends Wolfism's bounded effect descriptions without initializing
an external graphics editor or its client-only registries.

## Actual integration and coverage

* **572 existing emission calls** across named wolf and gameplay-event sources now carry their species identity. The shared adapter also covers staff, holiday/base and shared events.
* The inventory identifies **89 count-one call sites**. Supported elemental/magical samples now use batched native geometry; structured colored samples remain vanilla. Multiple samples from an authored beam/circle become one emitter, retaining the world-space samples. Very long paths use an endpoint-preserving bounded sample reservoir.
* Successful damage creates a species-specific impact via the actual NeoForge post-damage event. This covers all sixty wolves, including the five natural wolves whose classes had no original effect calls. Failed/cancelled hits never create false hit feedback.
* Actual wolf-owned projectile launches get a short muzzle cue; moving projectiles receive a sparse sampled trail every four ticks. Loaded projectiles do not replay launch cues.
* Six presentation tiers distinguish a tiny passive detail, a cast contour, a path, an area edge, an impact, and a major burst. Existing raw emission counts/spreads choose the adapter tier; this does not reclassify or change gameplay ultimates.
* Hearts, hit/status icons, structured dust colors, block/item fragments, zero-count directed velocity and unsupported particle types keep their precise vanilla data. Existing purely client-side ambient and dedicated beam renderers remain.

## Performance and networking

The viewing range is **48 blocks**. Source-aware per-tick batching precedes network admission, so a single large ability cannot fill the budget with one packet per point. The server allows **24 packets per observer per tick**. Both server and client give successful emergency rescues a small bounded share (server: at most four of 24; All/Decreased/Minimal client: four/two/one). Three quarters of the remaining slots prefer cast, impact, area, ultimate and authored beam signatures. Sources rotate within that share; the remaining share first visits wolves that have not received a slot, including sources producing only quiet decoration. The fallback for non-entity/shared events groups by species and spatial cell.

Minecraft's All / Decreased / Minimal particle settings allow **16 / 8 / 3 effect runtimes per client tick**, with reduced contour sampling and fewer layers at lower settings. Hard limits are **80 active effects** and **2,400 reserved live particles**. No runtime loops; visible lifetimes are 8 to 28 ticks plus at most three ticks of layer delay. Finished effects and all old-world effects are removed. Under load, cosmetic detail can be dropped without affecting gameplay.

The server holds at most 128 source buckets and eight merged groups per source. Pack admission rotates instead of favoring the first wolf that happens to tick. A long path carries at most 32 relative samples. Dimension, finite coordinates, packet enum values, species length and geometry bounds are validated. The protocol version is now 3, so client and server need matching Wolfism builds.

## Attribution and asset provenance

The native particle renderer, effect definitions and procedural particle textures are
Wolfism-authored. The package does not copy or reference the former graphics library's
textures or code. Wolfism's original work retains its MIT license.

TerraBlender remains an unmodified LGPLv3 library. Its license, GPL text, matching
release source download, credit and replacement instructions remain included. Audio
recordings retain their separate source attributions; see [audio details](WOLFISM_AUDIO.md).
Machine-readable library hashes are in `META-INF/licenses/wolfism-runtime/PROVENANCE.json`
inside the packaged JAR. See [runtime notices](WOLFISM_RUNTIME.md).

This change removes the former graphics library's runtime and redistribution footprint.
It does not guarantee hosting approval. New-build archive and runtime checks must use
the 1.0.0 artifact's own hash; earlier visual results describe the previous renderer.

## Emergency rescue confirmations

Salva Last Stand and Grave Death Interception now explicitly identify the real rescuing wolf when a save succeeds. Their main confirmation burst becomes one eight-particle open bracket in the species accent, lasting eight ticks, just above the saved ally. Four of the existing 80 runtime slots and 32 of the existing 2,400 particle slots remain available for these cues; ordinary effects use the remaining 76/2,368. This replaces existing large confirmation bursts, while retaining their original sounds, hearts, outline, connecting path and all gameplay costs. Minimal can carry a four-cue wave across four ticks. Unadmitted emergency cues expire after six client ticks; larger or sustained rescue storms are still best-effort within the hard caps. Ordinary signature sources keep their source-fair share.
