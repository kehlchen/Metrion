# Metrion 0.4 (Phases 1 to 7 implemented, not yet built against Paper or tested on a server)

Strength-based combat progression for Paper/Purpur 26.3. This is the clean rebuild; the old prototype is not used.

## Status

All planned modules are implemented (Phases 1 to 7): core, Strength damage and kills, weapon unlocks and selection, the ability system, nine weapon modules, Strength Bottle and recipes, the GUI, the public Java API, the client mod bridge and the combat tag. Phase 7 added the combat module and checked the integration; see `docs/audit-log.md` A-57 to A-64 and `docs/abschluss.md` for what was verified and what could not be tested without a server. Nothing has been built against the real Paper API or run on a server yet.

| Part | State |
|---|---|
| Config, language files (en/de), plugin log | implemented |
| SQLite storage with migrations and backup | implemented |
| Player data loading before join (denies login on failure) | implemented |
| Strength service (clamped, persisted) | implemented |
| Cooldown service (absolute timestamps, central reset policy) | implemented |
| Module manager (dependencies, runtime enable/disable, persisted) | implemented |
| Modules `strength-damage`, `strength-progression` | implemented (Phase 2) |
| Module `unlock`: weapon unlocks, weapon selection, switch limit | implemented |
| Module `ability`: Ultimate runtime, central activation | implemented, no weapon Ultimate registered yet |
| Module `items`: Strength Bottle (marker and serial, redeemed once per serial), recipes from the config, `/metrion admin bottle give`, `/strengh withdraw` (one level per bottle), own item model from the resource pack in `resourcepack/` | implemented (Phase 5, extended 2026-11-25), not yet tested on a server |
| Modules `weapon-mace`, `weapon-shield`, `weapon-sword`, `weapon-axe`, `weapon-crossbow`, `weapon-bow`, `weapon-trident`, `weapon-spear`, `weapon-armor`: passives, Ultimates, temporary item changes with protection, damage pipeline | implemented (Phase 4), not yet tested on a server |
| Module `mod-bridge`: channel `metrion:bridge`, protocol v1 | implemented, optional |
| Module `gui`: weapon selection, weapon detail, unlock and switch-limit menus (`/metrion gui`), click protection, `/metrion admin gui selftest` | implemented, not yet tested on a server |
| Module `resource-pack`: sends configured resource packs to players when they join (off by default) | implemented (2026-11-25), not yet tested on a server |
| Module `combat`: combat tag (30 s, configurable), refuses weapon switching and configured teleports while tagged; no combat logging | implemented (Phase 7), not yet tested on a server |
| Public Java API (`MetrionApi`, events) | implemented |
| Commands `/metrion`, `/strengh` | implemented |

## Build

Requires JDK 25 and Gradle 9.x. The Gradle wrapper is not included (it could not be generated offline); create it once with `gradle wrapper`.

```
./gradlew build
```

The plugin jar is written to `build/libs/`. The Paper API is pinned to `26.3.build.252-stable`; if that version cannot be resolved, see `docs/analyse.md` section 5.1.

## First start

Creates `plugins/Metrion/` with `config.yml`, `lang/en.yml`, `lang/de.yml`, `data.db`, `logs/latest.log` (rolled daily into `log-<date>.tar.gz`) and `backups/` (only before schema changes of an existing database).

## Commands and permissions

| Command | Permission | Purpose |
|---|---|---|
| `/strengh [player]` | `metrion.use`, `metrion.strength.other` for others | show Strength |
| `/strengh withdraw [amount]` (also `/metrion withdraw`) | `metrion.withdraw` (default true) | turn Strength into Strength Bottles, one level per bottle; needs module `items` and inventory room; nothing to withdraw at 0 Strength |
| `/metrion status [player]` | `metrion.use`, `metrion.admin` for others | Strength and running cooldowns |
| `/metrion weapon list\|select <weapon>\|unlock <weapon> <passive\|ultimate>` | `metrion.use` | show, choose and unlock weapons |
| `/metrion ultimate` | `metrion.use` | activate the Ultimate of the selected weapon |
| `/metrion lang <code\|auto>` | `metrion.use` | choose own language |
| `/metrion module list\|info\|enable\|disable <id>` | `metrion.admin.module` | manage modules |
| `/metrion admin strength get\|set\|add <player> [value]` | `metrion.admin.strength` | read/change Strength |
| `/metrion reload` | `metrion.admin` | reload language files and `language.*` |
| (no command) | `metrion.combat.bypass` (default op) | teleport while combat-tagged |

## Tests

`./gradlew test` runs JUnit 5 tests for the Bukkit-free logic (279 tests; in the last check 270 ran green without a real JUnit and without the SQLite driver, see `docs/audit-log.md` A-63). `StorageIntegrationTest` uses a real SQLite file and needs the `sqlite-jdbc` test dependency from `build.gradle.kts`.

## Java API

```java
MetrionApi api = Bukkit.getServicesManager().load(MetrionApi.class);
api.activateUltimate(player.getUniqueId(), ActivationSource.API);
```

Call it on the main thread. The API is read-only apart from Ultimate activation, which uses the same checks as the command and the client mod bridge. Events: `MetrionStrengthChangeEvent`, `MetrionWeaponSelectEvent`, `MetrionUltimateActivateEvent` (cancellable), `MetrionAbilityEndEvent`.

## Strength rules that differ from the original documentation

A player who dies with 0 Strength gives the killer nothing (no level, no bottle). Requested on 2026-11-25; set
`modules.strength-progression.kill-needs-victim-strength: false` to get the documented rule back (`docs/open-items.md` O-56).

## Stackable bottles with duplication protection

Strength Bottles handed out in one go (a withdrawal, a give, a kill drop, one craft) are a batch: they share a serial number
and the batch size, stack with each other, and the database lets the serial be drunk only as often as the batch had bottles
(`modules.items.bottle.duplication-protection: true`, `docs/open-items.md` O-59). Bottles of different batches do not stack.
With `false` all bottles are identical and stack, but a duplicated bottle gives Strength.

## Resource pack

The Strength Bottle uses the item model `metrion:strength_bottle` (`modules.items.bottle.item-model`). The pack is in
`resourcepack/` (a ready zip is delivered with the project). Players without the pack see a missing-model cube, so make
sure they get it: either the module `resource-pack` (sends the configured packs when a player joins; off by default until
a hosted pack with its SHA-1 is configured, see `docs/open-items.md` O-60 and `doc/resource-pack.md` in the
documentation), or `resource-pack`, `resource-pack-sha1` and `require-resource-pack=true` in `server.properties`. Or set the
model to `""` for the vanilla look. The pack format (97) is taken from community sources and was not checked against the
game; see `resourcepack/README.md` and `docs/open-items.md` O-58.
