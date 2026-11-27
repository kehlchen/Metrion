# Metrion – Offene Entscheidungen

**Stand:** 25.11.2026 (Phase 7: Combat-Modul; danach auf Wunsch: Kill-Regel bei 0 Strength, `/strengh withdraw`, eigenes Flaschenmodell, stapelbare Flaschen mit Duplikationsschutz, Paket beim Beitritt senden, Doku neu geschrieben; O-52 bis O-55 und O-59 bis O-61 entschieden, O-41 offen) · Jeder Eintrag: Thema, aktuelle Situation, warum nötig, Optionen, Empfehlung, Status.
Status: `ENTSCHIEDEN` = geklärt · `ENTSCHIEDEN (Wert offen)` = geklärt bis auf einen genannten Wert · `OFFEN` = braucht deine Entscheidung. Quelle der Entscheidungen vom 20.11.2026: `open-items-entscheidungen.md`.
Quellenangaben verweisen auf `plugin/doc/…` und den Umsetzungs-Prompt (`Prompt §`). Kategorien und Abschnitte siehe `analyse.md`.

## Entscheidungen vom 18.11.2026

Diese Antworten gelten ab jetzt und sind unten in den jeweiligen Einträgen vermerkt:

1. `/strengh` zeigt die Strength an (O-14).
2. Combat-Tag ist unwichtig und wird eventuell später als eigenes, freischaltbares Modul behandelt: keine weiteren Fragen dazu, es gelten die Standardwerte der Empfehlungen (O-01, O-05). Das Modul `combat` wird zuletzt gebaut.
3. Der Strength-Bonus gilt für allen Schaden, den Spieler verursachen (O-02).
4. Ein Tod lässt Cooldowns weiterlaufen und setzt keinen zurück (O-12, K3).
5. „Crystal“ ist der Vanilla-End-Crystal (O-08).
6. Das Strength Item **ist** die Strength Bottle, kein zweiter Item-Typ (O-07).
7. `rules.md` wird ignoriert (O-10, O-11).
8. Bow-Passive: die dokumentierte Variante mit den Debuffs (O-20).
9. `gui-specification.md` darf optional als Vorlage genutzt werden (O-16).

Ohne Widerspruch gelten vorläufig: O-15 (Sprache/Paketname/Plugin-Log) und O-17 (Modulplan), damit Phase 1 beginnen kann. Noch unbeantwortet und erst ab Phase 2/3/4 nötig: O-03, O-04, O-06, O-13, O-19, O-21 und die waffenspezifischen Punkte.

## Entscheidungen vom 20.11.2026

Quelle: `open-items-entscheidungen.md` (O-08, O-09, O-12, O-13, O-15, O-17 bis O-25, O-30 bis O-38). Stand im Code (Phase 3):

- **Bereits so umgesetzt, nur der Status ändert sich:** O-12, O-13, O-15, O-18, O-22, O-23, O-24, O-25. Standardwerte, Schlüsselnamen und Verhalten stimmen mit der Entscheidung überein; geändert wurden nur Kommentare, Javadoc und diese Dokumentation (siehe `audit-log.md` A-25).
- **Noch kein Code, gilt für die jeweilige Phase:** O-08 und O-09 (Phase 4/5), O-19, O-20, O-21 und O-30 bis O-38 (Phase 4). O-17: Das Modul `combat` wird zuletzt gebaut.
- **Offen, blockiert nichts:** O-31 (Krit-Verdopplung vor oder nach der Rüstung, Klärung beim Axe-Bau), O-35 (technische Machbarkeit, den Item-Cooldown während der Mace-Ultimate aufzuheben und wiederherzustellen, Prüfung beim Mace-Bau), O-36 (Krit-Faktor 1,5 ist nur ein Vorschlag und nicht bestätigt).

## Stand nach Phase 3 (20.11.2026, Zustand beim Abschluss von Phase 3; die dort genannten Fragen sind inzwischen beantwortet, siehe oben)

Phase 3 ist umgesetzt (siehe `audit-log.md` A-17 bis A-24). Dafür galt:

- **O-13** war als Blocker markiert und noch unbeantwortet. Ich habe es nicht still entschieden: Die Regel ist eine **Einstellung** (`modules.ability.cooldown-on-interrupt.*`), der Standard ist meine Empfehlung. Ändern geht ohne Codeänderung. Bitte bestätigen oder korrigieren.
- **O-21** blockiert Phase 3 nicht, weil die Aktivierung nur den *gewählten* Waffen-Zustand prüft (Doku: Loadout-Zustand). Die Item-Bindung wäre eine fähigkeitsspezifische Bedingung und wird vor der ersten Waffe in Phase 4 gebraucht.
- **O-12:** Der Waffenwechsel-Reset (nur Cooldowns der neu gewählten Waffe) ist umgesetzt, weil die Doku ihn so beschreibt. Du hattest nur den Tod entschieden; bitte bestätigen.
- **Neu, weil die Doku es nicht festlegt:** O-22, O-23, O-24. Jeweils als Einstellung mit dem vorsichtigeren Standard umgesetzt.

## Übersicht

| ID | Thema | Blockiert | Status | Empfehlung (kurz) |
|---|---|---|---|---|
| O-01 | Combat-Tag-Dauer | – | ENTSCHIEDEN | niedrige Priorität, Default 30 s |
| O-02 | Schadensarten für den Strength-Bonus | – | ENTSCHIEDEN | Bonus auf allen Spielerschaden |
| O-03 | Bonus und Angriffs-Cooldown | Phase 2 | ENTSCHIEDEN | Nahkampf-Bonus × Angriffsstärke, Projektile voll |
| O-04 | Bonus bei Schild/Absorption/Resistance | Phase 2 | ENTSCHIEDEN | Block → Bonus entfällt; Resistance unreduziert; Absorption nimmt auf |
| O-05 | Combat-Tag: Auslöser, gesperrte Teleports | – | ENTSCHIEDEN | niedrige Priorität, Defaults der Empfehlung |
| O-06 | Crystal-PvP | Phase 2 | ENTSCHIEDEN | keine Sonderregel |
| O-07 | Strength Item vs. Strength Bottle | – | ENTSCHIEDEN | es ist dasselbe Item (Strength Bottle) |
| O-08 | Rezepte, „Crystal“ | Phase 5 | ENTSCHIEDEN | Crystal = End Crystal; Goldener-Apfel-Rezept ersetzt das Vanilla-Rezept |
| O-09 | Verzauberte goldene Äpfel | Phase 4 | ENTSCHIEDEN | kein Eingriff in verzauberte Äpfel; Armor-Ultimate nur für normale goldene Äpfel |
| O-10 | Zusätzliche Regeln aus `rules.md` | – | ENTSCHIEDEN | `rules.md` wird ignoriert |
| O-11 | „Echesting“/Enderchest-Regel | – | ENTSCHIEDEN | entfällt (`rules.md` ignoriert) |
| O-12 | Cooldown-Reset bei Tod/Waffenwechsel | Phase 3 | ENTSCHIEDEN | Tod setzt nichts zurück; Waffenwechsel setzt nur die Cooldowns der neuen Waffe zurück; `mace.smash` ausgenommen (umgesetzt) |
| O-13 | Cooldown bei vorzeitigem Ende | Phase 3 | ENTSCHIEDEN | Cooldown startet sofort bei Tod/Quit/Shutdown/Waffenwechsel/Strength-Verlust; Modul-Aus ohne Cooldown (umgesetzt) |
| O-14 | Zweck von `/strengh` | – | ENTSCHIEDEN | zeigt die Strength an |
| O-15 | Sprache, Paketname, Plugin-Log | Phase 1 | ENTSCHIEDEN | Sprache, Paketname, Plugin-Log wie vorgeschlagen (umgesetzt) |
| O-16 | GUI-Vorlage | – | ENTSCHIEDEN | `gui-specification.md` optional nutzbar |
| O-17 | Modulplan | Phase 1 | ENTSCHIEDEN | Modulplan übernommen; `combat` wird zuletzt gebaut |
| O-18 | Mod-Plattform/Protokoll | Phase 3 | ENTSCHIEDEN | Plugin-Messaging, loader-unabhängig; Protokoll v1 umgesetzt |
| O-19 | Tod mit temporären Items | Phase 4 | ENTSCHIEDEN | Originale landen in den normalen Todes-Drops |
| O-20 | Bow-Passive | Phase 4 | ENTSCHIEDEN | ein zufälliger Debuff je Treffer; Pool: Slowness I 2 s, Weakness I 3 s, Mining Fatigue I 2 s, Hunger I 3 s |
| O-21 | Welche Items zählen als Waffe | vor Phase 4 | ENTSCHIEDEN | jede Materialstufe der Item-Klasse, Haupthand; Rüstung getragen |
| O-22 | Zählt die erste Waffenwahl als Wechsel? | Phase 3 | ENTSCHIEDEN | erste Waffenwahl zählt nicht als Wechsel (umgesetzt) |
| O-23 | Waffe wählbar ohne freigeschaltete Fähigkeit? | Phase 3 | ENTSCHIEDEN | wählbar, sobald mindestens eine Fähigkeit freigeschaltet ist (umgesetzt) |
| O-24 | Welche Items zählen als Freischalt-Material? | Phase 3 | ENTSCHIEDEN | nur unveränderte Items, Haltbarkeitsschaden erlaubt, Inventar und Hotbar (umgesetzt) |
| O-25 | Befehle `/metrion weapon …` und `/metrion ultimate` | Phase 3 | ENTSCHIEDEN | Befehle bleiben auch nach der GUI bestehen |
| O-30 | Sword: Combo-Regeln, Zweitschwert | Phase 4 | ENTSCHIEDEN | siehe Eintrag und `open-items-entscheidungen.md` |
| O-31 | Axe: Stun, Krit-Zähler, „doppelter Schaden“ | Phase 4 | ENTSCHIEDEN (Wert offen) | Krit-Verdopplung vor oder nach der Rüstung wird beim Axe-Bau geklärt |
| O-32 | Shield: „spielerverursachter Schaden“, −25 % | Phase 4 | ENTSCHIEDEN | siehe Eintrag |
| O-33 | Crossbow: Zähler-Reset | Phase 4 | ENTSCHIEDEN | Reset nach Ende der Ultimate; Aktivierung ab 15 Treffern ohne Cooldown |
| O-34 | Bow-Ultimate: Versuche, Cooldown | Phase 4 | ENTSCHIEDEN | jeder Pfeil ein Versuch; Ultimate endet nach erstem Tausch; Cooldown startet immer |
| O-35 | Mace: Smash-Cooldown im Detail | Phase 4 | ENTSCHIEDEN (Prüfung offen) | Machbarkeit der Item-Cooldown-Aufhebung während der Ultimate wird beim Mace-Bau geprüft |
| O-36 | Trident: Werte, Blitz | Phase 4 | ENTSCHIEDEN (Wert offen) | Krit-Faktor 1,5 nur Vorschlag, nicht bestätigt |
| O-37 | Armor: Haltbarkeit, Ablegen | Phase 4 | ENTSCHIEDEN | siehe Eintrag |
| O-38 | Spear: Tempo, Lunge | Phase 4 | ENTSCHIEDEN | siehe Eintrag |
| O-40 | Mace-Ultimate: welche Mace bekommt Wind Burst | Phase 4 | ENTSCHIEDEN 21.11. | nur die Mace in der Haupthand (umgesetzt), höheres Level bleibt |
| O-41 | Waffen: Platzhalterwerte und Klarstellungen | Phase 4 | OFFEN (mit Standards umgesetzt) | siehe Eintrag, blockiert nichts |
| O-42 | Aussehen der Strength Bottle | Phase 5 | ENTSCHIEDEN am 25.11.2026 | Basis HONEY_BOTTLE; das Aussehen kommt aus Ressourcenpaketen (O-58); weitere Pakete macht der Projektinhaber selbst |
| O-43 | GUI: Befehl zum Öffnen und Navigationsweg | Phase 6 | ENTSCHIEDEN | `/metrion gui` öffnet die Waffenauswahl; Wege wie in der Vorlage |
| O-44 | GUI: Waffe auswählen (Klick-Belegung) | Phase 6 | ENTSCHIEDEN | Linksklick öffnet Detail, Auswählen per Button im Detail, Shift-Linksklick wählt direkt |
| O-45 | GUI: Slots ohne dokumentierte Funktion | Phase 6 | ENTSCHIEDEN | weglassen (Füllscheibe), nur Anzeigen mit echten Daten behalten |
| O-46 | GUI: Zustände einer Fähigkeit | Phase 6 | ENTSCHIEDEN | fünf Zustände, aus Spielerdaten abgeleitet |
| O-47 | GUI: Freischalt-Menü, Zutatenzahl | Phase 6 | ENTSCHIEDEN | Platz für 6 Zutaten, mehr ist ein Konfigurationsfehler |
| O-48 | GUI: Verhalten nach dem Freischalten | Phase 6 | ENTSCHIEDEN | im Menü bleiben, neu zeichnen, Erfolgston und Chat-Zeile |
| O-49 | GUI: Zustände, die die Vorlage nicht zeigt | Phase 6 | ENTSCHIEDEN | Vorschlag je Fall im Eintrag |
| O-50 | GUI: Namen und Beschreibungstexte der Fähigkeiten | Phase 6 | ENTSCHIEDEN | „<Waffe> Passive/Ultimate“, Texte aus den Mechanik-Dokumenten, Werte aus der Config |
| O-51 | GUI: Icons, Farben, Ablehnungs-Feedback | Phase 6 | ENTSCHIEDEN | siehe Eintrag |
| O-52 | Combat: zählt ein vom Schild vollständig geblockter Treffer | Phase 7 | ENTSCHIEDEN am 25.11.2026 | ja, zählt (`tag-blocked-hits: true`) |
| O-53 | Combat: beendet ein Tod den Combat-Tag | Phase 7 | ENTSCHIEDEN am 25.11.2026 | ja (`end-on-death: true`) |
| O-54 | Combat: Wortlaut „Do not log out“ ohne Strafe | Phase 7 | ENTSCHIEDEN am 25.11.2026 | Text entfernt |
| O-55 | Combat: Tag nach Logout und Wiederbeitritt | Phase 7 | ENTSCHIEDEN am 25.11.2026 | bleibt bis zum Ablauf (Zeitstempel), keine Strafe |
| O-56 | Kill eines Spielers mit 0 Strength | Nachtrag 25.11. | ENTSCHIEDEN (auf Wunsch) | Killer bekommt nichts; ändert die Doku-Regel, abschaltbar |
| O-57 | Strength abheben (`/strengh withdraw`) | Nachtrag 25.11. | ENTSCHIEDEN (auf Wunsch), Einzelheiten mit Standard | 1 Level = 1 Flasche, Flasche = bestehende Strength Bottle |
| O-58 | Eigenes Flaschenmodell mit Ressourcenpaket | Nachtrag 25.11. | ENTSCHIEDEN (auf Wunsch), Paketformat ungeprüft | Item-Modell `metrion:strength_bottle` |
| O-59 | Flaschen stapelbar mit Duplikationsschutz | Nachtrag 25.11. | ENTSCHIEDEN (auf Wunsch) | Chargen-Seriennummer: Flaschen einer Charge stapeln, die Datenbank zählt bis zur Chargengröße (`duplication-protection: true`) |
| O-60 | Ressourcenpaket beim Beitritt senden (Modul `resource-pack`) | Nachtrag 25.11. | ENTSCHIEDEN (auf Wunsch) | standardmäßig aus, braucht ein gehostetes Paket mit SHA-1 |
| O-61 | Dokumentation neu geschrieben, Mod-Bridge-Dokumentation | Nachtrag 25.11. | ERLEDIGT | `strengh.md`, `combat.md`, `README.md`, `rezepte.md` neu; `mod-bridge.md` und `resource-pack.md` neu |

