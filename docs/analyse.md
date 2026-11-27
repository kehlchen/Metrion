# Metrion – Analyse (Phase 0)

**Stand:** 18.11.2026 · **Ziel:** Paper-API 26.3 / Purpur 26.3 (Build 2658), Java 25 · **Verzeichnis:** `plugin/Code/0.4/docs/`

Dieses Dokument ist das Ergebnis von Phase 0. Es wurde **kein Plugin-Code** geschrieben. Gameplay-Mechaniken, die von offenen Entscheidungen abhängen, sind nicht umgesetzt. Offene Entscheidungen stehen vollständig in `open-items.md` (IDs `O-nn`), Entscheidungen und Verifikationen in `audit-log.md`.

## 0. Legende

| Kategorie | Bedeutung |
|---|---|
| **DOKUMENTIERT** | In der aktuellen Projektdokumentation (`plugin/doc/`) eindeutig beschrieben |
| **ENTSCHIEDEN** | Im Umsetzungs-Prompt oder durch eine ausdrückliche Vorgabe des Projektinhabers festgelegt |
| **TECHNISCH ENTSCHIEDEN** | Implementierungsentscheidung ohne Änderung der Gameplay-Regeln |
| **VORSCHLAG** | Mögliche Lösung, braucht Bestätigung |
| **OFFEN** | Gameplay-Entscheidung fehlt (siehe `open-items.md`) |
| **ZU TESTEN** | Verhalten muss auf einem echten Server geprüft werden |

### 0.1 Was in dieser Analyse geprüft wurde und was nicht

| Prüfung | Stand |
|---|---|
| Alle Dateien der Mechanik-, Crafting-, Datenstruktur-, Architektur-Doku, `rules.md`, `README`, `GUIDE`, Umsetzungs-Prompt | vollständig gelesen |
| `reserch.md` (125 KB, älterer Research-Report) | Gliederung vollständig, Abschnitte 3.1–3.6, 3.13, 5, 6, 9–11, 15 im Detail; nicht maßgeblich für Gameplay |
| `gui-specification.md` (65 KB) | Gliederung, Abschnitte 4–5 und 10 gelesen; Slot-Tabellen der vier Menüs **nicht** im Detail (erst in Phase 6 relevant) |
| Prototyp `MetrionPrototyp` (4.723 Zeilen Java) | nur `build.gradle.kts`, `plugin.yml`, `config.yml`, `DamageMath` angesehen, als Orientierung. Nichts wird übernommen |
| Paper-API-Version, MockBukkit | per Websuche geprüft (Abschnitt 5) |
| Build, Tests, Server-Start | **nicht möglich**: Sandbox hat Java 21, kein Gradle, kein Netzwerk (Abschnitt 5.4) |
| API-Signaturen (`javap` gegen paper-api 26.3) | **nicht möglich** (kein Jar verfügbar). Alle API-Angaben sind aus Doku/Research und als ZU TESTEN markiert |

## 1. Projektstruktur (tatsächlich vorgefunden)

```
metrion/
├── promt.md                  # alter, kurzer Prompt (171 Zeilen), durch den vollständigen Umsetzungs-Prompt ersetzt
├── rules.md                  # Serverregeln (kein Gameplay-Spec)
├── minecraft-dev.skill       # Skill (ZIP): SKILL.md + references/ (Paper, Fabric, Versionen)
└── plugin/
    ├── README.md, GUIDE.md   # Überblick, Quellenreihenfolge
    ├── Code/MetrionPrototyp/ # alter Prototyp (nicht Grundlage)
    └── doc/
        ├── mechanics/        # strengh.md, weapon_unlock_system.md, combat.md, weapons/*.md (9 Waffen)
        ├── crafting/         # rezepte.md
        ├── reserch/          # reserch.md, technical-architecture.md, datastructur-architecture.md
        └── textures/gui/     # gui-specification.md, Stitch-Export (DESIGN.md, screens)
```

`plugin/Code/0.4/` existierte nicht und wird neu aufgebaut. Dieses `docs/`-Verzeichnis liegt darin.

## 2. Dokumentationsübersicht und Quellenhierarchie

### 2.1 Angewandte Hierarchie (Prompt Abschnitt 3)

1. `plugin/doc/` (Mechaniken) → 2. weitere aktuelle Projektdokumentation → 3. ausdrückliche Entscheidungen im Prompt → 4. Paper/Purpur-Dokumentation → 5. eigene technische Vorschläge.
Zusätzlich gilt `GUIDE.md`: Waffen-Dateien vor `strengh.md` vor `weapon_unlock_system.md`.

### 2.2 Dateien

| Datei | Inhalt | Rolle |
|---|---|---|
| `mechanics/strengh.md` | Strength-Werte, Kills, Bottles, Anforderungen, Schadensskalierung | maßgeblich, in zwei Punkten überholt (K1, K2) |
| `mechanics/weapon_unlock_system.md` | Freischaltung, Auswahl, Wechsel-Limit, Aktivierung, Rezepte, Persistenz | maßgeblich |
| `mechanics/combat.md` | Combat-Tag, Teleport-Sperre, **Combat-Logging** | teilweise überholt: Combat-Logging ist ausgeschlossen (K5) |
| `mechanics/weapons/*.md` | je Waffe Passive, Ultimate, Dauer, Cooldown, Strength, Materialien | maßgeblich |
| `crafting/rezepte.md` | Rezept „Strength“, Rezept „Goldener Apfel“ | maßgeblich, aber „Crystal“ undefiniert (O-08) |
| `reserch/*` | Research-Report, Architekturvorschlag, Datenbankkonzept | nur technische Orientierung, **nicht** für Gameplay |
| `textures/gui/*` | GUI-Spezifikation aus Stitch-Export | Eingabe für Phase 6 (O-16) |
| `rules.md` | Serverregeln für Spieler | größtenteils Moderationsregeln, nicht Plugin-Logik (O-10, O-11) |

## 3. Widersprüche zwischen Quellen

| ID | Thema | Quelle A | Quelle B | Behandlung |
|---|---|---|---|---|
| K1 | Strength-Verlust | `strengh.md §3`, README: „Dying to players removes 1“ | Prompt 0.4: **jeder** Tod kostet 1, keine Ausnahme | **ENTSCHIEDEN** nach Prompt 0.4 (ausdrücklich verbindlich). `strengh.md` ist an dieser Stelle veraltet und sollte angepasst werden |
| K2 | Schadensformel | `strengh.md §7`: +5 % pro Level | Prompt 5.1: flach +1 pro Level, **nach** Rüstung/Verzauberung addiert | **ENTSCHIEDEN** flach +1 pro Level (deckt sich mit früherer Vorgabe des Projektinhabers). Die in `strengh.md §7` geforderte Konfigurierbarkeit pro Level bleibt erhalten (Wertetabelle `bonus-per-level`) |
| K3 | Cooldown-Reset bei Tod | README, `weapon_unlock_system §4`: „Death resets ability cooldowns“ | `datastructur-architecture.md`: Tod setzt Cooldowns nicht zurück; Prompt 0.3: Mace-Smash wird nicht zurückgesetzt | **ENTSCHIEDEN (18.11.):** Tod setzt **keinen** Cooldown zurück. Die Doku ist an dieser Stelle veraltet (O-12) |
| K4 | Combat-Tag-Dauer | README, `weapon_unlock_system §4`: 30 s | `combat.md §2/§9`: 15 s | **OFFEN** (O-01) |
| K5 | Combat-Logging | `combat.md §3, §5, §7, §9`: Strafe = Tod, Drops, Kill-Credit | Prompt 0.4/5.4: nicht implementieren | **ENTSCHIEDEN**: nicht implementiert. Combat-Tag selbst bleibt (Teleport, Waffenwechsel) |
| K6 | Crossbow-Zähler | `crossbow.md`: Reset **bei Aktivierung** | Prompt 5.5/14: Reset **nach Ende** der Ultimate | **ENTSCHIEDEN (20.11.):** Reset nach Ende der Ultimate (O-33) |
| K7 | Bow-Passive | `bow.md`: Passive ist beschrieben (zufälliger Debuff, Schild-Durchschlag) | Prompt 5.2: Passive soll erst per Vorschlägen entschieden werden | **ENTSCHIEDEN (18.11.):** die dokumentierte Variante (A0). Debuff-Liste noch offen (O-20) |
| K8 | Bow-Ultimate | `bow.md`: Positionstausch nach einem Schuss, kein Cooldown bei nicht teleportierbarem Ziel | Prompt 5.3: 3 Schussversuche, Cooldown nach Ende | Prompt gilt für die Struktur (**ENTSCHIEDEN**). Cooldown startet immer, auch ohne Tausch: **ENTSCHIEDEN (20.11.)** (O-34) |
| K9 | Mace-Ultimate | `mace.md`: Cooldown 2 min, aber **kein** Vermerk „Cooldown startet nach Ende“ | alle anderen Waffen haben ihn | **ENTSCHIEDEN (20.11.):** Smash-Cooldown-Regeln siehe O-35; Prüfung der Machbarkeit beim Mace-Bau offen |
| K10 | GUI-Namen/Werte | Stitch-Screens widersprechen sich selbst | Mechanik-Doku | Mechanik-Doku gewinnt, GUI zeigt nur an (Phase 6, O-16) |
| K11 | Spracheinstellungen | Prompt: „Deutsch und Englisch“, Frage 9 offen | frühere Vorgabe des Projektinhabers: Standard Englisch, Server- und Spielersprache | **ENTSCHIEDEN (20.11.)** (O-15) |
| K12 | Plugin-Logdatei | nicht im Prompt | frühere Vorgabe: zusätzliches Plugin-Log (`latest.log`, `log-<datum>.tar.gz`) im Plugin-Ordner | **ENTSCHIEDEN (20.11.)** (O-15) |

