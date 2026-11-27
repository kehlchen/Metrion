# Mod-Bridge: Protokoll zwischen Metrion und einer Client-Mod

Stand 25.11.2026, Protokollversion **1**. Diese Datei beschreibt genau das, was der Plugin-Code (Modul `mod-bridge`)
tut. Sie ist für den Bau einer Client-Mod gedacht, zum Beispiel der Hotkey-Mod (Fabric, Forge und weitere Loader).
Weder das Protokoll noch eine Mod wurden bisher auf einem Server getestet.

## 1. Wofür die Bridge da ist

Der Server sieht keine Tastendrücke. Die Bridge erlaubt einer Client-Mod, bei einem Tastendruck (Standard `G`) die
**Ultimate** der gewählten Waffe auszulösen und das Ergebnis zurückzubekommen. Das ist alles: eine Anfrage, eine Antwort,
dazu ein Handschlag am Anfang. Die Bridge ist optional. Ohne Mod passiert nichts, und die Ultimate geht weiter über
`/metrion ultimate` und die Java-API.

Eine Anfrage über die Bridge läuft durch **dieselbe Prüfung und Aktivierung** wie der Befehl und die Java-API
(Quelle `MOD_BRIDGE`). Es gibt keine Sonderrechte und keine Abkürzung.

## 2. Server-Seite

- Modul `mod-bridge`, abhängig vom Modul `ability`. Standardmäßig an. Ausschalten (`/metrion module disable mod-bridge`)
  berührt weder Befehl noch Java-API.
- Einstellungen in `config.yml` unter `modules.mod-bridge`:

| Schlüssel | Standard | Bedeutung |
|---|---|---|
| `ultimate-key` | `G` | Tastenname, den der Server der Mod als Vorschlag mitgibt (1 bis 16 Buchstaben, Ziffern oder `_`). Die Taste selbst behandelt die Mod. |
| `min-request-interval-ms` | `250` | Mindestabstand zwischen zwei Ultimate-Anfragen eines Spielers (0 bis 60000). Schnellere Anfragen werden **ohne Antwort** verworfen. |

- Beides wird beim Einschalten des Moduls gelesen. Ein ungültiger Wert verhindert den Start des Moduls mit einer Meldung
  im Log; das Plugin läuft weiter.

## 3. Transportweg

Plugin-Messaging über den Kanal

    metrion:bridge

Der Server registriert den Kanal in beide Richtungen, solange das Modul läuft. Die Nutzlast ist ein rohes Byte-Array
ohne eigenen Rahmen. Wie die Mod Nutzlasten auf einem benutzerdefinierten Kanal sendet und empfängt, hängt vom Loader ab
(zum Beispiel über die Custom-Payload-API oder die Netzwerkkanäle des jeweiligen Loaders); das ist Sache der Mod. Wichtig ist
nur: gleicher Kanalname `metrion:bridge`, Nutzlast genau wie unten.

Der Spieler wird **immer aus der Verbindung** bestimmt, über die die Nachricht kam. Keine Nachricht enthält eine
Spieler-ID, und eine Mod kann keinen anderen Spieler ansprechen.

## 4. Nachrichten

Alle Zahlen sind **Big-Endian**. `u8` ist ein vorzeichenloses Byte, `i32` ein vorzeichenbehafteter 32-Bit-Wert.

### Mod an Server

| Nachricht | Aufbau | Länge |
|---|---|---|
| `HELLO` | `0x01` , `version u8` | 2 Bytes |
| `ULTIMATE_REQUEST` | `0x02` , `requestId i32` | 5 Bytes |

### Server an Mod

| Nachricht | Aufbau |
|---|---|
| `HELLO_ACK` | `0x81` , `version u8` , `keyLength u8` , `key` (UTF-8, `keyLength` Bytes) |
| `ULTIMATE_RESULT` | `0x82` , `requestId i32` , `code u8` |

Beispiele (hexadezimal):

    HELLO, Version 1:                   01 01
    ULTIMATE_REQUEST, requestId 7:      02 00 00 00 07
    HELLO_ACK, Taste "G":               81 01 01 47
    ULTIMATE_RESULT, requestId 7, ok:   82 00 00 00 07 00
    ULTIMATE_RESULT, requestId 7,
      auf Cooldown (Code 8):            82 00 00 00 07 08

## 5. Ablauf

1. **Beitritt:** Die Mod sendet `HELLO` mit ihrer Protokollversion (heute 1).
2. Der Server antwortet mit `HELLO_ACK`: seine Version und der vorgeschlagene Tastenname. Die Mod kann den Namen als
   Standardbelegung übernehmen. Der Server merkt sich nicht, dass ein Spieler eine Mod hat.
3. **Tastendruck:** Die Mod wählt eine `requestId` (jeder `i32`, sie wird nur zurückgegeben; fortlaufend zählen reicht)
   und sendet `ULTIMATE_REQUEST`.
4. Der Server prüft und aktiviert auf dem Hauptthread und antwortet mit `ULTIMATE_RESULT` und derselben `requestId`.
   Die Mod ordnet die Antwort so ihrer Anfrage zu.

## 6. Ergebniscodes

Die Zahlen sind fest und hängen nicht von der Reihenfolge im Java-Code ab.

