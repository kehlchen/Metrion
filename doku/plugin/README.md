# Strength SMP Season 5 - Updated Documentation

This documentation describes the custom Strength SMP plugin mechanics, weapon abilities and unlock system. Updated
2026-11-25 to match the implemented plugin (Metrion); changed points are listed at the end.

## Documentation Structure

- `plugin/doc/mechanics/strengh.md` - Strength system, Strength Bottles, withdrawing
- `plugin/doc/mechanics/combat.md` - Combat tag and restrictions
- `plugin/doc/mechanics/weapon_unlock_system.md` - Weapon unlocking, selection and switching
- `plugin/doc/mechanics/weapons/amour.md` - Armor abilities
- `plugin/doc/mechanics/weapons/axe.md` - Axe abilities
- `plugin/doc/mechanics/weapons/bow.md` - Bow abilities
- `plugin/doc/mechanics/weapons/crossbow.md` - Crossbow abilities
- `plugin/doc/mechanics/weapons/mace.md` - Mace abilities
- `plugin/doc/mechanics/weapons/shield.md` - Shield abilities
- `plugin/doc/mechanics/weapons/spear.md` - Spear abilities
- `plugin/doc/mechanics/weapons/sword.md` - Sword abilities
- `plugin/doc/mechanics/weapons/trident.md` - Trident abilities
- `plugin/doc/crafting/rezepte.md` - Crafting recipes
- `plugin/doc/mod-bridge.md` - Protocol between the plugin and a client mod (Ultimate hotkey)
- `plugin/doc/resource-pack.md` - Resource pack for custom items and sending it to players

## Main System Rules

- Every weapon has an independently unlockable Passive and Ultimate.
- Unlocks are permanent.
- Unlock materials are consumed when unlocking an ability.
- Passive abilities require +1 Strength.
- Ultimate abilities require +3 Strength.
- Only one weapon can be selected at a time.
- Players can switch weapons twice per rolling 10-minute period.
- Weapon switching is only allowed outside combat.
- The combat tag lasts 30 seconds after player-caused damage. Combat logging (a penalty for disconnecting) is not implemented.
- The default Ultimate key is G and is configurable.
- Ability cooldowns reset on death.
- Switching weapons resets only the cooldowns of the newly selected weapon.

## Strength System

- Starting Strength: +2
- Minimum Strength: 0
- Maximum Strength: +5
- Killing a player grants +1 Strength.
- Killing a player who has 0 Strength grants nothing (no level, no bottle).
- Dying to a player removes 1 Strength.
- At +5 Strength, killing a player drops a Strength Bottle.
- A Strength Bottle grants +1 Strength.
- Strength Bottles cannot be consumed at +5 Strength.
- Strength can be withdrawn with `/strengh withdraw [amount]`: one level becomes one Strength Bottle. A player with 0 Strength cannot withdraw.
- Strength Bottles are a custom item (own name, model and texture through a resource pack), stack, and are protected against duplication.
- At 0 Strength, normal Minecraft Vanilla mechanics apply.

## Configuration

The plugin provides configuration options for:

- Strength damage scaling
- Weapon unlock recipes
- Weapon switching restrictions
- Combat tag duration and teleport restrictions
- Ultimate activation key
- Ability durations
- Ability cooldowns
- Ability-specific values and effects
- Strength Bottle look, recipe and duplication protection
- Resource packs sent to players

## Important Implementation Notes

The unlock recipes are proposed custom recipes. They are not verified original Strength SMP Season 5 recipes.

All undecided values must remain configurable or be marked as TODO.

Do not silently invent missing mechanics or default values.

The Sword Ultimate requires a 5-hit combo within a configurable time limit. The Sword Passive has a separate 3-hit combo.

The Crossbow Ultimate requires 15 successful player hits and must be activated manually.

The Armor Passive only converts currently worn Diamond Armor.

At 0 Strength, all normal Minecraft Vanilla mechanics apply.

## Changes of 2026-11-25

- Combat: 30 seconds; combat logging removed; the "Do not log out" text removed; teleports are blocked by cause and the
  Bow Ultimate swap is exempt.
- Strength: a victim with 0 Strength gives the killer nothing; Strength can be withdrawn into Strength Bottles.
- Strength Bottle: custom item with resource pack texture, stackable, duplication protection per batch.
- New documents: `mod-bridge.md`, `resource-pack.md`.
- Open points and every decision with its reasoning: the project's `open-items.md`.