## 4. Gameplay-Mechaniken

### 4.1 Strength-System

| Regel | Wert | Kategorie |
|---|---|---|
| Startwert / Minimum / Maximum | +2 / 0 / +5 | DOKUMENTIERT |
| Tod (jede Ursache) | −1, nie unter 0 | ENTSCHIEDEN (Prompt 0.4) |
| Kill durch Spieler (laut Death Message erkennbar) | Killer +1, falls unter +5 | ENTSCHIEDEN |
| Killer bereits +5 | Strength Bottle als Drop des gestorbenen Spielers, Opfer verliert trotzdem 1 | DOKUMENTIERT (`strengh.md`) / ENTSCHIEDEN |
| Strength Bottle | +1 beim Konsum; bei +5 nicht konsumierbar | DOKUMENTIERT |
| Strength 0 | Vanilla-Verhalten, keine zusätzlichen Einschränkungen | DOKUMENTIERT |
| Anforderungen | Passive +1, Ultimate +3, unabhängig von der Freischaltung geprüft | DOKUMENTIERT |
| Schadensbonus | flach +1 pro Level, **nach** Rüstung/Verzauberung, selbst nicht reduziert | ENTSCHIEDEN |
| Bonus gilt für Schaden von Spielern an Spielern **und Mobs** | | ENTSCHIEDEN (frühere Vorgabe) |
| Bonus gilt für allen Schaden, den Spieler verursachen | | ENTSCHIEDEN (18.11., O-02) |
| Strength Item = Strength Bottle (ein Item-Typ) | | ENTSCHIEDEN (18.11., O-07) |
| Cooldown-Skalierung, Schild/Absorption/Resistance | | **OFFEN** (O-03, O-04) |

### 4.2 Freischaltung, Auswahl, Wechsel (alles DOKUMENTIERT)

- Je Waffe zwei getrennt freischaltbare Fähigkeiten (Passive, Ultimate); permanent, Materialien werden genau einmal verbraucht, keine Strength nötig, Rezepte konfigurierbar.
- Genau eine Waffe ausgewählt; nur deren Fähigkeiten sind nutzbar.
- Wechsel: höchstens 2 erfolgreiche Wechsel im rollierenden 10-Minuten-Fenster, nur außerhalb von Combat, erneutes Wählen und abgelehnte Wechsel zählen nicht, Persistenz über Logout/Neustart, Tod setzt nicht zurück.
- Ultimate-Aktivierung: freigeschaltet, Waffe gewählt, Strength ≥ 3, kein Cooldown, waffenspezifische Zusatzbedingungen. Standardtaste `G`, konfigurierbar.
- Persistenz: Freischaltungen, Auswahl, Wechsel-Zeitstempel, Cooldowns, Fortschritt (z. B. Crossbow-Ladung).
- Cooldown-Handling: Waffenwechsel setzt nur die Cooldowns der **neu gewählten** Waffe zurück (DOKUMENTIERT, `mace.smash` ausgenommen); **Tod setzt nichts zurück** (ENTSCHIEDEN 18.11., entgegen der älteren Doku); Cooldown startet **nach** Ende der Fähigkeit. Unterbrechungsfälle: O-13.

### 4.3 Waffen (DOKUMENTIERT, sofern nicht anders vermerkt)

Passive: +1 Strength. Ultimate: +3 Strength. Alle Werte konfigurierbar.

| Waffe | Passive | Ultimate | Dauer / Cooldown (Ultimate) | Zusatz |
|---|---|---|---|---|
| **Sword** | Nach 3 Treffern gegen Spieler (kein Zeitlimit) sind Angriffe kritisch, bis ein Angriff keinen Spieler trifft | Angriffs-Cooldown −50 %, Zweitschwert in der Offhand | 15 s / 3 min | Aktivierung erst nach 5-Treffer-Combo innerhalb 30 s, manuell mit `G` |
| **Axe** | Nach 5 kritischen Treffern mit der Axt 1 s Stun | Kritische Treffer machen doppelten Schaden | 15 s / 5 min | Dauer konfigurierbar |
| **Bow** | Jeder Pfeil mit zufälligem Debuff (konfigurierbare Liste), Pfeile durchdringen Schilde | Positionstausch mit getroffenem Spieler; nicht teleportierbar → keine Aktivierung, kein Cooldown | – / 5 min | Prompt 5.3: 3 Schussversuche, `setPierceLevel` (K7, K8) |
| **Crossbow** | Projektile durchdringen Schilde, 30 % Entzündungschance | Power V + Quick Charge V auf der Armbrust | 30 s / 3 min | Ladung: 15 Spielertreffer (nur Spieler, keine Mobs), Aktivierung manuell (K6) |
| **Trident** | wird zur schwertartigen Waffe, kann Schilde deaktivieren | Gewitter: jeder kritische Treffer ruft Blitz (+25 % Blitzschaden, Hauptziel und Gegner im Radius 5), „crit does extra damage“ | 20 s / 3 min | Dauer, Radius, 25 % konfigurierbar |
| **Shield** | Wird der Schild durch einen Treffer deaktiviert: −25 % eingehender Schaden für 5 s | 15 s unverwundbar gegen **spielerverursachten** Schaden | 15 s / 3 min | Umweltschaden nicht verhindert |
| **Mace** | Mace-Cooldown −50 % (3 min → 1,5 min) | Wind Burst II, Mace ohne Cooldown | 30 s / 2 min | Smash-Cooldown laut Prompt 0.3 (Abschnitt 9) |
| **Spear** | Angriffsgeschwindigkeit wie Schwert-Stich, +1 Schaden | Vorwärtsschub wie Lunge III | 30 s / 3 min | Stärke/Reichweite konfigurierbar |
| **Armor** | Getragene Diamantrüstung wird zu Netherit (nur Getragenes) | kein Rückstoß, 15 s unverwundbar gegen Spielerschaden, Goldene Äpfel geben Absorption IV | 15 s / 5 min | Absorption: Vanilla-Dauer |

Freischalt-Materialien: siehe `weapon_unlock_system.md §6` bzw. die Waffen-Dateien; sie sind in der Doku ausdrücklich als **konfigurierbare Vorschläge** bezeichnet. Umsetzung als Config-Defaults.

### 4.4 Zusätzliche Entscheidungen aus dem Prompt (ENTSCHIEDEN)

- **Mace-Smash-Cooldown**: 3 min, mit Passive 1,5 min; wird nicht durch Tod, Strength-Verlust, Respawn, Logout oder Waffenwechsel zurückgesetzt; separate Cooldown-ID.
- **Bow-Ultimate**: einmal aktivieren, drei Schussversuche, Treffer auf Spieler tauscht Positionen, nicht teleportierbar → kein Tausch, endet nach dem dritten Versuch, keine feste Laufzeit, Cooldown beginnt nach dem Ende, `AbstractArrow#setPierceLevel`, ein Pfeil verbraucht nie mehrere Versuche.
- **Sword-Fehlschlag**: Angriff ins Leere, auf Block, auf Nicht-Spieler oder ohne gültigen Spielertreffer.
- **Crossbow**: 15 Spielertreffer, keine Aufladung durch Mobs/Blöcke.
- **Combat-Tag** gilt für Teleport-Einschränkungen und Waffenwechsel, **ohne** Combat-Logging-Strafe.
- Commands: `/metrion` (Haupt), `/strengh` (zusätzlich, Zweck **OFFEN**, O-14).

## 5. Technische Anforderungen und Verifikation

### 5.1 Paper-API-Version (Prompt 0.1)

| Aussage | Beleg |
|---|---|
| Format `26.3.build.N-{alpha\|beta\|stable}` ist gültig; `26.3.252` ist **ungültig** | Paper-Doku zum Projekt-Setup, Skill-Referenz, Beispiele aus Fremdprojekten |
| `26.3.build.252-stable` und `26.3.build.253-stable` existieren sehr wahrscheinlich | Renovate-Bot-PR in einem Fremdrepo hob `paper-api` am 14.11. auf 252-stable und am 16.11.2026 auf 253-stable (indirekter Beleg: Renovate schlägt nur im Repository vorhandene Versionen vor) |
| Der Research-Snapshot vom 14.11. nannte 251-stable als neueste API-Version | Skill-Referenz (überholt) |
| Direkter Abruf von `maven-metadata.xml` | **nicht erfolgt** (Abruf scheiterte an Tool-Regeln, Sandbox ohne Netz) |

