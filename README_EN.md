# ME Parallel Compat

A compatibility and enhancement mod for Minecraft 1.21.1 and NeoForge 21.1.x (Java 21). Mod ID `me_parallel_compat`, current version **0.21.1**, by Cloud-Player-Beast.

Its main purpose is to make the parallel control hatches of `miparallelhatch` work together with the pattern provider system of Modern Energistics on Modern Industrialization machines. On top of that it adds several ready-to-use pattern providers and I/O hatch variants, plus optional enhancements for players who install other common add-on mods.

## Features

### Parallel processing (core)

- When a Modern Industrialization machine uses a `miparallelhatch` parallel control hatch and is supplied by Modern Energistics pattern providers, a parallel batch of multiple copies completes correctly and keeps receiving materials instead of stalling after one batch.
- If the machine sits idle for a long time partway through, supply recovers automatically.
- Only machines that actually process multiple copies in parallel are affected; ordinary machines are left alone.

### Batch input (optional enhancement, requires Thunderbolt)

- With Thunderbolt installed, Modern Energistics pattern providers can push several copies of materials into an idle Modern Industrialization machine whose output is empty in one go, instead of feeding one copy at a time.
- While the machine is busy or its output has not been cleared, no extra materials are pulled.
- The actual batch dispatch is issued by a scheduler that supports it; for example, with AE2LT also installed, AE2LT can dispatch a batch of multiple copies.
- Without Thunderbolt this enhancement is inactive; everything else keeps working.

### Tesseract API compatibility (optional enhancement, requires Tesseract API)

- With Tesseract API installed, its modular crafters work with Modern Energistics batch completion handling, so the changes in Tesseract API 1.12.23 do not stop the game from starting or leave modular crafters unable to keep crafting.
- Without Tesseract API this enhancement is inactive; everything else keeps working.

### Mirror Pattern Provider and binding tool (core feature)

The **Mirror Pattern Provider** (block ID `modernenergistics:mirror_mi_pattern_provider`; shapeless recipe: `modernenergistics:mi_pattern_provider` + glass + redstone) is placed next to machines like any pattern provider and feeds adjacent Modern Industrialization machines from its master's patterns, handling product return as usual. It has no pattern slots of its own:

- Patterns, priority and settings such as blocking mode, terminal visibility and recipe lock all follow the bound **master pattern provider**, and sync automatically when the master changes.
- Right-clicking the mirror opens the master's own screen; an unbound mirror or an unavailable master only shows a hint.
- The mirror does not produce pattern items you can take, and it is not listed among pattern providers in the terminal.
- If the master is removed or its chunk unloads, the mirror pauses; it resynchronizes when the master is back.
- Valid masters: AE2, ExtendedAE and Modern Energistics pattern providers (blocks or cable parts); with AdvancedAE installed, AdvancedAE pattern providers can also be bound. A mirror cannot be the master of another mirror.
- Upgrade cards: with AppliedFlux installed, its grid induction card and similar cards can be installed on the mirror; with ExtendedAE installed, its upgrade cards can be used as well.

The **Mirror Pattern Binding Tool** (item ID `modernenergistics:mirror_mi_binding_tool`; crafted from 4 iron ingots and 1 comparator, comparator in the centre):

1. Right-click any pattern provider that can serve as a master (no sneaking needed) to select it; the chat shows its coordinates.
2. Right-click the Mirror Pattern Provider to bind it to the selected master. If the master's chunk is not loaded yet, a message says it will sync automatically later.
3. Once bound, right-click the mirror to open the master's screen.
4. Sneak + right-click the mirror to unbind it and clear the mirrored patterns.
5. Sneak + right-click the air to clear the master remembered by the tool.

Sneaking and right-clicking a block that is not a mirror is passed through to the block as usual — for example, Modern Energistics' own pattern providers still use sneak + right-click to toggle "lock recipe (keep overclock progress)".

### Simple and Pigmee Pattern Providers (core feature)

Two independent pattern provider blocks. Like Modern Energistics' own pattern providers, they push pattern materials into adjacent Modern Industrialization machines and handle product return:

- **Simple Pattern Provider** (`modernenergistics:simple_mi_pattern_provider`): 5 pattern slots, with the look of the AE2 Crystal Science simple pattern provider screen. Shapeless recipe: `modernenergistics:mi_pattern_provider` + `ae2cs:simple_pattern_provider` + `modern_industrialization:analog_circuit`.
- **Pigmee Pattern Provider** (`modernenergistics:pigmee_mi_pattern_provider`): 3 pattern slots, with its own Pigmee-style screen. Shapeless recipe: `modernenergistics:mi_pattern_provider` + `pigmeecraft:pigmee_pattern_provider` + `modern_industrialization:digital_circuit`.

The full panel look and crafting ingredients of these two providers come from AE2 Crystal Science (`ae2cs`) and Pigmee Craft (`pigmeecraft`) respectively. Install the matching mod to craft the provider and see its panel background properly; without it, everything else keeps working.

### EV and Superconductor I/O Hatches (core feature)

Two higher-capacity Modern Energistics bridge hatches for exchanging items, fluids and energy between multiblocks and the Modern Energistics network. They work like Modern Energistics bridge hatches, including product return and recipe lock, and accept energy cables or energy sources up to their own tier.

| Name | Block ID | Energy buffer | Capacity per fluid slot |
| --- | --- | --- | --- |
| EV I/O Hatch | `modernenergistics:ev_me_io_hatch` | 4,915,200 EU | 4,096,000 mB |
| Superconductor I/O Hatch | `modernenergistics:superconductor_me_io_hatch` | 76,800,000,000 EU | 16,384,000 mB |

Crafting (shaped, 3×3):

