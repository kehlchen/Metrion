# Ressourcenpaket und Senden an die Spieler

Stand 25.11.2026. Das Plugin liefert ein Ressourcenpaket für das eigene Aussehen der Strength Bottle und kann Pakete
beim Beitritt an die Spieler schicken.

## 1. Das Paket (Ordner `resourcepack/`)

| Datei | Zweck |
|---|---|
| `pack.mcmeta` | Beschreibung und Paketformat |
| `pack.png` | Symbol (64x64) |
| `assets/metrion/items/strength_bottle.json` | Item-Definition: welches Modell gezeichnet wird |
| `assets/metrion/models/item/strength_bottle.json` | Modell (flaches Item mit einer Textur) |
| `assets/metrion/textures/item/strength_bottle.png` | die Textur, 16x16 Pixel |

Die Strength Bottle trägt das Item-Modell `metrion:strength_bottle` (`modules.items.bottle.item-model`). Das Paket
liefert dieses Modell. **Spieler ohne das Paket sehen statt der Flasche einen „Fehlendes Modell“-Würfel.** Entweder das
Paket erzwingen (unten) oder `item-model: ""` setzen, dann sieht die Flasche wie eine Honigflasche aus.

Paketformat: `min_format` und `max_format` stehen auf 97, das Format für 26.3 laut zwei Community-Quellen. Das ist nicht
am Spiel geprüft. Meldet der Client eine andere Version, beide Zahlen in `pack.mcmeta` ändern.

Das Zip muss `pack.mcmeta` auf oberster Ebene enthalten: `cd resourcepack && zip -r ../metrion-resourcepack.zip .`.
Die Textur ist in `tools/generate_bottle_texture.py` als Text definiert und kann dort geändert werden.

## 2. Mehrere Pakete

Eigene Pakete (zum Beispiel für Waffen) sind unabhängig von diesem Paket. Jedes Paket braucht einen eigenen
Namensraum (`assets/<name>/...`), damit sich Dateien nicht überschreiben. Das Modul unten kann mehrere Pakete in einer
Anfrage senden.

## 3. Senden beim Beitritt (Modul `resource-pack`)

Das Modul ist **standardmäßig aus**, weil es zuerst ein gehostetes Paket braucht:

1. Das Zip per HTTPS erreichbar machen (direkter Download-Link, keine Seite mit Klick-Download).
2. Die SHA-1-Summe des Zips bestimmen (`sha1sum datei.zip`); 40 Hexadezimalzeichen.
3. In `config.yml` unter `modules.resource-pack.packs` eintragen:

       packs:
         - url: "https://example.org/metrion-resourcepack.zip"
           sha1: "0123456789abcdef0123456789abcdef01234567"

4. Plugin neu starten (die Config wird beim Start gelesen) und `/metrion module enable resource-pack` ausführen.

| Schlüssel | Standard | Bedeutung |
|---|---|---|
| `packs` | leer | die Pakete mit `url` (http oder https) und `sha1`; mindestens eins, sonst startet das Modul nicht |
| `required` | `true` | der Client trennt Spieler, die die Pakete nicht annehmen |
| `send-delay-ticks` | `20` | Wartezeit nach dem Beitritt, bevor der Annahme-Bildschirm kommt (0 bis 1200) |
| `prompt` | Satz | Text auf dem Annahme-Bildschirm (MiniMessage), leer für keinen |

- Beim Einschalten bekommen auch die Spieler das Paket, die schon online sind.
- Die Paket-ID wird aus Adresse und SHA-1 abgeleitet. Ändert sich die Datei (neue SHA-1), laden Spieler sie neu.
- Ablehnen, Download-Fehler, ungültige Adresse und Ladefehler schreibt das Plugin als Warnung ins Log.
- Wer das nicht über das Plugin machen will, kann stattdessen in der `server.properties` `resource-pack`,
  `resource-pack-sha1` und `require-resource-pack=true` setzen.
