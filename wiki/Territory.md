# Territory

The seven factions hold ground. The world is divided into **sectors** of 16 by 16 chunks (256 by 256 blocks), and every
sector with an outpost that somebody has found belongs to a faction or is being fought over. What you do as a member
moves the lines.

![The War Table and the seven Sector Standards](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/gallery/nerofactions_gallery_09_territory_booth.png)

## How a sector is held

- A sector appears when a player first stands inside a faction outpost in it. That faction starts with 500 influence.
- Each faction has its own influence in a sector, from 0 to 1000.
- A faction holds the sector with at least **300** influence and a lead of at least **100** over the next faction.
- With less of a lead the sector is **contested**.
- A contested sector keeps its holder, and the holder's perks, until somebody else takes it.
- A sector changes hands only after the new leader has kept its lead for one full Overworld day.

Every faction's outposts count, on every dimension they generate in.

## What moves influence

| What happens | Influence |
| --- | --- |
| You claim a contract at the Contract Board inside an outpost | +25 for your faction in that sector |
| You claim a contract at any other Contract Board | +25 for your faction at its open front |
| A player kills a Guard | -15 for the Guard's faction in that sector |
| Your faction wins a faction war | +150 at the front it shares with the loser |
| Your faction loses a faction war | -100 at the same front |
| Each Overworld day, for the holder | +5, up to 600 |
| Each Overworld day, beside an enemy's sector | The enemy pushes 3 into it |

Holders also spread slowly into open ground next to them, up to two sectors from an outpost. Influence without an
outpost behind it fades by 2 percent a day.

## Fronts

Up to three contested sectors at a time are the server's **open fronts**, with rival factions first. While your faction
is on a front, your Contract Board shows a **fourth daily contract** that names the enemy and the place. See
[Contracts](Contracts).

![A front contract on the Contract Board](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/gallery/nerofactions_gallery_12_front_contract_screen.png)

## Home ground

On ground your faction holds, a player of **Member** tier or higher gets:

- 10 percent better rates at Trade Terminals,
- 20 percent more reputation from contracts claimed there,
- hunger that drains 10 percent slower,
- Guards that come to your defence when a monster or a player attacks you.

On ground held by a rival of your faction, Trade Terminals charge you the rival surcharge instead.

## The sector panel

When you enter a sector, a small panel names its holder, its state, your own faction's influence and whether your perks
apply. It fades after 15 seconds and comes back when something in the sector changes.

![The sector panel in front of an outpost](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/gallery/nerofactions_gallery_11_sector_panel.png)

## Blocks

| Block | Recipe | What it does |
| --- | --- | --- |
| **Sector Standard** | 2 iron ingots, 3 wool, 1 glowstone dust, 1 smooth stone | Flies the colours of the sector's holder and shows a hazard fringe while the sector is contested. Use it to read the sector. |
| **War Table** | 2 iron ingots, 2 copper ingots, 2 amethyst shards, 1 glass, 1 empty map, 1 block of redstone | Projects the sectors around it as coloured columns. Use it to list the open fronts. |

```text
Sector Standard      War Table
I W W                A G A       A = amethyst shard    M = empty map
I G W                C M C       C = copper ingot      R = block of redstone
S . .                I R I       I = iron ingot        W = wool (any colour)
                                 S = smooth stone
G = glowstone dust   G = glass
```

![A campaign on the War Table](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/demo/nerofactions_demo_war_table.png)

## Patrols

While a player is near, two Guards walk a held sector around its outpost. They wear their faction's own uniform. See
[Outposts and Guards](Outposts-and-Guards).

## On maps

With a map mod that reads Neroland Core's map registry, such as NeroMaps, the **Faction territory** layer colours every
known sector in its holder's colour, and **Contested ground** shows how close each fight is. Both are the same for
everyone and say nothing about players.

## Commands

`/nerofactions territory` tells you who holds the sector you stand in and lists the open fronts. Operators can use
`/nerofactions territory set <faction> <influence>`. See [Commands](Commands).

## For server admins

`territoryEnabled=false` turns all of it off and keeps what was held. The daily change, each perk and the number of
patrol Guards have their own keys in [Configuration](Configuration). Territory never loads a chunk, and its record holds
sectors and factions only, never a player: see [Privacy](Privacy).
