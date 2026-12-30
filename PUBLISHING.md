# Publishing Wolfism 1.0.0

The replacement release is prepared for free distribution without monetization.
Publishing or submitting it to a hosting service is a separate action.

## Native effects and moderation

Wolfism now implements its effects through Minecraft's native particle system, with
Wolfism-authored renderer code and textures. Photon, LowDragLib2, KilaGraph, Kotlin
and Taffy are not bundled or required. This removes the previous graphics stack's
runtime and redistribution footprint while retaining one Wolfism download.

The earlier CurseForge file was pending manual review without a Photon-specific
rejection. A later file was explicitly rejected for executable/batch files: four
Windows Gradle launchers were inside the bundled TerraBlender development-source ZIP.
That ZIP is now excluded from runtime resources; complete source is linked separately. Removing those libraries is a packaging choice, not evidence that
they caused the delay, and it does not guarantee approval or a particular review time.
The original authored contours and palettes remain, but the new rendering and textures
are not promised to be pixel-identical.

## Licenses and attribution

Ronm19's original Wolfism work, including the replacement renderer and textures, is
MIT-licensed. The 480 active audio recordings retain their source licenses and credits.
TerraBlender 26.1.0.2 remains the only bundled runtime library and retains LGPLv3.
Keep LICENSE, WOLFISM_AUDIO.md, TerraBlender's LGPL and accompanying GPL texts,
NOTICE and PROVENANCE records intact. Complete matching source is available from
the exact upstream commit linked in the notice. Include the source-download
paragraph in [CurseForge upload notes](docs/CURSEFORGE_UPLOAD.md) beside the public
binary, and maintain source availability as required by GPLv3 section 6(d).

The removed graphics libraries' terms do not apply to code or assets newly authored
for Wolfism. Historical releases containing those libraries retain their own terms;
this replacement does not relicense or rewrite those earlier artifacts.

## Source publication

Use a clean export of the current maintained working tree for a new public repository.
Do not push the existing local Git history as the cleaned source: an older commit still
contains twelve excluded recordings with undocumented provenance. No history was
rewritten, and a local remote-tracking reference does not establish whether those files
are public on a remote server.

A new 1.0.0 source export should omit Git history, IDE settings, builds, run folders,
caches, private backups, the retired recordings and removed graphics libraries. Retain
the Gradle wrapper, current sources, generated resources, tools, documentation, all 480
active clips, TerraBlender's license texts, and exact corresponding-source links. Export the working
tree, including maintained files absent from an old Git index; do not reuse an older
source ZIP as if it represented this replacement.

Do not publish private backups or older artifacts as part of this release. Some old
copies contain the retired recordings or the former graphics library bundle.

## Verification scope

Use the replacement artifact's SHA-256 and its own release results. Earlier logs
belong to earlier artifacts, even where gameplay code is unchanged. An archive audit
is not a runtime test, and earlier visual checks do not establish the appearance of
the native renderer. Preserve any actual remaining warnings and test limitations in
the final report; do not label the new build validated before its checks finish.
