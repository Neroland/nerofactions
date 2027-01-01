# Changelog

All notable changes to **NeroFactions** are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this
project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.18.0] - 2027-01-01

### Added

- The **Embassy** for NeroColonies 1.15.0 and later: a domed hall in three levels. The colony's owner picks one of the
  seven factions, an Envoy sends it goods from colony storage, and the owner gains standing with it.

### Changed

- Built against NeoForge 26.4.1.9-beta on Minecraft 26.4.1.

## [0.17.0] - 2027-01-01

### Added

- Faction contracts, outposts you find and terminal trades count towards NeroTrophies' Trophy Seasons: three season
  challenges.

### Changed

- Needs Neroland Core 1.42.0.
- Crash reports leave out more errors that another mod caused.

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.16.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading. Every block keeps its own colours.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`), which both texture generators
  use.
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.15.0] - 2026-12-25

### Added

- **Territory.** The seven factions hold sectors of 16 by 16 chunks around the outposts players find. Influence moves
  with contracts, Guard kills, faction wars and a small daily drift, and a sector changes hands once a new leader has
  kept its lead for a full day.
- **Open fronts.** Up to three contested sectors at a time are the server's fronts. While your faction is on one, the
  Contract Board offers a fourth daily contract that pushes it.
- **Home ground.** On ground your faction holds, Members get 10% better Trade Terminal rates, 20% more contract
  reputation and slower hunger, and Guards come to their defence. Ground held by a rival costs the rival surcharge.
- **Sector Standard**, a flag that shows who holds the sector it stands in, and the **War Table**, which projects the
  sectors around it.
- A small sector panel when you enter a sector. Turn it off or keep it on screen with `sectorPanelEnabled` and
  `sectorPanelSeconds`.
- Guards patrol the held sector around an outpost while a player is near.
- `/nerofactions territory`, and `/nerofactions territory set` for operators.
- Two map layers for map mods that read Neroland Core's map API: Faction territory and Contested ground.
- A `territory` section in the companion app module (schema 3) with the state of the sector you stand in.
- Two quests in the Standing chapter: turn a sector and win a front.
- Server settings for all of it under `territory*`; `territoryEnabled=false` turns it off.
- The gallery and the demo world exhibit show the new blocks.

### Changed

- Guards have their own body and a uniform for each faction instead of a vanilla mob's.
- The gallery now needs an empty 49 × 5 × 4 space.
- Requires Neroland Core 1.38.0.
- Builds against NeroEconomy 0.15.0 and Nerospace 2.21.1.

## [0.14.0] - 2026-12-24

### Added

- An exhibit in Neroland Core's **Nero Mods Demo** world (Singleplayer, then Nero Mods Demo), on Minecraft 26.3 and
  newer: a booth for each of the seven factions, a Faction Registry and Contract Board to try, the faction tools and a
  Space Guild outpost with a working Trade Terminal.

### Changed

- Requires Neroland Core 1.37.3.
- Builds against NeroEconomy 0.14.1.
- Updated the Neroland build plugins to 0.6.1.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroFactions.
- The banner inside every faction outpost hangs on the back wall instead of floating in a hole through it. Only newly generated outposts change.

## [0.13.1] - 2026-12-24

### Fixed

- **The game no longer crashes while loading on Minecraft 1.21.3.** The hook that applies the Salvager set's wear bonus
  looked for the durability check where Minecraft 1.21.1 has it, but 1.21.3 already uses the newer form.

### Changed

- Requires Neroland Core 1.37.1.
- Minecraft 26.4.1 is now the main development target; the other versions are unchanged.
- Dependencies: NeoForge 26.4.1.5-beta, Forge 1.20.6-50.2.17, 1.21.1-52.1.22, 1.21.11-61.2.6, 26.1.2-64.1.8,
  26.2-65.1.10, 26.3-66.1.13 and 26.4.1-68.0.2, Fabric API 0.170.0 for 26.3 and 0.170.1 for 26.4.1, NeroEconomy
  0.14.0 and Nerospace 2.21.0.
- Crash report tags `dist` and `runtime` are now named `mc_side` and `build`.
- Rewritten store page description: shorter, current, with a first-hour guide.

## [0.13.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.

## [0.12.5] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, NeroEconomy 0.13.2, Nerospace 2.19.3. Neroland Core 1.35.2 or newer is now required.

## [0.12.4] - 2026-12-17

### Fixed

- Forge 1.21 and newer: faction gear effects, the crafting and salvage hooks and the gear tooltips did not work. Forge reads mixin configs only from the jar manifest, which did not name them, so these mixins never ran there. The jar now lists them (Neroland convention plugins 0.6.0).

### Changed

- Dependencies: Neroland Core 1.35.2, Nerospace 2.19.3, NeroEconomy 0.13.2.

## [0.12.3] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: Nerospace 2.19.0, NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Forge 26.4-67.0.4, Neroland Core 1.35.1,
  NeroEconomy 0.13.1, Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API
  0.169.4+26.4, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.12.2] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.
  Tab completion goes through `CommandArguments.suggest` too, since 26.4 also rejects Brigadier's own suggestion
  providers.

### Changed

- Dependencies: Neroland Core 1.32.0, NeroSpace 2.14.0, NeroEconomy 0.12.0.
- Store page: drop the out-of-date alpha and beta labels.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.12.1] - 2026-12-10

### Fixed

- Crash reporting could crash the game. When another mod logged an error whose exception chain loops back on
  itself (an exception suppressed by its own cause), NeroFactions' log listener followed the loop until the stack
  overflowed, and the logging call that should only have reported the error threw instead. The listener now walks
  each chain once, stops after 64 exceptions, and never lets a failure of its own reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.12.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).
- Create compatibility (optional data, loaded only when Create is installed): the Faction Trade Terminal is tagged
  `create:non_movable`, so a contraption cannot carry an outpost's bound terminal away from its outpost. See the
  wiki page *Create compatibility*.

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), NeroEconomy 0.11.0, Nerospace 2.13.0, the Neroland convention plugins 0.3.0.

## [0.10.3] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.10.2] - 2026-12-02

### Changed

- Build: the Gradle scripts now apply the shared Neroland convention plugins (`za.co.neroland.*` from
  neroland-gradle) and keep only what NeroFactions does differently.

### Fixed

- Minecraft 26.x jars now name an upper Minecraft bound (`[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on Fabric), so a
  jar no longer loads on the next Minecraft line.