---

## Phase 1–3 und übergreifend

### O-01 – Combat-Tag-Dauer
- **Entscheidung 18.11.2026:** Nicht wichtig, evtl. später eigenes Modul. Es gilt der Default 30 s (`combat.tag-seconds`), keine weiteren Fragen.
- **Aktuell:** README und `weapon_unlock_system §4`: 30 s nach spielerverursachtem Schaden. `combat.md §2/§9`: 15 s (dieses Dokument beschreibt zusätzlich Combat-Logging und ist dort überholt). Prompt-Frage 2.
- **Warum:** bestimmt, wie lange Waffenwechsel und Teleports gesperrt sind.
- **Optionen:** 30 s · 15 s · anderer Wert.
- **Empfehlung:** 30 s (zwei Mechanik-Dokumente), als `combat.tag-seconds` konfigurierbar.
- **Umgesetzt (Phase 7, 24.11.2026):** `modules.combat.tag-seconds`, Standard 30. Der Schlüssel liegt unter `modules.combat`, nicht unter `combat`.

### O-02 – Für welche Schadensarten gilt der Strength-Bonus?
- **Entscheidung 18.11.2026:** Der Strength-Bonus wird auf allen Schaden angewendet, den Spieler verursachen (Spieler und Mobs). Umsetzung: jede Schadensinstanz mit Spieler als Verursacher, je Schadenstyp in der Config abschaltbar, Standard alle an, Doppelanwendung per Guard verhindert. Die Randfälle aus O-03 und O-04 bleiben offen.
- **Aktuell:** früher festgelegt: Bonus gilt für jeden Schaden, den ein Spieler einem anderen Spieler oder einem Mob zufügt. Offen für: Projektile, Sweep (je Ziel?), Mace-Smash, Spear, Blitz der Trident-Ultimate, Dornen, Feuer/Gift, Explosionen (TNT, End Crystal), plugin-eigenen Fähigkeitsschaden. Prompt-Frage 6.
- **Warum:** legt die Schadenspipeline und ihre Ausnahmen fest; falsch gewählt → Doppelschaden oder Lücken.
- **Optionen:** A) Alle Schadensinstanzen mit Spieler als Verursacher, **außer** Dornen, Selbstschaden, Dauer-Effekte und Fähigkeitsschaden · B) nur direkte Treffer (Nahkampf, Projektile) · C) ausnahmslos alles inkl. Fähigkeitsschaden.
- **Empfehlung:** A, je Schadenstyp in der Config abschaltbar.

### O-03 – Bonus und Angriffs-Cooldown
- **Entscheidung 19.11.2026:** Option B (Nahkampf-Bonus × Angriffsstärke, Projektile voller Bonus). In der Config abschaltbar (`scale-melee-with-attack-strength`).
- **Aktuell:** Prompt 5.1: flacher Bonus nach der Rüstung; Angriffs-Cooldown wird nicht erwähnt. Ohne Skalierung bekäme auch ein fast nicht aufgeladener Hieb den vollen Bonus (Spam-Klick: Vanilla-Schaden klein, Bonus voll).
- **Warum:** Balance (Spam-Klick-Exploit).
- **Optionen:** A) voller Bonus immer · B) Nahkampf-Bonus × Angriffsstärke (0–1), Projektile voller Bonus · C) wie B, zusätzlich Bogen-Bonus × Zugkraft.
- **Empfehlung:** B. (A entspricht dem Prompt wörtlich; ich würde es nur auf deinen Wunsch so bauen.)

### O-04 – Bonus bei Schild, Absorption, Resistance
- **Entscheidung 19.11.2026:** wie Empfehlung: Block entfernt den Bonus, Resistance reduziert ihn nicht, Absorption nimmt ihn auf.
- **Aktuell:** Prompt 5.1 nennt Rüstung und Schutzverzauberungen; Schild-Block, Absorptionsherzen und den Resistance-Effekt nicht.
- **Optionen:** (a) Treffer **vollständig** vom Schild geblockt: Bonus entfällt / Bonus geht trotzdem durch. (b) Resistance-Effekt: Bonus unreduziert / reduziert. (c) Absorption: Bonus wird wie normaler Schaden von Absorptionsherzen aufgenommen / umgeht sie.
- **Empfehlung:** (a) Bonus entfällt bei vollständigem Block, (b) unreduziert (wörtliche Lesart: nur Rüstung/Verzauberung zählen nicht), (c) Absorption nimmt ihn auf.

