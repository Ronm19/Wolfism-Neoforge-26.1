# CurseForge upload notes

Upload `wolfism-1.0.0.jar` as a Minecraft 26.1.2 NeoForge mod. This is a packaging
correction for the rejected batch-containing artifact; gameplay and assets are unchanged.
Do not upload the development source ZIP as the playable mod.

## Include beside the public file

Wolfism bundles the unmodified TerraBlender 26.1.0.2 library by Glitchfiend under
LGPLv3. Complete corresponding source, including its original build scripts:
[Download the exact source](https://codeload.github.com/Glitchfiend/TerraBlender/zip/f0992b3939d9617b0d6a5bc8d0a4be8660003d02) or
[browse commit f0992b3939d9617b0d6a5bc8d0a4be8660003d02](https://github.com/Glitchfiend/TerraBlender/tree/f0992b3939d9617b0d6a5bc8d0a4be8660003d02).
Source ZIP SHA-256: `dbe0ac91f3e99df41d2da5caae1c05fd22d4fc27ca39a204e574615ddb35582e`.
Wolfism's JAR retains the LGPL/GPL license texts, attribution, provenance and
library replacement instructions. Wolfism's own work is MIT-licensed; recordings
retain their separate notices. No external VFX library is required.

## Changelog

- Remove a development-source ZIP containing four Windows batch launchers from
  the runtime JAR; provide exact corresponding-source download directions instead.
- Add recursive executable/script archive checks to the build and release audit.
- Preserve all gameplay, models, textures, native effects, active audio and the
  unmodified TerraBlender runtime library.

## Source availability

Keep the source-download paragraph above beside the public binary. GNU GPLv3
section 6(d) permits equivalent source access on a third-party server; the
distributor remains responsible for availability. A full hash-verified source
copy is retained privately so access can be restored if the upstream URL changes.
No file was submitted by this cleanup. Hosting approval remains CurseForge's decision.