- Forge: the `forge` dependency in `mods.toml` is floored at the Forge build the jar compiles against, instead of
  the major version only.
- Forge: the bundled Sentry SDK is 8.64.0, the version the code compiles against (was 8.45.0).

## [0.10.1]

### Fixed

- Worn layer: faction armour now shows its worn layer on Minecraft 1.21.3. That line reads equipment models from
  `models/equipment/`, so the build now puts them there for it.

## [0.10.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.
- Minecraft 1.20.2 and 1.20.3 on NeoForge (20.2.93 and 20.3.8-beta).

### Known issues

- On 1.21.3 faction armour can be worn and protects as normal, but shows no worn layer (that line reads
  equipment models from a different folder).

## [0.9.3]

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts`
  and each loader's `build.gradle.kts`). The conversion is one to one: the jars, their contents
  and the build tasks are unchanged. The inert root `build.gradle` is now an inert `build.gradle.kts`, kept so Dependabot still finds the Gradle project.

## [0.9.2]

### Fixed

- Joining a server that runs an older NeroFactions (or none) no longer crashes the client with
  "Missing tag nerofactions:pattern_item/...". The faction banner-pattern items now provide no
  pattern when the server does not send their tag, instead of failing the join.

## [0.9.1]

### Added

- Minecraft 1.20 through 1.20.4 on Fabric and Forge, and 1.20.4 and 1.20.5 on NeoForge.
- NeoForge 1.20.5 uses loader 20.5.21-beta with Neroland Core 1.24.0 or newer.

## [0.9.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge.

### Changed

- Requires Neroland Core 1.23.0 or newer.

## [0.8.0] - 2026-11-22

### Added

- Your NeroFactions record is now part of Neroland Core's `/neroland data exportme` (Core 1.20.1): the same document as `/nerofactions data export`, for online or offline players. Nothing is written to disk or logged.

### Fixed

- Crash reports no longer go silent when another mod starts Sentry. NeroFactions now reports through its own isolated Sentry client instead of the shared global one, with the same opt-out, filtering and scrubbing. Tagged handled-exception reports now keep their tags.

### Changed

- Requires Neroland Core 1.20.1 or newer.

## [0.7.2] - 2026-11-26

### Added

- Discovered outposts on the map: every faction outpost you have stood inside stays on your world map after you leave, marked with your standing. Only your own discoveries are shown, never anyone else's. Outposts you have not entered yet still appear only while you are within 48 blocks. Shown by a map mod that reads Core's map registry.
- Record gates for trophy and quest packs: `nerofactions:outpost_found` (you have found an outpost), `nerofactions:contract_completed_10` (ten contracts completed) and `nerofactions:full_set_<faction>` for each of the seven faction armour sets.

### Privacy

- The outpost visit record now also keeps each outpost you entered (dimension, faction and the outpost's footprint), at most 256 per player. It is included in the data export, removed by data erasure and swept with inactive players like the rest of your faction data. Turning off outpost visit tracking in the config turns this off too.

## [0.7.1] - 2026-11-21

### Changed

- Hovering a gauge now shows what it is, how much, and the rate.

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.7.1** (previously 0.7.1-beta.1). Nothing else changes with the version label.

## [0.7.1-beta.1] - 2026-11-16

### Added

- Map layer through Neroland Core's map API: faction outposts appear on a map only while you are within 48 blocks of one (about what you can see), each marked with your own standing (hostile, neutral or friendly) as a label a map can draw as a badge, and as a colour. An outpost whose centre is out of reach is marked at the edge of it nearest you, so standing is never shown by colour alone. Shown by a map mod that reads Core's map registry; nothing changes without one.

### Dependencies

- Updated Neroland Core from 1.17.5 to 1.19.0 (1.19.0 adds the map API).
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated Nerospace from 2.0.0-beta.1 to 2.2.0.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.7.0-beta.2] - 2026-11-15

### Fixed

- Fixed a startup crash on NeoForge when both item durability overloads were present. The Salvager
  set bonus now adjusts durability loss once on Fabric, Forge and NeoForge.

## [0.7.0-beta.1] - 2026-11-13

### Added

- Standalone Contract Board with 42 data contracts, per-player daily selection, delivery/craft/kill/visit objectives, capped standing rewards and a daily reroll token.
  Delivery contracts accept plain items only: renamed, damaged or otherwise modified stacks are refused.
- Contract state is covered by export, erasure, recovery backups and inactivity retention.
- Seven custom loom patterns with faction-coloured item art, available as Inner Circle rewards.
- Seven faction armour trims. The Inner Circle rewards include enough matching templates and inlays
  to trim one four-piece set.
- A faction binding on Trade Terminals allows a counter to serve one faction. Hostile standing and
  Trusted rival membership cause refusal, and Member rivals pay the capped surcharge.
- Craftable Faction Registry with a membership menu, confirmation and server-configured penalty/cooldown previews.
- Server-side faction API with immutable views and capped event awards.
- Rift Blade, a Void Cult Member recipe. Eligible members can briefly blind a target and
  siphon two experience points from a hostile mob they kill with the blade.
- Seven shared first-contract milestones in the optional Standing quest chapter.
- Miner Union Quota Board. Members can deposit ores, ingots or raw metal blocks for
  capped trade standing and, when a credit provider is installed, credits.
- Union Breaker area pickaxe and Union Exosuit, with tier-gated effects.
- Space Guild Navigation Beacon, Guild Grapple and Guild Flight Suit.
- Void Altar rites and the Void Vestments armour set.
- Corporate Power Suit, Authority Environment Suit, Colonist Field Gear and
  Salvager Patchwork, each with a Trusted full-set bonus and a trade-off.
  The Corporate Power Suit gives 2/6/5/2 armour (15 total) and 0.5 toughness per piece.
  The Authority Environment Suit stops poison damage for an eligible wearer. The Salvager
  Patchwork bonus rolls a loot container's own loot table once more the first time the
  wearer opens it, placing the extra items into empty slots only.
- Salvage Scanner, a Salvagers Member recipe for finding nearby tagged landmarks.
- Salvagers Deconstructor, which recovers a capped share of ingredients from eligible,
  unmodified items with an unambiguous shaped recipe. Each player has a short
  half-second cooldown between uses.
- Terraforming Authority Survey Spade. Sneak-use to read the biome and temperature,
  with atmosphere and oxygen readings on compatible Nerospace worlds.
- Settler's Multitool with automatically selected axe, hoe and shovel mining behaviour.
  Its axe and hoe right-click actions need Free Colonists membership at Member standing;
  anyone else gets shovel behaviour on use.
- Free Colonists Community Workbench with a crafting grid, 27-slot shared storage,
  owner-managed access and player-data export and erasure.
- Terraforming Authority Atmosphere Processor. Authority members can use Core energy
  and reagents to convert one eligible surface per pulse within a bounded radius.
  Only natural ground converts (dirt to podzol or grass, sand and gravel to moss, saplings
  on grass or podzol); stone and building blocks are never touched. Every target is first
  checked through the loader's own block-break event, so protection and claim mods that
  listen to it can refuse the change. A refused target costs no energy or reagent.
- Corporate Contract Terminal with one rotating premium delivery per day, and an
  Executive Stamp that converts gold into transferable credit writs. NeroEconomy
  prices one rotating metal commodity using the configured weekly cap. Without a
  currency provider such as NeroEconomy the Stamp refuses and keeps the gold.
- Seven full-set and seven signature machine milestones in the optional Standing chapter.
- Seven naturally generated faction outposts, each with an Envoy, two Guards, a Registry,
  a Contract Board, a Trade Terminal and a patterned banner. Guards and Envoys are
  dismounted from boats and minecarts so they cannot be carried away from their outpost.
- Operator gallery command for previewing faction blocks, armour, banners and residents.
- Seven outpost discovery milestones for the optional Standing quest chapter.
- Outpost visit records retain only faction and dimension for export and NeroLink.
- NeroLink schema 2 contract and gear views, contract completion events and a daily reroll action.
  The reroll action is rate-limited before any game state is read. After a server restart, a
  retried request can be refused because the day's reroll was already spent; the `contracts`
  section shows the result.
- Owner-only in-game standing snapshots, including membership, cooldown and hostile-band status.
- `hostileBelowStanding` setting; the hostile band remains separate from the five reputation tiers.

### Changed

- Requires Neroland Core 1.17.5 or later across all supported Minecraft versions.
- Standing can become negative. Guards defend their Envoy and attack visitors below
  the configured hostile threshold or with Trusted standing in an enemy faction they joined.
- Killing an outpost guard costs standing with its faction and can grant capped combat
  standing with that faction's enemies.
- The new faction payloads require NeroFactions 0.7.0 on both client and server for the full in-game experience.
- Client standing caches clear on disconnect and refresh after online erasure.
- Wiki publishing checks for private planning references; unusable asset tasks were removed.
- Joining and leaving now happen at the Faction Registry; the commands remain for operators and accessibility.
- Erasure handles each of the seven persistent stores (reputation, membership, contracts,
  Miner Union quota, outpost visits, Community Workbench access and the Corporate ledger)
  independently, so one failing store no longer stops the others. It also clears the
  in-memory last-used terminal, the NeroLink request cache, Void Altar boons and
  Deconstructor cooldowns. The last-used terminal is also forgotten on logout.
- The data export now covers every store from the same list, including the Corporate
  daily ledger (`corporate_daily`), Community Workbench access (`workbench_access`) and
  the remaining Void Altar boon time (`void_boon_ticks_remaining`).

### Deferred

- Automatic, unattended atmosphere conversion is deferred; the Atmosphere Processor only
  runs on player-triggered pulses.
- Space Guild launch fuel discounts await a Nerospace fuel modifier hook; the discount
  seam is currently a no-op.
- The Salvage Scanner supports optional NeroRuins landmarks. It has no NeroEvents targets
  yet; those await structure tags from NeroEvents.
- Faction territory is not built.
- There is no claims API integration. The Atmosphere Processor relies on the loader's
  block-break events rather than a Neroland Core or NeroColonies claim API.
- NeroCompanion build-permission checks are not built.
- The Void Altar offers only the boon rite; the blink rite is not built.
- The Corporate Contract Terminal is a fixed rotation of three deliveries, not data-driven contracts.
- The contract format supports item rewards, but no shipped contract uses one.
- Known limitation: the Settler's Multitool's automatic mining-speed switch is not
  membership-gated; only its right-click actions are.

## [0.6.1-beta.1] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.6.0-beta.1] - 2026-10-30

First NeroFactions builds for Minecraft 1.21.x, NeroFactions' own creative tab, and recipe-book unlocks.
Existing worlds load unchanged. **Now requires Neroland Core 1.17.0 or later** on every Minecraft
version.

### Added

- **Minecraft 1.21.x builds.** NeroFactions now also builds for Minecraft 1.21.1, 1.21.4, 1.21.5,
  1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11, on NeoForge, Fabric and
  Forge, next to the 26.x jars. The 1.21.x jars need Java 21. Membership, reputation, the trade
  terminal, faction-gated recipes, optional NeroEconomy pricing, treasuries and sale reputation, the
  `/nerofactions` commands, saved data and player-data export and erasure work the same as on 26.x. On
  1.21.1 the recipes are converted to that version's format at build time.

### Fixed

- Crafting recipes now unlock in the recipe book the first time a player picks up one of their ingredients (1 recipe-unlock advancements, generated by `tools/gen_recipe_unlocks.py`; run it again after adding a recipe, `--check` verifies).

### Changed

- **Now requires Neroland Core 1.17.0 or later.**
- **NeroFactions has its own creative tab** (`itemGroup.nerofactions`): the trade terminal moved out
  of Neroland Core's shared tab, which now holds only Core's items.

## [0.5.1-beta.1] - 2026-10-18

### Fixed

- **Block and loot drops work as intended on Minecraft 26.3** (NeoForge, Fabric and Forge). Minecraft
  26.3 changed the loot-table file format and silently ignores the old one, so conditions and drop
  modifiers (explosion survival, door/slab block-state checks, drop counts, random chances) were skipped.
  The 26.3 builds now ship every loot table in the new format. 26.1.2 and 26.2 were not affected.

## [0.5.0-beta.1] - 2026-10-11

A quest chapter for NeroQuests, the personal milestones that drive it, and a faction-banner quest
hook. Requires Neroland Core 1.15.0. NeroQuests stays optional: without it the pack is inert data and
nothing else changes.

### Added

- **NeroQuests quest pack.** Ships a NeroQuests quest pack — chapter `nerofactions:standing`
  "Standing Among the Stars", 19 quests — that appears in the quest book when NeroQuests is
  installed; inert otherwise, no dependency. The chapter follows a player from `/nerofactions join`
  (*Sworn In*) through one hidden membership quest per faction into that faction's Inner Circle
  quest, covers the trade terminal (*Behind the Counter*, *Open for Business*), and keeps two
  server-wide world-log quests on the `nerofactions:reputation_tier` channel (*Word Gets Around*,
  *An Inner Circle Opens*). Completing *Sworn In* hands you your faction's banner through the
  `nerofactions:hook/banner_pattern` quest hook — delivered on your next login if you were offline
  or had not yet joined a faction.
- **Record gates.** NeroFactions now writes player-scoped Neroland Core progression gates as
  records of personal milestones: `nerofactions:sworn_in` (first successful join),
  `nerofactions:first_terminal_trade` (first completed terminal trade) and
  `nerofactions:<faction>_member` for each of the seven factions (opened on join, closed on leave).
  They carry no prerequisites and nothing in the mod reads them for access — membership and
  standing keep their own authoritative state — so quest packs and other Core-aware mods can observe
  them without touching NeroFactions. Written through Core 1.15.0's offline-capable gate API, so a
  join or leave applied while the player is offline still records.
- **Shipped-pack checks.** The test suite now validates the quest pack against the pack contract
  (keys translated, prerequisites in-pack, every referenced gate file shipped, server scope only
  where the chapter allows it) and checks the record and hook gates for the record shape.

### Changed

- **Requires Neroland Core 1.15.0** (was 1.13.0): the offline-capable player gate writes and the
  sourced threshold crossings below.
- Tier crossings on `nerofactions:reputation_tier` are now published with `nerofactions` named as
  the source mod (Core 1.15.0's `ThresholdEvents.fire(sourceModId, crossing)`), so listeners that
  ask who published a crossing get an answer. The crossing itself is unchanged: faction id as scope,
  tier ordinal as value, threshold and direction — never a player.

### Privacy

- The new record gates live in Neroland Core's progression store, keyed by player UUID like the
  existing inner-circle gates, and are covered by Core's export and erasure. No new store, no new
  logging; the quest hook logs its gate id only.

## [0.4.0-beta.1] - 2026-10-11

Faction treasuries, trade reputation from market sales and a credit counter on the trade terminal,
all through NeroEconomy 0.3.0's sibling API. NeroEconomy stays optional: without it NeroFactions plays
exactly as before.

### Added

- **Faction treasuries** (NeroEconomy 0.3.0 or newer). Each faction has a credit treasury held by
  NeroEconomy as a NeroFactions-owned account, keyed by the faction id. `/nerofactions treasury` shows
  the treasuries of your factions, `/nerofactions treasury dues <faction> <amount>` pays credits in
  (members only), and `/nerofactions treasury payout <faction> <player> <amount>` pays a member out.
  Payouts are for the faction's Inner Circle, who cannot pay themselves, and for operators. Refusals
  (not enough credits, unvested starting credits, a spent budget) show NeroEconomy's own message.
- **Trade reputation from market sales** (NeroEconomy 0.3.0 or newer). Selling one of your faction's
  speciality goods on the market earns trade reputation with that faction. Specialities are the
  faction's existing `trade` table (an item tag, or an item id), so packs need no new data. The trade
  weight, daily cap and enemy bleed apply. New config key `saleAwardBase` (default 1, `0` turns it off).
- **Credit counter on the trade terminal** (with any credit economy). Using a terminal now also
  offers a clickable credit counter: the curated goods your tier unlocks, priced in credits at your
  faction's rate. `/nerofactions terminal credits` lists it and `/nerofactions terminal buy <offer>`
  buys a line while you stand at the terminal. You are charged first and get the goods only if the
  charge went through. With NeroEconomy 0.3.0 or newer the charge is booked as a NeroFactions terminal
  purchase; with an older economy it falls back to Neroland Core's currency API. New config key
  `terminalCreditsPerEmerald` (default 8, `0` turns the counter off). The emerald trades are unchanged.

### Changed

- NeroEconomy is now compiled against its published Maven artifact (`0.3.1-beta.1`) instead of a
  sibling jar path, from Maven Local or NeroEconomy's GitHub Packages repository (declared only when
  credentials are present). Still compile-only; nothing of NeroEconomy ships in the jar.
- The loader metadata now names NeroEconomy as an optional dependency from `0.3.0-beta.1`
  (Fabric `suggests`, plus `breaks` for older versions; NeoForge `optional`; Forge not mandatory).
- The `auto-deps` workflow's validation builds can now read GitHub Packages.

### Notes

- **Faction discounts stay capped at the market fee.** NeroEconomy funds a buyer's discount from its
  Reserve only up to the market fee on that sale (2 % by default), so most of a large faction discount
  is not applied. The treasury does not top up the difference: the sale event does not say which
  discount was applied, so it could not be paid exactly.

## [0.3.0-beta.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** Faction-gated crafting recipes stay hidden in EMI, as they already are in JEI and the
  recipe book, so locked recipes are not advertised to players who have not earned them. EMI skips them
  because they are never placeable. Every other NeroFactions recipe is vanilla crafting, which EMI shows
  on its own, so nothing needed a plugin. The build now compiles against the community EMI Unofficial
  Port (Unstable), the only EMI build for Minecraft 26.x, and dev clients load it with `-PwithEmi`
  (default runs stay JEI-only). EMI stays optional.

## [0.2.0-beta.1] - 2026-09-20

Minecraft **26.3** support, plus the changes previously listed under *Unreleased*.

> **Release prerequisite:** NeroFactions 0.1.0-beta.1 requires **Neroland Core 1.11.0 or
> newer** (it compiles against Core's `SavedDataRecovery`, `ErasureConformance`,
> `PlayerActivity` and link APIs). Until Core 1.11.0 is published, release builds cannot
> resolve their Core dependency from the public package repository — local builds resolve it
> from Maven Local. Ship Core 1.11.0 before tagging this release.

### Minecraft 26.3

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.
- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- Requires **Neroland Core 1.13.0** (was `1.11.0`) — the first Core release with a 26.3
  build. The loader range still derives from the pin (`[${nerolandcore_version},2.0)`).
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- 26.3 API differences are handled with Stonecutter blocks: `PoseStack#rotate` (was `mulPose`), the new `Prediction` argument on `drop` / `placeItemBackInInventory`, `setPermanentlyInvulnerable`, and similar renames.
- `GatedRecipe` wraps `Recipe.DIRECT_CODEC` on 26.3. The NeroEconomy compile pin is now `0.1.0-alpha.1`, to match its bump.
- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.