### O-05 – Combat-Tag: Auslöser und gesperrte Teleports
- **Entscheidung 18.11.2026:** Nicht wichtig, evtl. später eigenes Modul. Es gelten die Defaults der Empfehlung, keine weiteren Fragen.
- **Aktuell:** `combat.md §4`: gesperrt sind Teleport-Befehle, Home/Spawn, Teleport-Anfragen, Plugin-Teleports; Admin-Bypass per Permission. Offen: Enderperlen, Chorusfrüchte, Portale. Außerdem fordert `combat.md §8` Persistenz über Neustarts, aber nur für die Combat-Logging-Strafe (ausgeschlossen). Auslöser laut Doku: Nahkampf- und Projektilschaden zwischen Spielern; offen: Fähigkeitsschaden (z. B. Blitz).
- **Optionen:** gesperrt = nur Befehle/Plugins · zusätzlich Enderperle/Chorus · zusätzlich Portale. Tag im Speicher oder persistent.
- **Empfehlung:** gesperrt: Teleports mit Ursache `COMMAND`, `PLUGIN`, `UNKNOWN` (ohne Metrions eigene Teleports und Admin-Bypass); erlaubt: Enderperle, Chorusfrucht, Portale. Auslöser: jeder Schaden, dessen Verursacher ein Spieler ist. Tag nur im Speicher.
- **Umgesetzt (Phase 7, 24.11.2026):** genau so. Gesperrte Ursachen stehen in `modules.combat.teleport.blocked-causes` (Standard `COMMAND, PLUGIN, UNKNOWN`), Admin-Bypass ist das Recht `metrion.combat.bypass`, der Positionstausch der Bow-Ultimate ist ausgenommen. Auslöser ist das Verursacher-Entity der Schadensquelle des Events (wie beim Strength-Schaden), also zählt bei einem Pfeil der Schütze.

### O-06 – Crystal-PvP
- **Entscheidung 19.11.2026:** Option A, keine Sonderregel.
- **Aktuell:** Die Projekt-Doku enthält **keine** Crystal-PvP-Regeln (Prompt-Frage 3). Unklar, ob Metrion sich darum kümmern soll.
- **Optionen:** A) keine Sonderregel: End-Crystal-Explosionen sind normaler Schaden mit Spieler als Verursacher (Bonus nach O-02, Kill über die Death Message) · B) Bonus ausschließen · C) Crystals durch Metrion einschränken (du beschreibst wie).
- **Empfehlung:** A.

### O-07 – Strength Item vs. Strength Bottle
- **Entscheidung 18.11.2026:** Das Strength Item ist die Strength Bottle. Es gibt nur **einen** Item-Typ; das Rezept aus `rezepte.md` stellt die Bottle her. Wirkung: +1 Strength beim Konsum, nicht bei +5 (DOKUMENTIERT).
- **Aktuell:** Bottle: +1 beim Konsum, droppt, wenn ein +5-Killer tötet (`strengh.md §4`). „Strength“-Item: nur ein Craft-Rezept (`rezepte.md`), **keine Wirkung beschrieben**; `rules.md` erwähnt „hergestellte Stärke“. Prompt-Frage 4.
- **Optionen:** A) gleiche Wirkung (+1, nicht bei +5), nur Herkunft verschieden · B) unterschiedliche Wirkung (du beschreibst sie).
- **Empfehlung:** A mit getrennten Item-Typen (PDC `strength_item`, `strength_bottle`). Optional später Seriennummern-Ledger gegen Duplikate (kein Muss).

### O-08 – Rezepte und „Crystal“
- **Entscheidung 20.11.2026:** Das Goldener-Apfel-Rezept **ersetzt** das Vanilla-Rezept; das Strength-Rezept mit dem End Crystal bleibt unberührt. Noch kein Code (Phase 5).
- **Entscheidung 18.11.2026:** „Crystal“ = Vanilla-End-Crystal (`END_CRYSTAL`). Offen bleibt nur, ob das Goldener-Apfel-Rezept das Vanilla-Rezept ersetzt oder ergänzt (ohne Antwort: Phase 5 fragt erneut, bis dahin nicht registriert).
- **Aktuell:** Rezept „Strength“ benötigt 4× **„Crystal“**, 2× Netherit-Barren, 2× Nether Star, 1× Verzauberter Goldener Apfel. Was „Crystal“ ist, steht nirgends. Zweites Rezept: Goldener Apfel (Plus-Muster, 4 Goldbarren); unklar, ob es das Vanilla-Rezept ersetzt oder ergänzt. Der Verzauberte Goldene Apfel ist in Vanilla nicht craftbar.
- **Optionen für „Crystal“:** Vanilla-End-Crystal · eigenes Metrion-Item (du nennst Name/Material) · Item eines anderen Plugins.
- **Empfehlung:** **nichts registrieren**, bis „Crystal“ und die Wirkung des Ergebnis-Items (O-07) festgelegt sind. Goldener Apfel: nur auf Anweisung (ersetzen oder ergänzen).

### O-09 – Verzauberte goldene Äpfel
- **Entscheidung 20.11.2026:** Metrion greift nicht in den Verzehr verzauberter Äpfel ein; die Armor-Ultimate (Absorption IV) gilt nur für normale goldene Äpfel. Noch kein Code (Phase 4).
- **Entscheidung 18.11.2026:** Wegen „`rules.md` ignorieren“ greift Metrion nicht in den Verzehr ein. Offen: gilt die Armor-Ultimate (Absorption IV) nur für normale goldene Äpfel oder auch für verzauberte?
- **Aktuell:** `rules.md` verbietet sie; das Strength-Rezept braucht einen als Zutat; die Armor-Ultimate spricht von „Golden Apples“ (Absorption IV). Prompt-Frage 5.
- **Optionen:** A) Metrion greift nicht ein (Serverregel) · B) Metrion verhindert den Verzehr, erlaubt die Zutat · C) nur Verzehr im Combat verhindern.
- **Empfehlung:** A. Armor-Ultimate gilt dann nur für **normale** goldene Äpfel (bitte bestätigen).

### O-10 – Zusätzliche Regeln aus `rules.md`
- **Entscheidung 18.11.2026:** `rules.md` wird ignoriert. Metrion setzt daraus nichts durch (auch nicht die Armor-Netherit-Ausnahme).
- **Aktuell:** Die Datei enthält vor allem Spielerregeln (Combat-Logging, Killfarm, AFK-Killen, Elytra im Kampf, Netherit-Rüstung außer bei der Rüstungs-Ability, Enchanted Maces, Totems, Enchanted Golden Apples, Fire Aspect/Flame …). Prompt-Frage 7.
- **Optionen:** Metrion setzt nichts davon technisch durch · nur die Armor-Ausnahme · einzelne weitere Punkte (du nennst sie).
- **Empfehlung:** nur die Armor-Ausnahme: Metrions konvertierte Netherit-Rüstung ist eindeutig markiert, damit ein Regelwerk-Plugin sie nicht verbietet. Rest bleibt Moderation bzw. andere Plugins. Combat-Logging ist laut Prompt ausgeschlossen.

### O-11 – „Echesting“-Regel
- **Entscheidung 18.11.2026:** Entfällt, da `rules.md` ignoriert wird.
- **Aktuell:** `rules.md`: „Keine Stärke über Echesting, sofern diese nicht bei +5 liegt (es sei denn, es handelt sich um hergestellte Stärke).“ Ich kann daraus **keine** technische Regel ableiten, ohne zu raten. Prompt-Frage 8.
- **Optionen:** A) keine Umsetzung, reine Serverregel · B) Strength-Items/Bottles dürfen nicht in Enderchests · C) etwas anderes (du erklärst es).
- **Empfehlung:** A, bis du erklärst, was gemeint ist.

### O-12 – Cooldown-Reset bei Tod und Waffenwechsel
- **Entscheidung 20.11.2026:** Bestätigt: Tod setzt keinen Cooldown zurück (für alle Fähigkeiten). Ein Waffenwechsel setzt nur die Cooldowns der neu gewählten Waffe zurück; `mace.smash` ist ausgenommen. Im Code unverändert (`CooldownResetPolicy`).
- **Entscheidung 18.11.2026:** Ein Tod setzt **keine** Cooldowns zurück (gilt für alle, nicht nur Mace-Smash). Der Waffenwechsel-Reset bleibt wie dokumentiert (nur Cooldowns der neu gewählten Waffe), `mace.smash` ausgenommen. Das ist eine Annahme, weil du nur den Tod erwähnt hast; bitte in Phase 3 bestätigen.
- **Aktuell:** Doku (`weapon_unlock_system §4`, README): Tod setzt Ability-Cooldowns zurück; Waffenwechsel setzt die Cooldowns der **neu gewählten** Waffe zurück. Prompt 0.3: `mace.smash` ist von beidem ausgenommen. Das Research-Dokument widerspricht (kein Reset), ist aber nicht maßgeblich. Prompt-Frage 1.
- **Optionen:** A) wie dokumentiert für alle außer `mace.smash` · B) wie A, zusätzlich `mace.ultimate` ausgenommen · C) Tod setzt nichts zurück.
- **Empfehlung:** A.

### O-13 – Cooldown bei vorzeitigem Ende einer Fähigkeit
- **Entscheidung 20.11.2026:** Empfehlung übernommen: `death`, `quit`, `shutdown`, `weapon-switch`, `strength-loss` = `true` (Fähigkeit endet sofort, Cooldown startet in diesem Moment); `module-disabled` = `false`. Normales Ende startet immer einen Cooldown, ein interner Fehler nie. Bekannte Lücke bleibt: Server-Absturz (O-19, Phase 4). Im Code unverändert, jede Regel bleibt eine Einstellung.
- **Aktuell:** Doku: „Cooldown beginnt nach dem Ende der Fähigkeit.“ Offen, wenn sie vorher endet. Prompt-Frage 10.
- **Fälle:** Tod · Logout · Server-Shutdown · Waffenwechsel · Strength fällt unter 3 · Modul wird deaktiviert.
- **Empfehlung (angepasst an die Tod-Entscheidung):** Tod, Logout, Shutdown, Waffenwechsel, Strength-Verlust → Fähigkeit endet sofort und der Cooldown startet **in diesem Moment** (kein Umgehen durch Abbruch, weil ein Tod nichts zurücksetzt). Modul deaktiviert → Fähigkeit endet, **kein** Cooldown.

### O-14 – Zweck von `/strengh`
- **Entscheidung 18.11.2026:** `/strengh` zeigt die Strength an (`/strengh [spieler]`); Hauptbefehl bleibt `/metrion`.
- **Aktuell:** Prompt nennt `/strengh` als „zusätzlichen Command“, ohne Zweck.
- **Optionen:** A) Alias von `/metrion` · B) Kurzbefehl, der Strength anzeigt (`/strengh [spieler]`) · C) Admin-Befehl.
- **Empfehlung:** B, `/metrion` bleibt Hauptbefehl mit Subbefehlen (Analyse §18).

