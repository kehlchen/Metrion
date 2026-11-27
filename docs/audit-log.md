# Metrion – Audit-Log

Format je Eintrag: Datum · Komponente · Änderung · Grund · technische Entscheidungen · bestehende Probleme.
Es werden nur abgeschlossene Abschnitte, Fehlerbehebungen und Architekturentscheidungen protokolliert.

---

## 2026-11-18 · Phase 0 – Analyse

### A-01 · Dokumentation · Quellen gelesen
- **Änderung:** Mechanik-, Waffen-, Crafting-, Datenstruktur-, Architektur-Doku, `rules.md`, README, GUIDE, Umsetzungs-Prompt (vollständige Fassung) und Skill `minecraft-dev` gelesen. `reserch.md` und `gui-specification.md` nur teilweise (siehe `analyse.md §0.1`).
- **Grund:** Prompt §1 verlangt, die Doku vor der Implementierung zu verstehen.
- **Hinweis:** Der zuerst eingefügte Prompt war nach §9.3 abgeschnitten. Maßgeblich ist die später hochgeladene vollständige Datei (`promt__1_.md`, 994 Zeilen). Die ältere `promt.md` in der ZIP (171 Zeilen) ist überholt.
- **Problem:** `gui-specification.md` Slot-Tabellen nicht im Detail geprüft (erst Phase 6).

### A-02 · Analyse · Quellenkonflikte erfasst (K1–K12)
- **Änderung:** Konflikte zwischen Doku, Research und Prompt dokumentiert (`analyse.md §3`).
- **Entscheidungen:** K1 (Strength-Verlust bei jedem Tod) und K2 (flacher Schadensbonus) nach Prompt, weil dort ausdrücklich als verbindlich formuliert; K5 (Combat-Logging) nicht implementiert; K3, K4, K6–K9 als offene Punkte geführt.
- **Problem:** `strengh.md §3/§7`, README und `combat.md` sind an den genannten Stellen veraltet und sollten angepasst werden.

### A-03 · Build · Paper-API-Version
- **Änderung:** Zielversion `io.papermc.paper:paper-api:26.3.build.252-stable`, exakt gepinnt.
- **Grund:** Format laut Paper-Doku bestätigt; 252-stable und 253-stable sind indirekt belegt (Renovate-PRs vom 14. und 16.11.2026). Der Research-Snapshot (251) ist überholt.
- **Entscheidung:** keine `+`-Version (Reproduzierbarkeit).
- **Problem:** `maven-metadata.xml` konnte nicht direkt abgerufen werden. Beim ersten Online-Build prüfen; Fallback 251/253 mit Dokumentation der Abweichung.

### A-04 · Build · Abhängigkeiten
- **Entscheidungen:** Java-25-Toolchain, Gradle-9-Wrapper, `plugin.yml` mit `api-version: '26.3'`, Brigadier-Commands, Adventure/MiniMessage; **kein** eigener SQLite-Treiber (von Paper gebündelt), **kein** Shadow-Plugin.
- **Problem:** MockBukkit-Artefakt für 26.3 nicht belegt (belegt: `v26.1.2`, `v26.2`). Fallback: Bukkit-freie Domänenlogik mit JUnit.

### A-05 · Umgebung · Prüfgrenzen
- **Feststellung:** Sandbox mit OpenJDK 21, ohne Gradle, ohne Netzwerk für Build-Tools. Build gegen paper-api 26.3 und Serverstart sind hier **nicht** nachweisbar; `javap` gegen die API ebenfalls nicht.
- **Folge:** Alle API-Aussagen sind als ZU TESTEN gekennzeichnet; spätere Berichte nennen den Verifikationsgrad ausdrücklich.

### A-06 · Architektur · Modul- und Paketstruktur
- **Entscheidungen:** Paket `dev.kehlchen.metrion`; Core immer aktiv (inkl. API-Core); 17 Module (`analyse.md §7`); Modul-Abhängigkeiten werden beim Aktivieren/Deaktivieren erzwungen; API als eigenes Paket mit `apiJar`-Task statt zweitem Gradle-Modul.
- **Status:** wartet auf Bestätigung (O-17).

### A-07 · Datenbank
- **Entscheidungen:** SQLite WAL, eine Verbindung auf eigenem Thread, `PRAGMA user_version`-Migrationen mit Backup, Laden in `AsyncPlayerPreLoginEvent` (fail-closed), Cache als Arbeitsstand, Transaktionen für zusammengehörige Änderungen.
- **Nicht in V1:** Statistiken, Trust-Listen, Bottle-Ledger (nicht vom Prompt gefordert).

### A-08 · Cooldowns
- **Entscheidungen:** absolute Zeitstempel, eine Cooldown-ID je Fähigkeit, Reset-Gründe als Whitelist, `mace.smash` fest von Tod und Waffenwechsel ausgenommen, Smash-Länge beim Start fixiert.
- **Offen:** O-12, O-13, O-35.

### A-09 · Temporäre Items
- **Entscheidung:** Temp-Item steht im selben Slot und trägt das Original eingebettet im PDC; Ledger in der DB als Zweitsicherung; Rückgabe per Slot-Tausch statt `addItem` (volles Inventar unkritisch); Tod/Logout/Neustart/Fehlerfälle beschrieben.
- **Offen:** O-19 (Lesart von „nach dem Respawn wiederhergestellt“), O-37.

### A-10 · Schadensberechnung
- **Entscheidung:** Option A (Modifier-basiert) bevorzugt, Option B als Fallback. Der Strength-Bonus wird zuletzt und nach der Rüstung ergänzt.
- **Problem:** `DamageModifier` ist in der Paper-API veraltet; Nutzbarkeit in 26.3 nicht verifiziert (R1). Serverprobe in Phase 2 nötig.

### A-11 · Bow-Passive
- **Feststellung:** `bow.md` enthält bereits eine Passive. Neben dieser (A0) wurden vier Vorschläge (V1–V4) erarbeitet; nichts davon ist implementiert.
- **Offen:** O-20.

### A-12 · Übernommene frühere Vorgaben
- **Übernommen:** Paketname `dev.kehlchen.metrion`; Standardsprache Englisch (Deutsch zusätzlich, Server- und Spielersprache); Schaden auch gegen Mobs; zusätzliches Plugin-Log `latest.log`/`log-<datum>.tar.gz`.
- **Status:** zur Bestätigung in O-15, da nicht im aktuellen Prompt.

### A-13 · Abschluss Phase 0 (Zwischenstand)
- **Ergebnis:** `analyse.md`, `open-items.md`, `audit-log.md` erstellt. **Kein Code geschrieben.**
- **Phase 0 gilt erst als abgeschlossen**, wenn die notwendigen Fragen geklärt sind (Prompt §13). Offene Punkte: siehe `open-items.md` (30 Einträge; Blocker für Phase 1: O-14, O-15, O-17).

---

## 2026-11-18 · Entscheidungen des Projektinhabers

### A-14 · Entscheidungen übernommen
- **Änderung:** `open-items.md` (neuer Block „Entscheidungen vom 18.11.2026“, Status je Eintrag) und `analyse.md` (K3, K7, §4.1, §4.2, §7, §9, §17) angepasst.
- **Entscheidungen:** `/strengh` zeigt Strength; Combat-Tag niedrige Priorität (Defaults, evtl. späteres Modul); Strength-Bonus auf allen Spielerschaden; Tod setzt keine Cooldowns zurück; Crystal = End Crystal; Strength Item = Strength Bottle; `rules.md` ignoriert; Bow-Passive = dokumentierte Variante; GUI-Spec optional.
- **Annahmen (nicht bestätigt):** Waffenwechsel-Reset wie dokumentiert (O-12); O-15 und O-17 gelten vorläufig, damit Phase 1 starten kann.
- **Noch offen:** O-03, O-04, O-06, O-13, O-19, O-21, Debuff-Liste (O-20), waffenspezifische Punkte O-30 bis O-38, Goldener-Apfel-Rezept (O-08).

---

## 2026-11-18 · Phase 1 – Core

### A-15 · Core implementiert (`plugin/Code/0.4/`)
- **Komponenten:** Build (Gradle Kotlin DSL, Java-25-Toolchain, paper-api 26.3.build.252-stable), `plugin.yml`, `config.yml`, Sprachdateien `en`/`de`, Plugin-Log mit tägl. Archivierung als `log-<datum>.tar.gz`, SQLite (eine Verbindung auf eigenem Thread, Migration V1, Backup per `VACUUM INTO`), Laden der Spielerdaten in `AsyncPlayerPreLoginEvent` (Login wird bei Fehler abgelehnt), `StrengthService`, `CooldownService` samt zentraler `CooldownResetPolicy`, `ModuleManager` mit Abhängigkeitsgraph, Commands `/metrion` und `/strengh`. 40 Klassen im Hauptcode, 8 Testklassen.
- **Grund:** Phase 1 des Prompts (§13). Es werden nur eindeutig geklärte Regeln umgesetzt: Strength-Grenzen, Tod setzt keinen Cooldown zurück, Mace-Smash nie durch Waffenwechsel, `/strengh` zeigt Strength.
- **Technische Entscheidungen:** Bukkit-freie Domänenlogik (Regeln, Cooldown-Rechnung, Modulgraph, Konfigvalidierung, Nachrichtenkatalog) getrennt von dünner Paper-Anbindung; kein eigener SQLite-Treiber, kein Shadow-Plugin; Spielerdaten nie mit Standardwerten überschreibbar (Cache wird erst nach erfolgreichem Laden befüllt, `remove(uuid, state)` schützt vor Re-Login-Wettlauf); Reload wendet nur `language.*` und Sprachdateien live an, alles andere wird als „Neustart nötig“ gemeldet; Konfigwerte werden strikt typgeprüft statt still auf Standard zu fallen.
- **Geprüft (hier ausgeführt):**
  - 34 Klassen ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen.
  - 48 Tests bestehen (Strength-Regeln, Cooldowns und Reset-Policy, Modulgraph und Modulverwaltung inkl. Fehlerisolation und Persistenz, Sprachlogik, Konfigvalidierung, Plugin-Log inkl. Tagesumbruch und Archivlimit). **Einschränkung:** ausgeführt mit einem eigenen minimalen Ersatz der JUnit-API, nicht mit echtem JUnit.
  - Alle SQL-Anweisungen (Migration, Upsert, Purge, Constraints, Fremdschlüssel, `VACUUM INTO`, transaktionales `user_version`) gegen SQLite 3.45 (Python) geprüft.
  - `.tar.gz` des Plugin-Logs wird vom System-`tar` korrekt gelesen (Name, Größe, Inhalt inkl. Umlauten).
  - Sprachdateien: gültiges YAML, `en` und `de` haben identische 43 Schlüssel und Platzhalter, jeder im Code genutzte Schlüssel existiert, keiner ist ungenutzt; `config.yml` deckt genau die 9 gelesenen Einstellungen ab.
- **Nicht geprüft (kann hier nicht laufen):**
  - Die 6 Dateien mit Paper-Abhängigkeit wurden **nicht kompiliert** (`Metrion`, `MetrionCommands`, `ReloadResult`, `MessageService`, `BukkitModuleContext`, `PlayerConnectionListener`). API-Aufrufe (Brigadier-Registrierung, `LifecycleEvents.COMMANDS`, `Player#locale()`, `AsyncPlayerPreLoginEvent#disallow(Result, Component)`, `Player#kick(Component)`, `getPluginMeta()`) stammen aus Skill/Doku und müssen beim ersten Build bestätigt werden.
  - Gradle-Build gegen `paper-api` (inkl. Auflösbarkeit von 252-stable), `processResources`-Platzhalter, Wrapper (nicht im Projekt, offline nicht erzeugbar).
  - `StorageIntegrationTest` (echtes JDBC, `Database`, `Migrator`-Ablauf, Wiederöffnen, Neuere-Version-Ablehnung) wurde **nicht ausgeführt**: kein `sqlite-jdbc` in der Sandbox. Ebenso ungeprüft: Verfügbarkeit des von Paper gebündelten Treibers zur Laufzeit.
  - Serverstart, Login-Ablauf (Laden vor Join), Commands, Tab-Vervollständigung, Sprachwechsel, Reload.
- **Bestehende Probleme / Risiken:** R6/R9 aus `analyse.md`; `DriverManager` und Plugin-Classloader (Treiber-Sichtbarkeit) ZU TESTEN; YAML-Sonderfall: Sprachcodes, die YAML als Boolean liest (z. B. `no`), werden als Konfigfehler gemeldet statt akzeptiert.
- **Nächster Schritt:** Server-Test dieses Stands durch den Projektinhaber; danach Phase 2 (Strength-Schaden, Kill-/Todeslogik) nach Klärung von O-03, O-04, O-06.

---

## 2026-11-19 · Phase 2 – Strength-Schaden, Kill- und Todeslogik