## [0.1.0-beta.1] — 2026-08-08

The first playable release: the reputation and allegiance layer of the Neroland ecosystem.
Runtime verification on a real client/server is still pending; all six loader×MC cells build
green and the test suite (including Core's erasure-conformance harness) passes.

### Added

#### Reputation provider (Core-wide)

- **NeroFactions is now the ecosystem's reputation provider**: a persistent, world-saved
  `FactionReputationState` bound to Neroland Core's `ReputationApi` at startup
  (`ReputationApi.hasRealProvider()` is true from mod construction; the running server is
  bound/unbound per world lifecycle). Every sibling mod that reads or writes reputation
  through Core now operates on real, persistent per-player standing.
- The provider's `forgetPlayer` override erases a player's reputation row completely —
  **no tombstone**, no hashed marker; an erased player is indistinguishable from one the mod
  has never seen.
- Both SavedData stores load through Core's `SavedDataRecovery` guard, so a corrupted `.dat`
  recovers from the last-known-good backup instead of crash-looping the server.

#### Factions, tiers and membership

- **Seven datapack-defined factions** (`data/nerofactions/nerofactions/factions/*.json`):
  Space Guild, Miner Union, Nero Corporation, Void Cult, Terraforming Authority,
  Free Colonists and Salvagers — each with a display name, theme line, tier thresholds,
  tier reward tables, an enemy list, per-tier trade multipliers on speciality item tags, and
  a cosmetics block. Datapacks can override, rebalance, re-theme or add factions; malformed
  entries are pruned with a report (`/nerofactions reload-check`), never a crash.
- **Five fixed standing tiers** — Outsider / Associate / Member / Trusted / Inner Circle —
  with data-driven thresholds (all seven shipped factions use 0 / 100 / 400 / 1000 / 2500).
- **Membership**: `/nerofactions join` and `leave`, single allegiance by default
  (`allowMultipleFactions` opt-in), a 30-minute join cooldown after leaving
  (`joinCooldownMinutes`), and a 50-point switch penalty on leaving
  (`switchPenaltyPoints`).
- **Reputation decay**: a left faction's standing erodes toward 0 at `decayPointsPerDay`
  (default 25) per whole real-time day — deterministic, applied both by a periodic pass and
  on read, and the player stops being tracked entirely once standing reaches 0.
- **Weighted, daily-capped reputation sources**: quest (weight 1.0, 300/day), event
  (1.0, 300/day — a reserved seam, nothing fires it yet), combat (0.6, 150/day) and trade
  (0.3, 100/day), all per player per faction per source per real-time day. Admin awards are
  exact: weight 1, no cap, no enemy bleed.
- **Enemy bleed**: a source award to one faction costs `round(award × enemyBleedRatio)`
  (default 0.5, `0.0` disables) with each faction on the target's enemy list — the target's
  own list only, never cascading, never applied to decay or admin writes.
- **The internal combat trigger**: killing a hostile monster awards `combatAwardBase`
  (default 2, before weight/cap) with each faction the player is a *member* of — so a
  Core-only server genuinely earns standing with no sibling mods installed.

#### Tier events and progression gating

- **`nerofactions:reputation_tier`** on Core's shared `ThresholdEvents` bus: one crossing per
  tier boundary crossed, in order; `scope` is the faction id string, `value` is the ordinal
  of the tier on the upper side of the boundary (1 = Associate … 4 = Inner Circle),
  `threshold` is that tier's threshold, `rising` says which way. Consumable by NeroQuests'
  `custom_event` objective (and any other Core consumer) with zero coupling. The payload
  never names a player.
- **Seven inner-circle progression gates** (`data/nerofactions/neroland_gates/`): reaching a
  faction's Inner Circle opens `nerofactions:<faction>_inner_circle`, each composing with
  Core's progression arc by era — `nerolandcore:industrial_power` (Miner Union,
  Free Colonists), `nerolandcore:reached_orbit` (Space Guild, Nero Corporation, Salvagers)
  or `nerolandcore:first_colony` (Void Cult, Terraforming Authority).