### O-15 – Frühere Vorgaben bestätigen (Sprache, Paketname, Plugin-Log)
- **Entscheidung 20.11.2026:** Bestätigt wie beschrieben (Englisch und Deutsch, Standard Englisch; Server- und Spielersprache; `dev.kehlchen.metrion`; `latest.log` und `log-<datum>.tar.gz`). Im Code unverändert.
- **Aktuell (aus früheren Vorgaben, nicht im Prompt):** Sprachdateien Englisch und Deutsch, **Standard Englisch**; Server-Sprache einstellbar, jeder Spieler kann zusätzlich seine Sprache haben (Client-Sprache wird erkannt und lässt sich selbst ändern); Paketname `dev.kehlchen.metrion`; zusätzlich zum Entwicklungs-Auditlog soll das Plugin selbst ein Log im Stil normaler Logs im Plugin-Ordner schreiben (`latest.log`, ältere als `log-<datum>.tar.gz`). Prompt-Frage 9 fragt die Standardsprache erneut.
- **Empfehlung:** so übernehmen. Wenn etwas veraltet ist, bitte korrigieren.

### O-16 – GUI-Vorlage
- **Entscheidung 18.11.2026:** `gui-specification.md` ist optional nutzbar, nicht verbindlich. In Phase 6 wird sie als Ausgangspunkt verwendet und jede Abweichung/Lücke vorher mit dir geklärt.
- **Aktuell:** Prompt §7: GUI legst du selbst fest. Im Projekt liegt `gui-specification.md` (Stitch-Export, 4 Menüs) mit 23 eigenen offenen Punkten (`OPEN-01…23`).
- **Optionen:** A) diese Spezifikation ist die verbindliche Vorlage für Phase 6 · B) du lieferst ein anderes Design.
- **Empfehlung:** A; bis dahin nur GUI-Infrastruktur (Holder, Klickschutz, Aktualisierung), keine Menülayouts. Ihre OPEN-Punkte kläre ich in Phase 6 einzeln mit dir.

### O-17 – Modulplan
- **Entscheidung 20.11.2026:** Modulplan aus Analyse §7 übernommen (Core, `strength-damage`, `strength-progression`, `combat`, `unlock`, `ability`, 9 Waffen-Module, `items`, `gui`, `mod-bridge`). `combat` wird als letztes gebaut.
- **Aktuell:** Analyse §7 (Core + `strength-damage`, `strength-progression`, `combat`, `unlock`, `ability`, 9 Waffen-Module, `items`, `gui`, `mod-bridge`) mit Abhängigkeiten. Prompt-Frage 12.
- **Empfehlung:** übernehmen; Änderungen später bleiben möglich (Modul-IDs sind Teil der Config/DB).

### O-18 – Mod-Plattform und Protokoll
- **Entscheidung 20.11.2026:** Bestätigt: loader-unabhängiger Plugin-Messaging-Kanal; ohne Mod per `/metrion ultimate`. Protokoll v1 ist umgesetzt.
- **Aktuell:** Ein Hotkey-Client-Mod ist geplant (mehrere Loader gewünscht), aber noch nicht gebaut. Prompt-Frage 11.
- **Vorschlag:** loader-unabhängiger Plugin-Messaging-Kanal (Analyse §16); ohne Mod Aktivierung per `/metrion ultimate`. Keine Entscheidung nötig, bevor der Mod entsteht.

### O-19 – Tod mit aktiver temporärer Ausrüstung
- **Entscheidung 20.11.2026:** Option A: Die Originale landen wie bei jedem Tod in den normalen Drops (bzw. bleiben bei `keepInventory`); Metrion verhindert nur Verlust und Duplikate.
- **Aktuell:** Prompt 12.2: temporäre Ausrüstung wird entfernt, die ursprüngliche „nach dem Respawn wiederhergestellt“. Zwei Lesarten.
- **Optionen:** A) Originale landen wie bei jedem Tod in den normalen Drops (bzw. bleiben bei `keepInventory`); Metrion verhindert nur Verlust/Duplikate · B) Spieler erhält Originale beim Respawn zurück, auch wenn sie sonst gedroppt würden (zusätzlicher Itemschutz).
- **Empfehlung:** A (B wäre eine Gameplay-Änderung).

### O-20 – Bow-Passive
- **Entscheidung 20.11.2026:** Bei jedem erfolgreichen Pfeiltreffer wird genau ein zufälliger Debuff aus dem Pool angewendet: Slowness I (2 s), Weakness I (3 s), Mining Fatigue I (2 s), Hunger I (3 s). Pfeile durchdringen Schilde, Wiederholtreffer erneuern den Effekt, kein Gift/Wither/Damage-over-Time, nur Vanilla-Tränkeeffekte. Pro Eintrag konfigurierbar: Effekt, Stufe, Dauer, Aktivierung.
- **Entscheidung 18.11.2026:** Bow-Passive = die dokumentierte Variante (A0: zufälliger Debuff, Pfeile durchdringen Schilde). V1–V4 entfallen. **Offen bleibt die Debuff-Liste** (Effekte, Stufen, Dauern): sie ist nirgends dokumentiert, ich erfinde keine. Ich frage sie vor der Bow-Phase ab.
- **Aktuell:** `bow.md` beschreibt bereits eine Passive (zufälliger Debuff aus konfigurierbarer Liste, Pfeile durchdringen Schilde); Prompt 5.2 will Vorschläge. Vorschläge in Analyse §17. Prompt-Frage 17.
- **Optionen:** A0 (dokumentiert) · V1 Weitschuss · V2 Kopfschuss · V3 Pfeil-Rückgewinn · V4 Ruhige Hand (nicht empfohlen) · eigene Idee.
- **Bei A0 zusätzlich nötig:** Debuff-Liste mit Stufe und Dauer (nicht dokumentiert).
- **Empfehlung:** wenn A0 nicht gewollt: V2, sonst V1.

### O-21 – Welche Items zählen als „Waffe“?
- **Entscheidung 20.11.2026:** Option A: jede Materialstufe der Item-Klasse, in der Haupthand; Rüstung zählt, wenn sie getragen wird.
- **Aktuell:** Doku: „Waffe ausgewählt“ ist ein Loadout-Zustand; unklar, ob die Fähigkeit nur wirkt, wenn das passende Item benutzt wird, und welche Materialstufen zählen (Holz bis Netherit?).
- **Optionen:** A) jede Materialstufe der Item-Klasse, in der Haupthand (Rüstung: getragen) · B) nur Diamant/Netherit · C) keine Item-Bindung.
- **Empfehlung:** A.

### O-13 – Stand
- **Umgesetzt (jetzt entschieden, siehe O-13):** `modules.ability.cooldown-on-interrupt`: `death`, `quit`, `shutdown`, `weapon-switch`, `strength-loss` = `true`, `module-disabled` = `false`. Normales Ende (Dauer vorbei oder Fähigkeit endet selbst) startet immer den Cooldown (dokumentiert). Ein interner Fehler startet nie einen Cooldown.
- **Bekannte Lücke:** Bei einem Server-**Absturz** (nicht Shutdown) läuft kein Ende-Pfad; ein laufender Ultimate startet dann keinen Cooldown. Schließt sich mit dem Wiederherstellungs-Protokoll für temporäre Items in Phase 4 (O-19).

### O-22 – Zählt die erste Waffenwahl als Wechsel?
- **Entscheidung 20.11.2026:** Bestätigt: Die erste Wahl zählt nicht als Wechsel (`modules.unlock.weapon-switch.count-first-selection` = `false`).
- **Aktuell:** Doku: „maximal zwei erfolgreiche Wechsel in 10 Minuten“. Ein neuer Spieler hat keine Waffe; ob die erste Wahl ein „Wechsel“ ist, steht nirgends.
- **Optionen:** A) erste Wahl ist frei · B) erste Wahl zählt.
- **Umgesetzt:** A, Einstellung `modules.unlock.weapon-switch.count-first-selection` (Standard `false`).

### O-23 – Waffe wählbar ohne freigeschaltete Fähigkeit?
- **Entscheidung 20.11.2026:** Bestätigt: Eine Waffe ist wählbar, sobald mindestens eine ihrer Fähigkeiten freigeschaltet ist (`modules.unlock.select-without-unlock` = `false`).
- **Aktuell:** Doku: „Spieler können mehrere Waffen freischalten, aber nur eine ausgewählt haben.“ Es gibt keinen eigenen Freischalt-Schritt für die Waffe selbst, nur für Passive und Ultimate.
- **Optionen:** A) Waffe ist wählbar, sobald mindestens eine ihrer Fähigkeiten freigeschaltet ist · B) jede Waffe ist immer wählbar.
- **Umgesetzt:** A, Einstellung `modules.unlock.select-without-unlock` (Standard `false`).

### O-24 – Welche Items zählen als Freischalt-Material?
- **Entscheidung 20.11.2026:** Bestätigt: nur unveränderte Items (keine Verzauberung, kein Name, keine Lore, keine Plugin-Daten), Haltbarkeitsschaden erlaubt, Entnahme aus Inventar und Hotbar, nicht aus Rüstungs- oder Nebenhand-Slot (`modules.unlock.accept-modified-items` = `false`).
- **Aktuell:** Doku nennt nur Material und Menge (z. B. „1 Diamant-Brustplatte“). Ob verzauberte, umbenannte oder beschädigte Items zählen, ist offen.
- **Optionen:** A) nur unveränderte Items (keine Verzauberung, kein Name, keine Lore, keine Plugin-Daten; Haltbarkeitsschaden ist erlaubt) · B) jedes Item des Materials.
- **Umgesetzt:** A, Einstellung `modules.unlock.accept-modified-items` (Standard `false`). Genommen wird aus Inventar und Hotbar, nicht aus Rüstungs- oder Nebenhand-Slot.

### O-25 – Befehle als Zwischenlösung
- **Entscheidung 20.11.2026:** `/metrion weapon list|select <waffe>|unlock <waffe> <passive|ultimate>` und `/metrion ultimate` bleiben auch nach der GUI bestehen.
- **Umgesetzt:** `/metrion weapon list|select <waffe>|unlock <waffe> <passive|ultimate>` und `/metrion ultimate`. Die GUI (Phase 6) und der Client-Mod rufen dieselben Dienste auf; die Befehle können bleiben oder wieder entfallen.

---

## Phase 4 – waffenspezifisch (werden vor der jeweiligen Waffe einzeln abgefragt, wenn du nicht vorab zustimmst)

