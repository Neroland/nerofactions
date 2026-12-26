# Trading — the Faction Trade Terminal

The **Faction Trade Terminal** is a shared counter. A crafted terminal serves the factions
you belong to. It uses the vanilla merchant screen.

An operator can bind a terminal to one faction using its `faction` block state. The bound
counter serves neutral visitors. It refuses players with standing below
`hostileBelowStanding` and members of its enemy factions at Trusted or Inner Circle.
Enemy members at Member tier pay the configured surcharge on both emerald and credit
offers. The counter closes if access changes during a trade session.

## Placing one

The terminal is craftable by anyone, ungated and cheap:

```text
I I I        I = iron ingot
I E I        E = emerald
S S S        S = smooth stone
```

Trading at a crafted terminal requires faction membership.

## Corporate Writs

Hold an Executive Stamp in one hand and eight gold ingots in the other, then
use the stamp in the air as a Corporate Member in Survival. You can stamp three
writs per world day. Anyone can redeem a writ at a Trade Terminal for 20 credits
when a credit provider is active. The terminal consumes one writ on payment.
Without a credit provider (for example NeroEconomy) the stamp refuses and keeps
your gold.

## Using it

- **Right-click** — opens your faction's shop (the vanilla trading screen). If you belong
  to no faction you are told how to join instead. If you belong to several (servers with
  `allowMultipleFactions=true`), you get your remembered selection, or your best-standing
  faction the first time.
- **Sneak + right-click** — cycles to your next member faction (multi-faction servers
  only). The selection is remembered in server memory for the session — never saved.
- Pending reputation decay is applied before the shop is built, so the rates you see are
  the standing you actually still have.
- The screen shows no villager level or XP bar — it is a terminal, not a villager. Offers
  have limited uses; close and reopen the terminal to restock.

## What is on the counter

1. **The faction buys its specialities** (your earning loop). For each of the faction's
   speciality tags (see [Factions](Factions)) the terminal buys the tag's vanilla items
   from you for emeralds. The base rate is 4 items per emerald, improved by the faction's
   per-tier multiplier — higher tiers hand over fewer items per emerald. Emeralds
   themselves are never bought, and only vanilla items appear, so the stock works in any
   pack.
2. **A small curated sell-side** of plain vanilla goods for emeralds — bread and torches
   from the start, iron and glass from Member, redstone and ender pearls from Trusted —
   priced by your faction's best rate at your tier: loyalty makes the whole counter
   cheaper.
3. **The faction banner** — from **Member** tier the terminal sells the faction's
   pre-styled vanilla banner (its colours and pattern, named after the faction) for a flat
   **3 emeralds**. Cheap on purpose: it is identity, not loot.

Your **tier scales everything**: more speciality items bought per tag, more curated goods
unlocked, more uses per offer, and better rates through the per-tier multipliers. All rates
are clamped to the server's pricing band (`discountCapPercent` / `surchargeCapPercent` —
see [Configuration](Configuration)).

## Home ground and rival ground

On ground your faction holds, Members and higher tiers trade at 10 percent better rates. On
ground held by a rival of your faction you pay the rival surcharge. See [Territory](Territory).

## Trading earns standing

Every completed trade awards TRADE reputation with the faction — `tradeAwardBase` (default
2) through the trade weight (0.3) and the trade daily cap (100/day per faction). Selling
your faction its speciality goods **is** the gather-and-deliver loop. Set
`tradeAwardBase=0` to make terminals purely commercial.

## The credit counter (with a credit economy)

When the server runs a credit economy (NeroEconomy), using a terminal also posts a clickable
**[Credit counter]** line in chat. It lists the same curated goods your tier unlocks, priced in
credits at your faction's rate (`terminalCreditsPerEmerald`, default 8 credits per emerald of list
price). Click a line, or run `/nerofactions terminal buy <offer>`, while you stand at that
terminal. You are charged first and get the goods only if the charge went through; if it is
refused you are told why. Credit purchases earn the same trade standing as emerald trades.

## Market sales earn standing too

With NeroEconomy 0.3.0 or newer, selling one of your faction's speciality goods on the market
(the board, a shop, an auto-trader or an auction) also earns trade standing with that faction —
`saleAwardBase` (default 1) through the same trade weight and daily cap.

## Faction treasuries

With NeroEconomy 0.3.0 or newer each faction has a credit treasury. See
[Commands](Commands) for `/nerofactions treasury`. Market discounts from faction standing are
capped at the market fee by NeroEconomy (2 % by default); the treasury does not top up the rest.

## For server admins

- One block, no block entity: terminals hold no inventory and no state, so they are free to
  place in multiples and safe to break (they drop themselves; pickaxe required).
- Everything shown is resolved server-side per interaction from live standing — there is
  nothing to desync and no way for a client to assert a better shop.
- The relevant config keys are `tradeAwardBase`, `tradeDailyCap`, `tradeSourceWeight`,
  `discountCapPercent` and `surchargeCapPercent` — see [Configuration](Configuration).