**TECHNISCH ENTSCHIEDEN:** exakt `io.papermc.paper:paper-api:26.3.build.252-stable` pinnen (Beispiel aus dem Prompt), **keine** `+`-Version (reproduzierbar, `+` würde auch alpha/beta treffen). Beim ersten Online-Build prüfen, ob 252 auflösbar ist; sonst Fallback 251 bzw. 253 und Abweichung dokumentieren.

### 5.2 Weitere Versionsentscheidungen (TECHNISCH ENTSCHIEDEN, ZU TESTEN beim ersten Build)

| Komponente | Wahl | Hinweis |
|---|---|---|
| Java | Toolchain 25, `options.release = 25` | Gradle muss auf JDK 25 laufen, ab Gradle 9.1 |
| Gradle | 9.x Wrapper, Kotlin DSL | Skill nennt 9.9.1 als aktuell (Snapshot 14.11.) |
| Plugin-Deskriptor | `plugin.yml`, `api-version: '26.3'` | Standard laut Skill; kein `paper-plugin.yml` |
| Commands | Brigadier über `LifecycleEvents.COMMANDS` | Bukkit-`CommandExecutor` ist ab 26.3 `@Obsolete` |
| Texte | Adventure/MiniMessage | kein `ChatColor`, keine `§`-Strings |
| SQLite | **kein** eigener Treiber: Paper bündelt `sqlite-jdbc` zur Laufzeit; im Test `testRuntimeOnly` | Research: Treiber 3.49.1.0, ZU TESTEN gegen den echten 26.3-Server |
| Shadow | **nicht nötig** (keine Fremdbibliotheken) | Adventure/Paper nie shaden |
| Tests | JUnit 5 für Domänenlogik (Bukkit-frei) | |
| MockBukkit | `mockbukkit-v26.3` **nicht belegt**: gefunden wurden `v26.1.2` (4.114.0) und `v26.2` (4.116.1, 4.117.0) | Prüfen vor Verwendung. Fallback: Domänenlogik hinter Interfaces, reine JUnit-Tests; Listener-Verhalten per Servertest |

### 5.3 Datenhaltung
SQLite (WAL, `foreign_keys=ON`, `busy_timeout`), eine Verbindung auf eigenem Einzel-Thread, Migrationen über `PRAGMA user_version`, UUID als Schlüssel (Details Abschnitt 8).

### 5.4 Grenzen dieser Umgebung
Sandbox: OpenJDK 21, kein Gradle, Netzwerk für Build-Tools deaktiviert. Daher gilt für **alle** späteren Phasen: Ich kann Code schreiben und Domänenlogik mit JDK 21 prüfen (Java-25-Features vermeiden, wo nicht nötig), aber **weder** den Gradle-Build gegen paper-api 26.3 **noch** einen Serverstart nachweisen. Das Abnahmekriterium „Build erfolgreich“ und alle `ZU TESTEN`-Punkte müssen bei dir bzw. in einer Umgebung mit Java 25 und Netz bestätigt werden. Ich werde nie „funktioniert“ behaupten, wo nur geschrieben wurde.

## 6. Architekturvorschlag (VORSCHLAG)

Paket `dev.kehlchen.metrion` (frühere Vorgabe des Projektinhabers), ein Gradle-Modul.

```
dev.kehlchen.metrion
├── Metrion.java                 # nur Verdrahtung (onLoad/onEnable/onDisable)
├── api/                         # öffentliche Java-API (stabil, @since), keine Importe aus internen Paketen
├── core/
│   ├── module/                  # Module, ModuleManager, ModuleState
│   ├── storage/                 # Database, Migrations, Repositories, DbExecutor
│   ├── player/                  # PlayerState, PlayerStateManager (Cache, Load-Gating)
│   ├── strength/                # StrengthService (Clamp, Änderungsgrund, Events)
│   ├── cooldown/                # CooldownService, CooldownId
│   ├── item/                    # TempItemManager, MetrionItems (PDC-Keys)
│   ├── lang/                    # MessageService (Server- und Spielersprache)
│   ├── config/                  # typisierte Config + Validierung
│   └── audit/                   # Plugin-Log (falls O-15 bestätigt)
├── module/                      # alle abschaltbaren Module (Abschnitt 7)
│   ├── combat/  unlock/  ability/  weapon/{sword,axe,bow,...}/  items/  gui/  bridge/
└── command/                     # /metrion, /strengh (Brigadier)
```

Grundsätze (TECHNISCH ENTSCHIEDEN):
- Listener sind dünn und delegieren an Services; keine SQL in Listenern.
- Domänenlogik (Strength-Rechnung, Cooldown-Rechnung, Combo-Zustände, Modul-Abhängigkeiten) ohne Bukkit-Typen, damit sie ohne Server testbar ist.
- Bukkit-/Paper-API nur auf dem Main-Thread; DB-Threads rufen sie nie auf; Ergebnis kommt per Scheduler zurück.
- Ein zentraler Ticker statt Scheduler pro Spieler und Fähigkeit; Zeit über absolute Zeitstempel.
- Der Gesamtrahmen entspricht dem Architekturvorschlag in `technical-architecture.md` (Services, Registries), aber mit der Modul-Schicht aus dem Prompt.

## 7. Modulübersicht (ENTSCHIEDEN am 20.11.2026 in O-17, beantwortet Prompt-Frage 12)

**Core (immer aktiv, nicht abschaltbar):** Datenbank, Spielerzustände, StrengthService, CooldownService, TempItemManager, MessageService, Modulverwaltung, **API-Core**, Command-Grundgerüst.

| Modul-ID | Inhalt | Hängt ab von |
|---|---|---|
| `strength-damage` | zentrale Schadenspipeline, Strength-Bonus (Abschnitt 11) | Core |
| `strength-progression` | Tod/Kill/Bottle-Drop (Abschnitt 12) | Core |
| `combat` | Combat-Tag, Teleport-Einschränkung (niedrige Priorität, wird zuletzt gebaut, evtl. später als eigenes freischaltbares Modul) | Core |
| `unlock` | Freischaltung, Waffenauswahl, Wechsel-Limit | Core; weich: `combat` |
| `ability` | AbilityService, zentrale Ultimate-Aktivierung | `unlock` |
| `weapon-sword` … `weapon-armor` (9) | Passive/Ultimate je Waffe | `ability`, `strength-damage` |
| `items` | Strength Bottle, Strength-Item, Rezepte | Core |
| `gui` | 54-Slot-Menüs (Infrastruktur) | `unlock`, `ability` |
| `mod-bridge` | Plugin-Messaging zu einem künftigen Client-Mod | `ability` |

Regeln (aus Prompt 9.1, TECHNISCH ENTSCHIEDEN):
- Lifecycle: `register → enable → disable`; `enable` darf scheitern, ohne andere Module zu beeinträchtigen (Fehler wird geloggt, Zustand `FAILED`, Plugin läuft weiter).
- Aktivieren: Abhängigkeiten müssen aktiv sein (sonst Ablehnung mit Liste). Deaktivieren: abgelehnt, solange ein **aktives** abhängiges Modul existiert.
- Beim Deaktivieren: Listener per `HandlerList.unregisterAll(listener)`, Ticker-Einträge entfernen, aktive Effekte beenden (Undo-Handler), temporäre Items zurückgeben, Rezepte entfernen.
- Zustand je Modul persistent in Tabelle `modules`; Standard: alle an.
- Die Java-API bleibt auch bei deaktivierten Modulen verfügbar und liefert dann definierte Fehler (`MODULE_DISABLED`).

**Command-Vorschlag** (Prompt 9.4): `/metrion module list`, `/metrion module info <id>`, `/metrion module enable <id>`, `/metrion module disable <id>`, mit Tab-Vervollständigung und Permission `metrion.admin.module`.

## 8. Datenbankkonzept (VORSCHLAG, TECHNISCH)

Datei: `plugins/Metrion/data.db`. Migrationen V1…Vn über `PRAGMA user_version`, je Migration eine Transaktion, vor strukturellen Migrationen automatische Sicherung (`VACUUM INTO`). Eine Verbindung, nur auf dem DB-Thread; Pool bringt bei SQLite mit einem Schreiber nichts.