### O-30 – Sword
- **Entscheidung 20.11.2026:** Alle Empfehlungen übernommen: Combo zählt gegen beliebige Spieler; Reset bei Tod, Logout, Waffenwechsel und Verlust der Strength-Anforderung (Hotbar-Wechsel und erlittener Schaden setzen nicht zurück); ein Fehlschlag setzt auch die Ultimate-Combo zurück, das 30-s-Limit läuft ab dem ersten Treffer; „Ultimate bereit“ bleibt bis zur Nutzung bestehen (gespeichert), der Combo-Zähler nicht; das Zweitschwert in der Offhand ist rein optisch, ein Item in der Offhand wird gesichert und zurückgegeben.
- **Offen:** (a) Combo gegen **beliebige** Spieler oder denselben? Doku sagt nur „3 Treffer gegen Spieler“. (b) Weitere Reset-Ereignisse (Prompt-Frage 15). (c) Setzt ein Fehlschlag auch die **Ultimate**-Combo zurück? Doku nennt für sie nur das 30-s-Limit. (d) Bleibt „Ultimate bereit“ bis zur Nutzung bestehen? (e) Zweitschwert in der Offhand: Minecraft kennt keinen Offhand-Angriff, es ist also nur optisch; bei belegter Offhand blockieren oder Original sichern?
- **Empfehlung:** (a) beliebige Spieler · (b) Tod, Logout, Waffenwechsel, Verlust der Strength-Anforderung; **nicht** Hotbar-Wechsel oder erlittener Schaden · (c) ja, 30 s ab erstem Treffer · (d) ja, persistent; Combo-Zähler nicht · (e) rein optisch; belegte Offhand sicher sichern und danach zurückgeben.

### O-31 – Axe
- **Entscheidung 20.11.2026:** „Stun“ sperrt Bewegung, Sprung, Item-Nutzung und Angriff. Gezählt werden nur kritische Treffer gegen Spieler, insgesamt (nicht in Folge); Reset bei Auslösung, Tod und Logout. Bei Krit wird der kritische Schaden verdoppelt, der Strength-Bonus ist eingeschlossen. **Offen:** greift die Verdopplung vor oder nach der Rüstung? Klärung bei der Axe-Umsetzung.
- **Offen:** (a) Was ist „Stun“? (b) Zählung der 5 kritischen Treffer: nur Spieler? insgesamt oder in Folge? wann zurück? (c) „Doppelter Schaden“ bei Krit: Krit-Rohschaden ×2 (also 1,5 → 3,0 relativ zum Normalschaden) oder 2,0 statt 1,5?
- **Optionen (a):** Bewegung und Sprung gesperrt · zusätzlich Angriff/Item-Nutzung gesperrt · anderes.
- **Empfehlung:** (a) nur Bewegung/Sprung · (b) nur Treffer gegen Spieler, insgesamt, Reset bei Auslösung/Tod/Logout · (c) ×2 des Krit-Rohschadens; der flache Strength-Bonus wird nicht verdoppelt.

### O-32 – Shield
- **Entscheidung 20.11.2026:** Empfehlungen übernommen: „spielerverursachter Schaden“ ist jeder Schaden, dessen `causingEntity` ein Spieler ist (Nahkampf, Projektile, von Spielern verursachte Explosionen und Blitze, Fähigkeiten); Selbst- und Umweltschaden zählen nicht. Die −25 % wirken auf den Endschaden inklusive Strength-Bonus.
- **Offen:** (a) Was zählt als „spielerverursachter Schaden“ (Shield- und Armor-Ultimate)? (b) Wirkt −25 % der Passive auf den Rohschaden oder auf den Endschaden inkl. Strength-Bonus?
- **Empfehlung:** (a) jeder Schaden, dessen `causingEntity` ein Spieler ist (Nahkampf, Projektile, von Spielern verursachte Explosionen/Blitze, Fähigkeiten), nicht Selbstschaden, nicht Umwelt · (b) auf den Endschaden inkl. Bonus.

### O-33 – Crossbow-Trefferzähler
- **Entscheidung 20.11.2026:** Der Zähler wird nach Ende der Ultimate zurückgesetzt. Treffer während der Ultimate zählen nicht, während des Cooldowns schon (Fortschritt bleibt, gespeichert). Aktivierung braucht 15 Treffer und keinen laufenden Cooldown.
- **Aktuell:** `crossbow.md`: Reset **bei Aktivierung**; Prompt 5.5/14: Reset **nach Ende** der Ultimate (Konflikt K6).
- **Offen zusätzlich:** Zählen Treffer **während** der Ultimate und **während** des Cooldowns?
- **Empfehlung:** Prompt-Regel (Reset nach Ende); Treffer während der Ultimate zählen nicht, während des Cooldowns schon (Fortschritt bleibt, persistent). Aktivierung benötigt 15 Treffer **und** keinen Cooldown.

### O-34 – Bow-Ultimate im Detail
- **Entscheidung 20.11.2026:** Jeder abgeschossene Pfeil verbraucht einen Versuch, auch bei einem Fehlschuss. Nach einem erfolgreichen Tausch endet die Ultimate. **Der Cooldown startet immer**, auch wenn alle Versuche ohne Tausch verbraucht wurden (weicht von der früheren Empfehlung „nur nach ≥ 1 Tausch“ ab). „Nicht teleportierbar“: andere Welt oder Dimension, tot, Spectator, Teleport durch ein anderes Plugin abgebrochen, Spieler mit Passagieren oder Fahrzeug; Liste konfigurierbar. Ein Pfeiltreffer zählt nur für den ersten gültigen Spieler.
- **Offen:** (a) Verbraucht jeder abgeschossene Pfeil einen Versuch, auch bei Fehlschuss? (b) Endet die Ultimate nach einem erfolgreichen Tausch **nicht** vorzeitig (erst nach 3 Versuchen)? (c) Cooldown, wenn **kein** Tausch stattfand (`bow.md`: kein Cooldown bei nicht teleportierbarem Ziel)? (d) Was heißt „nicht teleportierbar“?
- **Optionen (c):** immer · nur nach ≥ 1 Tausch · nur nach ≥ 1 Schuss.
- **Empfehlung:** (a) ja · (b) ja · (c) nur nach ≥ 1 Tausch (entspricht `bow.md`) · (d) anderer Welt/Dimension, tot, Spectator, Teleport durch anderes Plugin abgebrochen, Spieler mit Passagieren/Fahrzeug; Liste konfigurierbar. Treffer eines Pfeils zählt nur für den ersten gültigen Spieler.

### O-35 – Mace-Smash-Cooldown im Detail
- **Umgesetzt am 21.11.2026 (Phase 4, Mace):** (a) ja, jeder Spieler mit Mace; (b) die Mace ist während des Cooldowns komplett gesperrt, der Angriff wird abgebrochen (deshalb ist keine Entschärfung eines Smash nötig); (c) die Ultimate pausiert den Cooldown, dessen gespeicherter Ablaufzeitpunkt bleibt bis zum Ende unverändert und startet danach mit der Restzeit vom Start; (d) die Länge wird beim Smash fixiert. **Prüfung offen:** Smash-Erkennung über `DamageType.MACE_SMASH` und `PrePlayerAttackEntityEvent` laufen nur auf dem Server (siehe `audit-log.md` A-29).
- **Entscheidung 20.11.2026:** Der 3-Minuten-Smash-Cooldown gilt für jeden Spieler mit Mace (unabhängig von Strength, Auswahl und Freischaltung) und wirkt wie bei einer Enderperle: Die Mace ist für die Dauer komplett nicht nutzbar, auch nicht für normale Treffer. Beim Start der Mace-Ultimate wird ein laufender Item-Cooldown aufgehoben und nach der Ultimate mit der Restzeit wiederhergestellt; während der Ultimate wird der Smash-Cooldown weder geprüft noch gestartet. Die Länge wird beim Start fixiert. **Zu prüfen:** technische Machbarkeit der Aufhebung und Wiederherstellung.
- **Offen:** (a) Gilt der 3-Minuten-Smash-Cooldown für **jeden** Spieler mit Mace (auch bei Strength 0, ohne Auswahl/Freischaltung; `strengh.md §5` sagt bei 0 Vanilla)? (b) Was passiert bei einem Smash während des Cooldowns? (c) Verhältnis zur Mace-Ultimate („kein Cooldown 30 s“). (d) Länge wird beim Start fixiert (Analyse §9): Passive danach verloren → kurzer Cooldown läuft weiter.
- **Optionen (b):** Treffer wird ein normaler Mace-Treffer ohne Smash-Bonus (Schaden gekappt) · Angriff komplett abgebrochen.
- **Empfehlung:** (a) ja, jeder (Cooldown ist unabhängig von Strength und Auswahl) · (b) normaler Treffer ohne Smash-Wirkung, falls auf dem Server machbar (ZU TESTEN), sonst Abbruch · (c) während der Ultimate wird der Smash-Cooldown nicht geprüft und nicht gestartet; ein vorher laufender bleibt unverändert · (d) bestätigen.

### O-36 – Trident
- **Entscheidung 20.11.2026:** Schaden und Angriffstempo wie ein Diamantschwert (genaue Werte gegen die API prüfen); Schild-Deaktivierung so lange wie bei einer Axt (Wert für die Spielversion prüfen); der Blitz der Ultimate ist nur ein Effekt mit gezieltem Schaden, ohne Wetterwechsel und Brände, und trifft nur gegnerische Spieler, nie den Schützen. Den Wert für den Extra-Krit-Schaden hast du mir überlassen. **Mein Vorschlag, noch nicht bestätigt:** Faktor 1,5 auf den Krit-Schaden inklusive Strength-Bonus, konfigurierbar.
- **Offen:** (a) „Schwertartig“: Schaden/Tempo wie welches Schwert? (b) Schild-Deaktivierung: wie lange? (c) Ultimate: echtes Gewitter (Wetter) oder nur Blitz am Ziel? „crit does extra damage“: wie viel? (d) Trifft der Blitz Verbündete, Mobs, den Schützen selbst?
- **Empfehlung:** (c) nur Blitz-**Effekt** plus gezielter Schaden, kein Wetterwechsel, keine Brände · (d) nur gegnerische Spieler, nie der Schütze. **Werte für (a), (b), Extra-Krit-Schaden musst du nennen** (nicht dokumentiert, ich erfinde keine).

### O-37 – Armor
- **Entscheidung 20.11.2026:** Empfehlungen übernommen: Haltbarkeit anteilig, auch beim Zurücktauschen (Maximalwerte gegen die API prüfen); Ablegen oder Tauschen ist erlaubt und liefert das Original zurück; bei gemischten Sets wird jedes getragene Diamantteil einzeln konvertiert; Verzauberungen, Trims, Namen und alle weiteren Itemdaten bleiben erhalten.
- **Offen:** (a) Haltbarkeit der konvertierten Teile: Diamant und Netherit haben unterschiedliche Maximalhaltbarkeit (genaue Werte beim Bau gegen die API prüfen). Absolut oder anteilig übertragen, und was geht beim Zurücktauschen zurück? (b) Darf der Spieler konvertierte Teile ablegen/tauschen (Prompt 12.2: Slots geschützt) oder sind sie gesperrt? (c) Gemischte Sets: jedes getragene Diamantteil einzeln? (d) Verzauberungen/Trims/Namen bleiben erhalten (Prompt 12.2).
- **Empfehlung:** (a) anteilig · (b) Ablegen/Tauschen erlaubt und liefert das Original zurück, damit die Passive keine Rüstung einsperrt · (c) jedes Teil einzeln · (d) ja, alle Itemdaten übernehmen.