### A-16 · Module `strength-damage` und `strength-progression`
- **Komponenten:** Bukkit-freie Logik `core/damage` (`DamageKind`, `DamageModifiers`, `DamageSettings`, `StrengthDamageCalculator`), `core/progression/DeathProgression`, `core/items/BottleRegistry`; Paper-Anbindung `module/damage` (Modul, Listener) und `module/progression` (Modul, Todes-Listener, `KillerResolver`); Config-Abschnitt `modules.strength-damage`; Registrierung in `Metrion`. 3 neue Testklassen (19 Tests).
- **Grund:** Phase 2 des Prompts (Abschnitte 0.4 und 5.1) nach Klärung von O-03, O-04, O-06.
- **Entscheidungen (19.11.2026):** O-03 Nahkampf-Bonus × Angriffsstärke, Projektile voll; O-04 Block entfernt den Bonus, Resistance reduziert ihn nicht, Absorption nimmt ihn auf; O-06 keine Sonderregel für Crystals. Zusammen mit O-02 (Bonus auf allen Spielerschaden, je Art abschaltbar).
- **Technische Entscheidungen:** Der Bonus wird über die Schadens-Modifier des Events umgesetzt (Option A aus `analyse.md` §11): `BASE` wird um den Bonus erhöht, die Reduktionen bleiben auf ihrem absoluten Wert, nur `ABSORPTION` wird neu berechnet. Dadurch ist der Bonus nicht durch Rüstung reduziert und der Beispielfall aus dem Prompt (6 → 4 → +2 = 6) ergibt exakt 6. Verursacher ist `DamageSource#getCausingEntity()`; Projektil, direkter Angriff und Rest (z. B. Explosionen) werden unterschieden. Dornen zählen als Rest, nicht als Nahkampf. Der Todes-Listener verarbeitet jeden Tod einmal (Marker je Spieler und Server-Tick) und lässt die Bottle über `World#dropItemNaturally` fallen, damit sie auch mit `keepInventory` erscheint.
- **Geprüft (hier ausgeführt):** Die 5 neuen Bukkit-freien Klassen und ihre Tests kompilieren mit JDK 21; 19 Tests bestehen (Prompt-Beispiel, Tabelle +0 bis +5, Bonus nicht durch Rüstung reduziert, Angriffsstärke-Skalierung, Block, Resistance, Absorption, abgeschaltete Art, Konfigvalidierung, Todesregeln inkl. Bottle bei +5). **Einschränkung:** wieder mit dem eigenen minimalen JUnit-Ersatz, nicht mit echtem JUnit. `config.yml` ist gültiges YAML.
- **Nicht geprüft (kann hier nicht laufen):**
  - Nicht kompiliert: `StrengthDamageModule`, `StrengthDamageListener`, `StrengthProgressionModule`, `DeathProgressionListener`, `KillerResolver`, `BottleRegistry`, geänderte `Metrion`. Die Signaturen der Phase-1-Klassen habe ich gegen den Code abgeglichen, die Paper-/Adventure-Aufrufe nicht gegen die API.
  - **Größtes Risiko:** `EntityDamageEvent.DamageModifier` ist veraltet. Ob es in 26.3 noch existiert und vom Server ausgewertet wird, ist unbestätigt. Fällt der Build oder der Test hier durch, ist Option B (zweite Schadensinstanz) der Ersatz, noch nicht gebaut.
  - `Player#getAttackCooldown()` und dass der Wert zum Zeitpunkt des Events noch nicht zurückgesetzt ist (sonst wäre jeder Nahkampf-Bonus 0).
  - Death-Message-Fallback in `KillerResolver` (Adventure-Aufrufe `hoverEvent()`, `HoverEvent.ShowEntity#id()`, `TranslatableComponent#arguments()`, `TranslationArgument#value()`); `deathMessage()` kann bei abgeschalteter Death Message `null` sein, dann gibt es nur die Zuordnung über die Damage Source.
  - Verhalten mit Totem, `keepInventory`, Schwert-Sweep (Bonus pro getroffenem Ziel), Speer, Mace.
- **Abweichung von `analyse.md` §12:** Verlust des Opfers und Gutschrift des Killers sind zwei getrennte, nacheinander eingereihte Schreibvorgänge, keine gemeinsame Datenbank-Transaktion (dafür wäre eine Repository-Änderung nötig). Bei einem Absturz zwischen beiden Schreibvorgängen wäre nur ein Teil gespeichert. Bewusst nicht still übernommen, bitte entscheiden, ob das reicht.
- **Strength Bottle:** Das Item ist noch nicht definiert (Phase 5). Bis dahin loggt der Todes-Listener eine Warnung statt zu droppen. Der Strength-Verlust und die Gutschrift laufen unabhängig davon.
- **Bestehende Probleme:** Doppelanwendung ist nur über das einmalige Event-Handling abgesichert. Plugin-eigener Fähigkeitsschaden (Phase 3) braucht später einen Bypass, damit er nicht erneut den Bonus bekommt. Config-Änderungen an `modules.*` greifen erst nach Modul aus/an.
- **Nächster Schritt:** Build und Server-Test von Phase 1 und 2 durch den Projektinhaber, insbesondere `DamageModifier`, Angriffsstärke und Death-Message; danach Phase 3.

---

## 2026-11-20 · Phase 3 – Freischaltungen, Auswahl, Ability-System, API, Mod-Bridge

### A-17 · Datenbank · Migration V2
- **Änderung:** Tabellen `unlocked_abilities` (uuid, weapon, kind, unlocked_at), `weapon_selection` (uuid, weapon), `weapon_switches` (uuid, switched_at) samt Index; `LoadoutRepository`, `DbLoadoutStore`; Laden des Loadouts im selben Vorgang wie Strength und Cooldowns (`PlayerStateManager`, `PlayerState#loadout`).
- **Grund:** Freischaltungen, Waffenwahl und Wechselverlauf müssen Neustarts überstehen (Prompt 2.2); der Wechselverlauf ist gespeichert, damit Reconnect/Neustart das Limit nicht umgehen.
- **Entscheidungen:** Waffenwahl in eigener Tabelle statt Spalte in `players` (die Spielerzeile wird häufig neu geschrieben); Schlüssel in Kleinbuchstaben; unbekannte gespeicherte Einträge (z. B. von einer neueren Version) werden übersprungen und gewarnt, nicht zum Fehler.
- **Geprüft:** Migration V1+V2, Duplikat-Schutz, `CHECK`, Fremdschlüssel, Upsert, Pruning, Kaskade beim Löschen gegen SQLite 3.45 (Python).
- **Nicht geprüft:** `StorageIntegrationTest` (echtes JDBC) läuft hier weiterhin nicht (kein `sqlite-jdbc`); er wurde nur an den neuen Konstruktor angepasst und kompiliert.

### A-18 · Freischaltung und Waffenauswahl (`core/unlock`, Modul `unlock`)
- **Komponenten:** `LoadoutService`, `Loadout`, `SwitchLimiter`, `UnlockSettings`, `Recipe`, `AbilityRef`, Schnittstellen `LoadoutStore`, `MaterialHandler`, `CombatStatus`, `SwitchCooldowns`; Paper-Anbindung `UnlockModule`, `InventoryMaterialHandler`.
- **Dokumentierte Regeln, die umgesetzt sind:** Freischalten verbraucht Material einmalig und braucht keine Strength; Passive und Ultimate sind getrennt freischaltbar; Nutzung braucht +1 (Passive) bzw. +3 (Ultimate), beides einstellbar; höchstens 2 Wechsel in einem rollierenden 10-Minuten-Fenster; Wechsel nur außerhalb von Combat; ein Wechsel setzt die Cooldowns der neu gewählten Waffe zurück (O-12, Annahme), `mace.smash` bleibt ausgenommen.
- **Technische Entscheidungen:** Reihenfolge „erst in die Datenbank, dann Material nehmen“. Fehlt das Material nach dem Commit (Spieler hat es währenddessen weggelegt), wird der gespeicherte Unlock wieder gelöscht; schlägt das Schreiben fehl, wird nichts genommen. Der Cache ändert sich erst nach erfolgreichem Commit. Während ein Schreibvorgang läuft, wird eine weitere Änderung desselben Spielers mit BUSY abgelehnt. Der Wechsel-Zeitstempel aus der Zukunft (Uhr zurückgestellt) zählt weiter mit. Rezepte haben Java-Defaults (Doku §6), weil `saveDefaultConfig` bestehende Konfigurationen nicht ergänzt; `config.yml` listet dieselben Werte (maschinell verglichen, 18 von 18 gleich). Unbekannte Material-Namen lassen das Modul beim Start fehlschlagen statt später unbezahlbare Rezepte zu liefern.
- **Combat:** Es gibt noch kein Combat-Modul; `CombatStatus.NEVER` meldet niemanden als im Kampf. Die Prüfung ist verdrahtet und getestet, wirkt aber erst, wenn das Modul eine echte Implementierung liefert.
- **Neu offen (Doku legt es nicht fest):** O-22 (zählt die erste Wahl?), O-23 (Waffe ohne Unlock wählbar?), O-24 (welche Items als Material). Jeweils Einstellung mit vorsichtigem Standard, siehe `open-items.md`.

### A-19 · Ability-System (`core/ability`, Modul `ability`)
- **Komponenten:** `Ultimate`-Schnittstelle, `AbilityContext`, `AbilityService`, `UltimateRegistry`, `AbilitySettings`, `AbilityEvents`; `AbilityModule`, `AbilityListener`, `BukkitAbilityEvents`.
- **Technische Entscheidungen:** Ein laufender Ultimate pro Spieler; ein zentraler Tick (alle 5 Ticks) statt Scheduler pro Spieler und Fähigkeit; ein einziger Ende-Pfad: erst alle Effekte rückgängig (neueste zuerst, jeder einzeln abgesichert), dann Cooldown, dann Benachrichtigung; doppeltes Beenden ist wirkungslos; schlägt `start` fehl, werden die schon angewendeten Effekte zurückgenommen und kein Cooldown gestartet. Tod und Logout werden auf Priorität LOWEST behandelt, damit der Grund DEATH/QUIT gilt und die Spielerdaten noch geladen sind. Beim Server-Stopp endet alles vor dem Modul-Shutdown mit SHUTDOWN.
- **O-13 (Cooldown bei vorzeitigem Ende) ist noch nicht entschieden.** Umgesetzt als Einstellung `modules.ability.cooldown-on-interrupt.*`, Standard = meine Empfehlung (außer Modul-Aus startet der Cooldown beim Abbruch). Das ist vorläufig. Normales Ende startet immer den Cooldown (dokumentiert), ein interner Fehler nie.
- **Bekannte Lücke:** Absturz des Servers (kein Shutdown) startet keinen Cooldown für einen laufenden Ultimate. Wird mit dem Wiederherstellungs-Protokoll für temporäre Items (Phase 4) geschlossen.
- **Es ist noch keine Waffen-Fähigkeit registriert.** Jede Ultimate-Aktivierung endet deshalb vorerst mit ABILITY_UNAVAILABLE. Das ist erwartet; die Ultimates folgen in Phase 4.

### A-20 · Zentrale Ultimate-Aktivierung (`UltimateService`, `ActivationGate`)
- **Entscheidung:** Command, Java-API und Mod-Bridge rufen dieselbe Methode auf (Prompt 10.2). Die Prüfreihenfolge steht in einer reinen Klasse (`ActivationGate`) und ist getestet: Module aktiv → Spieler geladen → Waffe gewählt → nicht schon aktiv → Ultimate registriert → freigeschaltet → Strength → Cooldown → fähigkeitsspezifische Bedingung → Event (abbrechbar) → Start.
- **Hinweis:** Die Item-Bindung (O-21) ist eine fähigkeitsspezifische Bedingung (`Ultimate#checkExtra`) und wird in Phase 4 mit der ersten Waffe gebraucht, nicht jetzt.

### A-21 · Öffentliche Java-API (`dev.kehlchen.metrion.api`)
- **Umfang:** `MetrionApi` (über den Bukkit-ServicesManager), Typen `Weapon`, `AbilityKind`, `ActivationSource`, `ActivationFailure`, `ActivationResult`, `AbilityEndReason`, `StrengthChangeReason`; Events `MetrionStrengthChangeEvent`, `MetrionWeaponSelectEvent`, `MetrionUltimateActivateEvent` (abbrechbar), `MetrionAbilityEndEvent`.
- **Entscheidungen:** Das API-Paket importiert keine internen Pakete; die Kernlogik nutzt die API-Enums direkt, damit nichts doppelt gepflegt wird. Die API ist nur lesend plus Ultimate-Aktivierung, sie kann Strength **nicht** ändern (Prompt 10.1 verlangt nur Abfragen). Die API ist unabhängig von den Modulen immer registriert; ein ausgeschaltetes Modul liefert leere Werte bzw. MODULE_DISABLED. Die Events für Strength-Änderung und Waffenwahl sind nicht abbrechbar, weil die Änderung beim Aufruf schon gespeichert ist (Abweichung von `analyse.md` §10, wo abbrechbare Events vorgeschlagen waren: ein Abbrechen nach dem Speichern wäre widersprüchlich).
- **Prüfung:** Ein Test stellt sicher, dass jeder interne `StrengthReason` einen öffentlichen Namen hat (die Umwandlung geschieht per `valueOf`).

### A-22 · Mod-Bridge (`core/bridge`, Modul `mod-bridge`)
- **Protokoll v1:** Kanal `metrion:bridge`; Client→Server `HELLO(version)` und `ULTIMATE_REQUEST(requestId)`, Server→Client `HELLO_ACK(version, key)` und `ULTIMATE_RESULT(requestId, code)`. Ergebniscodes sind feste Zahlen (unabhängig von der Enum-Reihenfolge). Siehe `BridgeProtocol`.
- **Entscheidungen:** Der Spieler kommt immer von der Verbindung, nie aus dem Payload. Nachrichten über 16 Byte, unbekannte Typen, Rest-Bytes und zu kurze Nachrichten werden verworfen; eine falsche Protokollversion wird ignoriert und je Spieler einmal gewarnt. Zu schnelle Anfragen (Standard 250 ms) werden ohne Antwort verworfen. Die Taste (Standard `G`) ist ein Hinweis an den Mod; der Server sieht keine Tastendrücke. Das Deaktivieren des Moduls schließt nur den Kanal; Java-API und Command bleiben unberührt. Ohne installierten Mod passiert nichts.
- **Offen/ZU TESTEN:** Ob Paper eingehende Plugin-Nachrichten auf dem Main Thread liefert (der Code ist für beide Fälle abgesichert), und ob `sendPluginMessage` bei Clients ohne registrierten Kanal nichts sendet.

### A-23 · Befehle und Sprachdateien
- **Neu:** `/metrion weapon list|select <waffe>|unlock <waffe> <passive|ultimate>` und `/metrion ultimate` (`WeaponCommands`, O-25 als Zwischenlösung bis zur GUI); `/metrion status` zeigt zusätzlich die gewählte Waffe; 44 neue Sprachschlüssel, `en` und `de` haben dieselben 87 Schlüssel und Platzhalter, jeder Schlüssel wird im Code genutzt.
- **Konfiguration:** `config.yml` um `modules.unlock`, `modules.ability`, `modules.mod-bridge` ergänzt; jeder Wert wird gelesen. Config-Abschnitte werden als Map an die Parser gegeben (neuer Adapter in `Metrion`).

### A-24 · Prüfstand Phase 3
- **Geprüft (hier ausgeführt):**
  - 79 Klassen ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen.
  - 134 Tests bestehen (67 aus Phase 1/2, 67 neu: Wechsel-Limit, Settings, Freischaltung/Auswahl inkl. Schreibfehler, Wettlauf und Rückabwicklung, Ability-Ende und Cooldown-Regeln, Aktivierungs-Gate, Bridge-Protokoll und -Handler, API-Typen). **Einschränkung:** weiterhin mit einem eigenen minimalen JUnit-Ersatz, nicht mit echtem JUnit.
  - Neue Paper-Dateien (4 Events, `BukkitAbilityEvents`, `AbilityListener`, `AbilityModule`, `UnlockModule`, `InventoryMaterialHandler`, `ModBridgeModule`) kompilieren gegen **selbstgeschriebene Mini-Stubs** der Bukkit-Klassen ohne Warnungen. Das findet Tippfehler und falsche Verweise im eigenen Code, belegt aber **nicht**, dass die echten Paper-Signaturen so aussehen.
  - Config-Rezepte und Java-Defaults sind gleich; beide Sprachdateien und `config.yml` sind gültiges YAML.
  - SQL und Migration gegen SQLite 3.45.
