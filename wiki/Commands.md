# Commands

Everything lives under `/nerofactions`. Player-facing subcommands need no permission;
operator subcommands require **gamemaster** permission (permission level 2, the vanilla
`/gamemode` level).

```text
/nerofactions standing                                  players, no permission
/nerofactions factions                                  players, no permission
/nerofactions join <faction>                            players, no permission
/nerofactions leave <faction>                           players, no permission
/nerofactions data export                               players, no permission (own data)
/nerofactions data export <player>                      gamemaster
/nerofactions treasury                                  faction members (NeroEconomy 0.3.0+)
/nerofactions treasury dues <faction> <amount>          faction members (NeroEconomy 0.3.0+)
/nerofactions treasury payout <faction> <player> <amount>  Inner Circle or gamemaster
/nerofactions terminal credits                          players at a trade terminal (credit economy)
/nerofactions terminal buy <offer>                      players at a trade terminal (credit economy)
/nerofactions territory                                 players, no permission
/nerofactions territory set <faction> <influence>       gamemaster
/nerofactions reload-check                              gamemaster
/nerofactions gallery <x> <y> <z>                       gamemaster
/nerofactions gallery clear <x> <y> <z>                 gamemaster
/nerofactions workbench grant <x> <y> <z> <player>      workbench owner
/nerofactions workbench revoke <x> <y> <z> <player>     workbench owner
/nerofactions workbench recover <x> <y> <z> <player>    gamemaster
/nerofactions admin grant <player> <faction> <amount>   gamemaster
/nerofactions admin revoke <player> <faction> <amount>  gamemaster
/nerofactions admin reset <player> [<faction>]          gamemaster
```

## Player commands

### `/nerofactions standing`

Your own standing, decay applied first, one line per faction you hold any standing with or
belong to: value plus tier name. Output goes to you only.

### `/nerofactions factions`

Lists every loaded faction with its id, marking the ones you belong to.

### `/nerofactions join <faction>` · `/nerofactions leave <faction>`

Pledge to / leave a faction. `<faction>` is a faction id and tab-completes from the loaded
set; a bare path is convenient — `space_guild` resolves to `nerofactions:space_guild` when
no other faction matches. Join can be refused (with a clear message) if you already belong
to it, already belong to another faction (single-allegiance rule), or left a faction too
recently (cooldown). Leaving applies the switch penalty and starts decay — see
[Reputation & tiers](Reputation-and-Tiers).

### `/nerofactions territory`

Who holds the sector you stand in, each faction's influence there, and the open fronts. See
[Territory](Territory).

### `/nerofactions data export`

Your complete NeroFactions record — standings, memberships, cooldown, decay bookkeeping,
daily earning counters and reward watermarks — as JSON in chat with a **click-to-copy**
component. Nothing is written to disk and nothing is logged. Accessing your own data needs
no permission. See [Privacy](Privacy).

### `/nerofactions treasury`

With NeroEconomy 0.3.0 or newer: shows what the treasury of each faction you belong to holds.

### `/nerofactions treasury dues <faction> <amount>`

Pays credits from your balance into the faction's treasury. Members only. Unvested starting
credits cannot be paid in.

### `/nerofactions treasury payout <faction> <player> <amount>` *(Inner Circle or gamemaster)*

Pays credits from the treasury to a member of the faction (online name or UUID). Allowed for
the faction's Inner Circle, who cannot pay themselves, and for operators. The payee, if online,
is told which treasury paid them, not who issued it.

### `/nerofactions terminal credits` · `/nerofactions terminal buy <offer>`

The trade terminal's credit counter: lists, or buys one line of, the credit catalogue of the
terminal you last used. You must still be standing at it. See [Trading](Trading).

### `/nerofactions workbench grant|revoke <x> <y> <z> <player>` *(workbench owner)*

Invites a Free Colonists member to, or removes a guest from, a Community Workbench you own.
`<player>` must be online.

## Operator commands

### `/nerofactions gallery <x> <y> <z>`

Builds a faction showroom from the specified origin in a loaded, empty
49 × 5 × 4 space. Run `/nerofactions gallery clear <x> <y> <z>` at the same
origin to remove the display.

### `/nerofactions data export <player>` *(gamemaster)*

The same export for another player — for answering a data-access request, including from a
player who has left the server. `<player>` accepts an online player's name or a raw UUID.

### `/nerofactions territory set <faction> <influence>` *(gamemaster)*

Sets a faction's influence, 0 to 1000, in the sector you stand in. The sector must already be
known: somebody has found an outpost in it, or a faction has spread its influence there.

### `/nerofactions reload-check` *(gamemaster)*

Re-reads every faction definition from the current datapacks and reports what loaded and
every entry the loader **dropped** (unusable) or **ignored** (pruned field) — the pack
author's view of a problem without digging through the server log.

### `/nerofactions admin grant|revoke <player> <faction> <amount>` *(gamemaster)*

Adjusts a player's standing by exactly `<amount>` (1–1,000,000) up or down. Admin
adjustments are deliberately **exact**: no source weight, no daily cap, and **no enemy
bleed**. `<player>` accepts an online name or a raw UUID (offline players stay reachable).
Tier crossings caused by an admin grant are real — rewards and gates trigger normally.

### `/nerofactions admin reset <player> [<faction>]` *(gamemaster)*

Sets the player's standing with one faction — or, with no faction given, with every loaded
faction — back to exactly 0.

### `/nerofactions workbench recover <x> <y> <z> <player>` *(gamemaster)*

Gives an ownerless Community Workbench (for example after its owner's data was erased) to a
Free Colonists member. `<player>` must be online.

## Related Core commands

Data-subject commands are provided by Neroland Core and cover NeroFactions automatically:

- `/neroland data eraseme` — any player erases their own data across all Neroland mods.
- `/neroland data erase <uuid>` — operator erasure, including departed players.
- `/neroland data purge-inactive` — operator-driven ecosystem-wide inactivity purge.
- `/neroland config reload` — hot-reloads `config/nerofactions.properties` along with the
  other Neroland configs.