### O-38 – Spear
- **Entscheidung 20.11.2026:** Empfehlungen übernommen: Angriffsgeschwindigkeit 1,6 (konfigurierbar); Lunge III per Geschwindigkeit simuliert, sofern die API es erlaubt (API-Prüfung vor Beginn); +1 Schaden auf den Rohschaden vor der Rüstung.
- **Offen:** (a) „Angriffsgeschwindigkeit wie Schwert-Stich“: Zielwert (Schwert = 1,6)? (b) Lunge III: echte Verzauberung (Vanilla-Wirkung) oder Simulation per Geschwindigkeit (Doku verlangt konfigurierbare Stärke/Reichweite)? (c) +1 Schaden: Rohschaden vor der Rüstung?
- **Empfehlung:** (a) 1,6, konfigurierbar · (b) Simulation, sofern die API es erlaubt (API-Prüfung vor Beginn, R13) · (c) ja, vor der Rüstung.

---

### O-40 – Mace-Ultimate: welche Mace bekommt Wind Burst II
- **Aktuell:** `mace.md`: „Der Spieler erhält Wind Burst II.“ Nicht festgelegt, auf welches Item sich das bezieht. Umgesetzt (Phase 4, Mace): Die Ultimate braucht eine Mace in der Haupthand (O-21) und verzaubert **genau diese** Mace mit Wind Burst II. Sie wird mit der Ultimate (jedem Ende-Grund) wieder zurückgesetzt. Eine Mace, die der Spieler erst während der Ultimate in die Hand nimmt, bekommt nichts. Hat die Mace schon Wind Burst III oder höher, bleibt es dabei (die Stufe wird nie gesenkt).
- **Warum:** Gameplay-Detail, das die Doku nicht festlegt; ich habe es nicht still entschieden, sondern mit dem engsten Verständnis umgesetzt (Stufe ist in `modules.weapon-mace.ultimate.wind-burst-level` einstellbar).
- **Optionen:** (a) nur die gehaltene Mace (umgesetzt) · (b) jede Mace im Inventar · (c) jede Mace, die der Spieler während der Ultimate hält · (d) Wind Burst II statt höherem Level erzwingen.
- **Empfehlung:** (a), (d) nicht.
- **Entscheidung 21.11.2026:** (a) bestätigt: Nur die Mace in der Haupthand bekommt Wind Burst II; ein höheres vorhandenes Level bleibt. Umgesetzt (A-28).

### O-41 – Waffen: Platzhalterwerte und Klarstellungen (Phase 4)
Alles ist mit dem jeweils genannten Standard umgesetzt und einstellbar. Bitte bestätigen oder die Werte nennen; nichts blockiert.
- **a) Shield-Item-Bindung:** Das Schild liegt normalerweise in der Nebenhand. Für die Shield-Ultimate genügt ein Schild in **einer** der beiden Hände (O-21 sagt „Haupthand“). Alternative: nur Haupthand.
- **b) Crossbow, Brenndauer:** „30 % Chance zu entzünden“ nennt keine Dauer. Standard 5 s (Flammenpfeil). Einstellung `modules.weapon-crossbow.passive.ignite-seconds`.
- **c) Spear, Lunge III:** Keine Werte dokumentiert. Platzhalter: Stärke 1,2, Reichweite 6 Blöcke, Mindestabstand 10 Ticks. Bitte auf dem Server abstimmen oder Werte nennen.
- **d) Armor-Ultimate:** Absorption-IV-Dauer 120 s (Vanilla-Wert, für die Version zu prüfen); Aktivierung braucht mindestens ein getragenes Rüstungsteil.
- **e) Axe, Krit-Verdopplung (Antwort auf die offene O-31-Frage):** Umgesetzt als Faktor 2 auf den Endschaden **nach** der Rüstung, Strength-Bonus eingeschlossen, nur für kritische Nahkampftreffer mit der Axt in der Haupthand. Alternative: Verdopplung vor der Rüstung (Bonus dann nicht eingeschlossen).
- **f) Trident, Werte (O-36):** Schaden 7,0, Tempo 1,6 und Schild-Deaktivierung 5 s stehen als Standard in der Config und werden nicht aus der API gelesen; der Krit-Faktor 1,5 ist weiterhin nur mein Vorschlag. Bitte bestätigen oder Werte nennen.
- **g) Sword, Fehlschlag:** Ein Angriff, der von anderen Plugins abgebrochen wird, zählt weder als Treffer noch als Fehlschlag. Ein Angriff auf einen Spieler ohne gültigen Treffer im selben Tick ist ein Fehlschlag (auch Treffer während der Unverwundbarkeitsphase des Ziels, ZU TESTEN).
- **Stand 25.11.2026:** Der Projektinhaber sagte zu „41, 42“, er mache dafür ein Ressourcenpaket. Das passt zu O-42 (Aussehen). O-41 betrifft Zahlenwerte und Klarstellungen der Waffen, kein Aussehen, und bleibt deshalb offen, bis du die Werte nennst oder bestätigst.

### O-42 – Aussehen der Strength Bottle
- **Aktuell:** Die Dokumentation beschreibt Funktion, Rezept und Drop, aber nicht das Aussehen. Umgesetzt (Phase 5): Basis-Item `HONEY_BOTTLE` (trinkbar, seine Vanilla-Wirkung wird immer abgebrochen), Name `<red>Strength Bottle`, zwei Lore-Zeilen; alles in `modules.items.bottle` einstellbar. Erkannt wird die Bottle nur am versteckten Marker (mit Chargen-Seriennummer als Duplikationsschutz, siehe O-59).
- **Warum:** Rein optisch, deshalb nicht blockierend; aber sichtbar für jeden Spieler.
- **Optionen:** (a) Honigflasche wie jetzt · (b) Trank mit eigener Farbe (`POTION`, ohne Effekte) · (c) ein anderes trinkbares Item oder ein Item mit Resource-Pack-Modell (du nennst Material und Modell).
- **Empfehlung:** (a) oder (b), je nach Geschmack; bitte Name und Lore in deiner Sprache festlegen.
- **Status:** ENTSCHIEDEN am 25.11.2026: Das Aussehen kommt aus Ressourcenpaketen. Das Paket zur Strength Bottle ist umgesetzt (O-58); weitere Pakete (O-41/O-42 betreffend) macht der Projektinhaber selbst. Das Plugin kann beliebig viele Pakete beim Beitritt senden (O-60).

### Phase 6 – Menüs (O-43 bis O-51)

Grundlage: `gui-specification.md` (Stitch-Entwurf, vier Bildschirme) als optionale Vorlage (O-16) und der Prompt-Grundsatz, dass Lücken vor dem Bau mit dir geklärt werden. Die **Infrastruktur** (Klickschutz, Navigation, Rendern, Aktualisierung, Abschalten) ist umgesetzt und hängt von keiner dieser Antworten ab (`audit-log.md` A-45 bis A-50). Die **Menüs** sind nach deinen Antworten gebaut (`audit-log.md` A-51 bis A-56). Aus der Vorlage entfallen als Frage, weil sie schon entschieden sind: OPEN-06 (es gibt nur die Strength Bottle, O-07), OPEN-16 (Sprache über Message-Dateien, O-15), OPEN-22 (Versionsbanner entfallen). Für OPEN-01, 03, 04, 05, 07, 12, 13, 19 gilt der Grundsatz der Vorlage selbst: Es werden nur Werte gezeigt, die das Plugin wirklich hat (Strength-Anforderung, Materialien, Dauer, Cooldown und Wechsel-Limit aus der Config bzw. den Diensten); Begriffe ohne Mechanik (Guild, Redis, Kills, Regelwerk-Baum, Plugin-Konfiguration) erscheinen nirgends. Gilt das für dich so, genügt ein „ja“ für diesen ganzen Absatz.