- **Nicht geprüft (kann hier nicht laufen):**
  - Nicht kompiliert: `Metrion`, `MetrionCommands`, `WeaponCommands` (Brigadier/Paper-Commands) sowie die unveränderten Paper-Dateien aus Phase 1/2. Ihre Verweise auf Bestandscode habe ich von Hand gegen die Signaturen abgeglichen.
  - Gradle-Build gegen `paper-api`, Serverstart, alle Befehle, Tab-Vervollständigung, `ItemMeta`-Methoden (`hasDisplayName`, `getPersistentDataContainer().isEmpty()`) mit den Items von 26.3, Plugin-Messaging, Events im echten Server.
  - Der `UltimateService` selbst (Zusammenbau der Eingaben) ist nur über das getestete `ActivationGate` abgedeckt, weil er einen `StrengthService` mit Datenbank braucht.
  - Aus Phase 2 weiter offen: Build und Servertest (`DamageModifier`, Angriffsstärke, Death-Message).
- **Bestehende Probleme / Risiken:** O-13 vorläufig; Absturz ohne Cooldown-Start (siehe A-19); der Waffenwechsel-Reset erlaubt das Zurücksetzen eines Cooldowns durch zwei Wechsel (A → B → A) innerhalb des 10-Minuten-Fensters. Das folgt aus der dokumentierten Regel und ist genau das, was das Wechsel-Limit begrenzen soll. Material-Entnahme läuft nur aus Hauptinventar und Hotbar.
- **Nächster Schritt:** Build und Servertest von Phase 1 bis 3; Antworten zu O-12, O-13, O-22 bis O-24; vor der ersten Waffe in Phase 4 O-21 und die waffenspezifischen Punkte.

---

## 2026-11-21 · Entscheidungen vom 20.11.2026 eingearbeitet

### A-25 · Abgleich Phase-3-Code mit `open-items-entscheidungen.md`
- **Geänderte Komponenten:** `config.yml` (Kommentare), `AbilitySettings` und `UnlockSettings` (Javadoc), `InventoryMaterialHandler` (Javadoc), `AbilityServiceTest` (ein Kommentar), `docs/open-items.md` (neuer Block, Status je Eintrag, Entscheidungszeile je Eintrag), `docs/analyse.md` (Status in K6, K8, K9, K11, K12, §7, §17, Tabelle am Ende).
- **Grund:** Die Entscheidungen O-08 bis O-38 liegen vor. Der Code der Phasen 1 bis 3 sollte damit abgeglichen werden.
- **Ergebnis des Abgleichs:** Das **Verhalten** des Codes musste nicht geändert werden. Die als vorläufig umgesetzten Standardwerte entsprechen den Entscheidungen: O-12 (Tod setzt nichts zurück, Waffenwechsel nur für die neue Waffe, `mace.smash` ausgenommen), O-13 (`death`, `quit`, `shutdown`, `weapon-switch`, `strength-loss` = `true`, `module-disabled` = `false`), O-15 (Sprache, Paketname, Plugin-Log), O-22 (`count-first-selection` = `false`), O-23 (`select-without-unlock` = `false`), O-24 (`accept-modified-items` = `false`; Prüfung auf Name, Lore, Verzauberung und Plugin-Daten, Haltbarkeitsschaden bleibt erlaubt, Entnahme nur aus Inventar und Hotbar über `getStorageContents()`), O-25 (Befehle vorhanden). Der Abgleich erfolgte durch Lesen des Codes, nicht durch einen Lauf auf dem Server.
- **Was sich geändert hat:** Kommentare und Javadoc, die O-13, O-22 und O-23 noch als „nicht entschieden“ oder „vorläufig“ bezeichneten, nennen jetzt die Entscheidung. Die Konfigurationsdatei beschreibt O-24 genauer (Haltbarkeitsschaden erlaubt, Entnahmeorte). Die Dokumentation führt die Entscheidungen und den neuen Status.
- **Noch kein Code, weil Phase 4 oder 5:** O-08, O-09, O-19, O-20, O-21 und O-30 bis O-38. O-17: Das Modul `combat` wird zuletzt gebaut.
- **Abweichung zur früheren Empfehlung:** O-34 – der Cooldown der Bow-Ultimate startet **immer**, nicht nur nach mindestens einem Tausch. Das ist in `open-items.md` vermerkt und gilt für Phase 4.
- **Weiterhin offen (blockiert nichts):** O-31 Krit-Verdopplung vor oder nach der Rüstung (Klärung beim Axe-Bau); O-35 Machbarkeit, den Item-Cooldown während der Mace-Ultimate aufzuheben und wiederherzustellen (Prüfung beim Mace-Bau); O-36 Krit-Faktor 1,5 ist nur mein Vorschlag und nicht bestätigt.
- **Geprüft (hier ausgeführt):** 78 Klassen aus `core/` und `api/` ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen (darin sind `AbilitySettings` und `UnlockSettings`).
- **Nicht geprüft:** Die Tests wurden **nicht** ausgeführt (kein JUnit und kein Gradle in dieser Umgebung; geändert wurde nur ein Kommentar). `InventoryMaterialHandler` und die übrigen Paper-Dateien wurden nicht kompiliert (nur Javadoc geändert). Weiterhin offen aus den Phasen 1 bis 3: Gradle-Build gegen `paper-api`, Serverstart, `DamageModifier`, Angriffsstärke, Death-Message, Plugin-Messaging.
- **Nächster Schritt:** Build und Servertest von Phase 1 bis 3 durch den Projektinhaber; danach Phase 4, Waffe für Waffe. Vor dem Axe-Bau O-31, vor dem Mace-Bau O-35, vor dem Trident-Bau O-36 klären.

---

## 2026-11-21 · Phase 4 – Waffen und Fähigkeiten, Schritt 1: Fundament und Mace

Reihenfolge laut `analyse.md` §21: Mace → Shield → Sword → Axe → Crossbow → Bow → Trident → Spear → Armor. Jede Waffe wird einzeln abgeschlossen, geprüft und protokolliert. Dieser Schritt enthält nur die **Mace** und das, was sie von der gemeinsamen Infrastruktur braucht.

### A-26 · Waffenerkennung (`core/weapon/WeaponItems`)
- **Entscheidung O-21:** Jede Materialstufe der Item-Klasse zählt (`*_SWORD`, `*_AXE` ohne `PICKAXE`, `*_SPEAR`, `MACE`, `BOW`, `CROSSBOW`, `TRIDENT`, `SHIELD`), Rüstung über `*_HELMET/_CHESTPLATE/_LEGGINGS/_BOOTS`. Die Erkennung läuft nur über den Material-Namen, nie über Name oder Lore. Bukkit-frei, damit testbar. Die Klasse deckt schon alle Waffen ab, genutzt wird sie in diesem Schritt nur für die Mace.

### A-27 · Temporäre Item-Änderungen (`core/item/TempModification`, `module/item/TempItemManager`, `TempItemListener`)
- **Technische Entscheidung (Abweichung vom Konzept §10):** Für **Änderungen an einem vorhandenen Item** (Verzauberung hoch- oder herunterstufen: Mace Wind Burst, später Crossbow Power V und Quick Charge V) bleibt das Item im Slot. Die Rückgabedaten (Effekt, Aktivierung, Verzauberung, Stufe vorher, Stufe nachher) stehen als ein String im Persistent Data Container des Items. Der Server speichert sie damit atomar mit den Spielerdaten, auch nach einem Absturz. Zurückgenommen wird die Änderung am aktuellen Item (Stufe zurück, Marker weg); Haltbarkeit, Name und alle anderen Daten bleiben, nichts wird dupliziert, ein volles Inventar ist egal. Eine Verzauberungsstufe, die jemand während der Fähigkeit anders gesetzt hat, bleibt erhalten und wird geloggt. Ein höheres vorhandenes Level wird nie gesenkt.
- **Noch nicht enthalten:** der **Ersatz** eines Items durch ein anderes (Rüstungs-Umwandlung, Zweitschwert) mit eingebettetem Original und Ledger-Tabelle `temp_item_ledger`. Das kommt mit Armor und Sword, wo es gebraucht wird. Eine Datenbank-Tabelle gibt es für Änderungen im Item bewusst nicht: die Wiederherstellungsdaten liegen im Item.
- **Schutz (immer aktiv, kein abschaltbares Modul):** Ein markiertes Item lässt sich nicht in Container, Crafting-Raster, Amboss, Händler, Item-Rahmen oder Rüstungsständer legen (auch nicht per Zahlentaste, Offhand-Tausch oder Ziehen). Verlässt es den Spieler trotzdem (Drop, Tod, Item-Entity, Creative-Kopie), wird es vorher zurückgenommen. Beim Tod werden Drops und behaltene Items bereinigt. Beim Beitritt wird alles Markierte in Inventar und Enderkiste zurückgenommen (deckt Absturz und Neustart), beim Plugin-Stopp bei allen Online-Spielern.
- **Ende der Fähigkeit:** Jede Änderung wird als Undo in der Fähigkeit registriert und läuft über den bestehenden einzigen Ende-Pfad (Tod, Logout, Wechsel, Strength-Verlust, Ablauf, Shutdown, Modul aus).

### A-28 · Mace (`core/weapon/mace`, `module/weapon/mace`, Modul `weapon-mace`)
- **Smash-Cooldown (O-35):** Gilt für jeden Spieler mit Mace (unabhängig von Strength, Auswahl, Freischaltung), 180 s, mit Passive (Mace gewählt, Passive freigeschaltet, Strength ≥ 1) um 50 % kürzer (90 s), Länge beim Smash fixiert, nur über `CooldownService` als `mace.smash` gespeichert (Neustart, Tod, Logout bleiben wirkungslos; `CooldownResetPolicy` unverändert). Solange er läuft, wird jeder Mace-Angriff abgebrochen (`PrePlayerAttackEntityEvent`), also auch normale Treffer. Damit entfällt das Problem R4 (Smash bei Cooldown nicht entschärfbar), weil der Angriff gar nicht stattfindet. Zusätzlich zeigt der Vanilla-Item-Cooldown die Restzeit an (abschaltbar), wird bei Join und Respawn neu gesetzt.
- **Smash-Erkennung:** `EntityDamageByEntityEvent` mit `DamageSource#getDamageType() == DamageType.MACE_SMASH` auf MONITOR, nur nicht abgebrochene Treffer. Nie über Client-Werte wie „auf dem Boden“.
- **Ultimate:** Mace in der Haupthand bei der Aktivierung (O-21), Wind Burst II auf dieser Mace (Stufe einstellbar, nie unter einem vorhandenen Level), 30 s, Cooldown 2 min nach dem Ende. Während der Ultimate wird der Smash-Cooldown weder geprüft noch gestartet. Ein laufender Smash-Cooldown wird **pausiert**: Der gespeicherte Ablaufzeitpunkt bleibt bis zum Ende unverändert (ein Absturz kann ihn nicht verlieren); beim Ende wird er mit der Restzeit vom Start neu gestartet. Das ist die umgesetzte Lesart von „aufgehoben und mit der Restzeit wiederhergestellt“ (O-35c).
- **Modul:** `weapon-mace` hängt nur von `ability` ab (Abweichung von `analyse.md` §7, das zusätzlich `strength-damage` nennt: die Mace braucht den Strength-Bonus nicht). Beim Ausschalten enden laufende Mace-Ultimates (MODULE_DISABLED), erst danach wird die Ultimate abgemeldet. Einstellungen unter `modules.weapon-mace.*`, strikt typgeprüft.
- **Neu offen:** O-40 (siehe `open-items.md`), jeweils mit vorsichtigem Standard umgesetzt.
- **Ergänzt:** `AbilityService#endWeapon`, `Durations` (statt zweiter Zeitformatierung), 2 Sprachschlüssel (`weapon.mace.blocked`, en/de gleich), Config-Abschnitt.

### A-29 · Prüfstand Phase 4, Schritt 1
- **Geprüft (hier ausgeführt):**
  - 83 Klassen aus `core/` und `api/` ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen (neu: `WeaponItems`, `MaceSettings`, `SmashCooldowns`, `TempModification`, `Durations`, geänderte `AbilityService`).
  - 155 Tests bestehen (134 bisherige + 21 neu: Waffenerkennung inkl. Pickaxe-Ausschluss, Mace-Einstellungen inkl. Fehlerfälle, Smash-Cooldown-Länge mit und ohne Passive, Pause und einmalige Wiederaufnahme, Marker-Kodierung und Ablehnung defekter Marker, Stufenregeln beim Zurücknehmen, `endWeapon`). **Einschränkung:** weiterhin mit einem eigenen minimalen Ersatz der JUnit-API, nicht mit echtem JUnit.
  - Die 5 neuen Paper-Dateien (`TempItemManager`, `TempItemListener`, `MaceModule`, `MaceListener`, `MaceUltimate`) kompilieren ohne Warnungen gegen **selbstgeschriebene Mini-Stubs** der Bukkit-Typen. Das findet Tippfehler und falsche Verweise im eigenen Code, belegt **nicht**, dass die echten Paper-Signaturen so aussehen.
  - `config.yml` und beide Sprachdateien sind gültiges YAML; `en` und `de` haben dieselben 88 Schlüssel.
