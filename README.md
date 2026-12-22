# HugoSMP Helper

Eine inoffizielle Client-Mod für den Minecraft-Server **HugoSMP**. Alle Funktionen stellst du in einem eigenen Menü ein (Taste **H**).

*English version below.*

> Diese Mod ist ein Fanprojekt und steht in keiner Verbindung zum HugoSMP-Team. Die Menüs und Meldungen der Mod sind auf Deutsch.

## Funktionen

**Preise und Werte**
- Verkaufswert im Item-Tooltip und als Summe für Kisten und Inventar
- Zuletzt gesehene Preise aus Auktionshaus und Orders, pro Stück
- Markiert das günstigste Auktionsangebot und die höchste Order, mit eigener Farbe und eigenem Design

**HUD**
- Geld, Verdienst pro Stunde, Spielzeit, Stoppuhr, Uhrzeit, FPS, TPS (geschätzt), Ping
- Jedes Element mit der Maus verschiebbar
- Hintergrund, Rahmen, Farben und Größe einstellbar
- Standardmäßig ausgeschaltet

**Schutz**
- Pay-Schutz: hohe `/pay`-Beträge müssen ein zweites Mal gesendet werden
- Kauf-Schutz: teure oder überteuerte Auktionsangebote brauchen einen zweiten Klick
- Die Grenzen, ab denen nachgefragt wird, stellst du selbst ein

**Chatfilter**
- Blendet auf Wunsch TPA-Anfragen, RTP-Suche, Werbung, Verlosungen und mehr aus

**Autosell**
- Verkauft ausgewählte Items aus deinem Inventar in einem festen Abstand über `/sell` oder `/order`
- Greift nicht auf Kisten zu
- Startet nur, wenn du ihn selbst einschaltest

## Tasten
| Taste | Funktion |
|---|---|
| H | Menü öffnen |
| U | Stoppuhr |
| Y (deutsche Tastatur: Z) | Autosell an/aus |

Alle Tasten kannst du in den Steuerungseinstellungen ändern.

## Voraussetzungen
- Minecraft 26.3 oder 26.4.1
- Fabric Loader
- Fabric API

## Wichtig
Autosell ist erlaubt, solange nicht auf Kisten zugegriffen wird. Diese Mod verkauft deshalb nur aus deinem Inventar. Der Autosell führt Befehle und Klicks automatisch aus. Du bist selbst dafür verantwortlich, die aktuellen Serverregeln von HugoSMP einzuhalten.

Preise stammen nur aus Fenstern, die du selbst geöffnet hast, und können veraltet sein. Sie werden lokal auf deinem PC gespeichert.

**Fragen, Fehler oder Ideen?** Öffne gern ein [Issue auf GitHub](https://github.com/NeeRgY/HugoSMP-Helper/issues).

---

# English

An unofficial client-side mod for the Minecraft server **HugoSMP**. It is a fan project and is not affiliated with the HugoSMP team. The in-game menus and messages are in German.

## Features
- Sell values in item tooltips and as totals for chests and inventory
- Last seen auction house and order prices per item, with highlighting of the cheapest auction and the highest order
- Movable and customizable HUD: money, earnings per hour, playtime, stopwatch, clock, FPS, estimated TPS, ping (off by default)
- Pay protection and buy protection: expensive actions need a second confirmation, with limits you set yourself
- Optional chat filters
- Auto-sell: sells selected items from your own inventory at a set interval using `/sell` or `/order`. It does not access chests and only runs when you turn it on

## Requirements
Minecraft 26.3 or 26.4.1, Fabric Loader, Fabric API

## Please note
Auto-sell is allowed as long as it does not access chests, so this mod only sells from your inventory. It runs commands and clicks automatically. You are responsible for following the current HugoSMP server rules.

Questions, bugs or ideas: [open an issue on GitHub](https://github.com/NeeRgY/HugoSMP-Helper/issues).