### O-43 – Befehl zum Öffnen und Navigationsweg (Vorlage OPEN-14, OPEN-18)
- **Aktuell:** Es gibt noch keinen Befehl für die Menüs. Die Vorlage zeigt vier Bildschirme: Waffenauswahl, Waffen-Detail, Freischalten, Wechsel-Limit.
- **Warum:** Ohne Öffnungsweg und Wegeplan lässt sich kein Menü bauen.
- **Optionen:** (a) `/metrion gui` öffnet die Waffenauswahl (Recht `metrion.use`); zusätzlich bleiben alle bisherigen Befehle (O-25) · (b) zusätzlich `/strengh` ohne Spielernamen öffnet das Menü (ändert O-14, bisher nur Anzeige) · (c) anderer Befehl, den du nennst.
- **Wege (Vorschlag, wie in der Vorlage):** Waffenauswahl → Waffen-Detail (Klick auf eine Waffe) → Freischalten (Klick auf eine gesperrte Fähigkeit) → zurück per Pfeil oben links; Wechsel-Limit aus der Waffenauswahl und aus dem Detail erreichbar. Zurück-Pfeil führt immer zum vorherigen Menü; wo es keins gibt, schließt er.
- **Empfehlung:** (a), Wege wie oben.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-44 – Waffe auswählen: welche Klicks was bewirken (Vorlage OPEN-11, OPEN-12)
- **Aktuell:** Die Vorlage sagt nicht, wo man die Waffe tatsächlich auswählt; ein „Ablegen/Sperren“-Knopf (Slot 49 im Detail) hat keine dokumentierte Mechanik.
- **Optionen:** (a) Linksklick in der Auswahl öffnet das Detail, dort ein Knopf „Waffe auswählen“ an Stelle des Knopfes „Ablegen/Sperren“; Shift-Linksklick in der Auswahl wählt direkt · (b) Linksklick wählt direkt, Rechtsklick öffnet das Detail · (c) nur über das Detail.
- **Empfehlung:** (a). Rechtsklick und alle anderen Klickarten tun nichts. Auswählen läuft über denselben Dienst wie `/metrion weapon select` (Wechsel-Limit, Cooldown-Regeln O-12/O-13 gelten unverändert). „Ablegen/Sperren“ entfällt.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-45 – Slots ohne dokumentierte Funktion (Vorlage OPEN-10, OPEN-15)
- **Aktuell:** Die Vorlage hat dekorative oder unklare Elemente (Waffenauswahl 4, 24, 31, 33, 38, 42, 49; Wechsel-Limit 8, 29, 39 bis 41, 48; „Plugin Guide“, „Plugin Configuration“, Auto-Equip, Chest-Lock-Status).
- **Warum:** Ein Slot, der wie ein Knopf aussieht und nichts tut, ist ein Fehler; einer, der etwas Unbelegtes verspricht, ist erfunden.
- **Empfehlung:** Alles ohne Mechanik entfällt (Füllscheibe ohne Tooltip): Auto-Equip, Chest-Lock, Plugin Configuration, Tier-/Versionsbanner, „Guide“-Knopf. Behalten werden nur reine Anzeigen mit echten Daten: Strength des Spielers (statt Heart Crystal), verbleibende Wechsel und Zeit bis zum nächsten Wechsel, ausgewählte Waffe.
- **Optionen:** Du nennst pro Slot, was er sonst tun soll (nur mit vorhandener Mechanik).
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-46 – Zustände einer Fähigkeit (Vorlage OPEN-20)
- **Aktuell:** Die Vorlage zeigt „LOCKED, UNLOCKABLE, UNLOCKED, INSUFFICIENT, ACTIVE“ ohne Definition.
- **Vorschlag (abgeleitet aus den Daten, keine neue Regel):** `ACTIVE` = freigeschaltet, Waffe ausgewählt, Strength reicht · `INSUFFICIENT` = freigeschaltet, aber Strength reicht nicht (Waffe ausgewählt oder nicht) · `UNLOCKED` = freigeschaltet, Waffe nicht ausgewählt, Strength reicht · `UNLOCKABLE` = nicht freigeschaltet, alle Materialien im Inventar · `LOCKED` = nicht freigeschaltet, Materialien fehlen. Reihenfolge der Prüfung von oben nach unten.
- **Empfehlung:** wie vorgeschlagen; die Zustände steuern Farbe, Text und ob ein Klick etwas auslöst (nur `UNLOCKABLE` öffnet das Freischalt-Menü mit Knopf, die anderen zeigen nur).
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-47 – Freischalt-Menü: wie viele Zutaten (Vorlage Bildschirm 3)
- **Aktuell:** Die Vorlage hat Platz für 6 Zutaten (zwei Reihen mit je drei Plätzen). Die Config erlaubt beliebig viele Materialien je Rezept; die Standardrezepte haben zwei.
- **Optionen:** (a) mehr als 6 Zutaten sind ein Konfigurationsfehler beim Start (strenge Prüfung wie bisher) · (b) die ersten 6 als Items, der Rest als Textzeilen · (c) Menü wächst nicht, du nennst ein anderes Maximum.
- **Empfehlung:** (a). Mengen über 64 zeigt das Item mit 64 und der genaue Wert steht im Text.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-48 – Verhalten nach dem Freischalten (Vorlage OPEN-23)
- **Optionen:** (a) im Menü bleiben, neu zeichnen, Erfolgston, Chat-Zeile wie beim Befehl · (b) zurück zum Detail · (c) Menü schließen.
- **Empfehlung:** (a). Bei Fehlern (Material fehlt, Strength-Anforderung, Datenbankfehler) bleibt das Menü offen, Ablehnungston und dieselbe Chat-Meldung wie beim Befehl.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-49 – Zustände, die die Vorlage nicht zeigt (Vorlage OPEN-21)
- **Aktuell:** Die Vorlage zeigt das Wechsel-Limit nur im erreichten Zustand (rot, „Cooldown“). Offen sind: Limit noch nicht erreicht, keine Waffe ausgewählt, kein Combat-Tag (Modul kommt zuletzt).
- **Vorschlag:** Limit nicht erreicht → gleiche Anordnung, aber freie Wechsel grün und Zeile „n von 2 Wechseln verwendet“; keine Waffe ausgewählt → „keine“ statt Waffenname; Combat-Zeile erscheint erst, wenn das Combat-Modul existiert.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).
- **Umgesetzt (Phase 7, 24.11.2026):** Das Info-Item von Menü 4 zeigt eine Combat-Zeile, solange das Modul `combat` an ist (aktiv mit Restzeit oder „keiner“). Ist der Spieler im Kampf, zeigt das „Nächster Wechsel“-Feld eine Sperre mit Restzeit statt „Wechsel verfügbar“, weil die Auswahl in dem Moment abgelehnt würde. Bei ausgeschaltetem Modul gibt es keine Zeile.

### O-50 – Namen und Beschreibungstexte der Fähigkeiten (Vorlage OPEN-02, OPEN-09)
- **Aktuell:** Die Mechanik-Dokumente benennen nur „Passive“ und „Ultimate“ je Waffe; die Namen der Vorlage („Razor Combo“ o. Ä.) kommen aus dem Entwurf, nicht aus der Doku.
- **Vorschlag:** Name „<Waffe> Passive“ bzw. „<Waffe> Ultimate“; Beschreibung ist eine kurze, sachlich formulierte Fassung des Dokument-Textes; alle Werte (Strength, Dauer, Cooldown, Materialien) kommen aus Config und Diensten. Alle Texte stehen in `de.yml` und `en.yml` und sind dort änderbar.
- **Optionen:** Du nennst eigene Fähigkeitsnamen (dann trage ich sie ein).
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

### O-51 – Icons, Farben, Ablehnungs-Feedback (Vorlage OPEN-09, OPEN-10, OPEN-17)
- **Icons:** je Waffe das Vanilla-Item der Waffe (Speer: Diamantspeer, per Name aufgelöst; fehlt es in der Version, ein Konfigurationsfehler beim Start statt eines stillen Ersatzes); Rüstung als einzelnes Teil statt 4er-Stapel. Titel ohne Sonderzeichen-Symbole.
- **Farben:** Die Vorlage nennt Rangfarben ohne dokumentierte Ränge; Vorschlag: alle Waffennamen in einer Farbe (Gold), Zustandsfarben nur für Zustände (O-46).
- **Feedback:** Ablehnung = Ton `entity.villager.no` plus die vorhandene Chat-Meldung; Erfolg = Ton `entity.experience_orb.pickup`; Klick = `ui.button.click`. Alle drei Töne, Lautstärke und die Klick-Sperre (150 ms) sind in `modules.gui` einstellbar und sind schon so voreingestellt.
- **Status:** ENTSCHIEDEN am 23.11.2026 (wie empfohlen).

## Bereits beantwortet (nicht erneut gefragt)

| Prompt-Frage | Antwort | Quelle |
|---|---|---|
| 13 Tod durch Lava/Fall/Void nach Spieler-Treffer | Zuordnung über die Death Message | Prompt 0.4 (technische Details: Analyse §12, ZU TESTEN) |
| 14 Verlust/Duplikate temporärer Items | Konzept in Analyse §10 (Einzige offene Lesart: O-19) | Prompt 4.4, 12.2 |
| 16 Temporäre Rüstung bei Neustart | Fähigkeit endet sicher, Originale zurück, Zeitstempel unberührt | Prompt 12.2 |
| 6 (Teil) Schaden an Mobs | Bonus gilt auch gegen Mobs | frühere Vorgabe |
| Schadensformel | flach +1 pro Level, nach Rüstung/Verzauberung | Prompt 5.1 |
| Strength-Verlust bei jedem Tod | ja, keine Ausnahme | Prompt 0.4 |
| Combat-Logging | nicht implementieren | Prompt 0.4, 5.4 |

### Phase 7 – Combat-Modul (O-52 bis O-55)

Grundlage: `combat.md` (Tag, Teleport-Sperre, Meldungen), die Entscheidungen O-01 und O-05 und der Prompt-Grundsatz „Combat-Logging wird nicht implementiert“. Alles, was die Doku festlegt, ist umgesetzt; die vier Punkte unten sind Randfälle, die weder die Doku noch deine Antworten regeln. Jeder ist als Einstellung in `modules.combat` umgesetzt, nichts davon blockiert etwas. Ein „ja“ je Punkt (oder ein anderer Wert) genügt.

### O-52 – Zählt ein vom Schild vollständig geblockter Treffer?
- **Aktuell:** `combat.md` sagt „Schaden“ zwischen Spielern. Ein vollständig geblockter Treffer löst das Schadens-Event mit Endschaden 0 aus. Umgesetzt: er zählt (`modules.combat.tag-blocked-hits: true`). Treffer, die ein Plugin oder Metrion selbst abbricht (z. B. die Unverwundbarkeit der Shield-Ultimate), zählen nie, weil das Event dann abgebrochen ist.
- **Warum:** Ohne die Regel könnte ein Spieler den Kampf durch Blocken „beenden“ und sofort die Waffe wechseln oder sich teleportieren, während der Angreifer weiter angreift.
- **Optionen:** (a) zählt · (b) zählt nicht (`false`).
- **Empfehlung:** (a).
- **Status:** ENTSCHIEDEN am 25.11.2026 (Empfehlung, auf „mach so wie am besten“).

### O-53 – Beendet ein Tod den Combat-Tag?
- **Aktuell:** Die Doku nennt nur das Ablaufen der Zeit. Umgesetzt (`modules.combat.end-on-death: true`): Stirbt ein Spieler, endet sein Tag sofort und er wird aus den Gegnern der anderen entfernt; wer danach keinen Gegner mehr hat, ist ebenfalls nicht mehr im Kampf und bekommt die Meldung „nicht mehr im Kampf“.
- **Warum:** Sonst wäre der Gestorbene nach dem Respawn noch bis zu 30 s gesperrt, und der Töter wegen eines toten Gegners.
- **Optionen:** (a) Tod beendet den Tag · (b) nur die Zeit beendet ihn (`false`).
- **Empfehlung:** (a).
- **Status:** ENTSCHIEDEN am 25.11.2026 (Empfehlung, auf „mach so wie am besten“).

### O-54 – Wortlaut der Meldung beim Eintritt in den Kampf
- **Aktuell:** `combat.md §5` gibt den Text „You are now in combat! Do not log out.“ vor, er ist als Standard in `en.yml` und sinngemäß in `de.yml` eingetragen. Combat-Logging gibt es aber nicht: Ausloggen hat keine Folgen. Der Text droht also etwas an, das nicht passiert.
- **Optionen:** (a) Text der Doku lassen · (b) ohne den Zusatz („You are now in combat!“) · (c) eigener Text. Beides ist in `combat.enter` der Sprachdateien änderbar; die Meldungen lassen sich mit `modules.combat.notify.enter` und `notify.leave` abschalten.
- **Empfehlung:** (b), damit der Text nicht etwas Falsches verspricht.
- **Status:** ENTSCHIEDEN am 25.11.2026: der Text kann weg. `combat.enter` heißt jetzt „You are now in combat!“ beziehungsweise „Du bist jetzt im Kampf!“.

