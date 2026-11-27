# Combat System

Rewritten 2026-11-25 to describe what the plugin does. Differences to the first version: the default duration is 30
seconds, and **combat logging is not implemented** (section 3).

## 1. Overview

The Combat System tracks player-versus-player combat. While a player is in combat, they cannot switch weapons and cannot
use the configured teleports. It is the module `combat`; it can be switched on and off at runtime, and switching it off
forgets all combat tags.

## 2. Combat Tagging

A player becomes combat-tagged when:

- They damage another player.
- They receive damage from another player.
- Their projectile damages another player.
- They are damaged by a projectile belonging to another player.

The attacker is the entity that caused the damage according to the server (the shooter for a projectile). Damage that
was cancelled (for example by the server's PvP setting, another plugin or an invulnerability) does not tag anybody.
Damage a player does to themselves does not tag.

### Combat Timer

- Default combat duration: **30 seconds** (`modules.combat.tag-seconds`). The first version said 15 seconds in this
  document and 30 seconds elsewhere; the project owner decided on 30.
- Every valid PvP hit refreshes the timer of both participants.
- Both participants receive their own combat tag.
- Multiple attackers are tracked at the same time; a player stays in combat until the last opponent entry expires.
- Combat ends automatically when the timer expires. The timer is a timestamp, not a scheduled task per player.
- A hit that a shield blocked completely still tags (`modules.combat.tag-blocked-hits`, default true).

## 3. Combat Logging

**Combat logging (a penalty for disconnecting while tagged) is not implemented.** Disconnecting in combat has no
consequences: no death, no dropped inventory, no kill credit, no broadcast. The earlier version of this document
described such a penalty; it was removed by decision of the project owner and may return as a separate feature later.

A player who disconnects and reconnects while the timer is still running is still in combat until it expires. The tag
is kept in memory only, so after a server restart nobody is in combat.

## 4. Combat Restrictions

While combat-tagged, players cannot:

- Switch their selected weapon (the weapon switch is refused with a message, and no switch is used up).
- Teleport. The restriction works on the server's teleport event for the configured causes, so home, spawn, warp and
  request plugins are covered as long as they teleport through the server. Default blocked causes: `COMMAND`, `PLUGIN`,
  `UNKNOWN` (`modules.combat.teleport.blocked-causes`). Ender pearls, chorus fruit and portals stay allowed by default.

Exceptions:

- Players with the permission `metrion.combat.bypass` (default: operators) can teleport while tagged.
- Teleports that Metrion itself causes (the Bow Ultimate swap) are not blocked.

## 5. Combat Notifications

Players get a message when they enter and when they leave combat. Texts are in the language files
(`combat.enter`, `combat.leave`, `combat.teleport-blocked`); each of the two messages can be switched off
(`modules.combat.notify.enter`, `.leave`).

Default texts (English):

- Entering: `You are now in combat!`
- Leaving: `You are no longer in combat.`
- Teleport refused: `You cannot teleport while in combat (<time> left).`

The first version also had the sentence "Do not log out." in the entering text and a broadcast for combat logging; both
were removed together with combat logging.

## 6. Combat Tracking

Combat data is tracked per player UUID, never by name:

- one expiry timestamp per pair of players (the opponents of a player and when each entry ends),
- the last player who damaged the player,
- whether the player was already told they are in combat.

Nothing is stored in the database.

## 7. Death Handling

- A death ends the combat of the dead player and removes the dead player from the opponents of everybody else; a player
  left without an opponent is out of combat too (`modules.combat.end-on-death`, default true).
- The combat system does not award kills or change Strength; that is done by the Strength module on the death event.

## 8. Weapon Switching

The unlock module asks the combat module whether the player is in combat. A refused switch does not use up one of the
two switches. While the combat module is off, nobody is in combat. The weapon menu shows the combat state and the
remaining time.

## 9. Configuration

| Setting | Default |
|---|---:|
| `modules.combat.tag-seconds` | 30 |
| `modules.combat.tag-blocked-hits` | true |
| `modules.combat.end-on-death` | true |
| `modules.combat.notify.enter`, `.leave` | true, true |
| `modules.combat.teleport.block` | true |
| `modules.combat.teleport.blocked-causes` | COMMAND, PLUGIN, UNKNOWN |
| Combat messages | language files |

## 10. Implementation Notes

- The state is `CombatTracker` (pure Java, tested without a server); the module wires it to damage, death and teleport
  events and to the weapon switch.
- The Java API has `MetrionApi#isInCombat(UUID)`.
- Administrative bypass is permission-based.
