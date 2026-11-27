# Strength System

Changes against the first version of this document are marked with *(changed 2026-11-25)*. The values below are the
defaults; every number and switch is configurable (section 10).

## 1. Strength Values

- Starting Strength: +2
- Minimum Strength: 0
- Maximum Strength: +5

## 2. Killing Players

Killing another player grants the killer +1 Strength.

Strength cannot exceed +5.

If the killer is already at +5 Strength, the dead player drops a Strength Bottle instead.

*(changed 2026-11-25)* **A player who dies with 0 Strength has nothing to give.** The killer then gets neither a level
nor a Strength Bottle, and is told why. The dead player stays at 0. This rule can be switched off
(`modules.strength-progression.kill-needs-victim-strength: false`); the old rule, where every attributable kill gives a
level, then applies again.

## 3. Dying to Players

Dying removes 1 Strength.

Strength cannot fall below 0.

## 4. Strength Bottles

A Strength Bottle grants +1 Strength to whoever drinks it.

Rules:

- A player at +5 Strength cannot consume a Strength Bottle.
- A Strength Bottle must not grant Strength above the maximum.
- Strength Bottles are dropped when a player at +5 Strength kills another player (not when the victim had 0 Strength).
- Strength Bottles can be created from Strength by withdrawing it (section 5).
- Strength Bottles can be crafted if the server configures the recipe (see `crafting/rezepte.md`).

### 4.1 The item *(changed 2026-11-25)*

The Strength Bottle is a custom item: a vanilla honey bottle (which decides how it is used) with its own name, its own
description, a hidden marker that identifies it, and its own item model, so it looks different from a honey bottle when
the Metrion resource pack is installed (see `resource-pack.md`). It is recognised only by the hidden marker, never by
name, material or description, so renaming a honey bottle does not make a Strength Bottle.

Bottles **stack**. Bottles that were handed out together (one withdrawal, one `give`) stack with each other, up to the
stack size of a honey bottle.

### 4.2 Protection against duplicated bottles *(changed 2026-11-25)*

Everything handed out in one go is a *batch*. All bottles of a batch carry the same serial number and the size of the
batch. A database counts how many bottles of a serial were drunk and refuses any more than the batch had. A bottle
copied by a duplication exploit therefore gives no Strength beyond what was issued; the extra bottle is destroyed when
someone tries to drink it, and a line is written to the log.

Consequences:

- Bottles of different batches do not stack (different serial numbers).
- Shift-click crafting of the bottle is refused, because it would copy one serial onto several bottles.
- The protection can be switched off (`modules.items.bottle.duplication-protection: false`): all bottles are then
  identical and stack with each other, but a duplicated bottle gives Strength.

## 5. Withdrawing Strength *(changed 2026-11-25)*

`/strengh withdraw [amount]` (also `/metrion withdraw [amount]`) turns Strength into Strength Bottles: one level
becomes one bottle. Rules:

- The default amount is 1. A player can withdraw down to 0, but not below.
- A player with 0 Strength has nothing to withdraw.
- If the player asks for more than they have, nothing happens and the maximum is shown.
- The bottles need room in the inventory. If there is not enough room, nothing happens and the room left is shown.
- Withdrawing creates no Strength: one level less, one bottle more. Drinking the bottle gives one level to the drinker, so
  withdrawing is also the way to give Strength to another player. A player with 0 Strength cannot pass any on.
- All bottles of one withdrawal are one batch (section 4.2).
- Permission: `metrion.withdraw` (default: everybody). It needs the `items` module.
- There is no cost, cooldown or combat restriction. *(Open decision, see O-57.)*

## 6. Strength 0

At 0 Strength, normal Minecraft Vanilla mechanics apply.

There are no additional Strength-related restrictions on attacking, block breaking, weapons or tools.

This means:

- Normal attack damage.
- Normal block breaking.
- No special restrictions on weapons or tools.

A player at 0 Strength also cannot give Strength to others in any way: killing them gives nothing (section 2) and they
cannot withdraw anything (section 5).

## 7. Weapon Ability Requirements

| Ability | Minimum Strength |
|---|---:|
| Passive | +1 |
| Ultimate | +3 |

Strength requirements are checked independently of whether an ability has been permanently unlocked.

## 8. Damage Scaling

The default damage scaling is +5% damage per Strength level.

The damage curve must be configurable.

Administrators should be able to define custom damage values for individual Strength levels.

The damage calculation must respect the configured curve.

## 9. Admin Commands

`/metrion admin strength <get|set|add>` changes Strength directly, and `/metrion admin bottle give <player> [amount]`
hands out Strength Bottles (one batch).

## 10. Configuration

| Setting | Default |
|---|---|
| `strength.start`, `strength.min`, `strength.max` | 2, 0, 5 |
| `modules.strength-progression.kill-needs-victim-strength` | true |
| `modules.items.bottle.material`, `.name`, `.lore` | honey bottle, red name, two description lines |
| `modules.items.bottle.item-model` | `metrion:strength_bottle` (empty for the vanilla look) |
| `modules.items.bottle.duplication-protection` | true |
| `modules.items.recipes.strength` | see `crafting/rezepte.md` |