- EV I/O Hatch: 4 × `modern_industrialization:annealed_copper_cable` in the four corners, 4 × `modern_industrialization:highly_advanced_machine_hull` on the four edges, 1 × `modernenergistics:me_io_hatch` in the centre.
- Superconductor I/O Hatch: 4 × `modern_industrialization:superconductor_cable` in the four corners, 4 × `modern_industrialization:quantum_machine_hull` on the four edges, 1 × `modernenergistics:me_io_hatch` in the centre.

With `mi_oversize_hatch` installed, Modern Energistics bridge hatches (including these two new ones) can also take its item stack upgrades, raising the per-slot item limit from 64 to 64 × (1 + upgrade multiplier).

## Requirements

### Required (the mod cannot load or work properly without all of these)

| Requirement | Mod ID | Version |
| --- | --- | --- |
| Minecraft | `minecraft` | 1.21.1 |
| NeoForge | `neoforge` | 21.1 series (`[21.1,)`); this release is built with 21.1.262 |
| Java | — | 21 |
| Modern Industrialization | `modern_industrialization` | Required; this release is built against 2.5.12 (no additional version range imposed) |
| Modern Energistics | `modernenergistics` | Required; this release is built against 1.0.0 (no additional version range imposed) |
| miparallelhatch | `miparallelhatch` | Required; this release is built against 1.1.12 (no additional version range imposed) |
| Applied Energistics 2 | `ae2` | `[19.2.17, 20)`; this release is built against 19.2.19 |

The NeoForge and Minecraft ranges above are the runtime requirements declared by this mod. In addition, Modern Industrialization itself requires Grand Power (this release is built against 3.0.0) and other prerequisites; install them as Modern Industrialization requires. This mod does not declare those transitive prerequisites again. Transitive prerequisites of optional mods (for example, libraries required by AdvancedAE) are declared by those mods themselves; follow their instructions.

### Optional (install as needed; the matching enhancement only works with the mod installed)

| Optional mod | Mod ID | Version used for this release | What it enables |
| --- | --- | --- | --- |
| AdvancedAE | `advanced_ae` | 1.6.12 (built against) | AdvancedAE pattern providers can be chosen as the master of a mirror |
| mi_oversize_hatch | `mi_oversize_hatch` | 1.0.4 (built against) | Item stack upgrades for Modern Energistics bridge hatches (including the two new ones), raising the per-slot item stack limit |
| Tesseract API | `tesseract_api` | 1.12.23 (built against) | Keeps Tesseract API's modular crafters compatible with Modern Energistics batch completion, avoiding startup failure or stalled crafting caused by the version difference |
| Thunderbolt Core | `thunderbolt` | 2.0.3 (built against) | Batch input for Modern Energistics pattern providers: several copies pushed into an idle machine at once |
| AppliedFlux | `appflux` | Determined by that mod (no version pinned here) | The mirror can take AppliedFlux's grid induction card and similar upgrade cards |
| ExtendedAE | `extendedae` | Determined by that mod (no version pinned here) | ExtendedAE pattern providers can serve as a mirror's master, and its upgrade cards can be used on the mirror |
| AE2LT | `ae2lt` | Determined by that mod (no version pinned here) | When installed together with Thunderbolt, AE2LT's batch scheduler can issue batch input of multiple copies through Modern Energistics pattern providers |
| AE2 Crystal Science | `ae2cs` | Determined by that mod (no version pinned here) | Panel look and crafting ingredient for the Simple Pattern Provider; install it to craft that provider and see its panel properly |
| Pigmee Craft | `pigmeecraft` | Determined by that mod (no version pinned here) | Panel look and crafting ingredient for the Pigmee Pattern Provider; install it to craft that provider and see its panel properly |

For mods without a pinned version, this mod declares no specific version requirement; follow each mod's own game-version and prerequisite requirements. How they work together: AE2LT's batch input needs Thunderbolt installed as well; AdvancedAE and ExtendedAE only appear as optional masters when installed.

## Installation

1. Prepare Minecraft 1.21.1, NeoForge 21.1.x (this release is built on 21.1.262) and Java 21 on both client and server.
2. Install every required prerequisite listed above, together with the transitive prerequisites they need.
3. Install optional prerequisites as needed; without them only the matching enhancements are unavailable, and the core features keep working.
4. Put `me_parallel_compat-0.21.1.jar` into the `mods/` folder on both client and server; single-player only needs the client. Because the mod adds screens and menus, make sure both sides use the same version of the jar in multiplayer.
5. This mod does not contain any third-party mod's classes or resources, and it does not replace or rewrite other mods' files.

## Source and license

- Author: Cloud-Player-Beast; mod ID `me_parallel_compat`; current version 0.21.1.
- License: **All Rights Reserved**. The public source is provided for build review, collaboration and troubleshooting only; it does not grant permission to redistribute, upload, publish commercially or create derivative distributions. Do not republish the source or built artifacts without the author's explicit permission.
- Third-party mods (Modern Industrialization, Modern Energistics, Applied Energistics 2, AdvancedAE, Tesseract API, Thunderbolt, miparallelhatch, mi_oversize_hatch, AppliedFlux, ExtendedAE, AE2LT, AE2 Crystal Science, Pigmee Craft, Grand Power and others) own their classes, textures, names and jars. This project does not include them or grant any rights to them; obtain them from their official channels.
- Feedback: https://github.com/Cloud-Player-Beast/me-parallel-compat/issues

## Building (for developers)

Java 21 is required; the Gradle launcher scripts are included in the repository. Before compiling, supply the third-party compile jars listed in [libs/README.md](libs/README.md) yourself; third-party jars are not distributed with this repository.

## Version notes

See [CHANGELOG.md](CHANGELOG.md). 中文说明：[README.md](README.md).