| Tabelle | Spalten (Auszug) | Zweck |
|---|---|---|
| `players` | `uuid` PK, `strength`, `selected_weapon`, `first_join`, `last_join`, `updated_at` | Kernzustand |
| `unlocked_abilities` | `uuid`, `weapon`, `ability_type` (PASSIVE/ULTIMATE), `unlocked_at`; PK alle drei | Freischaltungen |
| `weapon_switches` | `uuid`, `switched_at_ms` | rollierendes Wechsel-Fenster |
| `cooldowns` | `uuid`, `cooldown_id`, `expires_at_ms`; PK `uuid`+`cooldown_id` | Abschnitt 9 |
| `ability_progress` | `uuid`, `key`, `int_value` | Fortschritt (z. B. Crossbow-Ladung, „Ultimate bereit“) |
| `active_effects` | `uuid`, `effect_id`, `started_at_ms`, `ends_at_ms`, `payload` | nur Effekte, die nach Neustart sicher beendet werden müssen |
| `temp_item_ledger` | `entry_id` PK, `uuid`, `effect_key`, `slot`, `original_bytes` BLOB, `marker`, `state`, `created_at` | Abschnitt 10 |
| `modules` | `module_id` PK, `enabled`, `updated_at` | Modulzustand |

Nicht vom Prompt gefordert und deshalb **nicht** in V1: Kill-/Todesstatistiken, Trust-Listen, Bottle-Seriennummern-Ledger (VORSCHLAG für Phase 5, falls Duplikatschutz gewünscht ist, siehe O-07).

**Laden/Speichern (TECHNISCH ENTSCHIEDEN):**
- Spielerdaten werden in `AsyncPlayerPreLoginEvent` (läuft bereits asynchron) geladen und im Cache bereitgestellt, **bevor** der Spieler die Welt betritt. So kann nie mit Standardwerten gespielt und überschrieben werden. Schlägt das Laden fehl, wird der Login abgelehnt (fail-closed).
- Änderungen: Cache sofort, Schreiben über eine geordnete Queue auf den DB-Thread; Strength-Änderungen, Freischaltungen und Cooldown-Starts werden zeitnah geschrieben, nicht nur beim Logout.
- Zusammengehörige Änderungen (Unlock + Materialverbrauch-Protokoll, Tod + Strength-Verlust + Kill-Gutschrift) in **einer** Transaktion.
- Shutdown: Queue leeren, dann Verbindung schließen.

## 9. Cooldown-Konzept (VORSCHLAG, TECHNISCH)

- `CooldownId` = stabiler String je Spieler-UUID, **nie** an Item-Instanzen gebunden: z. B. `sword.ultimate`, `mace.ultimate`, `mace.smash`. Jede Fähigkeit hat ihre eigene ID, sodass sich Cooldowns nicht überschreiben (Prompt 4.3).
- Speicherung als absoluter Zeitstempel (`expires_at_ms`, Epoch-Millisekunden), Cache + DB. Abgelaufene Einträge gelten als beendet und werden bei Abfrage oder periodisch gelöscht. Kein Scheduler pro Spieler/Fähigkeit.
- API des `CooldownService`: `start(uuid, id, duration)`, `isActive`, `remaining`, `clear(uuid, id, reason)` (nur über ausdrücklich definierte Regeln), laden beim Join.
- **Reset-Regeln** sind eine Whitelist je `reason`: `DEATH` setzt **nichts** zurück (ENTSCHIEDEN), `WEAPON_SWITCH` nur die Cooldowns der neu gewählten Waffe und nie `mace.smash`, `ADMIN` darf alles. Fest im Code und durch Test abgesichert.
- **Beginn nach Ende** der Fähigkeit (DOKUMENTIERT): der Cooldown wird beim Beenden gestartet, nicht beim Aktivieren. Unterbrechungsfälle: O-13.
- **Mace-Smash** (ENTSCHIEDEN): Cooldown-Länge wird **beim Start** festgelegt (3 min bzw. 1,5 min je nach Passive-Zustand in diesem Moment) und danach nicht neu berechnet. Das ist eine technische Konsequenz von „absoluter Zeitstempel“. Falls das Passive danach verloren geht, läuft der kurze Cooldown weiter. *Bestätigung gewünscht in O-35.*
- **Smash-Erkennung** (ZU TESTEN): `EntityDamageByEntityEvent` mit `DamageType.MACE_SMASH`. Nie `Player#isOnGround()` (Client-Wert, fälschbar). Verhalten bei aktivem Cooldown: O-35.

## 10. Konzept für temporäre Items und Ausrüstung (VORSCHLAG, folgt deiner bevorzugten Richtung aus Prompt 12.2)

**Kernidee:** Das temporäre Item steht **im selben Slot** wie das Original und trägt das Original **eingebettet im PDC** (`metrion:original` als Byte-Array, `ItemStack#serializeAsBytes`). Dazu kommt ein Ledger-Eintrag in der DB. Wahrheit ist das eingebettete Original, weil es zusammen mit den Spielerdaten des Servers atomar gespeichert wird (auch bei Crash). Der Ledger ist zweite Absicherung und Admin-Werkzeug.

Eigenschaften:
- **Volles Inventar ist unkritisch:** Das Original wird in denselben Slot zurückgetauscht, es wird nirgends `addItem` benötigt. Das Original belegt keinen zusätzlichen Platz.
- **Eindeutige Kennzeichnung:** PDC `metrion:temp` (Marker-UUID), `metrion:effect`, `metrion:original`. Normale Items besitzen diese Schlüssel nie; Erkennung nie über Name/Lore/Material.
- **Aktivierung:** (1) Original auslesen, (2) Ledger-Eintrag asynchron schreiben, (3) auf dem Main-Thread prüfen, dass Slot und Original unverändert sind und der Spieler lebt/online ist, (4) tauschen. Schlägt (3) fehl, wird abgebrochen und der Eintrag gelöscht, es geht nichts verloren. (Aktivierung kann dadurch 1–2 Ticks dauern.)
- **Schutz während der Aktivität:** Klicks, Shift-Klick, Drag, Doppelklick-Einsammeln, Zahlentaste, Offhand-Tausch (`F`), Drop (`Q`), Creative-Klick, Dispenser-Rüstung, Item-Frame/Armor-Stand, Amboss/Schmiede/Crafting mit markiertem Item, Hopper/Container. Zusätzlich ein Sicherheitsnetz in `ItemSpawnEvent`: Wird ein markiertes Item als Entity gespawnt, wird es entfernt und das Original gesichert zurückgegeben.
- **Erlaubte Aktionen statt blindem Sperren (VORSCHLAG):** Nimmt der Spieler ein temporäres Teil aus dem Slot, bekommt er stattdessen das Original (siehe O-37 für Armor).
- **Tod (TECHNISCH, Interpretation in O-19 zu bestätigen):** In `PlayerDeathEvent` werden temporäre Items aus Drops und `itemsToKeep` entfernt und die **Originale** an deren Stelle gesetzt. Der Spieler verhält sich damit wie nach einem normalen Tod mit seiner echten Ausrüstung (Drop oder keepInventory). Es gibt keine Duplikate zwischen Drops und behaltenen Items.
- **Logout:** `PlayerQuitEvent`: Effekt wird beendet, Originale werden zurückgetauscht, **bevor** der Server die Spielerdaten speichert; Ledger wird auf `RESTORED` gesetzt. Gelingt das nicht, bleibt der Eintrag `PENDING_RESTORE` und wird beim nächsten Join erledigt.
- **Neustart / Plugin-Disable:** `onDisable` stellt alle online Spieler wieder her; beim nächsten Join prüft ein Sweep Inventar (eingebettete Originale) und Ledger. Aktive Fähigkeiten laufen nach Neustart **nicht** weiter (Prompt 12.2). Cooldown-Zeitstempel bleiben unberührt.
- **Fehler bei der Wiederherstellung:** (a) Slot enthält unerwartet etwas anderes → Original in freien Slot, sonst als Item-Drop mit Besitzerschutz am Spieler; (b) Original nicht lesbar → Eintrag auf `FAILED`, Ledger-Kopie verwenden; (c) auch Ledger-Kopie nicht lesbar → Eintrag `FAILED`, ERROR-Log mit UUID/Slot/Zeit, Admin-Meldung. In keinem Fall wird das temporäre Item still gelöscht, ohne dass ein Original gesichert oder der Fehler protokolliert ist.
- **Passive mit Dauerzustand (Armor):** Konvertierung wird bei Join/Strength-/Waffen-/Rüstungsänderung neu bewertet und ist idempotent.
- **Nicht-Item-Effekte** (Spear/Trident-Passive, Sword-Ult-Geschwindigkeit) nutzen **transiente Attribut-Modifier** mit festem Schlüssel statt Item-Ersatz; sie werden nicht gespeichert und können nach einem Crash keine dauerhafte Wirkung hinterlassen.
- **Risiko (ZU TESTEN):** Größe des PDC-Eintrags bei verzauberten/benannten Originalen; Verhalten bei Mehrfach-Stack (nur Items mit Stackgröße 1 werden ersetzt; für Stacks ist keine Fähigkeit vorgesehen).

## 11. Damage-Konzept (VORSCHLAG, ZU TESTEN)

**Kernproblem:** Vanilla wendet Rüstung/Verzauberungen **nach** `setDamage` an. Ein Bonus, der erst nach der Rüstung addiert und selbst nicht reduziert wird (Prompt 5.1), lässt sich nicht einfach mit `setDamage(base + bonus)` erreichen: das würde den Bonus mitreduzieren.

