# Colony Embassy

The **Embassy** is a building for [NeroColonies](https://www.curseforge.com/minecraft/mc-mods/nerocolonies). Its Envoy
sends goods from the colony to one faction, and the colony's owner gains standing with it. It needs NeroColonies
1.15.0 or later. Without NeroColonies nothing changes: the building is only data, and NeroFactions gets no new block
or item from it.

![The three levels of the Embassy](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/colony/nerofactions_embassy.png)

## The building

| Level | Size (W x D x H) | Colony stage | What is new |
| --- | --- | --- | --- |
| Embassy I | 11 x 9 x 9 | Settled | A columned hall with a Faction Registry, a Contract Board and a Trade Terminal |
| Embassy II | 17 x 13 x 16 | Growing | A wider hall under a dome, with a [War Table](Territory) and the banners of six factions |
| Embassy III | 23 x 19 x 21 | Thriving | A grand hall with a great dome and the banners of all seven factions |

![Inside the Embassy](https://raw.githubusercontent.com/Neroland/nerofactions/main/art/colony/nerofactions_embassy_inside.png)

The colony builds it when everything on the bill is in storage. It is made of Neroland Core's metals and glass, with a
Faction Registry, a Contract Board, a Trade Terminal, a War Table and Sector Standards, which you craft. A colony can
have one Embassy.

## Choosing a faction

Nothing is sent until the colony's owner chooses:

- `/nerocolonies jobs embassy` lists the factions and shows the choice;
- `/nerocolonies jobs embassy choose <faction>` picks one, such as `nerofactions:miner_union`;
- `/nerocolonies jobs embassy none` stops the deliveries.

You don't have to be a member of the faction. The standing from a delivery is added as it is: no daily cap holds it back,
and the faction's enemies don't mind it.

## What the factions take

The Envoy sends two deliveries a day for each level of the building, one kind of goods after the other. The number in
brackets is the standing the owner gains for one delivery.

| Faction | One delivery |
| --- | --- |
| Free Colonists | 32 Oak Logs (4), 24 Bread (5), 64 Cobblestone (3), 48 Torches (3) |
| Miner Union | 32 Coal (4), 24 Raw Iron (5), 32 Raw Copper (4), 16 Iron Ingots (6) |
| Nero Corporation | 32 Paper (4), 32 Copper Ingots (5), 12 Gold Ingots (7), 4 Emeralds (6) |
| Salvagers | 64 Iron Nuggets (3), 32 Rotten Flesh (3), 24 String (4), 16 Iron Ingots (6) |
| Space Guild | 32 Redstone Dust (4), 32 Glass (4), 32 Paper (4), 12 Gold Ingots (7) |
| Terraforming Authority | 64 Wheat Seeds (3), 32 Bone Meal (4), 16 Oak Saplings (4), 64 Dirt (3) |
| Void Cult | 24 Bones (4), 16 Spider Eyes (4), 16 Amethyst Shards (6), 12 Candles (5) |

The colony always keeps some of everything for itself. When there is too little of one thing in storage, the Envoy
tries the next. Deliveries pay less than the [Contract Board](Contracts), because the colony does the work for you.

## Good to know

- The registry, the board and the terminal in the hall work like any others, for everybody who may use blocks in the
  colony.
- The banners in the hall always show the same factions. A [Sector Standard](Territory) you set down yourself still
  shows who holds the ground.
- The owner can switch the job off with `/nerocolonies jobs switch deliveries off`.
- NeroFactions stores nothing for the building. The standing is the owner's ordinary standing.

## For pack makers

The files are in `data/nerofactions/nerocolonies/blueprints/` and
`data/nerofactions/nerocolonies/duties/embassy.json`. A data pack can replace any of them, for example to change what
a faction takes or to add lines for a faction of your own.