- **The `nerofactions:gated` recipe serializer**: wraps any ordinary crafting recipe and
  locks it behind a faction tier (plus an optional Core gate). Server-authoritative and
  **fail-closed** — no attributed player (auto-crafters, player-blind lookups), unknown
  faction or unmet gate means the recipe simply does not resolve; locked recipes are never
  advertised in the recipe book. The crafting player is pinned via two targeted mixins,
  including a `ResultSlot` remainder-lookup guard that closes an infinite-craft dupe.
- **Seven gated vanilla-item recipes**, one per faction (lantern, grass block, jukebox,
  spyglass, name tag, anvil, ender chest) — themed discounts and vanilla-uncraftables as
  tier perks. Two also require a Core arc gate (spyglass → `reached_orbit`,
  ender chest → `first_colony`).

#### Trading and rewards

- **The Faction Trade Terminal** — one shared block (no block entity, cheap ungated vanilla
  recipe). Members only: it opens the vanilla merchant screen for the player's *member*
  faction (sneak-use cycles between factions when multiple are allowed), buys the faction's
  speciality goods for emeralds and sells a small curated vanilla catalogue, with rates,
  offer counts and per-offer uses all scaling with the player's tier. Completed trades award
  TRADE reputation (`tradeAwardBase`, weighted and daily-capped) — selling your faction its
  specialities *is* the gather/deliver loop. Menu opening goes through the ecosystem's
  guarded `MenuOpener` seam.