- **Nicht geprüft (kann hier nicht laufen):** `Metrion.java` (nur von Hand abgeglichen), Gradle-Build gegen `paper-api`, Serverstart. Alles Folgende ist **ZU TESTEN auf dem Server**: `DamageType.MACE_SMASH` wird für den Smash geliefert; `PrePlayerAttackEntityEvent` bricht Angriffe ab; `Enchantment.WIND_BURST` und Stufe 2 am Mace; `ItemStack#editMeta` mit PDC am Mace; `Player#setCooldown(Material, int)`; Item-Schutz in allen Klickarten; Sweep beim Beitritt.
- **Serverprüfung Mace (Testliste):**
  1. Smash ohne Passive → 3 min Sperre, Mace-Angriffe (auch normale) abgebrochen, Overlay sichtbar.
  2. Mit freigeschalteter Passive und Mace gewählt → 1 min 30.
  3. Tod, Respawn, Logout, Neustart: Sperre läuft weiter, Overlay kommt zurück.
  4. Ultimate: Wind Burst II auf der gehaltenen Mace, Smash ohne Cooldown für 30 s; danach Wind Burst weg, Smash-Cooldown wie vorher mit Restzeit.
  5. Ultimate-Abbruch (Tod, Logout, Waffenwechsel, Strength unter 3, `/metrion module disable weapon-mace`, Server-Stopp, Absturz + Neustart): Mace danach unverändert (Verzauberung wie vorher, kein Marker), kein Verlust, kein Duplikat.
  6. Mace während der Ultimate: Drop (Q), in Kiste/Enderkiste/Amboss/Item-Rahmen legen, Zahlentaste, Shift-Klick, Offhand-Tausch, Creative-Kopie: Mace nie mit Wind Burst II außerhalb des Inventars.
  7. Smash gegen Schild, gegen Spieler mit Totem, im Creative.
- **Bestehende Probleme / Risiken:** Die Smash-Erkennung hängt vollständig an `MACE_SMASH`; liefert 26.3 den Typ anders, startet der Cooldown nie (R4-Nachfolger, ZU TESTEN). Ein Mace-Smash, der von einem anderen Plugin ausgelöst wird, startet den Cooldown ebenfalls. Der Waffenwechsel-Reset-Exploit (A → B → A) ist für `mace.smash` ausgeschlossen, für `mace.ultimate` nicht (dokumentierte Regel).
- **Nächster Schritt:** Serverprobe der Mace und Antworten zu O-40; danach Shield (vorher offen: nichts, O-32 ist entschieden).

---

## 2026-11-21 · Phase 4 – Schritt 2: Shield, Sword, Axe, Crossbow, Bow, Trident, Spear, Armor

Entscheidung des Nutzers am 21.11.: **O-40 (a)**, nur die Mace in der Haupthand bekommt Wind Burst (so umgesetzt, siehe A-28), und alle weiteren Waffen sollen ohne Pause nacheinander umgesetzt werden. Reihenfolge wie geplant: Shield, Sword, Axe, Crossbow, Bow, Trident, Spear, Armor.

### A-30 · Paper-API-Prüfung (Websuche, Javadoc von jd.papermc.io)
- **Bestätigt (Paper 26.2/26.3):** `io.papermc.paper.event.player.PlayerShieldDisableEvent` (`getPlayer`, `getDamager`, `getCooldown`, `setCancelled`); `EntityDamageByEntityEvent#isCritical()` und `#getDamageSource()`; `EntityDamageEvent.DamageModifier` ist noch vorhanden (als problematisch markiert), `setDamage(double)` rechnet die Modifier proportional neu; `io.papermc.paper.event.player.PrePlayerAttackEntityEvent` (`getPlayer`, `getAttacked`, `willAttack`, abbrechbar). `PlayerAttackEntityCooldownResetEvent` ist seit 26.1 als „für Entfernung vorgesehen“ markiert und wird nicht benutzt. Es gibt `EntityAttemptSmashAttackEvent` (Paper 26.2) als mögliche Alternative für die Mace-Smash-Erkennung; die jetzige Erkennung über `DamageType.MACE_SMASH` bleibt, ZU TESTEN.
- **Nicht geprüft (Konstanten und Konstruktoren aus dem Gedächtnis):** `Attribute.ATTACK_SPEED`, `ATTACK_DAMAGE`, `KNOCKBACK_RESISTANCE`; `AttributeModifier(NamespacedKey, double, Operation, EquipmentSlotGroup)`; `DamageType.LIGHTNING_BOLT`, `MACE_SMASH`; `Enchantment.POWER`, `QUICK_CHARGE`, `WIND_BURST`; `ItemStack#withType`, `#serializeAsBytes`, `#editMeta(Class, Consumer)`; `LivingEntity#clearActiveItem`, `#damage(double, DamageSource)`; `DamageSource.builder`; `World#strikeLightningEffect`; `Registry.POTION_EFFECT_TYPE`. Alles ZU TESTEN beim ersten Serverstart.

### A-31 · Gemeinsames Fundament für alle Waffenmodule
- **Schadens-Pipeline (`module/damage/DamagePhases`):** Der Strength-Damage-Listener ist der einzige Listener, der Metrions Schadensänderungen ausführt, in fester Reihenfolge: GATE (darf den Treffer abbrechen, Unverwundbarkeit) → RAW (Rohschaden vor der Rüstung: erzwungener Krit, +1 Spear, Schildumgehung) → Strength-Bonus → FINAL (Endschaden inkl. Bonus: Shield-Passive, Axe-Krit). So hängt das Ergebnis nicht von der Listener-Reihenfolge ab. Hooks laufen in Registrierungsreihenfolge und ein fehlerhafter Hook bricht die anderen nicht. Folge: Waffenmodule, die den Schaden ändern, hängen von `strength-damage` ab (wie in `analyse.md` §7 vorgesehen); Mace hängt nur von `ability` ab.
- **Skalierung (`core/damage/DamageScaling`, getestet):** Alle Schadensschritte werden mit dem Faktor multipliziert, der Endschaden wird damit exakt multipliziert; nur die Absorption wird neu begrenzt (nie mehr als vorhanden oder übrig). Ein geblockter Treffer bleibt geblockt.
- **Strength-Bonus unterdrückbar:** Schaden, den Metrion selbst verursacht (Trident-Blitz), bekommt nicht noch einmal den festen Strength-Bonus (`withoutStrengthBonus`).
- **Fortschritt (`core/progress/ProgressService`, Migration 3 `ability_progress`):** Kleine Zahlen pro Spieler, die Logout und Neustart überleben müssen (Sword „Ultimate bereit“, Crossbow-Trefferzähler). Geladen im Pre-Login zusammen mit den Spielerdaten, Schreiben sofort in die Datenbank, Wert 0 löscht die Zeile. Die Migration hängt eine Tabelle an, vorhandene Daten bleiben unberührt.
- **Temporäre Items erweitert (`TempItemManager`):** (1) Verzauberungsänderung mit **mehreren** Verzauberungen je Effekt (Marker `v2`), (2) **Offhand-Kopie** mit gesichertem Original im Item (Marker `d1`), (3) **Rüstungs-Umwandlung** (Marker `a1`). Die Kopie ist „angeheftet“: Sie kann nicht verschoben, getauscht, gedroppt oder abgelegt werden; Drops, Todes-Drops und behaltene Items werden bereinigt (Kopie wird zum ersetzten Item oder verschwindet, nie beides); Beitritts-Sweep und Plugin-Stopp stellen alles zurück (O-19: Originale landen in den normalen Drops).
- **Weitere Bausteine:** `WeaponContext`, `WeaponAccess` (ausgewählt, freigeschaltet, Strength, Item in der Haupthand; Shield: in einer der beiden Hände), `WeaponModule` (Abhängigkeiten, Ultimate-Registrierung mit richtiger Aufräum-Reihenfolge, genau eine Wiederholungsaufgabe je Modul), `ProjectileTags` (Waffe und Passive-Zustand beim Abschuss im PDC des Projektils), `HeldWeaponAttributes` und `AttributeEffects` (vorübergehende Attributwerte, die nicht gespeichert werden, ein Absturz kann sie nicht hinterlassen), `SettingsReader` (strikte Typprüfung, alle Fehler gesammelt), `TimedWindows`, `CounterMap`.

### A-32 · Shield (`weapon-shield`)
- Passive: Beginnt bei `PlayerShieldDisableEvent` (nicht abgebrochen), 5 s, wirkt als FINAL-Hook mit Faktor 0,75 auf den Endschaden inklusive Strength-Bonus (O-32b), nur für Treffer, deren `causingEntity` ein anderer Spieler ist (O-32a). Fenster nur im Speicher, endet bei Tod und Logout.
- Ultimate: 15 s, Cooldown 3 min, GATE-Hook bricht jeden spielerverursachten Treffer ab (kein Schaden, kein Bonus, kein Rückstoß). Umwelt- und Selbstschaden bleiben unberührt. Aktivierung braucht ein Schild in **einer** der beiden Hände (Klarstellung zu O-21, weil das Schild normalerweise in der Nebenhand liegt; offen als O-41a).

### A-33 · Sword (`weapon-sword`)
- Fehlschläge: Linksklick in Luft oder Block, Angriff auf ein Nicht-Spieler-Ziel, oder ein Angriff auf einen Spieler, der im selben Tick keinen gültigen Treffer erzeugt (`AttackTracker`, unabhängig von der Event-Reihenfolge, getestet). Ein Angriff, der von anderen Plugins abgebrochen wurde, zählt weder als Treffer noch als Fehlschlag. Offener technischer Punkt: Ein Treffer innerhalb der Unverwundbarkeitsphase des Ziels erzeugt womöglich kein Schadensevent und zählt dann als Fehlschlag (ZU TESTEN).
- Passive: 3 Treffer gegen beliebige Spieler, danach erzwungener Krit (Faktor 1,5, nur wenn der Treffer nicht schon kritisch ist) bis zum Fehlschlag. Ultimate-Combo: 5 Treffer, 30 s ab dem ersten Treffer, ein Fehlschlag setzt zurück, „bereit“ wird gespeichert und bleibt bis zur Nutzung bestehen (auch über Tod, Logout, Neustart), der Zähler nicht. Zurücksetzen bei Tod, Logout, Waffenwechsel und Verlust der Strength-Anforderung (Prüfung jeden Tick, nur für Spieler mit laufender Combo).
- Ultimate: 15 s, Cooldown 3 min; Angriffsgeschwindigkeit +100 % (Angriffs-Abklingzeit halbiert) als vorübergehender Attributwert; zweites Schwert in der Nebenhand als angeheftete Kopie, das vorherige Nebenhand-Item wird im Kopie-Item gesichert und am Ende zurückgegeben (O-30e). „Bereit“ wird beim Start verbraucht.

### A-34 · Axe (`weapon-axe`)
- Passive: Jeder 5. kritische Treffer gegen einen Spieler (gesamt, nicht in Folge, nur nach tatsächlich zugefügtem Schaden) betäubt das Ziel 1 s: keine Bewegung (Fallen bleibt möglich), kein Sprung, keine Item-Nutzung, kein Angriff, kein Fernkampf. Zähler zurück bei Auslösung, Tod, Logout (O-31).
- Ultimate: 15 s, Cooldown 5 min, kritische Nahkampftreffer mit der Axt in der Haupthand: Endschaden × 2 (einstellbar). **Klärung der offenen O-31-Frage:** Die Verdopplung gilt auf den Endschaden **nach** der Rüstung, der Strength-Bonus ist darin eingeschlossen. Das folgt aus „Strength-Bonus eingeschlossen“, weil der Bonus erst nach der Rüstung hinzukommt. Bitte bestätigen (O-41e).

### A-35 · Crossbow (`weapon-crossbow`)
- Passive: Beim Abschuss bekommt das Projektil im PDC die Waffe und ob die Passive nutzbar war. Treffer mit nutzbarer Passive umgehen den Schildblock (RAW-Hook, Blocking-Schritt auf 0) und entzünden das Ziel mit 30 % (Dauer nicht dokumentiert, 5 s wie ein Flammenpfeil, O-41b).
- Ultimate: Power V und Quick Charge V auf der Armbrust in der Haupthand, 30 s, Cooldown 3 min, braucht 15 gespeicherte Treffer gegen Spieler und keinen Cooldown. Treffer zählen nicht während der Ultimate, während des Cooldowns schon; Zähler wird nach dem Ende der Ultimate auf 0 gesetzt (O-33). Nach einem Absturz mitten in der Ultimate bleibt der Zähler voll (Grenzfall, dokumentiert). Dass die Verzauberung Power an einer Armbrust Wirkung hat, ist ZU TESTEN.

### A-36 · Bow (`weapon-bow`)
- Passive (O-20): Pro erfolgreichem Pfeiltreffer genau ein zufälliger Debuff aus dem konfigurierbaren Pool (Standard: Slowness I 2 s, Weakness I 3 s, Mining Fatigue I 2 s, Hunger I 3 s; je Eintrag Effekt, Stufe, Dauer, aktiv). Unbekannte Effekt-Schlüssel lassen das Modul beim Start mit einer klaren Meldung scheitern. Pfeile umgehen den Schildblock.
- Ultimate (O-34): Einmal aktivieren, 3 Schussversuche (jeder Pfeil verbraucht einen, auch Fehlschüsse), Treffer auf den ersten gültigen Spieler (nicht der Schütze, Schaden wirklich zugefügt) tauscht die Positionen und beendet die Ultimate. Nicht tauschbar: andere Welt, Spectator, Fahrzeug oder Passagiere, tot, offline oder Teleport durch ein anderes Plugin abgebrochen; die ersten drei sind einzeln abschaltbar. Der Tausch ist alles oder nichts (scheitert die zweite Hälfte, wird die erste zurückgenommen). Die Ultimate endet erst, wenn der letzte Pfeil aufgelöst ist (Treffer, Block, nach einem Tick bei abgebrochenem Spielertreffer). **Der Cooldown startet immer.** Ein Pfeil verbraucht nie mehrere Versuche (Menge der Pfeile im Flug).
- Offener technischer Punkt: Ein Pfeil, der nie ein `ProjectileHitEvent` auslöst (zum Beispiel entladener Chunk), hält die Ultimate offen; der Spieler kann sie durch Tod, Logout oder Waffenwechsel beenden. Eine Sicherheitsfrist wurde nicht eingebaut (ZU TESTEN, ob nötig).

### A-37 · Trident (`weapon-trident`)
- Passive: Gesamtschaden 7,0 und Angriffstempo 1,6 (Diamantschwert) als vorübergehende Attributwerte, solange der Dreizack gehalten wird und die Passive nutzbar ist (Aktualisierung alle 4 Ticks und 1 Tick nach Handwechsel); ein geblockter Treffer deaktiviert das Schild des Ziels 5 s (Achsen-Wert) per Item-Cooldown. Die Werte stehen in der Config, **nicht** aus der API gelesen (O-41f).
- Ultimate: 20 s, Cooldown 3 min. Kritische Nahkampftreffer gegen Spieler: Endschaden × Krit-Faktor (1,5, **nicht bestätigt**, O-36), Blitz-**Effekt** am Ziel und an anderen Spielern im Radius 5 (nie der Schütze), jeder Blitz richtet 25 % des Treffer-Endschadens als gezielten Schaden an (ohne Strength-Bonus, Quelle Blitz mit dem Schützen als Verursacher). Kein Wetterwechsel, keine Brände.