### O-55 – Combat-Tag nach Logout und Wiederbeitritt
- **Aktuell:** Es gibt keine Behandlung des Ausloggens (Prompt 5.4). Der Tag besteht nur aus Zeitstempeln im Speicher. Loggt ein Spieler aus und innerhalb der Zeit wieder ein, ist er also noch im Kampf, bis die Zeit abläuft. Nach einem Serverneustart ist niemand mehr im Kampf, der Tag wird nicht gespeichert (O-05).
- **Warum:** Ohne Strafe ist das die einfachste Lösung ohne eigene Logout-Regel. Die Alternative würde ein Ausloggen mit einem Vorteil (Tag weg) belohnen.
- **Optionen:** (a) Tag bleibt bis zum Ablauf · (b) Tag endet beim Ausloggen.
- **Empfehlung:** (a).
- **Status:** ENTSCHIEDEN am 25.11.2026 (Empfehlung, auf „mach so wie am besten“).

### Nachtrag 25.11.2026 – drei Wünsche nach Phase 7 (O-56 bis O-58)

### O-56 – Ein Spieler mit 0 Strength kann keine Strength „weggeben“
- **Wunsch (Wortlaut sinngemäß):** Hat ein anderer Spieler 0 Strength, soll er in keiner Weise Strength weitergeben können.
- **So verstanden und umgesetzt:** (1) Stirbt ein Spieler mit 0 Strength, bekommt sein Killer **nichts**: kein Level und, auch bei +5, keine Strength Bottle. Der Killer bekommt eine Meldung, warum. (2) Wer 0 Strength hat, kann nichts abheben (siehe O-57). Die Einstellung heißt `modules.strength-progression.kill-needs-victim-strength` (Standard `true`).
- **Wichtig:** Das **ändert die dokumentierte Regel** („jeder zuordenbare Kill gibt ein Level“, Prompt §14, `rules.md`). Mit `false` gilt die alte Regel wieder. Die Doku selbst habe ich nicht umgeschrieben, nur diesen Eintrag und die Config-Kommentare.
- **Falls du etwas anderes gemeint hast** (zum Beispiel einen weiteren Weg, auf dem man Strength weitergeben kann): bitte sagen, welchen. Ich kenne außer Kill-Belohnung und Flaschen keinen.
- **Status:** ENTSCHIEDEN am 25.11.2026 (auf Wunsch).

### O-57 – Strength abheben und als Item bekommen
- **Wunsch:** Man soll Strength „withdrawen“ können und dafür ein Item bekommen.
- **Umgesetzt:** `/strengh withdraw [Anzahl]` und `/metrion withdraw [Anzahl]` (Recht `metrion.withdraw`, Standard an). Pro abgehobenem Level entsteht eine **Strength Bottle** (das bestehende Item; Trinken gibt dem Trinkenden ein Level). Man kann bis auf 0 abheben; bei 0 gibt es nichts. Die Flaschen stapeln (O-59); ist im Inventar nicht genug Platz, passiert nichts und es wird gesagt, für wie viele Flaschen noch Platz ist. Es geht nur bei laufendem Modul `items`.
- **Damit sind Flaschen eine Art Strength-Überweisung:** Wer ein Level abhebt und die Flasche weitergibt, überträgt es. Genau deshalb kann ein Spieler mit 0 Strength nichts weitergeben.
- **Entscheidungen von mir (Standard):** ein Level pro Flasche; keine Abkühlzeit, keine Kosten, keine Sperre im Kampf; Anzahl bis 64 beim Befehl, begrenzt durch die eigene Strength und die freien Plätze. Wenn dir eine davon nicht passt, sag es.
- **Status:** ENTSCHIEDEN am 25.11.2026 (auf Wunsch), Einzelheiten mit Standard.

### O-58 – Eigenes Aussehen der Flasche (Ressourcenpaket)
- **Wunsch:** Das Item soll komplett custom sein, mit eigenen Texturen über ein Ressourcenpaket.
- **Umgesetzt:** Die Flasche trägt das Item-Modell `metrion:strength_bottle` (`modules.items.bottle.item-model`). Das Ressourcenpaket (Ordner `resourcepack/`, fertiges Zip `metrion-resourcepack.zip`) liefert Modell und eine selbst gezeichnete 16x16-Textur (roter Zauberkolben mit Korken und Goldring, der Quelltext der Zeichnung steht in `tools/generate_bottle_texture.py`). Das Material bleibt `HONEY_BOTTLE`, weil es das Trinken bestimmt; Name und Beschreibung sind weiter in der Config änderbar.
- **Wichtig:** (1) Spieler **ohne** das Paket sehen statt der Flasche einen „Fehlendes Modell“-Würfel. Empfehlung: `require-resource-pack=true` in der `server.properties`, oder `item-model: ""` für das normale Honigflaschen-Aussehen. (2) Das Paket muss irgendwo per HTTPS erreichbar sein; das Plugin verteilt es nicht selbst. Soll es das (Paket beim Beitritt senden)? Das habe ich nicht gebaut, weil du es nicht verlangt hast. (3) Das Paketformat 97 für 26.3 stammt aus zwei Community-Quellen und ist **nicht am Spiel geprüft**. (4) `ItemMeta#setItemModel` ist nicht gegen die echte Paper-API kompiliert.
- **Status:** ENTSCHIEDEN am 25.11.2026 (auf Wunsch); Paketformat und Paper-Aufruf ZU TESTEN.

### O-59 – Strength Bottles sind stapelbar, mit Schutz vor Duplikation
- **Wunsch:** Die Flaschen sollen stapelbar sein (25.11.2026), und danach: der Duplikationsschutz soll eingebaut werden (gleicher Tag).
- **Verlauf:** Zuerst habe ich die Seriennummer pro Flasche abgeschaltet (dann stapeln alle Flaschen, aber eine kopierte Flasche gibt Strength). Auf deinen Wunsch nach Schutz habe ich beides verbunden: **eine Seriennummer pro Charge.**
- **Umgesetzt:** Alles, was in einem Zug ausgegeben wird (ein Abheben, ein `give`, ein Craft, ein Kill-Drop), ist eine Charge mit einer Seriennummer und der Chargengröße (steht auf dem Item). Flaschen einer Charge sind identisch und stapeln. Die Datenbank zählt, wie viele Flaschen einer Seriennummer getrunken wurden, und verweigert mehr als die Chargengröße (eine atomare SQL-Anweisung; das SQL ist gegen echtes SQLite geprüft, siehe `audit-log.md` A-70). Eine kopierte Flasche gibt deshalb nicht mehr Strength als ausgegeben wurde; die überzählige wird beim Trinken zerstört und im Log vermerkt.
- **Folgen, die du kennen musst:** (1) Flaschen aus verschiedenen Chargen stapeln nicht miteinander; wer dreimal einzeln abhebt, hat drei Stapel. `/strengh withdraw 3` ergibt dagegen einen Stapel. (2) Shift-Klick-Craften der Flasche bleibt gesperrt, weil es eine Seriennummer auf mehrere Flaschen kopieren würde. (3) Ein Spieler, der ein Stapel von einer Charge teilt, ändert nichts: die Zählung hängt an der Seriennummer, nicht am Stapel.
- **Schalter:** `modules.items.bottle.duplication-protection` (Standard `true`). Mit `false` sind alle Flaschen identisch und stapeln untereinander, aber es gibt keinen Schutz.
- **Datenbank:** Migration 5 fügt der Tabelle `bottle_redemptions` die Spalte `redeem_count` hinzu; bestehende Zeilen zählen als eine Einlösung.
- **Alte Flaschen:** Flaschen ohne Chargengröße (aus der ersten Fassung mit Einzel-Seriennummer) gelten als Charge der Größe 1.
- **Status:** ENTSCHIEDEN am 25.11.2026 (auf Wunsch).

### O-60 – Ressourcenpaket beim Beitritt senden
- **Wunsch:** Das Paket soll beim Beitritt gesendet werden.
- **Umgesetzt:** Modul `resource-pack` (`modules.resource-pack`): sendet eine Liste von Paketen (Adresse und SHA-1) in einer Anfrage an jeden, der beitritt, nach `send-delay-ticks` (Standard 20); beim Einschalten auch an die, die schon online sind. `required` (Standard `true`) lässt den Client Spieler trennen, die nicht annehmen. Die Paket-ID wird aus Adresse und SHA-1 abgeleitet, damit Clients nach einer Änderung neu laden. Ablehnen und Fehler stehen als Warnung im Log.
- **Standardmäßig aus**, weil das Plugin das Zip nicht selbst hostet: du brauchst einen HTTPS-Link und die SHA-1-Summe, dann Config eintragen, neu starten und das Modul einschalten (Schritte in `resource-pack.md`). Ohne Pakete in der Config startet das Modul nicht und sagt das im Log.
- **ZU TESTEN:** Die Adventure-Aufrufe (`ResourcePackRequest`, `ResourcePackInfo`, `Player#sendResourcePacks`) sind aus dem Gedächtnis geschrieben und nicht gegen die echte API kompiliert.
- **Status:** ENTSCHIEDEN am 25.11.2026 (auf Wunsch).

### O-61 – Dokumentation und Mod-Bridge-Dokumentation
- **Wunsch:** Die Doku umschreiben; die Mod-Bridge dokumentieren.
- **Erledigt:** Neu geschrieben: `strengh.md`, `combat.md`, `README.md` (der Original-Doku) und `rezepte.md`, mit allen Änderungen des Projekts (Combat 30 s ohne Combat-Logging, Kill-Regel bei 0 Strength, Abheben, Flasche als eigenes Item, Duplikationsschutz). Neu: `mod-bridge.md` (Protokoll Version 1, Nachrichten mit Byte-Aufbau, Ergebniscodes, Ablauf, wann keine Antwort kommt, Prüfliste, Pseudocode) und `resource-pack.md`. `weapon_unlock_system.md` und die Waffen-Dokumente habe ich nicht verändert; der Prompt (`promt_1.md`) auch nicht.
- **Hinweis:** Die Doku ist jetzt die Beschreibung des Plugins, nicht mehr die ursprüngliche Vorgabe. Wo sie von der Vorgabe abweicht, steht es im Text und in `README.md` unter „Changes of 2026-11-25“.
- **Status:** ERLEDIGT.
