# Metrion 0.4 – Abschlussdokumentation (Phase 7, Stand 24.11.2026)

Dieses Dokument fasst zusammen, was gebaut ist, was geprüft wurde und was nicht. Es ist bewusst nüchtern: **Das Plugin ist noch nicht gegen die echte Paper-API gebaut und auf keinem Server gelaufen.** Alle Aussagen unten zu „getestet“ betreffen die Bukkit-freie Logik (Tests mit einem selbst geschriebenen JUnit-Ersatz, Java 21). Der Prompt (§14) macht einen erfolgreichen Build mit der Paper-API zur Bedingung für „fertig“; diese Bedingung ist **nicht erfüllt**.

## 1. Umfang

17 Module mit je eigenem Ein/Aus (`/metrion module …`, Zustand wird gespeichert): `strength-damage`, `strength-progression`, `unlock`, `ability`, `items`, neun Waffenmodule (`weapon-mace`, `-shield`, `-sword`, `-axe`, `-crossbow`, `-bow`, `-trident`, `-spear`, `-armor`), `mod-bridge`, `gui`, `combat`. Dazu Kern (Config, Sprachen en/de, SQLite, Strength-, Cooldown-, Modul-, Ability-, Temp-Item-Dienste), öffentliche Java-API (`MetrionApi` und Events) und die Befehle `/metrion` und `/strengh`. Befehle, Rechte und Bauanleitung: `README.md`. Alle Entscheidungen: `open-items.md`. Alle Änderungen mit Begründung: `audit-log.md`. Aufbau: `analyse.md`.

## 2. Combat (Phase 7)

Tag nach Spieler-gegen-Spieler-Schaden (30 s), beide Beteiligten, jeder Treffer setzt die Zeit zurück, mehrere Gegner möglich. Gesperrt während des Tags: Waffenwechsel und Teleports mit den Ursachen `COMMAND`, `PLUGIN`, `UNKNOWN` (einstellbar), Ausnahme Recht `metrion.combat.bypass` und der Positionstausch der Bow-Ultimate. **Kein Combat-Logging:** keine Strafe, kein Tod und keine Drops beim Ausloggen. Einstellungen: `modules.combat` in `config.yml`; Texte: `combat.*` in den Sprachdateien. Vier Randfälle sind mit Standard gelöst und offen für deine Durchsicht: O-52 bis O-55.

## 3. Abnahmekriterien (Prompt §14) und tatsächlicher Stand

Legende: **Logik getestet** = Unit-Test der Bukkit-freien Berechnung lief grün; die Anbindung an Paper (Events, Items, Scheduler) ist darin nicht enthalten. **Nur gelesen** = implementiert und durchgelesen, kein Test. **Nicht bestätigt** = braucht einen Server.

| Kriterium | Stand |
|---|---|
| Strength 0 bis +5, Start +2 | Logik getestet (`StrengthRulesTest`) |
| Tod −1, Kill +1, bei +5 Bottle statt Level | Logik getestet (`DeathProgressionTest`); Anbindung an `PlayerDeathEvent` nicht bestätigt |
| Strength-Schaden nach Rüstung und Verzauberung | Berechnung getestet (`StrengthDamageCalculatorTest`, `DamageScalingTest`); dass Paper die Werte im Event so liefert, nicht bestätigt |
| Mace-Smash 3 min, Passive 1,5 min | Logik getestet (`SmashCooldownsTest`, `MaceSettingsTest`) |
| Cooldowns über Tod und Neustart | Absolute Zeitstempel getestet (`CooldownTest`); Speicherung in SQLite: Tests vorhanden, **hier nicht gelaufen** (kein SQLite-Treiber) |
| Alle Waffenmechaniken | Teile als Logik getestet (`SwordLogicTest`, `WindowAndCounterTest`, `WeaponSettingsTest`, …); der Rest nur gelesen |
| Bow-Ultimate exakt drei Schussversuche | Nur die Einstellung (Standard 3) getestet; das Zählen steckt im `BowModule` und ist nur gelesen |
| Sword-Combo: Angriff ohne Spielertreffer = Fehlschlag | Logik getestet (`SwordLogicTest`) |
| Crossbow-Zähler nach der Ultimate zurückgesetzt | Zähler getestet (`WindowAndCounterTest`); das Zurücksetzen beim Ende der Ultimate nur gelesen |
| Temporäre Items, keine Duplikate oder Verluste | Serialisierung und Umwandlung getestet (`TempDuplicateTest`, `TempModificationTest`, `ArmorConversionTest`); Wiederherstellung bei Tod, Logout, Absturz, Moduldeaktivierung nicht bestätigt |
| Module sicher ein- und ausschaltbar | Abhängigkeiten, Reihenfolge und Fehlerpfade getestet (`ModuleGraphTest`, `ModuleManagerTest`); mit den echten Modulen im Betrieb nicht bestätigt |
| Java-API unabhängig von der Mod-Bridge | Getestet (`ApiParityTest`, `BridgeTest`); Bridge ist ein eigenes, optionales Modul |
| `/metrion` und `/strengh` | Nur gelesen |
| Combat-Logging nicht implementiert | Erfüllt: es gibt keinen Code dafür |
| Keine DB-Zugriffe im Main-Thread, keine unkontrollierten Scheduler, keine doppelten Listener oder Rezepte | Durch Bauweise vorgesehen (Spieler vor dem Beitritt laden, ein Modul-Kontext räumt Listener, Tasks und Rezepte beim Abschalten auf); nicht per Test bewiesen |
| Start ohne Fehler auf der Zielversion | **Nicht bestätigt** |
| Build mit der vorgesehenen Paper-API | **Nicht erfüllt / nicht ausgeführt** (kein Gradle, kein Netz, JDK 21 statt 25) |