### A-38 · Spear (`weapon-spear`)
- Passive: Angriffstempo 1,6 als vorübergehender Attributwert, +1 Schaden im RAW-Schritt vor der Rüstung (O-38).
- Ultimate: 30 s, Cooldown 3 min. Lunge III simuliert: Jeder Angriff (Linksklick, auch ins Leere) mit dem Speer stößt den Spieler nach vorn (Stärke einstellbar, Mindestabstand zwischen Stößen, Reichweite: der Stoß wird nach der eingestellten Strecke gestoppt). **Die Dokumentation nennt keine Werte;** die Standardwerte 1,2 / 6 Blöcke / 10 Ticks sind Platzhalter zum Abstimmen (O-41c).

### A-39 · Armor (`weapon-armor`)
- Passive (O-37): Getragene Diamantteile werden einzeln in Netherite umgewandelt: gleiches Item (Verzauberungen, Trim, Name und alle Daten bleiben), anderes Material, Haltbarkeit anteilig über die Material-Maxima der laufenden Version (`convertDamage`, getestet: nie reparieren, nie zerstören, hin und zurück höchstens 1 Punkt Abweichung). Rückumwandlung, wenn die Passive nicht mehr nutzbar ist, beim Ausziehen (ein umgewandeltes Teil außerhalb der Rüstungsplätze wird zurückverwandelt), beim Logout, Tod (Drops), Plugin-Stopp und Modul-Aus. Rüstung im Inventar wird nie umgewandelt. Die Umwandlung geschieht in einem Abgleich alle 10 Ticks, also nicht sofort.
- Ultimate: 15 s, Cooldown 5 min; Rückstoßresistenz 1 als vorübergehender Attributwert; GATE-Hook wie beim Shield; goldene Äpfel geben Absorption IV (Stufe und Dauer einstellbar, 120 s als Vanilla-Wert, ZU PRÜFEN), gesetzt einen Tick nach dem Verzehr, weil Vanilla die eigenen Effekte erst nach dem Event anwendet. Aktivierung braucht ein getragenes Rüstungsteil.

### A-40 · Prüfstand Phase 4, Schritt 2
- **Geprüft (hier ausgeführt):**
  - 101 Klassen aus `core/` und `api/` ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen.
  - 185 Tests bestehen (bisher 155; neu und geändert: Marker v2, Offhand-Kopie, Rüstungsumwandlung inkl. Durchhaltbarkeit hin und zurück, Schadensskalierung inkl. Absorption und Block, Sword-Combo und Fehlschlag-Erkennung, Zeitfenster und Zähler, alle Waffen-Einstellungen inkl. Bow-Pool und Fehlerfälle). **Einschränkung:** weiterhin mit eigenem minimalem Ersatz der JUnit-API.
  - 46 Klassen der Paper-Schicht (`module/item`, `module/weapon`, `module/damage`) kompilieren mit `-Xlint:all` ohne Warnungen gegen **selbstgeschriebene Mini-Stubs** der Bukkit-Typen. Das findet Tippfehler und falsche Verweise im eigenen Code, belegt nicht die echten Signaturen (siehe A-30).
  - `config.yml` und beide Sprachdateien sind gültiges YAML, `en` und `de` haben dieselben 91 Schlüssel.
- **Nicht geprüft (kann hier nicht laufen):** `Metrion.java` (von Hand abgeglichen), Gradle-Build gegen `paper-api`, Datenbank-Integrationstests inklusive Migration 3 (brauchen den SQLite-Treiber), jeder Serverlauf.
- **Serverprüfung (Testliste je Waffe):**
  1. Shield: Passive nach Schild-Deaktivierung (Axt eines anderen Spielers), −25 % für 5 s inkl. Strength-Bonus; Ultimate: kein Schaden, kein Rückstoß durch Spieler, Fall- und Feuerschaden wirken.
  2. Sword: 3 Treffer, 4. Angriff kritisch; Fehlschlag in Luft, Block, Mob beendet; Ultimate bereit nach 5 Treffern in 30 s, bleibt nach Relog; Zweitschwert in der Nebenhand, Nebenhand-Item kommt zurück (auch bei Tod, Relog, Absturz, Q, Shift-Klick, Zahlentaste, F-Taste, Truhe, Item-Rahmen).
  3. Axe: 5. Krit betäubt 1 s (Bewegung, Sprung, Nutzung, Angriff); Ultimate verdoppelt den Krit-Endschaden inklusive Bonus.
  4. Crossbow: Schildumgehung, 30 % Brand, 15 Treffer, Power V und Quick Charge V sichtbar und wirksam, danach weg und Zähler 0.
  5. Bow: Debuff pro Treffer, Schildumgehung, Positionstausch (auch Dimension, Fahrzeug, Spectator), 3 Versuche, Cooldown immer.
  6. Trident: Schaden und Tempo, Schild 5 s deaktiviert, Blitz-Effekt, Schaden im Radius, nie der Schütze.
  7. Spear: Tempo, +1 Schaden vor der Rüstung, Lunge-Werte abstimmen.
  8. Armor: Umwandlung getragener Teile, Haltbarkeit, Ausziehen, Tod, Relog; Ultimate: Rückstoß, Unverwundbarkeit, Apfel gibt Absorption IV.
- **Nächster Schritt:** Serverprobe, danach Antworten zu O-41; danach Phase 5 (Strength-Items) laut Plan.

---

## 2026-11-21 · Phase 5 – Strength Bottle und Rezepte (Modul `items`)

Grundlage: O-07 (die Strength Bottle **ist** das Strength Item, +1 beim Trinken, nicht bei +5), O-08 (Crystal = End Crystal; das Goldener-Apfel-Rezept ersetzt das Vanilla-Rezept), O-09 (verzauberter Apfel nur als Zutat, kein Eingriff in den Verzehr), `rezepte.md`, `strengh.md` §4.

### A-41 · Item und Erkennung
- Die Bottle wird **nur** an zwei versteckten Markern im Persistent Data Container erkannt (Item-Art `strength_bottle` und Seriennummer als UUID), nie an Material, Name oder Lore. Ein umbenanntes oder gleich aussehendes Vanilla-Item ist keine Bottle; ein Marker ohne gültige Seriennummer ist keine einlösbare Bottle und bleibt unverändert im Inventar.
- Das Aussehen steht nicht in der Dokumentation und ist einstellbar (`modules.items.bottle`: Material, Name und Lore im MiniMessage-Format). Standard: `HONEY_BOTTLE`, Name „Strength Bottle“, zwei Lore-Zeilen (offen als O-42). Das Material muss trinkbar sein, weil das Trinken die Benutzung auslöst.
- Drops (bestehende Logik aus Phase 2: Killer bei +5, Bottle fällt am Todesort, auch bei keepInventory) und die Admin-Ausgabe erzeugen Bottles über die bereits vorhandene `BottleRegistry`, jede mit eigener Seriennummer. Die Registry wird beim Aktivieren des Moduls gefüllt und beim Deaktivieren geleert (ohne Modul gibt es nur eine Log-Warnung, wie bisher).

### A-42 · Verbrauch und Schutz vor Duplikaten
- **Ledger (Migration 4, Tabelle `bottle_redemptions`):** Beim Trinken wird die Seriennummer in **einer atomaren SQL-Anweisung** eingetragen (`INSERT … ON CONFLICT DO NOTHING`, Ergebnis „erste Einlösung“ ja oder nein). Eine kopierte Bottle (Duplikations-Exploit, Creative-Kopie) bringt damit nur für die erste getrunkene Strength; jede weitere wird ohne Wirkung zerstört und im Log als Warnung vermerkt. Seriennummern müssen nicht vorher registriert werden, das vermeidet verlorene Bottles bei einem Datenbankfehler beim Erzeugen.
- **Ablauf:** Der Verzehr wird abgebrochen (der Vanilla-Effekt des Basis-Items geschieht nie). Bei Strength unter dem Maximum wird die Bottle sofort aus der Hand genommen (kann nicht doppelt benutzt oder verschoben werden), dann asynchron eingelöst (kein Datenbankzugriff im Hauptthread), danach auf dem Hauptthread +1 Strength mit Grund `BOTTLE`. Ein laufender Einlösevorgang sperrt weitere Bottles desselben Spielers.
- **Fehlerfälle:** Datenbankfehler → Bottle zurück (voller Inventar: vor die Füße), Meldung, SEVERE-Log. Bereits eingelöste Seriennummer → Zerstörung, Warnung, Meldung. Strength erreicht in der Zwischenzeit das Maximum → Seriennummer ist verbraucht, der Spieler bekommt eine **frische** Bottle (kein Verlust, keine Verdopplung). Spieler-Daten nicht mehr geladen (Logout während der Einlösung, wenige Millisekunden) → SEVERE-Log mit der Seriennummer, Strength lässt sich dann nicht mehr anwenden (Grenzfall dokumentiert).
- **Bei +5 nicht trinkbar:** Meldung, Bottle bleibt unverändert.

### A-43 · Rezepte
- Beide Rezepte sind Shaped Recipes und stammen aus der Config (`modules.items.recipes.*`: `enabled`, `shape` mit bis zu 3 Reihen zu 3 Zeichen, `ingredients` je Zeichen, `replaces-vanilla`); fehlende Angaben nehmen die dokumentierten Standardwerte. Alle Fehler werden gesammelt gemeldet, unbekannte Materialien lassen das Modul beim Start mit klarer Meldung scheitern, nichts wird auf Verdacht registriert.
- **Strength:** End Crystal in den vier Ecken, Netherit-Barren oben und unten Mitte, Nether Star links und rechts Mitte, Verzauberter Goldener Apfel in der Mitte (`rezepte.md`). Das Ergebnis im Rezept ist eine Bottle **ohne** Seriennummer (nicht einlösbar); beim Craften wird sie durch eine frische Bottle mit eigener Seriennummer ersetzt. **Shift-Klick-Crafting wird abgelehnt**, weil es eine Seriennummer vervielfachen würde; die Meldung sagt, dass einzeln hergestellt werden muss.
- **Goldener Apfel:** Plus-Muster aus 4 Goldbarren um einen Apfel. Das Vanilla-Rezept wird entfernt, solange das Modul läuft, und beim Deaktivieren wiederhergestellt. Der verzauberte goldene Apfel bleibt in Vanilla nicht craftbar und wird nur als Zutat benutzt (O-09).
- **Kein doppeltes Registrieren:** Vor dem Registrieren wird ein Rezept mit demselben Schlüssel entfernt; beim Deaktivieren werden unsere Rezepte entfernt (Test „enable, disable, enable“ ist auf dem Server zu machen). Rezeptzeichen `Y` und `N` meiden, YAML liest sie als ja und nein (Hinweis in der Config).

### A-44 · Admin, Befehle, Prüfstand
- Neu: `/metrion admin bottle give <spieler> [anzahl]` (Berechtigung `metrion.admin.items`, in `metrion.admin` enthalten) gibt echte Bottles mit Seriennummer aus; ohne das Modul meldet der Befehl, dass Bottles nicht verfügbar sind. Hilfe-Zeile und Sprachschlüssel (en und de, jetzt 99 Schlüssel je Sprache) ergänzt.
- **Geprüft (hier ausgeführt):** 105 Klassen aus `core/` und `api/` kompilieren mit JDK 21 und `-Xlint:all` ohne Warnungen; **192 Tests** bestehen (neu: Rezept-Standardwerte nach `rezepte.md`, Änderung und Fehlerfälle der Rezepte, Bottle-Einstellungen). 49 Klassen der Paper-Schicht (inklusive Items-Modul und `BottleRegistry`) kompilieren ohne Warnungen gegen selbstgeschriebene Mini-Stubs; die echten Signaturen sind damit nicht belegt. `config.yml`, `plugin.yml` und die Sprachdateien sind gültiges YAML.
- **Nicht ausgeführt:** `BottleLedgerIntegrationTest` (braucht den SQLite-Treiber, geschrieben, nicht gelaufen); `Metrion.java`, `MetrionCommands.java` (Brigadier) und der Gradle-Build gegen `paper-api`; jeder Serverlauf.
- **Serverprüfung (Testliste):**
  1. Crafting: Strength-Rezept in allen Mustern (auch gespiegelt), Ergebnis hat Seriennummer, Shift-Klick abgelehnt, falsche Zutaten kein Ergebnis, Goldener Apfel nach dem neuen Muster, Vanilla-Muster funktioniert nicht, nach `/metrion module disable items` wieder das Vanilla-Muster.
  2. Erkennung: umbenannter Honigtopf, Honigtopf mit demselben Namen im Amboss, Item ohne Marker: kein Effekt.
  3. Verbrauch: unter +5 gibt +1 und die Bottle ist weg; bei +5 Meldung und Bottle bleibt; zwei Bottles schnell hintereinander; Haupt- und Nebenhand; Relog direkt nach dem Trinken.
  4. Duplikate: Bottle per Creative kopieren, beide trinken: nur eine wirkt, die andere wird zerstört und im Log vermerkt; Neustart dazwischen.
  5. Drops: Kill bei +5 lässt eine Bottle fallen (auch keepInventory); Aufheben, Verschieben in Kisten, Trichter, Item-Rahmen, Tod mit Bottle im Inventar (normale Drops).
  6. Datenbankfehler (Datei schreibgeschützt): Bottle kommt zurück.
  7. Modul aus und an: Rezepte nicht doppelt, Registry leer und wieder gefüllt.
- **Neu offen:** O-42 (Aussehen der Bottle), siehe `open-items.md`.
- **Nächster Schritt:** Serverprobe; danach Phase 6 (GUI-Infrastruktur, Vorlage `gui-specification.md`, ihre `OPEN`-Punkte kläre ich vorher einzeln mit dir) und `combat` als letztes Modul.


---

## 2026-11-23 · Phase 6 – Schritt 1: GUI-Infrastruktur (Modul `gui`)

Vorgehen nach O-16: erst die Infrastruktur, die von keiner Design-Entscheidung abhängt; die Menüs der Vorlage `gui-specification.md` werden erst nach den Antworten zu O-43 bis O-51 gebaut.

