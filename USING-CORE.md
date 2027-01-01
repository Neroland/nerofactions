# Neroland Core APIs used by NeroFactions

Every Neroland Core surface this mod actually consumes, verified against the imports in
`common/src`. NeroFactions compiles against **Core 1.42.0** and pins its loader-manifest floor
to that compiled version: it needs 1.11.0's `SavedDataRecovery`, `ErasureConformance` and
`PlayerActivity`, 1.13.0's cross-loader foundation, and 1.15.0's offline-capable player gate writes and sourced
threshold crossings, in addition to the older reputation/config/gate/link APIs.

Contract, quota, outpost-visit and Workbench access stores use Core's recovery and player-data
erasure hooks. Outpost residents register their attributes through Core's
`EntityRegistrationSupport`. The faction Link module advertises schema 3
and routes authenticated rerolls through the shared action registry.

The Survey Spade uses the optional Nerospace 2.0 environment API for its
atmosphere reading. The compile-time jar resolves from Maven Local or GitHub
Packages. Runtime surveys retain their biome and temperature readings with Core alone.

## Reputation — `za.co.neroland.nerolandcore.reputation`

**Used:** `ReputationApi`, `ReputationProvider`, `ReputationEvents` (+ `ReputationChange`).

NeroFactions is the ecosystem's **reputation provider**, not just a consumer:

- `reputation/ServerReputationProvider` implements `ReputationProvider` over the persistent
  `data/FactionReputationState` and is installed via `ReputationApi.setProvider(...)` in
  `data/NeroFactionsData.init()` at mod construction, so `ReputationApi.hasRealProvider()`
  is true from startup. Loader hooks bind/unbind the running server per world lifecycle.
  Its `forgetPlayer` override removes the player's row entirely (no tombstone); Core's own
  erasure fan-out drives it alongside this mod's registered eraser, and whichever runs
  second is an idempotent no-op.
- Every reputation **write** in the mod goes through the `ReputationApi` statics — source
  awards and enemy bleed (`reputation/ReputationSources`), decay
  (`membership/FactionDecay`), switch penalties (`membership/FactionMembership`), admin
  commands (`command/FactionCommands`) — so Core's `ReputationEvents` fire for every
  mutation without exception.
- `reputation/TierCrossings` subscribes once to `ReputationEvents.onChange` and turns each
  change into tier-boundary crossings; because *all* writes route through the facade, no
  standing change can ever bypass the event/reward/gate pipeline.
- Reads for gameplay decisions (`GatedRecipe`, `TradeTerminalBlock`, `FactionCommands`,
  the link snapshots) use `ReputationApi.getReputation`.

## Data — `za.co.neroland.nerolandcore.data`

**Used:** `SavedDataRecovery`, `PlayerDataErasure`, `PlayerActivity`; in tests additionally
`ErasureConformance` and `PlayerDataEraser`.

- **`SavedDataRecovery`** — reputation, membership, contracts, Miner Union quotas
  and outpost visits load through the recovery guard and refresh their
  last-known-good backups, so a corrupt `.dat` recovers at world load instead of
  crash-looping (the ecosystem rule: every `SavedData.get()` routes through the guard).
  Erasure refreshes the backups in the same request so erased rows do not survive there.
- **`PlayerDataErasure`** — `data/NeroFactionsData.init()` registers the single local
  eraser (`eraseLocal`) for the persistent stores and in-memory player state with the
  shared fan-out, before any faction data can exist. One `/neroland data eraseme`,
  `/neroland data erase <uuid>` or Core retention sweep purges this mod along with every
  other Nero mod.
- **`PlayerActivity`** — `data/RetentionSweep` intersects "players we store data for" with
  `PlayerActivity.stalerThan(retentionDays)` for its own daily inactivity purge, so the
  sweep mints no new personal data and players without an activity record are never
  auto-purged.
- **`ErasureConformance` / `PlayerDataEraser`** (test suite) —
  `NeroFactionsErasureConformanceTest` runs Core's conformance harness against mirrored
  registrations of exactly the production erasure path on every build, proving an erasure
  request leaves nothing behind.

## Config — `za.co.neroland.nerolandcore.config`

**Used:** `ConfigSchema`, `ConfigManager`, `ConfigValue`.

`config/NeroFactionsConfig` declares one `ConfigSchema` (file
`config/nerofactions.properties`, hot-reloadable via `/neroland config reload`) and
registers it with `ConfigManager` first in common init, because everything else — including
telemetry's opt-out — reads it. All gameplay keys are server-authoritative; only
`telemetryEnabled` is deliberately client-local (a server must never force crash reporting
on or off).

## Registration — `za.co.neroland.nerolandcore.registry`