## 4. Was Phase 7 geprüft hat

- Alle Bukkit-freien Klassen und Tests kompilieren mit `-Xlint:all` ohne Warnung. 310 Tests, 299 grün (Stand 25.11.2026); die 9 anderen sind die SQLite-Tests ohne Treiber.
- Konsistenz von Config, Sprachdateien, Rechten und Modulgraph gegen den Code (`audit-log.md` A-61).
- Die neuen Combat-Klassen gegen kleine Stubs auf Typfehler (`audit-log.md` A-63).
- Gefunden und behoben: B-1 (Status eines anderen Spielers zeigte „Deine Strength“), B-2 (verspätete Combat-Meldung; im eigenen Code, vor der Lieferung).

## 5. Was nicht automatisiert testbar war

Die Punkte der Phase-7-Liste, die einen Server brauchen: Modulaktivierung im Betrieb, Serverneustarts mit Daten, Tod und Respawn mit temporären Items, Spielerwechsel, GUI-Klicks, Mehrspieler-Szenarien, Paper-Events. Dafür liegen Prüflisten in `audit-log.md` (A-36, A-40, A-45 bis A-50, A-55, A-63). Bekannte Einzelfragen für den ersten Build: `Material#translationKey()` und `Component.translatable` (GUI-Namen), `Material.matchMaterial("DIAMOND_SPEAR")`, der Paper-Pin `26.3.build.252-stable`, Verhalten von Creative-Spielern und `UNKNOWN`-Teleports beim Combat-Tag, Doppelauslösung von `InventoryCreativeEvent`.

## 6. Nächste Schritte

1. Gradle-Wrapper erzeugen, `./gradlew build` und `test` mit echtem JUnit und JDK 25; Kompilierfehler gegen die echte Paper-API beheben.
2. Serverprobe der Phasen 4 bis 7 anhand der Prüflisten.
3. O-52 bis O-55 ansehen (alle mit Standard umgesetzt).

## 7. Nachtrag 25.11.2026

Drei Wünsche nach Phase 7, Einzelheiten in `open-items.md` (O-56 bis O-58) und `audit-log.md` (A-65 bis A-68):
(1) Ein Spieler mit 0 Strength gibt dem Killer nichts (ändert die dokumentierte Regel, abschaltbar). (2) `/strengh withdraw [Anzahl]` wandelt Strength in Strength Bottles um, ein Level pro Flasche. (3) Die Flasche hat ein eigenes Modell und eine selbst gezeichnete Textur über das Ressourcenpaket in `resourcepack/`. Nicht am Spiel geprüft: das Paketformat 97, der Paper-Aufruf `setItemModel` und alle Abläufe auf einem Server.

Strength Bottles sind seit dem 25.11.2026 stapelbar und gegen Duplikation geschützt (O-59, A-70): Flaschen einer Charge stapeln, die Datenbank zählt bis zur Chargengröße.

Weitere Nachträge vom selben Tag (`audit-log.md` A-70 bis A-74): Duplikationsschutz pro Charge (Datenbank-Migration 5), das Modul `resource-pack` sendet Ressourcenpakete beim Beitritt (standardmäßig aus), die Combat-Randfälle sind entschieden, und die Doku ist neu geschrieben (Ordner `doku/`: `strengh.md`, `combat.md`, `README.md`, `rezepte.md`, neu `mod-bridge.md` und `resource-pack.md`). Weiter nicht geprüft: kein Build mit Paper, kein Servertest, die Adventure-Aufrufe des Paket-Moduls aus dem Gedächtnis, der JDBC-Lauf der Datenbanktests.