### A-45 · Bukkit-freie Logik (`core/gui`)
- **Änderung:** `MenuGrid` (54 Slots, Zeilen- und Spaltenrechnung, Rand), `ClickKind` (nur Links, Rechts, Shift-Links, Shift-Rechts sind Aktionen; alles andere ist `OTHER`), `ActionTable` (Slot → erlaubte Klickarten → Aktion; zweite Aktion auf demselben Slot ist ein Fehler), `Navigation` (Verlauf je Spieler, Tiefe 8, Rückkehr statt Verlängerung bei bereits besuchtem Menü), `GuiSettings`.
- **Grund:** Alles, was ohne Server prüfbar ist, ist getrennt von Paper und getestet.
- **Technische Entscheidung:** `GuiSettings` meldet alle Fehler auf einmal; Töne sind Schlüssel (`minecraft:` optional) und nur dem Format nach geprüft, ein unbekannter Ton ist stumm.

### A-46 · Paper-Schicht (`module/gui`)
- **Änderung:** `Menu` (Wert-Objekt, rendert in einen `Frame`), `Frame` (Item und Aktion je Slot in einem Zug), `ClickContext`, `MenuHolder` (Erkennung über den `InventoryHolder`, nie über den Titel), `MenuItems` (Icons ohne Kursiv, ohne Vanilla-Attribut- und Verzauberungszeilen, Füllscheibe ohne Tooltip, PDC-Marker mit Menü-ID), `GuiService`, `GuiListener`, `GuiModule`.
- **Technische Entscheidungen:** Menüs ändern nie Daten beim Zeichnen; Änderungen laufen nur über Aktionen und die bestehenden Dienste. Nach jeder Aktion wird neu gezeichnet, solange der Betrachter im selben Menü ist; asynchrone Aktionen rufen `refresh` selbst auf. Beim Öffnen des nächsten Menüs zeigt die Sitzung schon auf das neue Inventar, daher wird das Schließ-Ereignis des alten ignoriert. Scheitert das Zeichnen, wird alles geschlossen und geloggt, es bleibt kein halber Zustand.

### A-47 · Klickschutz
- **Regel:** Solange ein Metrion-Menü oben liegt, wird jeder Klick und jeder Drag abgebrochen, auch im unteren Inventar. Dadurch kann nichts ins Menü oder heraus verschoben werden (Shift, Doppelklick-Sammeln, Zahlentasten, Nebenhand, Drop, Creative). Aktionen lösen nur Klicks auf Menü-Slots mit den vier Klickarten aus. Klicks, die nicht zum aktuellen Menü des Betrachters gehören, schließen das Menü. Klick-Sperre je Spieler (Standard 150 ms) gegen Doppelauslösung.
- **Zweite Verteidigungslinie:** Menü-Items tragen einen Marker; beim Schließen, Beitritt und Verlassen werden sie aus Inventar und Cursor entfernt, Drops und Tod-Drops werden gefiltert, jeder Fund wird als Warnung geloggt.

### A-48 · Modul, Config, Befehl, Sprache
- **Änderung:** Modul `gui` (hängt von `unlock` und `ability` ab, §7), `modules.gui` in `config.yml` (`refresh-ticks`, `click-delay-ms`, `sounds.*`), Recht `metrion.admin.gui`, Befehl `/metrion admin gui selftest`, Selbsttest-Menü `SelfTestMenu` (zwei Seiten: Klickarten, Töne, Uhr als Aktualisierungstest, Zurück), Sprachschlüssel `gui.*` und `help.gui` in `en.yml` und `de.yml` (je 119 Schlüssel, identisch).
- **Grund Selbsttest:** Der Klickschutz ist der riskanteste Teil und nur auf einem Server wirklich prüfbar; das Menü hat bewusst keine Spielfunktion und kein Design.
- **Abschalten:** Modul aus schließt alle offenen Menüs; der Cleanup läuft vor dem Entfernen des Listeners.

### A-49 · Prüfstand
- **Verifiziert (hier):** Alle 110 Klassen aus `core/` und `api/` ohne Paper-Abhängigkeit kompilieren mit JDK 21 und `-Xlint:all` ohne Warnung. 218 Tests laufen durch (192 bisherige, 26 neue: `MenuGridTest`, `ActionTableTest`, `ClickKindTest`, `NavigationTest`, `GuiSettingsTest`); die zwei SQLite-Integrationstests wurden hier ausgelassen (kein Treiber), sie sind unverändert.
- **Nur gegen selbst geschriebene Stubs kompiliert:** die 9 Klassen von `module/gui` (40 Stub-Dateien, die nur die benutzten Signaturen nachbilden). Das prüft Tippfehler und Typen gegen meine Annahmen, nicht gegen die echte API.
- **Nicht kompiliert:** die Änderungen in `MetrionCommands` und `Metrion` (Brigadier und Paper fehlen hier); sie sind klein und wurden gelesen und gegen die echten Signaturen von `ModuleContext`, `RequestThrottle` und `TimeSource` geprüft.
- **Per Javadoc-Recherche bestätigt (Paper 26.2/1.21.11):** `Bukkit.createInventory(InventoryHolder, int, Component)`, `InventoryCloseEvent.Reason`, `TooltipDisplay` mit `hideTooltip` und `addHiddenComponents`, `DataComponentTypes.TOOLTIP_DISPLAY/ATTRIBUTE_MODIFIERS/ENCHANTMENTS/STORED_ENCHANTMENTS`. `TooltipDisplay` ist als `@Experimental` markiert.
- **Nicht bestätigt, ZU TESTEN beim ersten Build:** `Inventory#getHolder(boolean)` und `ItemMeta#setEnchantmentGlintOverride(Boolean)` (aus Erinnerung); ob `InventoryCreativeEvent` die Listener von `InventoryClickEvent` miterreicht (deshalb gibt es einen eigenen Handler, eine doppelte Auslösung ist ausgeschlossen, weil Creative-Klicks `OTHER` sind); das Verhalten von Cursor und Client nach abgebrochenen Klicks (die Listener fordert bei `OTHER` ein `updateInventory` an).
- **Serverprobe (Vorschlag):** `/metrion admin gui selftest` als Operator: Linksklick, Rechtsklick, Shift-Klick auf „Klick-Test“; Nur-Linksklick-Knopf mit Rechts- und Shift-Klick; Zahlentasten 1 bis 9, F (Nebenhand), Q (Wegwerfen), Doppelklick, Mittelklick und Shift-Klick auf Items im unteren Inventar; Creative-Modus; Uhr läuft; Seite 2 und Zurück; Menü offen lassen und `/metrion module disable gui`; Menü offen lassen und den Server stoppen.

### A-50 · Offen und nächster Schritt
- **Neu offen:** O-43 bis O-51 (Befehl und Wege, Klickbelegung, Slots ohne Funktion, Fähigkeitszustände, Zutatenzahl, Verhalten nach dem Freischalten, nicht entworfene Zustände, Namen und Texte, Icons und Feedback), siehe `open-items.md`.
- **Nächster Schritt:** Deine Antworten zu O-43 bis O-51; danach die vier Menüs, jeweils nur mit Daten aus den bestehenden Diensten (`LoadoutService`, `AbilityService`, Cooldowns, Config). Das Combat-Modul bleibt das letzte Modul.

---

## 2026-11-23 · Phase 6 – Schritt 2: die vier Menüs

Grundlage: deine Antworten zu O-43 bis O-51 (alle wie empfohlen). Die Menüs zeigen nur Werte, die das Plugin wirklich hat, und ändern Daten nur über dieselben Dienste wie die Befehle.

### A-51 · Daten für die Menüs im Kern (Bukkit-frei, getestet)
- **Änderung:** `AbilityState` (die fünf Zustände nach O-46, Prüfreihenfolge von oben: aktiv, zu wenig Strength, freigeschaltet, freischaltbar, gesperrt), `SwitchStatus` (verbrauchte Wechsel im Zeitfenster, wann der nächste möglich ist; baut auf derselben Prüfung wie `SwitchLimiter` auf), `MenuLayout` (alle Slotnummern der vier Menüs), `WeaponIconNames`; `MaterialHandler.held` (wie viele Stück jedes Rezeptmaterials der Spieler hat, nach denselben Zählregeln wie Prüfen und Verbrauchen); `LoadoutService.held`, `hasMaterials`, `switchStatus`.
- **Grund:** Anzeige und Entscheidung dürfen nicht auseinanderlaufen. Dass `SwitchStatus` mit `SwitchLimiter` in 108 Kombinationen übereinstimmt, prüft ein Test.
- **O-47:** Ein Rezept darf höchstens 6 verschiedene Materialien haben (`UnlockSettings.MAX_MATERIALS`); mehr ist beim Start ein Konfigurationsfehler. Die Standardrezepte haben zwei.

### A-52 · Gemeinsame Meldungen (`WeaponReports`)
- **Änderung:** Die Auswertung der Ergebnisse von Auswählen und Freischalten (alle Fälle, alle Texte) wurde unverändert aus `WeaponCommands` in `WeaponReports` verschoben; Befehle und Menüs rufen dieselbe Klasse auf.
- **Grund:** Gleicher Ausgang, gleiche Meldung, kein zweiter Satz Texte.

### A-53 · Die Menüs (`module/gui/menu`)
- **Menü 1, Waffenauswahl (`/metrion gui`, Recht `metrion.use`):** neun Waffen mit Zustand von Passive und Ultimate; Linksklick öffnet das Detail, Shift + Linksklick wählt aus (O-44); Strength des Spielers; Wechsel-Anzeige und Zeit bis zum nächsten Wechsel, beide öffnen Menü 4.
- **Menü 2, Detail:** Waffe, Passive und Ultimate mit Zustand, Beschreibung, Strength-Anforderung, bei Ultimates Dauer, Abklingzeit und laufende Abklingzeit, bei nicht Freigeschaltetem die Materialien mit Bestand; nur `UNLOCKABLE` öffnet das Freischalt-Menü (O-46); Legende der fünf Zustände; Knopf „Auswählen“ (O-44).
- **Menü 3, Freischalten:** bis zu 6 Materialzellen mit Bedarf und Bestand, Ergebnis, Knopf je nach Zustand; nach dem Freischalten bleibt das Menü offen und zeigt den neuen Zustand, bei Fehlern bleibt es offen (O-48).
- **Menü 4, Wechsel-Limit:** verbrauchte und freie Wechsel, Fenster, wann alles wieder frei ist, wann der nächste Wechsel geht, ausgewählte Waffe (O-49).
- **Alle:** Menüs lesen beim Zeichnen nur; fehlen die Spielerdaten (Modul aus, Daten noch nicht geladen), zeigt jedes Menü stattdessen einen Hinweis mit Schließen-Knopf. Die Menüs 1 bis 4 werden jede Sekunde neu gezeichnet. Texte stehen in `de.yml` und `en.yml` (224 Schlüssel, identisch), jeder `gui.*`-Schlüssel wird benutzt und jeder benutzte ist vorhanden (per Skript geprüft).
- **Icons (O-51):** Vanilla-Items der Waffen; fehlt eines in der Serverversion (z. B. `DIAMOND_SPEAR`), startet das Modul `gui` nicht und nennt die fehlenden Items.

### A-54 · Abweichungen von der Vorlage, die du kennen solltest
- **Wechsel-Limit-Menü:** Die Vorlage kennt nur zwei Wechsel. Gezeigt werden die zwei, die zuerst ablaufen; weitere werden nur gezählt („und n weitere“). Welche Waffe bei einem Wechsel gewählt wurde, speichert das Plugin nicht, daher steht dort kein Waffenname.
- **Titel:** Der Titel von Menü 4 ist fest („Waffenwechsel“); ein Titel lässt sich bei offenem Menü nicht ändern, ein Zusatz „Limit erreicht“ wäre bald falsch.
- **Strength-Symbol:** Statt des Heart Crystal der Vorlage ein fester `HONEY_BOTTLE` mit der Strength als Stapelgröße; er folgt nicht dem in `modules.items` eingestellten Aussehen der Strength Bottle.
- **Beschreibungen:** Kurzfassungen der Mechanik-Dokumente, bewusst ohne Zahlen (Zahlen sind einstellbar und würden veralten); Zahlen kommen nur dort vor, wo sie aus den Diensten gelesen werden (Strength, Dauer und Abklingzeit der Ultimates, Bestand). Ich habe sie aus den Dokumenten geschrieben, nicht aus dem Code jeder Waffe abgeglichen.
- **Entfallen** (O-45): Banner, Auto-Equip, Chest-Lock, Plugin-Guide, Plugin-Konfiguration, Ultimate-Meter, Hinweise auf Altar und Schmiede, Regelwerk, Combat-Zeile (kommt mit dem Combat-Modul). Der Knopf „Aktualisieren“ in Menü 4 ist wegen der Dauer-Aktualisierung überflüssig, bleibt aber, weil die Vorlage ihn vorsieht.
- **Gesperrte Fähigkeiten** öffnen kein Freischalt-Menü (O-46); ihre Materialien samt Bestand stehen im Detail-Menü.

### A-55 · Prüfstand
- **Verifiziert (hier):** 242 Tests laufen durch (218 vor diesem Schritt, 24 neu; `AbilityStateTest`, `SwitchStatusTest`, `WeaponIconNamesTest`, `MenuLayoutTest`, Zutatenlimit in `UnlockSettingsTest`, drei Fälle in `LoadoutServiceTest`). Alle Klassen aus `core/` und `api/` und die Tests kompilieren mit `-Xlint:all` ohne Warnung.
- **Nur gegen selbst geschriebene Stubs kompiliert:** alle Klassen unter `module/gui` einschließlich der vier Menüs und `command/WeaponReports`. Das fängt Tippfehler und Typfehler gegen meine Annahmen, nicht gegen die echte Paper-API.
- **Nicht kompiliert:** `MetrionCommands` (neuer Befehl `/metrion gui`, Hilfezeile) und `Metrion` (Verdrahtung); beide Änderungen sind klein und wurden gelesen.
- **Nicht bestätigt, ZU TESTEN beim ersten Build:** `Material#translationKey()` und `Component.translatable(String)` (Materialnamen in der Sprache des Clients); ob `Material.matchMaterial("DIAMOND_SPEAR")` in 26.3 gefunden wird; ob die fest vorgegebenen Slots auf dem Bildschirm so aussehen wie geplant.
- **Serverprobe (Vorschlag):** (1) Neuer Spieler: `/metrion gui`, alle Waffen auswählbar nur mit freigeschalteter Fähigkeit; Shift + Linksklick auf eine unfreigeschaltete Waffe gibt die Meldung und den Ablehnungston. (2) Materialien geben: Fähigkeit wird freischaltbar, Detail, Klick auf die Fähigkeit, Freischalt-Menü, Unlock; Zustand wird freigeschaltet, Materialien sind weg. (3) Strength 0 setzen: Zustand „Zu wenig Strength“; Strength erhöhen: „Aktiv“ bei ausgewählter Waffe. (4) Zweimal wechseln: Menü 4 zeigt zwei Einträge und „Limit erreicht“, Zeiten laufen herunter. (5) Ultimate benutzen: Abklingzeit im Detail läuft. (6) `/metrion lang de` und zurück. (7) Rezept mit 7 Materialien in die Config: Modul `unlock` meldet den Fehler. (8) Menü offen, `/metrion module disable gui`: Menü schließt. (9) Zweiter Spieler gleichzeitig im Menü, keine Verwechslung der Anzeige.