**Used:** `RegistrationProvider` (+ `RegistrationProvider.RegistryEntry`).

- `registry/NeroFactionsBlocks` (the trade terminal), `registry/NeroFactionsItems` (its
  block item) and `registry/NeroFactionsRecipes` (the `nerofactions:gated` serializer) all
  register through Core's cross-loader `RegistrationProvider` seam — eager on Fabric,
  attached to the mod bus via `RegistrationProvider.attach` on NeoForge/Forge.
- NeroFactions has its **own creative tab** (`registry/NeroFactionsCreativeTab`,
  `nerofactions:nerofactions`), registered through the same seam. Core's Neroland tab
  holds only Core's items.

## Progression — `za.co.neroland.nerolandcore.progression`

**Used:** `ProgressionGates`; in tests additionally `Gate` and `GateScope`.

- `reputation/TierCrossings` calls `ProgressionGates.tryOpen(player,
  nerofactions:<faction>_inner_circle)` on a rising crossing into Inner Circle — `tryOpen`
  so the gate stays shut until its Core prerequisites are met.
- `crafting/GatedRecipe` calls `ProgressionGates.isOpen(player, coreGate)` for recipes that
  declare the optional `core_gate` field.
- `progression/RecordGates` writes the personal **record gates** (`sworn_in`,
  `first_terminal_trade`, `<faction>_member`) with `ProgressionGates.open/close(server, UUID,
  gate)` (Core 1.15.0, works for offline players) and `open(player, gate)`; nothing reads them
  back for access.
- `integration/quests/QuestHooks` reads and re-arms the `hook/banner_pattern` quest hook with
  `ProgressionGates.isOpen(player, gate)` / `close(player, gate)`.
- The mod ships its gate definitions in **Core's gate datapack format**
  (`data/nerofactions/neroland_gates/**.json`, `scope: "player"`): seven inner-circle gates with
  `requires` naming Core's arc gates, plus requirement-free record and hook gates.
  `ShippedGateContentTest` parses them all with Core's own `Gate` codec and checks the
  `GateScope` and the record shape so a malformed gate cannot ship.

## Events — `za.co.neroland.nerolandcore.event`

**Used:** `ThresholdEvents` (+ `ThresholdEvents.ThresholdCrossing`), `CoreEvents.onProgression`
(+ `GateEvents.GateChange`, `GateScope`).

`reputation/TierCrossings` publishes the mod's one channel,
`nerofactions:reputation_tier` — one `ThresholdCrossing` per tier boundary crossed, scope =
faction id string (never a player, per Core's contract), value = upper-side tier ordinal,
rising/falling both real — through `ThresholdEvents.fire("nerofactions", crossing)` (Core
1.15.0) so sourced listeners learn the publisher. `integration/quests/QuestHooks` subscribes
to `CoreEvents.onProgression` for the `nerofactions:hook/banner_pattern` gate opening. `rewards/RewardGrants` consumes the same crossing enumeration so
events and rewards can never drift; NeroQuests' `custom_event` objective consumes the
channel externally with zero coupling.

## Deeds — `za.co.neroland.nerolandcore.deed`

- **`Deeds`** — `progression/FactionDeeds` reports each claimed contract, newly found outpost and terminal trade, so that
  another mod can count it. NeroFactions stores nothing for it.

## Link — `za.co.neroland.nerolandcore.link`

**Used:** `NeroLinkRegistry`, `LinkModuleInfo`, `LinkSnapshotProvider`,
`LinkActionHandler` and `LinkEvent`.

- `link/FactionsLinkModule` registers `LinkModuleInfo("nerofactions", <mod version>,
  schema 3, sections [standing, membership, contracts, gear, outposts_visited, territory],
  actions [reroll_contract])`, guarded by `linkModuleEnabled`.
- `link/FactionsLinkSnapshots` derives each section from the authenticated
  requester's own rows. `link/FactionsLinkActions` verifies membership, slot and
  the daily token before rerolling.
- `link/FactionsLinkEvents` publishes `standing` and `contract_completed` with `LinkEvent.forPlayer` via
  `NeroLinkRegistry.eventBus()` — routed by Core to the one player concerned, payload free
  of player identifiers.

## What is *not* used

The Quota Board uses Core currency when a provider is installed. The current
machines do not consume Core energy or fluid. `LinkAlerts` is deliberately unused (internal API,
and nothing here is urgent enough to be an alert). The NeroQuests and NeroEconomy
integrations import no Core APIs beyond the ones above — the quests contract rides entirely
on `ReputationApi` + `ThresholdEvents`, and the economy bridge is a compile-only adapter to
NeroEconomy's own pricing API.