| Option | Idee | Bewertung |
|---|---|---|
| **A (empfohlen, ZU TESTEN)** | In einem Listener auf `HIGHEST` die einzelnen Schadens-Modifier lesen (`getDamage(DamageModifier.*)`), `BASE` um den Bonus erhöhen und alle Reduktionen auf ihren ursprünglichen **absoluten** Wert zurücksetzen. Endschaden = ursprünglicher Endschaden + Bonus. Beispiel aus dem Prompt (6 → 4 → +2 = 6) lässt sich exakt abbilden | `DamageModifier` ist in der Paper-API veraltet; ob es in 26.3 noch funktioniert, ist **nicht verifiziert** (Research kennt es als vorhanden, rät aber ab). Absorptions-/Block-Modifier müssen mit angepasst werden |
| B (Fallback) | Bonus als **zweite** Schadensinstanz direkt nach dem Treffer (`Damageable#damage(bonus, DamageSource)` mit Angreifer als Verursacher) | Trefferimmunität (10 Ticks) verschluckt den zweiten Schaden, sofern sie nicht umgangen wird; löst ein zweites Schadens-Event aus; Rückstoß/Rüstungsverschleiß-Verhalten unklar |
| C | Rohschaden so berechnen, dass nach Rüstung der gewünschte Endschaden herauskommt (Formel invertieren) | fehleranfällig (Rüstung nichtlinear, Verzauberungen, Resistance), nicht empfohlen |

Ablauf (zentral, ein Service `DamagePipeline`; Weapon-Module melden Beiträge vor/nach, der Strength-Bonus kommt **zuletzt**):
1. Ziel/Angreifer bestimmen über `DamageSource#getCausingEntity()` (bei Projektilen der Schütze).
2. Doppelanwendung verhindern: Reentrancy-Guard für plugin-erzeugten Schaden; Marker je Schadensinstanz (Event-Identität), nie über Spielernamen.
3. Waffen-Passives (z. B. Crit, Spear +1) wirken auf den **Rohschaden** (vor Rüstung), außer die Doku sagt etwas anderes.
4. Strength-Bonus aus Tabelle `bonus-per-level` (Standard 0,1,2,3,4,5), Ausführung nach Option A/B.
5. Plugin-eigener Fähigkeitsschaden (z. B. Blitz) läuft **nicht** erneut durch die Strength-Pipeline.

Testbarkeit: Die Rechnung (Rüstungsformel unabhängig, Bonus, Randfälle) als reine Funktion mit JUnit; das Verhalten im Event nur auf dem echten Server (MockBukkit simuliert keinen Vanilla-Kampf).

Offene Gameplay-Fragen dazu: O-02 (Schadensarten), O-03 (Angriffs-Cooldown), O-04 (Schild, Absorption, Resistance).

## 12. Kill-Zuordnung und Todeslogik (ENTSCHIEDEN, Umsetzung TECHNISCH, ZU TESTEN)

- Jeder Tod: −1 Strength (min 0), Verlust in der gleichen Transaktion wie eine eventuelle Kill-Gutschrift.
- Killer-Ermittlung: (1) `PlayerDeathEvent#getDamageSource().getCausingEntity()` ist ein anderer Spieler, sonst (2) der in der **vom Server erzeugten Death Message** genannte Spieler (die Message ist ein übersetzbares Component, dessen Argumente den Verursacher enthalten; Zuordnung über UUID des Online-Spielers, nicht über den Anzeigenamen allein). Eigener Tod (Selbstverschulden) → keine Gutschrift.
- Damit gilt automatisch die Vanilla-Regel für „Tod nach Verwundung durch Spieler“ (Sturz/Lava/Void kurz nach einem Treffer); das Zeitfenster bestimmt Minecraft, nicht Metrion. Prompt-Frage 13 ist dadurch beantwortet (Death Message ist maßgeblich). **ZU TESTEN:** welche Death-Message-Varianten den Verursacher tatsächlich enthalten.
- Bottle statt Strength bei Killer = +5: Item wird am Todesort gedroppt (DOKUMENTIERT: „the dead player drops a Strength Bottle“). **ZU TESTEN:** Verhalten bei `keepInventory` (Item über `World#dropItem` statt über die Drop-Liste, damit es nicht verschwindet).
- Idempotenz: Verarbeitung nur einmal je Tod (Marker je Opfer und Todes-Tick); Totem-Rettung/abgebrochene Tode lösen nichts aus (`PlayerDeathEvent` feuert nur bei echtem Tod).
- Combat-Logging gibt es nicht: ein Disconnect löst nie eine Todesverarbeitung aus.

## 13. Combat-Tag und Teleport (DOKUMENTIERT, Dauer OFFEN)

- Tag, wenn ein Spieler einem anderen Spieler Schaden zufügt oder von ihm Schaden erhält (Nahkampf und Projektile); beide Beteiligte erhalten ihren Tag; jeder gültige Treffer erneuert ihn. Dauer: **O-01** (15 s oder 30 s, konfigurierbar).
- Gespeichert als Ablaufzeitstempel je UUID, im Speicher (nicht über Neustarts, da keine Combat-Logging-Strafe existiert; Begründung: nur Waffenwechsel und Teleport hängen daran). Abweichung von `combat.md §8`, die Persistenz nur für die Strafe forderte. *In O-05 zu bestätigen.*
- Teleport-Einschränkung: `PlayerTeleportEvent` mit Ursache `COMMAND`/`PLUGIN`/`UNKNOWN` wird bei aktivem Tag abgebrochen; Metrions eigene Teleports (Bow-Ultimate) und Admins mit Bypass-Permission ausgenommen. Welche Ursachen (Enderperle, Chorusfrucht, Portale) gesperrt werden: **O-05**.
- Waffenwechsel nur außerhalb des Combat-Tags.
- Meldungen („You are now in combat!“ / „no longer in combat“) konfigurierbar; **kein** Broadcast über Combat-Logout.

## 14. Ability-System (VORSCHLAG, Prompt 12.4)

Eine Klasse je Fähigkeit (`SwordPassive`, `SwordUltimate`, …) hinter einem gemeinsamen Vertrag, nie eine Großklasse. Jede Fähigkeit liefert:

| Bestandteil | Inhalt |
|---|---|
| `id()` | stabile ID, z. B. `sword.ultimate`; zugleich Basis der Cooldown-ID |
| Besitzer | Spieler-UUID im `AbilityContext` (nie ein dauerhaft gehaltenes `Player`-Objekt) |
| Aktivierungsbedingungen | `Result check(ctx)` mit Ablehnungsgrund (Enum), z. B. `NOT_UNLOCKED`, `WRONG_WEAPON`, `STRENGTH_TOO_LOW`, `ON_COOLDOWN`, `CONDITION_NOT_MET`, `MODULE_DISABLED` |
| Cooldown | ID und Dauer (aus Config) |
| Laufzeit | feste Dauer oder ereignisbasiert (Bow: nach 3 Schussversuchen) |
| `activate` / `deactivate` | Effekte registrieren je ein **Undo** im Moment des Anwendens; `end(reason)` führt alle Undos rückwärts aus, jedes in try/catch |
| Unterbrechung | `end(DEATH \| QUIT \| WEAPON_SWITCH \| STRENGTH_LOSS \| DISABLE \| ERROR)`, Cooldown-Folge je Grund: O-13 |
| Modulabhängigkeit | Modul-ID der Waffe |

Passive werden **nicht** pro Treffer neu entschieden, sondern über einen Zustand (aktiv/inaktiv), der bei Join, Strength-Änderung, Waffenwechsel, Tod und Modulwechsel neu bewertet wird (Vorgabe aus `technical-architecture.md §3.2`). Mehrfach ausgelöste Events werden über eine Aktivierungs-ID (`activationId`) entprellt.

**Sword-Fehlschlag-Erkennung (ZU TESTEN):** Treffer zählen auf `EntityDamageByEntityEvent` (`MONITOR`, nicht abgebrochen, Opfer ist Spieler, Angriff des Spielers). Fehlschlag = Arm-Swing (`PlayerArmSwingEvent`) ohne zugehörigen gültigen Spielertreffer im selben/nächsten Tick, gefiltert um Blockabbau/Interaktion. Die **Reihenfolge** von Swing-Event und Attack-Event auf 26.3 ist nicht verifiziert und muss auf dem Server getestet werden. Einschränkung: Ein Swing kurz nach einem Treffer kann ein Zweifelsfall sein (Schild-Block, Treffer-Immunität); die Randfälle stehen in O-30.

## 15. Öffentliche Java-API (VORSCHLAG, Prompt 10.1/10.2)