- **Faction banners**: at Member and above the terminal sells the faction's pre-styled
  vanilla banner (base colour + vanilla pattern layers in the faction's palette, custom
  name) for 3 emeralds.
- **The tier-reward engine**: rising tier crossings grant the faction's reward table for
  each newly reached tier — items with vanilla give behaviour plus the faction banner for
  cosmetic entries — exactly once, ever, via a persisted high-water watermark (decaying
  below a tier and re-earning it never re-grants; falling crossings never grant).

#### Commands

- The `/nerofactions` tree: `standing`, `factions`, `join <faction>`, `leave <faction>`,
  `data export [player]`, `reload-check`, and `admin grant|revoke|reset` (gamemaster
  permission for `reload-check`, `admin` and exporting another player's data; admin player
  arguments accept an online name or a raw UUID so departed players stay reachable).

#### Compliance (POPIA/GDPR)

- **One erasure path** (`NeroFactionsData.eraseLocal`) registered with Core's shared
  `PlayerDataErasure` hook: a single request purges reputation, all membership data
  (memberships, join/leave timestamps, cooldown, daily accrual counters, reward watermarks),
  the recovery backups and the terminal's transient session row. Verified on every build by
  Core's `ErasureConformance` harness in the test suite. Erasure runs via Core's
  `/neroland data eraseme`, `/neroland data erase <uuid>` and `/neroland data purge-inactive`.