### A-56 · Offen und nächster Schritt
- **Neu offen:** nichts, das ich nicht mit einer Voreinstellung gelöst habe; die Abweichungen in A-54 sind Vorschläge zur Durchsicht.
- **Nächster Schritt:** Serverprobe der Phasen 4 bis 6; danach das Combat-Modul als letztes Modul (dann kommt die Combat-Zeile in die Menüs).

---

## 2026-11-24 · Phase 7 – Combat-Modul, Integration, Stabilisierung

### A-57 · Welche Phase 7 gemeint ist
- **Änderung:** Keine. Die zuerst hochgeladene `promt.md` endete bei Phase 6 und kannte keine Phase 7; die richtige Fassung ist `promt_1.md`. Danach ist Phase 7 „Integration und Stabilisierung“ (Module zusammenführen, prüfen, Fehler beheben, Abschlussdokumentation). Das Combat-Modul war in Phase 2 vorgesehen (§5.4), wurde auf deinen Wunsch als letztes Modul zurückgestellt (O-17) und fehlte noch; ohne es ist die Integration nicht vollständig (Waffenwechsel gegen Combat, Combat-Zeile im Menü). Deshalb gehört es in diese Phase.
- **Grund:** Der Prompt verlangt, dass kein Modul fehlt, bevor integriert wird.

### A-58 · Combat-Kern (Bukkit-frei, getestet)
- **Änderung:** `core/combat`: `CombatTracker` (implementiert `CombatStatus`), `TeleportPass`, `CombatSettings`.
- **Technische Entscheidungen:** Zustand sind Ablauf-Zeitstempel je Spielerpaar, keine Tasks je Spieler. Ein Spieler ist im Kampf, solange ein Gegner-Eintrag nicht abgelaufen ist; so sind mehrere Angreifer, „jeder Treffer setzt die Zeit beider zurück“ und „zuletzt verletzt von“ (`combat.md §6`) einfach. Alles nach UUID und nur im Speicher (§13: es gibt keine Strafe, die einen Neustart überleben müsste). Ist der Tracker aus, ist niemand im Kampf; Ausschalten vergisst alles. `TeleportPass` ist ein Zähler pro Spieler, der genau so lange gilt wie der Teleport-Aufruf (Teleport-Events werden synchron aus dem Aufruf heraus ausgelöst).
- **Einstellungen** (`modules.combat`): `tag-seconds` (30), `tag-blocked-hits`, `end-on-death`, `notify.enter`, `notify.leave`, `teleport.block`, `teleport.blocked-causes`. Jeder Schlüssel wird gelesen und getestet. O-52 bis O-55 beschreiben die vier Randfälle, die ich mit Standard gelöst habe.
- **Tests:** 28 neu: `CombatTrackerTest` (15), `CombatSettingsTest` (6), `TeleportPassTest` (3), `CombatWeaponSwitchIntegrationTest` (4: echter Tracker im echten `LoadoutService`, Wechsel gesperrt, nach Ablauf frei, abgelehnter Wechsel verbraucht keinen der zwei Wechsel, Modul aus / Tod des Gegners gibt frei).

### A-59 · Paper-Schicht des Combat-Moduls
- **Änderung:** `module/combat`: `CombatModule`, `CombatListener` (Schaden und Tod, MONITOR), `TeleportRestrictionListener` (HIGH), `CombatNotices`.
- **Technische Entscheidungen:** Der Angreifer ist das Verursacher-Entity der Schadensquelle, wie beim Strength-Schaden. Beide Handler laufen mit `ignoreCancelled`, daher zählen Treffer nicht, die das Server-PvP, ein anderes Plugin oder Metrion selbst abgebrochen hat (z. B. Shield-Ultimate). Namen in `blocked-causes` werden beim Aktivieren gegen die echten `TeleportCause`-Werte geprüft; ein unbekannter Name verhindert den Start des Moduls mit klarer Meldung, statt stillschweigend nichts zu sperren. Fehler in den Handlern werden geloggt und lassen den Kampf nie scheitern. Es gibt keine Logout-Behandlung (Combat-Logging ausgeschlossen).

### A-60 · Verdrahtung und Anpassungen an bestehendem Code
- `Metrion`: ein `CombatTracker` und ein `TeleportPass` werden immer angelegt; der Tracker ersetzt `CombatStatus.NEVER` im `LoadoutService`, das Modul `combat` wird registriert.
- `BowModule`: der Positionstausch läuft in `services.teleportPass().call(...)`, sonst würde die eigene Teleport-Sperre ihn verhindern (beide Spieler sind durch den Pfeil im Kampf). `WeaponContext` hat dafür ein Feld mehr.
- `MetrionApi#isInCombat(UUID)` neu (additiv), `MetrionApiImpl` bekommt den `CombatStatus`.
- GUI: `MenuServices` bekommt den Tracker; Menü 4 zeigt die Combat-Zeile (nur bei eingeschaltetem Modul) und ersetzt „Wechsel verfügbar“ durch eine Sperre, solange der Spieler im Kampf ist. Das ist nötig, damit das Menü keinen Wechsel verspricht, den die Auswahl ablehnt.
- `/metrion status`: eine Combat-Zeile (Restzeit, Gegner, zuletzt verletzt von), nur bei eingeschaltetem Modul.
- `config.yml`, `en.yml`, `de.yml` (je 9 neue Schlüssel, beide Dateien haben weiter genau dieselben 233 Schlüssel), `plugin.yml` (`metrion.combat.bypass`, Standard op).

### A-61 · Integrationsprüfung (automatisiert, gegen den Quelltext)
- **Config:** Jeder Schlüssel in `config.yml` kommt als Zeichenkette im Code vor und wird gelesen. Die zwei `recipes`-Bereiche werden über zusammengesetzte Pfade gelesen und sind einzeln geprüft.
- **Sprachdateien:** `en.yml` und `de.yml` haben dieselben Schlüssel (233). Alle im Code als Literal benutzten Schlüssel sind definiert; die dynamisch gebauten (`gui.ability.desc.<waffe>.<art>`, `gui.state.<zustand>.*`, `gui.select.status.*`, `weapon.name.*`) sind für alle Werte vorhanden. Die einzige Platzhalter-Abweichung zwischen en und de steht in `help.bottle` und ist reiner Hilfetext, kein Platzhalter.
- **Rechte:** Jedes im Code geprüfte Recht steht in `plugin.yml`.
- **Module:** 17 Module, jedes mit Config-Abschnitt (außer `strength-progression`, das keine Einstellungen hat), keine Abhängigkeitszyklen. Der Graph wird beim Start zusätzlich vom `ModuleGraph` geprüft.
- **Gegengelesen:** Modul-Lebenszyklus (`ModuleManager`, `WeaponModule`, `AbilityModule`: Aufräum-Reihenfolge beim Abschalten, Aufräumen bei fehlgeschlagenem Start). Dabei ist kein Fehler aufgefallen.

### A-62 · Gefundene und behobene Fehler
- **B-1 (Bestand):** `/metrion status <anderer Spieler>` schrieb „Deine Strength: …“ statt der Strength des anderen. Jetzt „Strength von <Name>“ für andere, „Deine Strength“ nur für sich selbst.
- **B-2 (eigener Code, vor der Lieferung durch einen Test gefunden):** Lief ein Tag zwischen zwei Treffern ab, wurde die verspätete Meldung „nicht mehr im Kampf“ noch nach dem neuen Treffer gesendet, obwohl der Spieler wieder im Kampf war. Behoben im `CombatTracker`, abgedeckt durch `anExpiryNoticedDuringAHitIsStillReportedBySweep`.
- **Hinweis:** Ich habe sonst keine Fehler gefunden, aber das heißt nur, dass ich nur das prüfen konnte, was ohne Server prüfbar ist (siehe A-63).

### A-63 · Prüfstand (ehrlich)
- **Verifiziert (hier):** 279 Tests laufen, 270 bestehen. Die 9 Fehler sind genau die Datenbanktests (`StorageIntegrationTest`, `BottleLedgerIntegrationTest`), weil hier kein SQLite-Treiber vorhanden ist; sie sind in den 242 grünen Tests der vorigen Phase nicht mitgezählt. Alle Bukkit-freien Klassen aus `core/` und `api/` und alle Tests kompilieren mit `-Xlint:all` ohne Warnung. **Die Tests liefen nicht mit echtem JUnit**, sondern mit einem kleinen selbst geschriebenen Ersatz (Annotationen `@Test`, `@TempDir`, die benutzten `Assertions`); die Testklassen sind unverändert JUnit-5-Code. Das Ergebnis sollte beim ersten `./gradlew test` bestätigt werden. Kompiliert wurde mit Java 21 (`-source 21`); das Projekt zielt auf Java 25, hier ist nur ein JDK 21 vorhanden.
- **Nur gegen selbst geschriebene Stubs kompiliert:** `module/combat` (alle vier Klassen). Das fängt Tippfehler und Typfehler gegen meine Annahmen, nicht gegen die echte Paper-API.
- **Nicht kompiliert (nur gelesen, Diff geprüft):** `Metrion`, `BowModule`, `WeaponContext`, `MetrionCommands`, `MenuServices`, `SwitchLimitsMenu`. Alle Änderungen dort sind klein.
- **Nicht ausführbar ohne Server, deshalb NICHT getestet:** das Zusammenspiel der Module auf einem laufenden Server, Ein- und Ausschalten im Betrieb, Neustart mit gespeicherten Daten, mehrere Spieler gleichzeitig, die Menüs auf dem Bildschirm, alle Paper-Events. Die Abnahmekriterien aus Prompt §14, die davon abhängen, sind **nicht bestätigt**; `abschluss.md` führt sie einzeln auf.
- **ZU TESTEN beim ersten Build (Combat):** ob `EntityDamageByEntityEvent#getDamageSource().getCausingEntity()` für Pfeile den Schützen liefert; ob Schaden auf Spieler im Kreativmodus das Event auslöst und ob er dann abgebrochen ist (sonst würden sie getaggt, obwohl nichts passiert); ob `PlayerTeleportEvent` mit Ursache `UNKNOWN` bei Dingen auslöst, die man nicht sperren will (z. B. Respawn-Anker, Mitfahren); ob `/home`-, `/spawn`- und Warp-Plugins mit Ursache `COMMAND` oder `PLUGIN` teleportieren; ob der Bow-Tausch durchgeht.
- **Serverprobe (Vorschlag):** (1) Zwei Spieler: A schlägt B, beide bekommen „im Kampf“, `/metrion status` zeigt die Restzeit und den Gegner. (2) B versucht `/home` oder ein anderes Teleport-Kommando: gesperrt mit Restzeit; ein Admin mit `metrion.combat.bypass` nicht. (3) Waffe wechseln im Kampf: abgelehnt, Menü 4 zeigt die Sperre; nach Ablauf geht es, und es wurde kein Wechsel verbraucht. (4) 30 s warten: „nicht mehr im Kampf“ bei beiden. (5) Ein dritter Spieler greift an: beide Gegner im Status, Tag endet erst nach dem letzten. (6) B stirbt: B ist frei, A ist frei, wenn B sein einziger Gegner war. (7) Pfeil-Treffer: der Schütze ist getaggt, nicht der Pfeil. (8) Bow-Ultimate mit getaggten Spielern: der Tausch gelingt. (9) Schild blockt vollständig: Tag nach O-52. (10) `/metrion module disable combat`: alle frei, Combat-Zeile weg; `enable`: wieder normal. (11) `blocked-causes: [GIBT_ES_NICHT]` in die Config: Modul `combat` meldet den Fehler und startet nicht. (12) Ausloggen im Kampf und wieder einloggen: nach O-55 noch getaggt bis zum Ablauf, kein Tod, keine Drops.

### A-64 · Offen und nächster Schritt
- **Neu offen:** O-52 bis O-55 (alle mit Standard umgesetzt, nichts blockiert).
- **Nächster Schritt:** erster `./gradlew build` und `test` mit echtem JUnit und Paper 26.3, dann die Serverprobe der Phasen 4 bis 7. Was dabei auffällt, gehört zuerst in `open-items.md` / dieses Log, bevor Code geändert wird.

---

## 2026-11-25 · Nachtrag nach Phase 7 – Kill-Regel, Strength abheben, eigenes Flaschenmodell

### A-65 · Kill-Regel bei 0 Strength (O-56)
- **Änderung:** `DeathProgression` bekommt den Schalter `killNeedsVictimStrength`; ist er an und hatte das Opfer 0 Strength, bekommt der Killer weder Level noch Flasche. Neu `ProgressionSettings` (`modules.strength-progression.kill-needs-victim-strength`, Standard `true`). `Resolution` hat ein Feld mehr (`victimHadNothing`), der Listener meldet dem Killer den Grund (`progression.no-reward`) und setzt den Killer nur noch, wenn ein neuer Wert da ist. `StrengthProgressionModule` bekommt Config und Meldungsdienst.
- **Grund:** Wunsch des Projektinhabers. **Das widerspricht der dokumentierten Regel** (§14) und ist deshalb abschaltbar und in O-56 vermerkt.
- **Tests:** `DeathProgressionTest` angepasst (der alte Test „Killer bekommt auch bei Opfer mit 0 ein Level“ galt die alte Regel und wurde ersetzt) und erweitert (+4: Opfer mit 0 gibt auch keine Flasche bei +5, Opfer mit 1 gibt noch ein Level, Tod ohne Killer ist keine „leere“ Belohnung, Schalter aus stellt die alte Regel her); `ProgressionSettingsTest` (3).