- Paket `dev.kehlchen.metrion.api`, über Bukkit `ServicesManager` als `MetrionApi` registriert (in `onLoad`/`onEnable`, **unabhängig** von Modulen). Zusätzlich Gradle-Task `apiJar`, der nur `api/**` als eigenes Jar für andere Entwickler packt (kein zweites Gradle-Modul nötig).
- Teilbereiche: `StrengthApi` (lesen; Ändern nur mit Grund und über den StrengthService), `PlayerStateApi` (Auswahl, Freischaltungen, Cooldown-Restzeit, aktive Fähigkeit), `UltimateApi`, `ModuleApi` (nur lesen), Events.
- `UltimateApi#activate(UUID, ActivationSource)` → `ActivationResult` (Record mit `success`, `Reason`, Meldungsschlüssel). Quelle: `COMMAND`, `API`, `MOD_BRIDGE`. **Alle Quellen laufen durch denselben `UltimateService`** (Spieler identifizieren, Spielerdaten geladen?, Modul aktiv?, freigeschaltet?, Waffe gewählt?, Strength?, Cooldown?, Zusatzbedingung?, Combat-Regeln?), danach erst `ability.activate`. Command und API können nicht auseinanderlaufen.
- Events (Bukkit-Events, Main-Thread): `MetrionStrengthChangeEvent` (mit Grund, abbrechbar für Nicht-Tod-Gründe), `MetrionUltimateActivateEvent` (abbrechbar), `MetrionAbilityEndEvent`, `MetrionWeaponSelectEvent`.
- Stabilität: nur Interfaces/Records, `@ApiStatus`/`@since`, keine Exposition interner Klassen. Deaktivierte Module liefern `MODULE_DISABLED`, nie eine Exception.

## 16. Mod-Bridge (VORSCHLAG, Prompt 10.3; Plattform/Protokoll als offene technische Entscheidung O-18)

- Eigenes Modul `mod-bridge`; deaktivierbar, ohne die Java-API zu berühren. Ohne installierten Client-Mod passiert nichts (kein Zwang, kein Kick).
- **Plugin Messaging über einen eigenen Custom-Payload-Kanal** (z. B. `metrion:bridge`). Er ist von der Mod-Plattform unabhängig, es muss also jetzt nicht entschieden werden, ob Fabric, Forge oder ein anderer Loader. Das passt zur Vorgabe, dass ein künftiger Hotkey-Mod auf mehreren Loadern laufen soll. Ob Custom-Payloads auf 26.3 ohne zusätzliche Registrierung beim Client ankommen/abgesendet werden dürfen, ist **ZU TESTEN**.
- Protokoll v1 (binär, klein, mit Version): `HELLO` (Client → Server: Protokollversion), `HELLO_ACK` (Server → Client: Protokollversion, vorgeschlagene Taste, Funktionsumfang), `ULTIMATE_REQUEST` (Client → Server, mit `requestId`), `ULTIMATE_RESULT` (Server → Client: `requestId`, Ergebniscode). Der Spieler wird **aus der Verbindung** bestimmt, nie aus dem Payload. Ratenbegrenzung und maximale Paketgröße; unbekannte/zu neue Versionen werden ignoriert und geloggt.
- Die Taste `G` ist Client-Sache. Das Plugin liefert sie nur als konfigurierbaren Hinweis. **Ohne Client-Mod kann der Server keine beliebige Taste erkennen;** bis dahin erfolgt die Aktivierung über `/metrion ultimate` (VORSCHLAG).

## 17. Bow-Passive: dokumentierter Stand und Vorschläge (Prompt 5.2)

**Entscheidung 18.11.2026:** Es gilt die dokumentierte Variante A0. V1–V4 sind damit hinfällig und bleiben nur als Dokumentation der Prompt-Anforderung erhalten. **Debuff-Liste entschieden am 20.11.2026** (O-20): Slowness I 2 s, Weakness I 3 s, Mining Fatigue I 2 s, Hunger I 3 s.

**Wichtiger Hinweis (K7):** `bow.md` beschreibt bereits eine Bow-Passive. Du musst daher zuerst entscheiden, ob diese Variante gelten soll oder ob eine der Alternativen sie ersetzt (O-20). Keine davon wird vor der Entscheidung implementiert.

Gemeinsame Randbedingungen aller Vorschläge: Strength +1 nötig, Bow ausgewählt; keine Kopie einer bestehenden Fähigkeit; kein starkes Zusammenspiel mit der Bow-Ultimate (Positionstausch).

### A0 – Dokumentiert: „Giftpfeile“ (zufälliger Debuff + Schild-Durchschlag)
- **Funktion:** Jeder Pfeil trägt beim Treffer einen zufälligen Debuff aus einer konfigurierbaren Liste; Pfeile durchdringen Schilde.
- **Aktivierung:** automatisch bei jedem Schuss. **Cooldown:** keiner.
- **Stärken:** vollständig dokumentiert, einfach, jeder Schuss hat Wirkung. **Schwächen:** Debuff-Liste und Stufen/Dauern sind **nicht** festgelegt (O-20); Schild-Durchschlag ist Gegenspiel-Aushebelung; Zufall kann frustrieren.
- **Exploits:** Schild-Durchschlag per Pierce-Level ist nicht sicher (ZU TESTEN: umgeht ein Pfeil mit Pierce-Level den Block?); Effekte wie Blindness/Levitation können kombiniert mit Ultimate-Positionstausch gefährlich werden → Liste sorgfältig wählen.
- **Balance:** solide im Standardspiel; Durchschlag + Debuff in Summe stark. Empfehlung: schwache Debuffs (z. B. Slowness I, Weakness, Mining Fatigue) kurz.

### V1 – „Weitschuss“ (Distance Shot)
- **Funktion:** Pfeile, die ein Ziel **weiter als N Blöcke** (Standard 20) vom Abschussort treffen, machen pro weiteren 10 Blöcken zusätzlichen Rohschaden (Standard +0,5, Deckel +3). Abschussposition wird beim Schuss im Pfeil-PDC gespeichert.
- **Aktivierung:** automatisch, nur voll gespannte Pfeile. **Cooldown:** keiner (zustandslos).
- **Stärken:** belohnt Positionierung, sehr einfach, kein Zustand, kein Zufall. **Schwächen:** Bonus-Schaden liegt vor Rüstung (reduziert) und ist zusätzlich zum Strength-Bonus.
- **Exploits:** Teleport/Wind-Charge direkt nach dem Schuss ändert nur die Schützenposition (Abschussort ist gespeichert, also unkritisch); extreme Höhe/Fallgeschwindigkeit; Scharfschützen von sicheren Punkten.
- **Balance:** moderat. Kombination mit Ultimate: gering (Tausch hängt an Treffer, nicht an Distanz).

### V2 – „Kopfschuss“ (Headshot)
- **Funktion:** Trifft ein voll gespannter Pfeil den Kopfbereich (Trefferhöhe nahe der Augenhöhe des Ziels, Toleranz konfigurierbar), +X Rohschaden (Standard +2) und Hinweis-Sound.
- **Aktivierung:** automatisch. **Cooldown:** keiner.
- **Stärken:** Skill-Belohnung, zustandslos. **Schwächen:** Treffererkennung nur per Näherung (Pfeilposition beim Aufprall vs. `getEyeHeight()`), Randfälle bei Schleichen, Kriechen, Schwimmen, Elytra → müssen berücksichtigt werden.
- **Exploits:** keine Mehrfachauslösung durch Pierce (ein Pfeil = ein Kopfschuss-Check); Client-Hitbox-Differenzen.
- **Balance:** moderat, skillabhängig. Ultimate-Synergie: gering.

### V3 – „Sparsamer Schütze“ (Arrow Recovery)
- **Funktion:** Pfeile, die einen **Spieler** treffen, kehren mit 25 % Wahrscheinlichkeit als Item in das Inventar des Schützen zurück (freier Slot nötig, sonst kein Rückgewinn).
- **Aktivierung:** automatisch. **Cooldown:** keiner.
- **Stärken:** nützlich, kein Kampfvorteil im Schaden, gering riskant. **Schwächen:** wenig Spannung, nur Ressourcenwirkung.
- **Exploits:** **Duplizierung** vermeiden (nur ein Pfeil je Schuss, nicht bei Unendlich-Verzauberung, nie über Pickup-Status des Pfeils erzwingen); Farmen an Dummies/Alts → nur Spielertreffer.
- **Balance:** schwach, sehr sicher. Ultimate-Synergie: keine.

### V4 – „Ruhige Hand“ (Steady Aim) – nur zur Vollständigkeit, nicht empfohlen
- **Funktion:** Wer vor dem Loslassen ≥ 1 s still steht, schießt einen Pfeil ohne Gravitation für kurze Strecke (Standard 1,5 s).
- **Aktivierung:** automatisch beim Schuss. **Cooldown:** keiner.
- **Stärken:** hohe Präzision. **Schwächen:** verstärkt die Trefferquote der **Ultimate** (Positionstausch) deutlich, der Prompt will genau das vermeiden. Stillstand-Erkennung per Bewegungs-Events ist fehleranfällig.
- **Balance:** zu stark in Kombination.

