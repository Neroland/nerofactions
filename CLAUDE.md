# Project context for AI coding agents — nerofactions

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> `CLAUDE.md` and `AGENTS.md` are kept identical; update both together.

## The mod

- **NeroFactions** is the reputation and allegiance mod built on Neroland Core. The source is
  **0.17.0**, with seven factions, a Registry, a daily Contract Board, outposts,
  equipment sets, seven signature machines, faction territory and a requester-scoped schema 3 link module.
  The changelog lists the deferred signature features.
- **Deeds (0.17.0).** `progression/FactionDeeds` reports to Core's deeds each time (contracts, outposts, terminal trades; an
  id is never renamed), and `data/nerofactions/neroland_seasons/` ships NeroTrophies' season challenges over them
  (`SeasonDataTest`).
- **Territory (0.15.0).** `territory/`: sectors of 16x16 chunks per dimension with influence 0..1000 per faction (pure
  rules in `SectorRules`, `FrontRules`, `TerritoryMap`; facade `Territory`). The store `nerofactions:territory`
  (`TerritoryState`, through `SavedDataRecovery`) is world data: never put a player in it, never load a chunk for it, at
  most 2048 sectors a dimension and 64 drifted a tick. A sector is created only by `Territory.outpostFound`, when a player
  stands inside a generated outpost (`/place structure` leaves no structure record, so such an outpost is never found; the
  gallery capture's `outpost` command records one). Record gates `first_sector_turned` and `front_won` are never read for
  access. The War Table draws through Core's hologram helper. Generated assets: `tools/gen_territory.py` and
  `tools/gen_textures.py` (`--check`); edit the Python. Link schema 3 (`territory` section). `ShippedSourceConsistencyTest`
  allows no range expressions in `//?` blocks: chain `if <a` / `else if <b`.
- **Demo exhibit (0.14.0).** `demo/NeroFactionsDemoModule` is the exhibit for Core's Nero Mods Demo world (`>=26.3` only).
  It poses the gallery's residents, armour and banners through `command/FactionGallery` and places the shipped Space
  Guild outpost template without a structure start, so a visit is never recorded. After a change to an outpost, a
  machine or the gallery helpers, check it with `:fabric:26.4.1:captureDemo` (shots in `demo_shots.json`, images in
  `art/demo/`).
- Mod id: **`nerofactions`**. Package root: `za.co.neroland.nerofactions`.
- Core pin: **1.42.0**. Targets Minecraft **1.20 through 26.4.1** (`mc_versions`), across Fabric, Forge (all but
  1.20.5, which Forge has no release for) and NeoForge (1.20.2+) (60 cells). The development
  and runtime acceptance target is 26.4.1. Java 25 builds 26.x; 1.20.5-1.21.x target Java 21 bytecode, 1.20-1.20.4 Java 17.

## Working rules

- **Keep responses concise and direct** — minimal verbosity, minimal formatting.
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data; minimise data, set retention limits, support export/erasure and opt-out.
- **NEVER commit or push automatically.** Leave changes **staged**; the developer reviews and commits
  with native git (the source of truth).
- **Use relative paths only** — never hard-code machine-specific absolute paths in committed files.
- **Never run commands against production databases.** Treat any DB command as illustrative.

## Repo layout — flattened cross-loader build

- **The build IS the repo root.** `common/` (shared source spliced into every node), `neoforge/`
  (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the root
  `build.gradle.kts` is inert, kept only so Dependabot finds the Gradle project), `gradle.properties`, `gradlew`, `gradle/`. Every build script is **Kotlin DSL**
  (`.gradle.kts`); each loader's `build.gradle.kts` is the central script for all of its nodes.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (every `mc_versions` entry per loader, minus NeoForge 1.20/1.20.1 and Forge 1.20.5). `common` is
  NOT a node — its source is spliced via `rootProject.ext.commonJava` / `commonResources`. Dependency pins
  live in `gradle.properties` as `*_version_<mc>` keys; `mc_versions` in `gradle.properties`.
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the 26.4.1 state (the main target, always the newest Minecraft line), and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).

- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what this mod does differently, through the `neroland { }` extension. Change shared build
  behaviour in neroland-gradle, not here; plugin and loader-tool versions are pinned there.

## Build & verify

- Build the cells with the Gradle wrapper, e.g. `./gradlew :fabric:26.4.1:build` or selected 26.x cells:
  `:neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build :forge:26.1.2:build :forge:26.2:build :forge:26.3:build
  :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build`.
- Static analysis: `./gradlew :fabric:26.4.1:ecjCheck` (the VS Code Problems panel, via `tools/ecj.prefs`).
  The task only FAILS on errors.
- A Cowork agent sandbox cannot decompile Minecraft — run builds natively (or via the local gradle MCP)
  on the developer's machine.
- **Verify the cells build before marking a task done.** Never sign off on an uncompiled change.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does not run datagen.
  Validate JSON after edits.
- **Block textures go through `tools/neroland_style.py`** (`save_block` in the generators, `--check` to verify). It keeps
  every pixel's colour and only changes shading; natural blocks are skipped by name. Never run a hue change over a block.
- **Platform seams via ServiceLoader (no Architectury).** Put loader-agnostic code in `common/`; ship one
  impl per loader plus a `META-INF/services` entry. Keep `common/` free of `net.neoforged.*` /
  `net.fabricmc.*` / `net.minecraftforge.*` imports.
- Loader entry points: `NeroFactionsFabric` (+ `NeroFactionsFabricClient`), `NeroFactionsForge`,
  `NeroFactionsNeoForge` — each calls `NeroFactionsCommon.init()` during construction.
- NeoForge/Forge debug tasks use `-PnerofactionsDebug`; Fabric Loom honours Gradle `--debug-jvm`.

## IDE (VS Code) run & debug

- Workspace: **`nerofactions.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (live Buildship/Loom import is disabled —
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload
  VS Code. Per-node Eclipse project names are `nerofactions-<loader>-<mc>`.
- **Run/Debug** a cell from `tasks.json` / `launch.json`.

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for NeroFactions (features, blocks/items, machines, progression, recipes, FAQ).
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- **The wiki is PUBLIC**: `wiki.yml` publishes `wiki/*.md` verbatim to the GitHub wiki with a CI
  guard**. Never reference private planning files (plans/prompts/internal checklists), never use
  `../` links (they break on the published wiki — link repo files by full GitHub URL), and keep the
  tone player/server-admin facing.
- The wiki is **per-mod** — document only NeroFactions here; cross-mod / ecosystem concepts belong in the
  relevant other mod's own wiki.

## DO NOT

- Commit or push automatically — leave changes staged for the developer.
- Hard-code absolute machine paths in committed files.
- Add loader-specific code to `common/` — use the platform seams.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