| Code | Name | Bedeutung |
|---:|---|---|
| 0 | Erfolg | Die Ultimate wurde gestartet. Das sagt nichts darüber, wann sie endet. |
| 1 | `MODULE_DISABLED` | Das Freischalt- oder Fähigkeitsmodul ist ausgeschaltet. |
| 2 | `PLAYER_NOT_LOADED` | Die Spielerdaten sind (noch) nicht geladen. |
| 3 | `NO_WEAPON_SELECTED` | Der Spieler hat keine Waffe gewählt. |
| 4 | `ABILITY_UNAVAILABLE` | Für die gewählte Waffe gibt es keine Ultimate (Modul der Waffe aus). |
| 5 | `NOT_UNLOCKED` | Die Ultimate der gewählten Waffe ist nicht freigeschaltet. |
| 6 | `STRENGTH_TOO_LOW` | Die Strength reicht nicht (Standard: +3). |
| 7 | `ALREADY_ACTIVE` | Eine Ultimate dieses Spielers läuft schon. |
| 8 | `ON_COOLDOWN` | Die Ultimate hat Abklingzeit. Die Restzeit steht **nicht** in der Antwort. |
| 9 | `CONDITION_NOT_MET` | Eine waffenspezifische Bedingung fehlt (zum Beispiel die Sword-Kombo). |
| 10 | `CANCELLED` | Ein anderes Plugin hat die Aktivierung abgebrochen. |
| 11 | `ERROR` | Beim Start ist ein Fehler aufgetreten. Nichts bleibt aktiv, es startet keine Abklingzeit. |

Unbekannte Codes (spätere Versionen) soll die Mod als allgemeinen Fehlschlag behandeln.

## 7. Wann es keine Antwort gibt

Die Mod muss damit rechnen, dass **keine** Antwort kommt, und eine Zeitüberschreitung (zum Beispiel 2 Sekunden) haben:

- Der Server hat Metrion nicht, das Modul `mod-bridge` ist aus, oder der Kanalname stimmt nicht.
- `HELLO` mit einer anderen Protokollversion als der des Servers: wird ignoriert, im Log steht einmal pro Spieler eine
  Warnung.
- Die Nachricht ist ungültig (leer, länger als 16 Bytes, unbekannter Typ, zu kurz, überzählige Bytes): wird ignoriert,
  einmal pro Spieler eine Warnung im Log.
- Eine Ultimate-Anfrage kam früher als `min-request-interval-ms` nach der letzten angenommenen: wird ohne Antwort
  verworfen. Die Mod sollte deshalb selbst entprellen und nicht schneller als etwa alle 250 ms senden.

## 8. Was die Bridge nicht tut

- Sie sendet **keinen Chat-Text**. Rückmeldung an den Spieler (zum Beispiel „Abklingzeit“) muss die Mod aus dem Code
  selbst bauen. Die Ultimate selbst kann wie sonst Effekte oder Meldungen erzeugen.
- Sie liefert keine Restzeit der Abklingzeit, keine Strength und keine Waffe zurück.
- Sie kennt keine anderen Aktionen: keine Waffenwahl, keine Freischaltung, keine Passive.
- Sie prüft nicht, ob ein Spieler eine Mod hat. Der Handschlag ist nur eine Auskunft für die Mod.

Neue Nachrichten oder Felder brauchen eine neue Protokollversion; Version 1 bleibt wie beschrieben.

## 9. Für Plugin-Entwickler

Wer die Aktivierungen anderer Plugins beeinflussen will, hört auf das Bukkit-Event `MetrionUltimateActivateEvent`
(Quelle `ActivationSource.MOD_BRIDGE`, `COMMAND` oder `API`) und kann es abbrechen; die Mod bekommt dann Code 10. Ohne
Bridge geht dasselbe mit `MetrionApi#activateUltimate(UUID, ActivationSource)`.

## 10. Prüfliste für die Mod

1. Kanal `metrion:bridge` in beide Richtungen anmelden.
2. Beim Beitritt `01 01` senden, auf `81 01 <len> <taste>` warten, Taste vorschlagen.
3. Taste drücken: `02` plus eine `requestId` senden, die Antwort `82 <requestId> <code>` anzeigen.
4. Ohne Antwort nach 2 Sekunden „Server antwortet nicht“ zeigen.
5. Nicht schneller als etwa alle 250 ms senden.
6. Unbekannte Codes als Fehlschlag behandeln.
7. Auf einem Server ohne Metrion, mit ausgeschaltetem Modul und mit anderer Protokollversion nichts kaputt machen
   (keine Abstürze, nur „keine Antwort“).

## 11. Pseudocode für die Mod

```java
// senden
byte[] hello() { return new byte[] {0x01, 0x01}; }

byte[] ultimateRequest(int requestId) {
    ByteBuffer b = ByteBuffer.allocate(5); // ByteBuffer ist standardmäßig Big-Endian
    b.put((byte) 0x02).putInt(requestId);
    return b.array();
}

// empfangen
void onPayload(byte[] data) {
    ByteBuffer b = ByteBuffer.wrap(data);
    int type = b.get() & 0xFF;
    if (type == 0x81) {
        int version = b.get() & 0xFF;
        int length = b.get() & 0xFF;
        byte[] key = new byte[length];
        b.get(key);
        String keyName = new String(key, StandardCharsets.UTF_8);
    } else if (type == 0x82) {
        int requestId = b.getInt();
        int code = b.get() & 0xFF; // 0 = Erfolg
    }
}
```