### Empfehlung
Wenn die dokumentierte Passive nicht gewünscht ist: **V2 „Kopfschuss“** (skillbasiert, zustandslos, geringes Exploit-Risiko) oder **V1 „Weitschuss“** (am einfachsten, am zuverlässigsten). A0 ist die einzige Variante, die bereits dokumentiert ist; sie benötigt aber noch eine Festlegung der Debuff-Liste.

## 18. Commands (VORSCHLAG, Prompt 9.4; nur Module sind vom Prompt verlangt)

| Command | Zweck | Permission |
|---|---|---|
| `/metrion` bzw. `/metrion help` | Übersicht | `metrion.use` |
| `/metrion status [spieler]` | Strength, Auswahl, Cooldowns, aktive Fähigkeit | `metrion.use` / `metrion.admin` für andere |
| `/metrion ultimate` | Ultimate über denselben Service wie API/Mod | `metrion.use` |
| `/metrion module list\|info\|enable\|disable <id>` | Modulverwaltung | `metrion.admin.module` |
| `/metrion lang <de\|en>` | Spielersprache (falls O-15 bestätigt) | `metrion.use` |
| `/metrion admin strength\|cooldown\|unlock …` | Test-/Verwaltungswerkzeuge, protokolliert | `metrion.admin` |
| `/metrion reload` | Config/Sprache neu laden, Module bleiben konsistent | `metrion.admin` |
| `/strengh …` | **Zweck offen** (O-14) | – |

## 19. Technische Risiken

| ID | Risiko | Wirkung | Gegenmaßnahme / Test |
|---|---|---|---|
| R1 | `DamageModifier` in 26.3 evtl. nicht (mehr) nutzbar | Option A der Schadensformel scheitert | Serverprobe in Phase 2; Fallback B; Entscheidung dokumentieren |
| R2 | Death-Message-Auswertung liefert nicht immer den Verursacher | falsche/fehlende Kill-Gutschrift | Tests für Direkt-, Projektil-, Sturz-/Lava-/Void-Fälle auf dem Server |
| R3 | Reihenfolge von Swing- und Attack-Event unklar | falsche Combo-Fehlschläge | Serverprobe vor Sword/Axe |
| R4 | Mace-Smash bei aktivem Cooldown nicht sauber „entschärfbar“ | Smash geht trotzdem durch oder Treffer verschwindet | O-35; Serverprobe (Event abbrechen vs. Schaden kappen) |
| R5 | Temporäre-Item-Exploits (Duplikate/Verlust) | Itemverlust, Dupes | PDC-Einbettung + Ledger + Schutz-Listener + Join-Sweep; Test-Matrix je Slot und Aktion |
| R6 | Custom-Payload-Kanal auf 26.3 anders als erwartet | Mod-Bridge funktioniert nicht | Serverprobe mit Test-Client, API unabhängig davon |
| R7 | Zusammenspiel mit anderen Plugins (Region-Schutz, Teleport-Plugins) | abgebrochene/gesperrte Teleports | `TeleportCause.PLUGIN`, Ergebnis des Futures auswerten, nie `.get()`/`.join()` auf dem Main-Thread |
| R8 | MockBukkit für 26.3 nicht verfügbar | weniger automatisierte Listener-Tests | Domänenlogik Bukkit-frei halten, Server-Testliste |
| R9 | Sandbox ohne Java 25/Gradle/Netz | **kein** Build-/Laufzeitnachweis hier | Build und Servertests durch dich (oder Umgebung mit Java 25); Berichte listen immer den Verifikationsgrad |
| R10 | Quick Charge V / Power V sind ungewöhnlich hohe Stufen | Armbrust verhält sich unerwartet | `addUnsafeEnchantment` bzw. Daten-Komponenten prüfen; ZU TESTEN |
| R11 | Echte Blitze setzen Feuer/Schaden an Unbeteiligten | Nebenwirkungen beim Trident-Ultimate | VORSCHLAG: nur Blitz-**Effekt** und gezielter Schaden (O-36) |
| R12 | Trefferimmunität (10 Ticks) schluckt zusätzlichen Fähigkeitsschaden | Fähigkeiten wirken nicht | Schaden bewusst im selben Treffer oder konfiguriert verzögert |
| R13 | Speer-/Lunge-API in 26.3 nicht verifiziert | Spear-Fähigkeiten blockiert | API prüfen (`javap`), vor Spear-Phase entscheiden (echte Verzauberung vs. Simulation, O-38) |
| R14 | WAL/Backup auf Netzlaufwerk | Datenschäden | nur lokales Dateisystem dokumentieren |
| R15 | Gebündelter SQLite-Treiber ändert Version | SQL-Syntax | nur Basisfunktionen (WAL, `user_version`, Prepared Statements) verwenden |
| R16 | Modul-Deaktivierung hinterlässt Listener/Tasks/Rezepte | doppelte Ausführung nach Wiedereinschalten | zentrales Ressourcen-Register je Modul, Test „enable → disable → enable“ |

## 20. Offene Fragen

Die vollständige Liste mit Optionen und Empfehlungen steht in `open-items.md`. Die Prompt-Fragen 1–17 sind dort einzeln zugeordnet oder als beantwortet markiert.

## 21. Empfohlene Reihenfolge der Implementierung

1. **Phase 1 – Core** (Gradle-Projekt, Config/Lang, SQLite + Migrationen, Spielerzustand, StrengthService, CooldownService, Modulverwaltung). *Umgesetzt am 18.11.2026 (Verifikationsgrad: `audit-log.md` A-15); wartet auf einen Server-Test.*
2. **Phase 2 – Combat/Strength** (nach O-01 bis O-05, O-19).
3. **Phase 3 – Freischaltung, Auswahl, Ability-System, API, Mod-Bridge-Grundstruktur** (nach O-12 bis O-14, O-17, O-18, O-21).
4. **Phase 4 – Waffen einzeln**, in dieser Reihenfolge nach Risiko: Mace → Shield → Sword → Axe → Crossbow → Bow → Trident → Spear → Armor (Temp-Items zuletzt, nachdem der Manager an Sword/Crossbow bewährt ist).
5. **Phase 5 – Strength Item/Bottle** (nach O-07 bis O-09).
6. **Phase 6 – GUI** (nach O-16).
7. **Phase 7 – Integration, Stabilisierung, Abschlussdokumentation.**

---

## 19. Stand nach Phase 3 (20.11.2026)

Dieser Abschnitt hält fest, was in Phase 3 von den Vorschlägen oben abweicht oder neu entschieden wurde. Details und Prüfstand: `audit-log.md` A-17 bis A-24.

| Thema | Stand | Kategorie |
|---|---|---|
| Datenbank | Migration V2: `unlocked_abilities`, `weapon_selection`, `weapon_switches` (statt Spalte in `players`); `ability_progress` und `active_effects` folgen erst, wenn Phase 4 sie braucht | TECHNISCH ENTSCHIEDEN |
| Module | `unlock` (ohne Abhängigkeit), `ability` (hängt von `unlock` ab), `mod-bridge` (hängt von `ability` ab); alle standardmäßig an | TECHNISCH ENTSCHIEDEN |
| Freischalten | erst Datenbank, dann Material nehmen, Rückabwicklung bei fehlendem Material (A-18) | TECHNISCH ENTSCHIEDEN |
| Wechsel-Limit | 2 pro rollierendem 10-Minuten-Fenster, gespeichert, Werte einstellbar | DOKUMENTIERT |
| Erste Waffenwahl, Waffe ohne Unlock, Material-Definition | Einstellungen mit vorsichtigem Standard (O-22 bis O-24) | ENTSCHIEDEN (20.11.), umgesetzt |
| Cooldown bei vorzeitigem Ende | Einstellung `modules.ability.cooldown-on-interrupt.*` (O-13) | ENTSCHIEDEN (20.11.), umgesetzt |
| Ultimate-Aktivierung | ein Dienst für Command, API und Mod-Bridge; Prüfreihenfolge in `ActivationGate` | TECHNISCH ENTSCHIEDEN |
| API-Events | nicht abbrechbar außer `MetrionUltimateActivateEvent`; weicht von §10 ab, weil ein Abbrechen nach dem Speichern widersprüchlich wäre | TECHNISCH ENTSCHIEDEN |
| API-Umfang | nur lesend plus Ultimate-Aktivierung; keine Strength-Änderung (Prompt 10.1 verlangt nur Abfragen) | TECHNISCH ENTSCHIEDEN |
| Mod-Bridge | Plugin-Messaging, Kanal `metrion:bridge`, Protokoll v1 (`BridgeProtocol`), loader-unabhängig | VORSCHLAG (O-18), umgesetzt |
| Combat-Prüfung beim Wechsel | verdrahtet über `CombatStatus`, bis zum Combat-Modul meldet sie niemanden als im Kampf | TECHNISCH ENTSCHIEDEN |

---

## 20. Stand nach Phase 4, Schritt 1 (21.11.2026): Mace

Details und Prüfstand: `audit-log.md` A-26 bis A-29.

