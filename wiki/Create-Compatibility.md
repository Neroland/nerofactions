# Create compatibility

NeroFactions ships a small amount of optional data for the
[Create](https://github.com/Creators-of-Create/Create) mod. It is plain data, not code: NeroFactions does not depend
on Create, and nothing changes when Create is not installed.

## What is added

- **Contraption tag.** The Faction Trade Terminal is in Create's `create:non_movable` block tag, so pistons,
  bearings, gantries and other contraptions leave it in place.

A terminal inside an outpost is bound to that outpost's faction and serves its shop to any visitor in good standing.
Mining one gives back an ordinary, unbound terminal, but a contraption would carry the bound terminal out of the
outpost with its binding intact. Keeping terminals out of contraptions keeps outpost shops at their outposts. A
terminal you craft and place yourself can still be mined and placed again as usual.

The Faction Registry, the Contract Board and the faction machines keep no position-bound state and move normally.

NeroFactions adds no Create recipes.

## Versions

Create is available for Minecraft 1.20.1 (Forge, and Fabric through Create Fabric) and 1.21.1 (NeoForge). The tag
file ships in every NeroFactions build; on a game without Create it is simply never read.