- **Retention sweep**: NeroFactions' own daily inactivity sweep purges players inactive for
  `retentionDays` (default 365, `0` disables), measured against Core's shared
  `PlayerActivity` last-seen record — no new personal data is minted.
- **DSAR export**: `/nerofactions data export` — the player's complete record as JSON in a
  click-to-copy chat component; never written to disk, never logged.
- **No action logging exists** — trades, joins, leaves and reputation changes are not
  logged, and no log line carries a player identity — so there is no logging to opt out of.
  See `PRIVACY.md` for the full disclosure.

#### Link module (NeroLink companion)

- The read-only `nerofactions` link module, **schema 1**: `standing` and `membership`
  snapshot sections plus the requester-scoped `standing` tier-change event topic, registered
  with Core's `NeroLinkRegistry`. Structurally scoped to the requesting player's own UUID —
  no roster, no aggregate, no operator widening. **Zero actions, by policy**: allegiance and
  reputation can never be mutated remotely. Snapshots read stored values (never more than
  about a minute behind pending decay). `linkModuleEnabled=false` switches the whole module
  off.

#### Integrations (all optional, feature-detected once at startup, no reflection)

- **NeroQuests** — contract-based through Core seams only: its `neroquests:reputation`
  reward writes standing through Core's `ReputationApi` (deliberately bypassing this mod's
  source weights and daily caps — quests are one-shot, author-priced awards), and its
  `custom_event` objective consumes `nerofactions:reputation_tier` for tier-gated quests.