### A-66 · Strength abheben (O-57)
- **Änderung:** `core/items/StrengthWithdrawal` (reine Planung: nichts zu geben, zu viel verlangt, kein Platz, ok), `module/items/StrengthWithdrawHandler`, Befehl `withdraw [Anzahl]` unter `/strengh` und `/metrion`, Recht `metrion.withdraw`, `StrengthReason.WITHDRAW` und `StrengthChangeReason.WITHDRAW` (API-Enum, additiv), `BottleRegistry#available()`, Meldungen `withdraw.*` und `help.withdraw`.
- **Technische Entscheidungen:** Alles läuft auf dem Main-Thread in einem Zug. Reihenfolge: erst die Flaschen herstellen (scheitert das, ist nichts verändert), dann Strength senken, dann genau so viele Flaschen geben, wie wirklich abgezogen wurden. Freie Plätze werden vorher gezählt, jede Flasche braucht einen eigenen (Seriennummer, stapelt nicht); sollte die Zählung trotzdem falsch sein, fällt der Rest vor die Füße statt verloren zu gehen. Das Abheben erzeugt keine neue Strength: ein Level weniger, eine Flasche mehr, und eine Flasche gibt beim Trinken genau ein Level (einmal pro Seriennummer, wie bisher).
- **Tests:** `StrengthWithdrawalTest` (8).

### A-67 · Eigenes Flaschenmodell und Ressourcenpaket (O-58)
- **Änderung:** `BottleSettings` bekommt `itemModel` (`modules.items.bottle.item-model`, Standard `metrion:strength_bottle`, leer = Vanilla-Look; geprüft gegen ein Schlüsselmuster); `StrengthBottles` setzt es mit `ItemMeta#setItemModel`. Neu im Projekt: `resourcepack/` (Paket mit `pack.mcmeta`, `pack.png`, Item-Definition, Modell, Textur, eigenem README) und `tools/generate_bottle_texture.py` (zeichnet die Textur aus einer Textvorlage).
- **Warum ein Item-Modell und nicht `custom_model_data`:** Es braucht keine Überschreibung der Vanilla-Datei der Honigflasche, kollidiert also nicht mit anderen Paketen. Der Preis: ohne Paket zeigt der Client ein „Fehlendes Modell“. Das steht in der Config, in O-58 und im Paket-README.
- **Paketformat:** `min_format` und `max_format` stehen auf 97. Das ist das Ressourcenpaket-Format für 26.3 laut zwei Community-Quellen (eine Mod-Wiki und ein Paket-Release); ich habe es **nicht am Spiel geprüft**. Bei einer Abweichung beide Zahlen in `pack.mcmeta` ändern.
- **Geprüft:** JSON-Dateien sind gültig, das Zip enthält `pack.mcmeta` auf oberster Ebene, die Textur habe ich als Bild angesehen. Nicht geprüft: wie sie im Spiel aussieht.
- **Tests:** zwei neue Fälle in `ItemsSettingsTest` (Modell änderbar oder leer, ungültiger Schlüssel wird gemeldet).

### A-68 · Prüfstand und Offenes
- **Verifiziert (hier):** 296 Tests laufen, 287 bestehen; die 9 Fehler sind unverändert die SQLite-Tests ohne Treiber. Alle Bukkit-freien Klassen kompilieren mit `-Xlint:all` ohne Warnung. `StrengthWithdrawHandler` wurde gegen selbst geschriebene Stubs auf Tipp- und Typfehler geprüft. Config-Schlüssel (alle gelesen), Sprachschlüssel (en und de je 240, identisch), Rechte (alle in `plugin.yml`) erneut abgeglichen.
- **Nur gelesen, nicht kompiliert:** `StrengthBottles`, `DeathProgressionListener`, `StrengthProgressionModule`, `MetrionCommands`, `Metrion`. Die Tests liefen wieder nur mit meinem JUnit-Ersatz.
- **ZU TESTEN:** `/strengh withdraw` mit vollem und fast vollem Inventar; mit 0 Strength; mehrere auf einmal; die abgehobene Flasche trinken (Level kommt zurück, zweites Trinken derselben Flasche geht nicht); Kill eines Spielers mit 0 Strength (Killer bekommt nichts und die Meldung, auch bei +5 keine Flasche); Flasche im Spiel mit und ohne Paket; der Paper-Aufruf `setItemModel`; Paketformat 97.
- **Nicht gebaut:** automatisches Senden des Pakets beim Beitritt (nicht verlangt).

### A-69 · Stapelbare Flaschen (O-59) – erste Fassung, durch A-70 ersetzt
- **Änderung:** `BottleSettings#uniqueSerials` (`modules.items.bottle.unique-serials`, Standard `false`). `StrengthBottles` macht ohne Seriennummer identische Flaschen. `BottleListener`: im Standardmodus Trinken ohne Ledger (`drinkIdentical`: eine Flasche vom Stapel nehmen, ein Level, alles im Main-Thread), Craften ohne Shift-Sperre; mit `true` unverändert das alte Verhalten. `StrengthWithdrawHandler` zählt jetzt den Platz in Flaschen (`room`): leere Slots zählen mit der Stapelgröße, vorhandene gleiche Stapel mit dem Rest; ob Flaschen stapeln, wird durch den Vergleich zweier frisch erzeugter Flaschen erkannt, nicht durch Kenntnis der Einstellung. `StrengthWithdrawal` nennt den Parameter jetzt `room`, die Meldung `withdraw.no-space` sagt „Platz für n Flaschen“.
- **Technische Entscheidung:** Das Ledger und die Datenbanktabelle bleiben im Code und werden nur im Modus `unique-serials: true` benutzt. Ich habe sie nicht gelöscht, damit der Schutz wieder einschaltbar ist.
- **Risiko, bewusst angenommen:** ohne Seriennummer kein Schutz gegen duplizierte Flaschen (siehe O-59).
- **Tests:** zwei neue Fälle in `ItemsSettingsTest`. Der Listener (`BottleListener`) und `StrengthBottles` sind nicht kompiliert, nur gelesen; die Platzberechnung im Handler wurde nur gegen Stubs auf Typfehler geprüft. 297 Tests laufen, 288 grün, dieselben 9 SQLite-Tests scheitern ohne Treiber.
- **ZU TESTEN:** Flaschen stapeln im Inventar und in der Truhe; Trinken von einem Stapel; `/strengh withdraw 3` füllt einen vorhandenen Stapel auf und bei fast vollem Inventar wird richtig gezählt; Shift-Klick-Craften; Drop beim Kill erzeugt stapelbare Flaschen; mit `unique-serials: true` verhält es sich wie vorher.

### A-70 · Duplikationsschutz mit stapelbaren Flaschen: Seriennummer pro Charge (O-59)
- **Wunsch:** Duplikationsschutz einbauen (die Flaschen sollen weiter stapelbar sein).
- **Konstruktion:** Eine Seriennummer pro Charge statt pro Flasche. Alles, was in einem Zug ausgegeben wird, ist eine Charge: Seriennummer und Chargengröße stehen auf dem Item (Schlüssel `serial` und `batch`), die Flaschen einer Charge sind identisch und stapeln. Die Datenbank zählt pro Seriennummer, wie viele Flaschen getrunken wurden, und verweigert über die Chargengröße hinaus. Es muss nichts bei der Ausgabe registriert werden: die Größe steht auf dem Item, die Datenbank zählt nur beim Trinken. Eine Kopie trägt dieselbe Seriennummer und Größe, wird also nicht öfter eingelöst, als die Charge Flaschen hatte.
- **Änderungen:** `BottleSettings#duplicationProtection` (`modules.items.bottle.duplication-protection`, Standard `true`; ersetzt `unique-serials` aus A-69). `StrengthBottles#createBatch`, `batchSizeOf`, neue reine Hilfsklasse `BottleBatches` (teilt eine Charge in Stapel). `BottleRegistry` hat jetzt `createBatch(int)` (Fabrik mit Chargengröße). `BottleLedger#redeem(serial, batchSize, player)`. Datenbank: Migration 5 (`redeem_count`) und neues SQL im `BottleLedgerRepository`. `StrengthWithdrawHandler`: ein Abheben ist eine Charge, der Platz wird über zwei frisch erzeugte Chargen bestimmt (stapeln sie nicht zusammen, zählen vorhandene Stapel nicht als Platz). Admin-`give`: eine Charge. Kill-Drop und Craft: Charge der Größe 1.
- **SQL geprüft:** Die Anweisung (`INSERT ... ON CONFLICT (serial) DO UPDATE SET redeem_count = redeem_count + 1 ... WHERE redeem_count < ?`) habe ich mit dem echten SQLite von Python (3.45) laufen lassen: Charge von 3 und fünf Trinkversuche gibt `1 1 1 0 0`, Einzelflasche zweimal `1 0`, eine alte Zeile aus dem Schema vor der Migration wird als eingelöst gezählt. Mit dem JDBC-Treiber des Plugins lief das **nicht** (hier nicht verfügbar).
- **Tests:** `BottleBatchesTest` (5, laufen), `BottleLedgerIntegrationTest` (2 neue Fälle, 2 angepasste; laufen hier nicht, SQLite-Treiber fehlt), `ItemsSettingsTest` angepasst.
- **Nur gelesen, nicht kompiliert:** `StrengthBottles`, `BottleListener`, `MetrionCommands`. `StrengthWithdrawHandler` und `BottleRegistry` wurden gegen Stubs auf Typfehler geprüft.
- **ZU TESTEN:** Charge von 3 abheben, einen Stapel aus 3 bekommen und alle drei trinken; eine Kopie des Stapels (mit einem Plugin oder Befehl erzeugt) trinken: die ersten drei zählen, die weiteren werden zerstört und stehen im Log; Stapel teilen und an einen zweiten Spieler geben, beide trinken; Shift-Klick-Craften ist gesperrt; `withdraw 20` erzeugt zwei Stapel (16 und 4); mit `duplication-protection: false` stapeln alle Flaschen.

### A-71 · Ressourcenpaket beim Beitritt senden (O-60)
- **Änderung:** Neues Modul `resource-pack` (`modules.resource-pack`, standardmäßig **aus**): `core/pack/ResourcePackSettings` (rein, Liste von Paketen mit Adresse und SHA-1, `required`, `send-delay-ticks`, `prompt`) und `module/pack/ResourcePackModule` (Beitritts-Listener, Verzögerung per Scheduler, Protokollierung von Ablehnung und Fehlern). Eintrag in `Metrion`, Abschnitt in `config.yml`.
- **Technische Entscheidungen:** Ein Paket ist durch Adresse und SHA-1 bestimmt; die Paket-ID wird daraus abgeleitet (neue Datei, neue ID, der Client lädt neu). Alle Pakete gehen in einer Anfrage, `replace(false)`, damit Pakete anderer Plugins oder des Servers nicht entfernt werden. Das Modul ist aus, solange kein gehostetes Paket eingetragen ist; ohne Pakete in der Config startet es nicht und sagt das im Log, damit es nicht stumm nichts tut.
- **Tests:** `ResourcePackSettingsTest` (6, laufen).
- **ZU PRÜFEN:** Die Adventure-Aufrufe (`ResourcePackRequest.resourcePackRequest()...build()`, `ResourcePackInfo.resourcePackInfo(UUID, URI, String)`, `Player#sendResourcePacks`) sind aus dem Gedächtnis geschrieben, die Klasse wurde nur gegen meine Stubs kompiliert, die diese Namen selbst festlegen. Das beweist nur, dass der Code zu meiner Annahme passt, nicht zur echten API. Ob der Annahme-Bildschirm und `required` wie gedacht arbeiten, ist ungeprüft.

### A-72 · Entscheidungen zu den Combat-Randfällen
- O-52, O-53, O-55: Empfehlungen bleiben (auf „mach so wie am besten“): geblockter Treffer zählt, Tod beendet den Tag, Tag bleibt nach Logout bis zum Ablauf. O-54: Der Satz „Do not log out.“ ist aus `combat.enter` (en und de) entfernt.
- O-42: ENTSCHIEDEN; das Aussehen kommt aus Ressourcenpaketen, weitere macht der Projektinhaber. O-41 betrifft Werte, nicht Aussehen, und bleibt offen (siehe Eintrag).

### A-73 · Dokumentation neu geschrieben und Mod-Bridge-Dokumentation (O-61)
- **Neu geschrieben** (Ordner `doku/` in der Lieferung, Pfade wie in der Original-Doku): `plugin/README.md`, `doc/mechanics/strengh.md`, `doc/mechanics/combat.md`, `doc/crafting/rezepte.md`. **Neu:** `doc/mod-bridge.md`, `doc/resource-pack.md`. Nicht verändert: `weapon_unlock_system.md`, die Waffen-Dokumente, der Prompt.
- **Wichtig:** `combat.md` und `strengh.md` beschreiben jetzt das, was das Plugin tut, und sind damit **nicht mehr die ursprüngliche Vorgabe**: 30 Sekunden statt 15, kein Combat-Logging, der Kill eines Spielers mit 0 Strength gibt nichts, Abheben, Flasche als eigenes Item. Die Änderungen stehen im Text und in der Rubrik „Changes of 2026-11-25“ der `README.md`.
- **Mod-Bridge-Dokumentation:** Aus dem Code abgeleitet (`BridgeProtocol`, `BridgeHandler`, `BridgeSettings`, `RequestThrottle`, `ModBridgeModule`): Zweck, Einstellungen, Kanal `metrion:bridge`, vier Nachrichten mit Byte-Aufbau und Beispielen, zwölf Ergebniscodes, Ablauf, die Fälle ohne Antwort, was die Bridge nicht tut, Prüfliste und Pseudocode für die Mod. Sie ist in Deutsch geschrieben. Das Protokoll wurde noch nie mit einer Mod oder auf einem Server benutzt.
- **Nicht in der Mod-Bridge-Doku, weil der Code es nicht hergibt:** wie eine Mod auf einem bestimmten Loader eine Nutzlast auf `metrion:bridge` sendet (das ist Loader-Sache).

### A-74 · Prüfstand nach dem Nachtrag
- 310 Tests laufen, 299 bestehen; die 11 anderen sind die SQLite-Tests (9 alte, 2 neue Ledger-Fälle), die ohne Treiber nicht laufen. Alle Bukkit-freien Klassen kompilieren mit `-Xlint:all` ohne Warnung.
- Erneut abgeglichen: alle Config-Schlüssel werden gelesen, jedes Modul hat einen Config-Abschnitt und umgekehrt (`strength-progression` und `resource-pack` sind neu), Sprachdateien en und de haben je 240 identische Schlüssel, alle geprüften Rechte stehen in `plugin.yml`.
- Weiter gilt: nichts gegen die echte Paper-API gebaut, nichts auf einem Server gelaufen, Tests nur mit meinem JUnit-Ersatz.