| Thema | Stand | Kategorie |
|---|---|---|
| Modul `weapon-mace` | hängt nur von `ability` ab (nicht von `strength-damage`, anders als §7) | TECHNISCH ENTSCHIEDEN |
| Temporäre Items | Änderungen an vorhandenen Items (Verzauberung): Undo-Daten im PDC des Items, immer aktiver Schutz-Listener, Sweep beim Beitritt. Der Item-**Ersatz** mit Ledger (§10) folgt mit Armor und Sword | TECHNISCH ENTSCHIEDEN |
| Smash-Cooldown | `mace.smash` im zentralen `CooldownService`, Angriff wird während der Sperre abgebrochen (löst R4); Pause statt Löschen während der Ultimate | ENTSCHIEDEN (O-35), Erkennung ZU TESTEN |
| Wind Burst | nur die gehaltene Mace, nie unter vorhandenem Level | OFFEN (O-40) |

## 21. Stand nach Phase 4, Schritt 2 (21.11.2026): alle Waffen

Details und Prüfstand: `audit-log.md` A-30 bis A-40.

| Thema | Stand | Kategorie |
|---|---|---|
| Waffenmodule | `weapon-shield/sword/axe/crossbow/bow/trident/spear/armor` hängen von `ability` und `strength-damage` ab (Mace nur von `ability`) | umgesetzt (wie §7) |
| Schadens-Pipeline | ein Listener, feste Phasen GATE, RAW, Strength-Bonus, FINAL; Hooks der Module; Bonus für eigenen Schaden unterdrückbar | TECHNISCH ENTSCHIEDEN |
| Temporäre Items | drei Arten im Item markiert: Verzauberung (mehrere), Offhand-Kopie mit gesichertem Original, Rüstungsumwandlung; Ledger-Tabelle nicht nötig, weil die Wiederherstellungsdaten im Item liegen | TECHNISCH ENTSCHIEDEN (weicht von §10 ab) |
| Fortschritt | Tabelle `ability_progress` (Migration 3), geladen im Pre-Login | umgesetzt |
| Krit-Verdopplung (Axe) | Endschaden nach der Rüstung, Bonus eingeschlossen | OFFEN-BESTÄTIGUNG (O-41e) |
| Platzhalterwerte | Spear-Lunge, Crossbow-Brenndauer, Trident-Werte | OFFEN (O-41) |
| Nicht gegen die echte API geprüft | siehe A-30 und A-40 | ZU TESTEN |

## 22. Stand nach Phase 5 (21.11.2026): Strength Bottle und Rezepte

Details und Prüfstand: `audit-log.md` A-41 bis A-44.

| Thema | Stand | Kategorie |
|---|---|---|
| Item-Typ | ein Typ (Strength Bottle), PDC-Marker mit Seriennummer; ein zweiter Item-Typ entfällt (O-07) | umgesetzt |
| Duplikate | Tabelle `bottle_redemptions` (Migration 4), atomare Einlösung je Seriennummer, ohne Vorab-Registrierung; weicht vom Ledger-Entwurf der Research ab (dort Registrierung bei Erzeugung), weil die Einlösung allein „genau einmal“ garantiert | TECHNISCH ENTSCHIEDEN |
| Rezepte | aus der Config, Shaped, Standard laut `rezepte.md`; Goldener Apfel ersetzt das Vanilla-Rezept (O-08) | umgesetzt |
| Aussehen | einstellbar, Standard Honigflasche | OFFEN (O-42) |

## 23. Stand nach Phase 6, Schritt 1 (23.11.2026): GUI-Infrastruktur

Details und Prüfstand: `audit-log.md` A-45 bis A-50. Die Menüs selbst folgen nach den Antworten zu O-43 bis O-51.

| Thema | Stand | Kategorie |
|---|---|---|
| Modul `gui` | hängt von `unlock` und `ability` ab (§7), Standard an; Einstellungen unter `modules.gui` (Aktualisierung, Klick-Sperre, Töne) | umgesetzt |
| Klickschutz | solange ein Metrion-Menü oben liegt, wird **jeder** Klick und Drag abgebrochen (auch im unteren Inventar, Shift, Doppelklick, Zahlentasten, Nebenhand, Drop, Creative); nur vier Klickarten auf Menü-Slots lösen Aktionen aus | umgesetzt, ZU TESTEN |
| Erkennung | über den `InventoryHolder` (`MenuHolder`), nie über den Titel; Klicks zählen nur vom aktuellen Menü des Betrachters | umgesetzt |
| Menü-Items | jedes Item trägt einen PDC-Marker mit der Menü-ID; Aufräumen beim Schließen, Beitritt, Verlassen; Drop und Tod-Drops werden entfernt | umgesetzt |
| Navigation | Verlauf je Spieler (Tiefe 8), Rückkehr zu einem früheren Menü statt Verlängerung, „Zurück“ schließt, wenn es nichts davor gibt | umgesetzt |
| Aktualisierung | nur geänderte Slots werden geschrieben; Menüs mit Zeitanzeige werden alle `refresh-ticks` neu gezeichnet; nach jeder Aktion wird neu gezeichnet | umgesetzt |
| Selbsttest | `/metrion admin gui selftest` (Recht `metrion.admin.gui`): Diagnosemenü ohne Spielfunktion | umgesetzt |

## 24. Stand nach Phase 6, Schritt 2 (23.11.2026): die Menüs

Details und Abweichungen von der Vorlage: `audit-log.md` A-51 bis A-56.

| Thema | Stand | Kategorie |
|---|---|---|
| Menü 1 bis 4 | Waffenauswahl, Waffen-Detail, Freischalten, Wechsel-Limit; Öffnen mit `/metrion gui` | umgesetzt, ZU TESTEN |
| Zustände | `LOCKED`, `UNLOCKABLE`, `UNLOCKED`, `INSUFFICIENT`, `ACTIVE`, aus Loadout, Strength und Materialbestand abgeleitet | umgesetzt |
| Datenquelle | nur die bestehenden Dienste (`LoadoutService`, `StrengthService`, `CooldownService`, `UltimateRegistry`); Auswählen und Freischalten laufen über dieselben Wege und Meldungen wie die Befehle (`WeaponReports`) | umgesetzt |
| Rezepte | höchstens 6 verschiedene Materialien je Rezept (Platz im Menü), sonst Konfigurationsfehler | umgesetzt |
| Icons | Vanilla-Items, per Name aufgelöst; fehlendes Item verhindert den Start des Moduls `gui` | umgesetzt |
| Combat-Zeile | entfällt, bis das Combat-Modul existiert | in Phase 7 umgesetzt (§25) |

## 25. Stand nach Phase 7 (24.11.2026): Combat-Modul, Integration, Stabilisierung

Details und Prüfstand: `audit-log.md` A-57 bis A-64. Abschlussdokumentation: `abschluss.md`.

| Thema | Stand | Kategorie |
|---|---|---|
| Modul `combat` | ohne Abhängigkeiten, Standard an, Einstellungen unter `modules.combat`; ein gemeinsamer Dienst (`CombatTracker`) existiert immer und wird vom Modul ein- und ausgeschaltet | umgesetzt, ZU TESTEN |
| Combat-Tag | Zeitstempel je Spielerpaar im Speicher, Dauer 30 s (O-01), jeder Treffer setzt die Zeit beider Beteiligten neu, mehrere Gegner gleichzeitig, ein einziger Task pro Sekunde für die Meldung „nicht mehr im Kampf“ | umgesetzt |
| Auslöser | Verursacher-Entity der Schadensquelle (O-05), also zählen Projektile für den Schützen; abgebrochene Events zählen nicht | umgesetzt, ZU TESTEN |
| Teleport-Sperre | `PlayerTeleportEvent` mit Ursache `COMMAND`, `PLUGIN`, `UNKNOWN` (einstellbar); Recht `metrion.combat.bypass`; Metrions eigener Positionstausch (Bow-Ultimate) läuft über einen `TeleportPass` und ist ausgenommen | umgesetzt, ZU TESTEN |
| Waffenwechsel | der `LoadoutService` fragt jetzt den echten Tracker statt `CombatStatus.NEVER`; Menü 4 zeigt Combat-Zeile und Sperre | umgesetzt |
| Combat-Logging | nicht implementiert (Prompt 0 und 5.4): keine Strafe, kein Tod, keine Drops beim Ausloggen | ausdrücklich ausgeschlossen |
| API | `MetrionApi#isInCombat(UUID)`, additiv | TECHNISCH ENTSCHIEDEN |
| Fehlerbehebung | `/metrion status <anderer Spieler>` zeigte „Deine Strength“ statt der Strength des anderen | behoben |
| Integrationsprüfung | automatisierte Konsistenzprüfungen von Config, Sprachdateien, Rechten und Modulgraph gegen den Code (`audit-log.md` A-61) | durchgeführt |
| Offen | O-52 bis O-55 (Randfälle des Combat-Tags, mit Standard umgesetzt) | OFFEN |