- **NeroEconomy** — a compile-only price-modifier bridge: with NeroEconomy installed,
  faction standing grants speciality discounts (best single multiplier, never stacked,
  capped by `discountCapPercent`, default 15%) and enemy-graph surcharges (flat
  `surchargeCapPercent`, default 25%). The bridge class loads only when NeroEconomy is
  present; the shipped jars contain no NeroEconomy classes.
- **Telemetry**: opt-out, anonymous, NeroFactions-only Sentry crash reporting
  (`telemetryEnabled`, client-local), **active by default** in official builds — the mod ships
  its own project DSN (EU ingest). Source/fork builds with the placeholder DSN send nothing.
  Full disclosure in `PRIVACY.md`.

#### Documentation

- Player/admin wiki (`wiki/`): factions, reputation and tiers, commands, configuration,
  trading, gated recipes and the tier-event channel, privacy, and the link module.
- `USING-CORE.md` — every Neroland Core API this mod consumes and why.
- `PRIVACY.md` — the full POPIA/GDPR and telemetry disclosure.

### Changed

- Version `0.0.1-alpha.1` → `0.1.0-beta.1`.
- Neroland Core dependency pinned to **1.11.0** (the loader-manifest floor equals the
  compiled Core version, so an older Core refuses to load rather than crashing later).
  **Core 1.11.0 is not yet published** — see the note under *Unreleased*.
