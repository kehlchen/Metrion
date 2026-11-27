# Rezepte

Alle Rezepte sind Shaped Recipes im 3x3-Crafting-Raster.
Positionen: Reihe 1 = oben, Reihe 3 = unten; Spalte 1 = links, Spalte 3 = rechts.

Stand 25.11.2026: Das Ergebnis-Item „Strength“ ist die **Strength Bottle**, ein eigenes Item (siehe `strengh.md`,
Abschnitt 4). Die Rezepte stehen in der `config.yml` des Plugins und sind dort änderbar.

---

## 1. Strength (Ergebnis-Item: „Strength“, die Strength Bottle)

| | Spalte 1 | Spalte 2 | Spalte 3 |
|---|---|---|---|
| **Reihe 1** | Crystal | Netherit-Barren | Crystal |
| **Reihe 2** | Nether Star | Verzauberter Goldener Apfel | Nether Star |
| **Reihe 3** | Crystal | Netherit-Barren | Crystal |

### Positionen im Detail

| Slot | Position | Item |
|---|---|---|
| 1 | oben links | Crystal |
| 2 | oben Mitte | Netherit-Barren |
| 3 | oben rechts | Crystal |
| 4 | Mitte links | Nether Star |
| 5 | Mitte | Verzauberter Goldener Apfel |
| 6 | Mitte rechts | Nether Star |
| 7 | unten links | Crystal |
| 8 | unten Mitte | Netherit-Barren |
| 9 | unten rechts | Crystal |

### Mengen

- Crystal: 4x (alle vier Ecken)
- Netherit-Barren: 2x (oben Mitte, unten Mitte)
- Nether Star: 2x (Mitte links, Mitte rechts)
- Verzauberter Goldener Apfel: 1x (Mitte)

### Hinweise zur Strength Bottle (neu)

- Jede Flasche, die aus diesem Rezept entsteht, bekommt beim Craften ihre eigene Seriennummer (Schutz vor
  duplizierten Flaschen, `strengh.md` 4.2). Deshalb ist Shift-Klick-Craften gesperrt: es würde eine Seriennummer auf
  mehrere Flaschen kopieren. Einzeln craften geht.
- Flaschen aus verschiedenen Crafting-Vorgängen stapeln nicht miteinander (verschiedene Seriennummern). Mit
  `modules.items.bottle.duplication-protection: false` entfällt das, dann gibt es aber auch keinen Schutz.
- Das Aussehen kommt aus dem Ressourcenpaket (`resource-pack.md`).

---

## 2. Goldener Apfel

| | Spalte 1 | Spalte 2 | Spalte 3 |
|---|---|---|---|
| **Reihe 1** | leer | Goldbarren | leer |
| **Reihe 2** | Goldbarren | Apfel | Goldbarren |
| **Reihe 3** | leer | Goldbarren | leer |

### Positionen im Detail

| Slot | Position | Item |
|---|---|---|
| 1 | oben links | leer |
| 2 | oben Mitte | Goldbarren |
| 3 | oben rechts | leer |
| 4 | Mitte links | Goldbarren |
| 5 | Mitte | Apfel |
| 6 | Mitte rechts | Goldbarren |
| 7 | unten links | leer |
| 8 | unten Mitte | Goldbarren |
| 9 | unten rechts | leer |

### Mengen

- Goldbarren: 4x (oben, links, rechts, unten)
- Apfel: 1x (Mitte)

Die Goldbarren bilden ein Plus-Muster um den Apfel.