- `README.md`, `wiki/` and the store descriptions rewritten to describe the implemented mod
  instead of the design pitch.

### Not in this release (deliberate scope cuts)

Every item below is a conscious 0.1.0 decision, recorded so nobody mistakes it for an
accident — and so store pages and the wiki stay honest:

- **No custom art anywhere.** The trade terminal's model reuses **vanilla lodestone
  textures** via texture references; there is not a single custom texture in the jar. The
  only original asset is the mod logo.
- **No custom banner patterns or armour trims.** Faction cosmetics are **pre-styled vanilla
  banners** (vanilla banner items with vanilla pattern layers in faction colours). The
  faction JSONs' `cosmetics.banner_pattern` / `cosmetics.trim_material` fields are
  validated but **dormant forward references**; both cosmetic reward kinds currently
  resolve to the faction banner.
- **No unique faction gear items.** "Locked gear" in 0.1.0 means the seven gated recipes
  for vanilla items — no faction armour, tools or weapons exist.
- **No per-faction machines and no block entities.** One shared, stateless trade terminal
  block is the entire block roster.
- **Faction wallets deferred.** NeroEconomy currently drops non-player account kinds on
  load, so a faction-held account would silently evaporate on restart; wallets wait until
  NeroEconomy persists them.
- **No defection storyline** — leaving is a cooldown, a penalty and decay, not a quest arc.
- **No team-held allegiance** — membership and standing are per-player only.
- **Gather/deliver triggers folded into terminal trading.** COMBAT is the only kill-style
  internal trigger; there is no block-break or pickup hook (far too noisy). Selling
  speciality goods at the terminal is the gather/deliver loop.
- **No NeroEvents integration.** The EVENT reputation source (weight/cap config included)
  is a reserved seam; NeroEvents is an empty skeleton and nothing fires that source yet.
- **No custom GUI screens.** The terminal uses the vanilla merchant screen; everything else
  is commands and chat.
- **Multi-faction membership is config-opt-in** (`allowMultipleFactions`, default off) and
  largely untested as a balance mode — single allegiance is the designed experience.

## [0.0.1-alpha.1] — 2026-06-27

### Added

- Barebones multiloader skeleton: the six-cell Gradle build (NeoForge / Forge / Fabric ×
  Minecraft 26.1.2 / 26.2), CI workflows, and empty mod entry points. No gameplay content.

[0.3.0-beta.1]: https://github.com/Neroland/nerofactions/compare/v0.2.0-beta.1...v0.3.0-beta.1
[0.2.0-beta.1]: https://github.com/Neroland/nerofactions/releases/tag/v0.2.0-beta.1
[0.1.0-beta.1]: https://github.com/Neroland/nerofactions/compare/v0.0.1-alpha.1...v0.1.0-beta.1
[0.0.1-alpha.1]: https://github.com/Neroland/nerofactions/releases/tag/v0.0.1-alpha.1
