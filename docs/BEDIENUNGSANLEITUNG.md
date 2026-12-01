# Bedienungsanleitung

Echo Radio macht aus dem Echo Show 8 ein Internetradio mit großen Senderknöpfen,
Sprachsteuerung, Uhr und Weboberfläche. Die Installation steht in der
[Installationsanleitung](INSTALLATION.md).

**Inhalt**

1. [Der Startbildschirm](#1-der-startbildschirm)
2. [Abspielen](#2-abspielen)
3. [Sprachsteuerung](#3-sprachsteuerung)
4. [Display, Uhr und Abdunkeln](#4-display-uhr-und-abdunkeln)
5. [Knöpfe bearbeiten am Echo](#5-knöpfe-bearbeiten-am-echo)
6. [Klang (Equalizer)](#6-klang-equalizer)
7. [Die Weboberfläche](#7-die-weboberfläche)
8. [Sichern und Wiederherstellen](#8-sichern-und-wiederherstellen)
9. [Tipps und häufige Fragen](#9-tipps-und-häufige-fragen)
10. [Musik über Music Assistant](#10-musik-über-music-assistant)

---

## 1. Der Startbildschirm

- **Runde Knöpfe** mit Beschriftung oder Senderlogo. Alle sind gleich groß und sitzen in einem Raster.
- **Statuszeile unten:** Was gerade läuft, z. B. „1 Live – Interpret - Titel“, oder „Bereit“.
- **Stopp** (rot, unten rechts) beendet die Wiedergabe.
- **Bearbeiten** (unten) schaltet in den Bearbeiten-Modus.
- **Mehrere Seiten:** Auf eine Seite passen bis zu 12 Knöpfe. Gibt es mehr, wischst du nach links
  oder rechts. Punkte unten zeigen, auf welcher Seite du bist.
- Die **Lautstärketasten** am Echo regeln die Musik.

---

## 2. Abspielen

| Aktion | Ergebnis |
|---|---|
| Knopf antippen | Spielt ab. Der laufende Knopf bekommt einen gelben Ring. |
| Laufenden Knopf erneut antippen | Stoppt. |
| Anderen Knopf antippen | Wechselt sanft (ohne Knacken) zum neuen Sender. |
| **Stopp** | Beendet die Wiedergabe. |

Je nach **Art** des Knopfs passiert Folgendes:

- **Radio-Stream:** spielt den Sender. Funktioniert mit normalen Streams (MP3/AAC) und mit
  HLS-Adressen (`.m3u8`), wie sie z. B. die ARD für die Bundesliga-Konferenz nutzt. Schickt der Sender Interpret und Titel mit,
  stehen sie in der Statuszeile.
- **Neueste Folge aus Podcast-Feed:** spielt die neueste Folge, z. B. die aktuellen Nachrichten.
  - Beim Stoppen merkt sich die App die Stelle. Beim nächsten Tippen geht es dort weiter,
    solange keine neuere Folge erschienen ist.
  - Unten erscheint ein **Fortschrittsbalken**. Ziehen zum Spulen.
- **Sender suchen:** sucht den Sender per Name bei radio-browser.info und spielt ihn.
  Praktisch, wenn du die Stream-Adresse nicht kennst.
- **App oder Webseite öffnen:** startet eine App (z. B. Apple Music, NewPipe) oder öffnet eine Webseite.

**Verbindungsabbrüche** repariert die App selbst. Bei einem WLAN-Aussetzer oder hängendem Stream
verbindet sie neu: nach 3, 5, 10, 20 Sekunden, dann alle 30 Sekunden, höchstens 20-mal.
Kommt das WLAN zurück, sofort.

---

## 3. Sprachsteuerung

Die Spracherkennung läuft **vollständig auf dem Echo**, ohne Internet und ohne Cloud.

### So funktioniert es

1. Sag das **Aktivierungswort**, ab Werk **„Alexa“**.
2. Es **piept**, die Musik wird leiser und ein **roter Rand** pulsiert um das Display.
3. Sag den **Befehl**. Das geht in einem Satz („Alexa, spiel DLF“) oder mit Pause
   („Alexa“ … *piep* … „DLF“). Du hast etwa 7 Sekunden Zeit.
4. Der Rand blinkt kurz **grün**, wenn der Befehl verstanden wurde, oder **orange**, wenn nicht.

### Befehle

| Du sagst | Ergebnis |
|---|---|
| „Alexa, spiel Deutschlandfunk“ | spielt den Knopf mit diesem Namen |
| „Alexa, Eins Live“ | „spiel“ kann man weglassen |
| „Alexa, Nachrichten“ | spielt den Nachrichten-Knopf |
| „Alexa, Stopp“ | Wiedergabe beenden |
| „Alexa, lauter“ / „Alexa, leiser“ | eine Stufe lauter oder leiser (10 %) |
| „Alexa, Lautstärke 5“ | Lautstärke auf 50 % (1 bis 10) |

Die Erkennung ist bewusst tolerant. „Brille“ findet z. B. auch „Brillux“, „Bundesliga“ findet
„Bundesliga Konferenz“.

### Wörter anpassen

- **Namen eines Senders:** in der Weboberfläche beim Knopf unter **Sprachbefehl**.
  Mehrere Namen trennst du mit Komma, z. B. „Deutschlandfunk, d l f“.
- **Alle anderen Wörter:** in der Weboberfläche unter **🗣 Wörter** (siehe [7.5](#75--wörter)).
  Das betrifft Aktivierungswort, Stopp, lauter, leiser, Lautstärke und Füllwörter.

### Ein- und ausschalten

Mit dem **🎤-Knopf** oben in der Weboberfläche. Ist die Sprachsteuerung aus, ist das Mikrofon
für die App vollständig geschlossen.

> **Hinweis:** Das kleine Sprachmodell kennt normale deutsche Wörter. Ausgedachte Wörter,
> englische Namen oder Abkürzungen erkennt es oft anders. Ein Blick auf „Zuletzt gehört“ in der
> Weboberfläche zeigt, was es verstanden hat. Genau das trägst du dann als Sprachbefehl ein.

---

## 4. Display, Uhr und Abdunkeln

- Solange Echo Radio im Vordergrund ist, **geht das Display nicht aus**.
- Nach einer einstellbaren Zeit ohne Berührung wird es **abgedunkelt**, ab Werk nach 60 Sekunden.
  Dann erscheint eine **Uhr** mit Datum und darunter, was gerade läuft: Sender, Interpret und Titel.
- **Aufwecken:**
  - **Antippen.** Die erste Berührung weckt nur auf und startet keinen Sender aus Versehen.
  - **„Alexa“.** Das Display wird hell, solange zugehört wird, und dunkelt etwa
    8 Sekunden nach dem Befehl wieder ab.
- **Zurück zur Radio-App** (ab Werk aus): Hast du eine andere App geöffnet, holt sich Echo Radio
  nach der eingestellten Zeit wieder nach vorne. Die Zeit zählt ab dem Wechsel in die andere App.

- **Was nach Ablauf der Zeit passiert**, wählst du selbst: **automatisch**, **Uhr und laufenden Titel
  zeigen**, **nur abdunkeln** oder **Beleuchtung ganz aus**. Bei „Beleuchtung ganz aus“ ist das Display
  wirklich schwarz, reagiert aber weiter auf Berührung: Antippen macht es wieder hell.
- **Automatisch** richtet sich nach der Wiedergabe:
  - Läuft Radio oder ein Podcast, erscheint nach der Uhr-Zeit (ab Werk 30 Sekunden) die **Uhr mit
    Sender, Interpret und Titel** und bleibt, solange gespielt wird.
  - Bei **Stopp** erscheint sofort die Uhr; nach der eingestellten Zeit geht die **Beleuchtung aus**.
  - Läuft nichts, geht die Beleuchtung nach dieser Zeit ohne Berührung aus.
  - Startet die Wiedergabe bei ausgeschalteter Beleuchtung (z. B. per Weboberfläche), erscheint die Uhr.
  - Musik über Music Assistant zählt dabei noch nicht als Wiedergabe.
- **Nachtschaltung** (ab Werk aus): In der eingestellten Zeit, z. B. 02:00 bis 08:00, geht die
  Beleuchtung immer ganz aus, auch mit Uhr. Radio und Sprachsteuerung laufen weiter. Antippen oder
  „Alexa“ macht das Display kurz hell; nach der Abdunkel-Zeit (mindestens 1 Minute) geht es wieder aus.
- Zum Schalten der Beleuchtung verbindet sich die App über „ADB über Netzwerk“ mit dem Echo selbst.
  Beim ersten Mal fragt der Echo **„USB-Debugging zulassen?“**: „Immer zulassen“ anhaken und OK.
  Mit **„Beleuchtung testen“** (Display-Einstellungen) lässt sich das tagsüber erledigen.

**Einstellen:** am Echo unter *Bearbeiten → Display* oder in der Weboberfläche unter **🖥 Display**.
Den **Hintergrund** änderst du am Echo über *Display → Hintergrund ändern …* (Farbe wählen oder Bild aus
dem Gerätespeicher), bequemer in der Weboberfläche: **Bild hochladen …** nimmt jedes Foto vom Computer
oder Handy, verkleinert es automatisch und zeigt eine Vorschau. Die Schrift unten wird je nach Helligkeit
des Hintergrunds automatisch hell oder dunkel.

| Einstellung | Bedeutung |
|---|---|
| Ohne Berührung soll das Display | automatisch · Uhr und laufenden Titel zeigen · nur abdunkeln · Beleuchtung ganz aus |
| Beim Abspielen Uhr zeigen nach | nur bei „automatisch“: nie, 15 s … 30 min (ab Werk 30 s) |
| … und zwar nach / Beleuchtung aus nach | nie, 15 s … 30 min; bei „automatisch“ die Zeit ohne Wiedergabe bzw. nach Stopp |
| Helligkeit dabei | 0–30 % (bei Uhr, Abdunkeln und „automatisch“) |
| Aus anderen Apps zurück nach | nie, 1 … 60 min |
| Hintergrund | Farbe und eigenes Bild (Foto) für den Startbildschirm; Bild abdunkeln 0–80 % für bessere Lesbarkeit |
| Display nachts ganz ausschalten | an/aus, mit Uhrzeit von … bis … (auch über Mitternacht, z. B. 23:00–06:00) |

---

## 5. Knöpfe bearbeiten am Echo

Tippe unten auf **Bearbeiten**. Unten erscheinen dann zusätzliche Knöpfe:

| Knopf | Funktion |
|---|---|
| **Sichern** | alle Knöpfe als Datei speichern |
| **Laden** | gesicherte Knöpfe wieder einlesen |
| **Display** | Abdunkeln, Uhr, Rückkehr zur App |
| **Klang** | Equalizer |
| **Fertig** | Bearbeiten beenden |

Im Bearbeiten-Modus öffnet **Antippen** eines Knopfs den Editor, **+** legt einen neuen an.
Ein **langer Druck** öffnet den Editor auch außerhalb des Bearbeiten-Modus.

### Der Editor

| Feld | Bedeutung |
|---|---|
| Beschriftung | Text im Kreis, Enter für eine zweite Zeile |
| Art | Radio-Stream · Neueste Folge aus Podcast-Feed · Sender suchen · App oder Webseite öffnen |
| Ziel | Stream-Adresse, Feed-Adresse, Sendername oder App. Bei Apps hilft **App auswählen**. Mehrere Apps mit `\|` trennen, die erste vorhandene wird gestartet. |
| Farbe | 12 Vorgaben oder eigener Farbcode `#RRGGBB` |
| Logo | Bildadresse (PNG, JPG, WebP, SVG) oder eingebettetes Bild (`data:image/…`). **Logo suchen** findet Senderlogos bei radio-browser.info, **Vorschau** zeigt es an. |
| Logo-Größe | 20–100 % des Knopfs, Standard 60 %. Eckige Logos über etwa 65 % ragen beim Abspielen in den gelben Ring. |
| Form | **Eckig**: ganzes Logo sichtbar · **Rund**: Logo als Kreis zugeschnitten und ausgefüllt |
| Position | **◀ nach vorne** / **nach hinten ▶** |
| Löschen | entfernt den Knopf (mit Rückfrage) |

Bequemer geht das Bearbeiten in der Weboberfläche.

---

## 6. Klang (Equalizer)

Am Echo unter *Bearbeiten → Klang* oder in der Weboberfläche unter **🎚 Klang**:

- **Equalizer an/aus**
- Ein **Regler pro Frequenzband**. Beim Echo sind das meist 5 Bänder (60 Hz bis 14 kHz) mit ±15 dB.
- **Voreinstellungen** des Geräts, z. B. Rock, Pop, Jazz. Danach kannst du weiter anpassen.
- **Alles auf 0** setzt den Klang neutral.

Änderungen sind sofort zu hören, wenn ein Sender läuft. Am Echo übernimmt **Speichern** sie und
**Abbrechen** stellt den alten Klang wieder her. In der Weboberfläche wird sofort gespeichert.
Der Equalizer gilt für alle Sender und Podcasts von Echo Radio, nicht für andere Apps.

---

## 7. Die Weboberfläche

Öffne im Browser **http://&lt;IP des Echo&gt;:8080**. Die Adresse steht am Echo im
Bearbeiten-Modus unten in der Statuszeile. Computer oder Handy müssen im selben WLAN sein.

> Die Weboberfläche hat **kein Passwort** und ist nur für das eigene Heimnetz gedacht.
> Gib Port 8080 nicht ins Internet frei.

### 7.1 Kopfleiste

- **Läuft gerade:** Sender und Titel, grüner Punkt bei Wiedergabe
- **🎤** Sprachsteuerung an/aus, zeigt auch den Ladefortschritt des Sprachmodells
- **🗣 Wörter**, **🎚 Klang**, **🖥 Display** öffnen die jeweiligen Bereiche
- **Lautstärkeregler** und **Stopp**

### 7.2 Knöpfe

- Alle Knöpfe als Vorschau. **Anklicken** öffnet rechts den Editor.
- **Ziehen** sortiert die Knöpfe um.
- **▶** am Knopf spielt ihn auf dem Echo ab.
- **+ Neuer Knopf** legt einen an.

### 7.3 Editor

Die Felder sind dieselben wie am Echo (siehe [5](#der-editor)). Dazu kommen:

- **Sprachbefehl:** weitere Namen, auf die die Sprachsteuerung hört, mit Komma getrennt.
- **Logo-Größe und Form** mit Live-Vorschau. Die Vorschau zeigt immer den gelben Ring,
  damit du siehst, ob das Logo beim Abspielen hineinragt.
- **Logo-Suche** mit eigenem Suchfeld. Findet die Suche nichts, kannst du die Bildadresse eines
  Logos von der Webseite des Senders kopieren (Rechtsklick → *Bildadresse kopieren*).
- **Speichern:** Änderungen werden ohnehin nach kurzer Pause automatisch übernommen.
  Oben steht „✓ Gespeichert“.

Wurde gleichzeitig am Echo etwas geändert, erscheint ein Hinweis mit **Neu laden**, statt
die Änderung am Echo zu überschreiben.

### 7.4 🖥 Display

Dieselben Einstellungen wie in [Abschnitt 4](#4-display-uhr-und-abdunkeln). Sie werden sofort gespeichert.

### 7.5 🗣 Wörter

Hier legst du fest, auf welche Wörter die Sprachsteuerung hört:

| Gruppe | Bedeutung | Ab Werk |
|---|---|---|
| Aktivierungswort | weckt die Sprachsteuerung | alexa |
| Stopp | Wiedergabe beenden | stopp, stop, aus, pause, ruhe, halt, … |
| Lauter / Leiser | eine Stufe lauter/leiser | lauter / leiser |
| Lautstärke | gefolgt von 1–10 | lautstärke |
| Füllwörter | werden am Anfang überhört | spiel, bitte, mach, den, die, das, … |

- **Anklicken** eines Worts: ändern, mit Enter bestätigen
- **×**: löschen. In jeder Gruppe außer den Füllwörtern muss mindestens ein Wort bleiben.
- **+ hinzufügen**: neues Wort eintippen, Enter. Begriffe aus mehreren Wörtern gehen auch, z. B. „sei still“.
- **Mehrere Aktivierungswörter** sind möglich, z. B. „alexa“ und „computer“.
- **Zuletzt gehört** zeigt, was der Echo verstanden hat und was er daraus gemacht hat.
- **Alles auf Standard zurücksetzen** stellt den Auslieferungszustand wieder her.

**Tipp zum Aktivierungswort:** Nimm ein längeres Wort, das im Alltag und im Radio selten vorkommt.
Sonst wacht der Echo ständig auf.

### 7.6 🎚 Klang

Siehe [Abschnitt 6](#6-klang-equalizer).

### 7.7 🎵 Music Assistant

Siehe [Abschnitt 10](#10-musik-über-music-assistant).

---

## 8. Sichern und Wiederherstellen

Gesichert werden alle Knöpfe mit Namen, Zielen, Farben, Logos und Sprachbefehlen.

- **Weboberfläche:** **Sicherung herunterladen** speichert `echo-radio-knoepfe.json` auf dem Computer,
  **Sicherung laden** liest sie wieder ein.
- **Am Echo:** *Bearbeiten → Sichern* speichert die Datei z. B. in *Downloads*, *Laden* liest sie ein.
  Vom Computer holen: `adb pull /sdcard/Download/echo-radio-knoepfe.json`

Beim Laden werden die aktuellen Knöpfe ersetzt (mit Rückfrage). Die Datei ist lesbares JSON
und lässt sich auch auf einen zweiten Echo übertragen.

---

## 9. Tipps und häufige Fragen

**Wo finde ich Stream-Adressen?**
Auf [radio-browser.info](https://www.radio-browser.info) nach dem Sender suchen und die Stream-URL kopieren.
Oder als Art einfach **Sender suchen** wählen und nur den Namen eintragen.

**Ein Sender zeigt keine Titel an.**
Nicht jeder Sender schickt Titelinformationen mit. Manche senden zwischen den Songs nur ihren
eigenen Namen, dann steht dort „läuft“.

**Die Sprachsteuerung versteht einen Sender nicht.**
Sag den Namen und schau in der Weboberfläche unter **🗣 Wörter** auf „Zuletzt gehört“.
Das gehörte Wort trägst du beim Knopf unter **Sprachbefehl** ein.

**Reagiert der Echo auch, wenn im Radio „Alexa“ gesagt wird?**
Ja, das kann passieren. Wähle dann ein anderes Aktivierungswort.

**Hört der Echo ständig mit?**
Das Mikrofon ist offen, solange die Sprachsteuerung an ist. Ausgewertet wird aber nur auf
dem Gerät, nichts verlässt den Echo. Mit 🎤 schaltest du sie ab.

**Kann ich Apple Music, YouTube usw. benutzen?**
Ja, über einen Knopf der Art **App oder Webseite öffnen**. Mit „Zurück zur Radio-App“ kommt
Echo Radio danach von selbst wieder nach vorne.

**Wie bekomme ich die Amazon-Software zurück?**
Über die in TWRP angelegte Sicherung. Siehe den XDA-Thread in der [Installationsanleitung](INSTALLATION.md).

---

## 10. Musik über Music Assistant

Wer [Music Assistant](https://music-assistant.io) (ab Version 2.10) betreibt, kann dessen Mediathek
direkt am Echo durchsuchen und abspielen. Echo Radio ist dabei nur die Fernbedienung: Music Assistant
holt die Musik von den angebundenen Diensten (z. B. Apple Music, Spotify, eigene Dateien) und spielt
sie auf einem seiner Lautsprecher ab.

### Verbinden

1. Weboberfläche öffnen, **🎵 Music Assistant** antippen.
2. Adresse (z. B. `http://192.168.1.25:8095`), Benutzername und Passwort eintragen, **Verbinden**.
   Das Passwort wird nicht gespeichert, nur ein Zugangsschlüssel, den Music Assistant ausstellt.
3. Auf dem Startbildschirm erscheint der Knopf **Musik**.
4. Unter **Spielen auf** den Lautsprecher wählen.
5. Mit **Verbindung testen** prüfen, ob alle Funktionen antworten.

### Der Echo Show als Lautsprecher

Music Assistant gibt Musik nur an Lautsprecher heraus, die es kennt. Damit die Musik aus dem Echo Show
selbst kommt, lässt Echo Radio den Webplayer von Music Assistant unsichtbar im Hintergrund laufen –
genauso, wie sich ein geöffneter Browser-Tab mit Music Assistant als „Web (Firefox …)“ anmeldet.

1. In der Weboberfläche unter **🎵 Music Assistant** den Haken
   **Webplayer … im Hintergrund laufen lassen** setzen (ist nach dem Verbinden schon gesetzt).
2. Einmalig am Echo anmelden: **Musik** → Lautsprecher-Knopf oben rechts → **Webplayer anmelden**.
   Die Oberfläche von Music Assistant erscheint; dort mit Benutzer und Passwort anmelden und
   **Fertig** tippen. Die Anmeldung bleibt gespeichert.
3. In der Weboberfläche **Liste aktualisieren** und unter **Spielen auf** den neuen Lautsprecher
   **„Web (Chrome on Echo Show 8)“** wählen – alternativ am Echo über den Lautsprecher-Knopf.

Hinweise:

- Music Assistant markiert Webplayer anderer Geräte als **versteckt**. In der Weboberfläche steht deshalb
  „(versteckt)“ hinter dem Namen; das ist normal, Echo Radio zeigt ihn trotzdem an.
- Der Webplayer erscheint nur, solange Echo Radio läuft. Ist die App beendet, meldet Music Assistant
  den Lautsprecher als nicht verfügbar.
- Zwischen Tippen und Ton vergehen etwa 0,4 Sekunden, so viel puffert der Webplayer. Der Knopf im
  Popup schaltet sofort um.
- Der Ton des Webplayers läuft an Echo Radio vorbei: Equalizer, Leiserwerden bei „Alexa“ und die
  Titelanzeige auf der Uhr gelten bisher nur für Radio und Podcasts.

### Das Musik-Popup

- **Suchfeld** oben: Songs, Alben, Playlists. Links stehen die Songs (▶ abspielen, + als Nächstes),
  rechts Alben und Playlists. ✕ leert die Suche.
- **Reiter**: Playlists, Alben, Zuletzt gespielt, Lieblingssongs. Antippen einer Kachel spielt sie ab.
- **Mini-Player** unten: Zurück, Pause/Weiter, Nächster Titel. Antippen des Titels oder ⌃ öffnet die
  große Ansicht mit Spulen, Zufall, Wiederholen und Lautstärke.
- **Lautsprecher-Knopf** oben rechts wechselt das Ziel. Ist noch keiner gewählt, fragt das Popup beim
  ersten Abspielen danach; ist keiner verfügbar, bietet es gleich **Webplayer anmelden** an.
- Tippen außerhalb der Karte oder ✕ schließt das Popup; die Musik läuft weiter. Beim Abdunkeln des
  Displays schließt es sich von selbst.
- Per Sprache öffnet „Alexa, spiel Musik“ das Popup (wenn der Knopf „Musik“ heißt).

### Radio und Musik zusammen

Es spielt immer nur eines:

- Wird im Popup etwas abgespielt, stoppt das Radio.
- Startet ein Radiosender, pausiert Music Assistant.
- Der rote **Stopp**-Knopf, „Stopp“ in der Weboberfläche und „Alexa, Stopp“ halten beides an.

### Wenn etwas nicht klappt

| Problem | Lösung |
|---|---|
| Popup sagt „nicht verbunden“ | In der Weboberfläche unter 🎵 Music Assistant verbinden |
| „Anmeldung abgelaufen“ | Abmelden und neu verbinden |
| Antippen spielt nichts, fragt nur nach dem Lautsprecher | Kein verfügbarer Lautsprecher gewählt – siehe „Der Echo Show als Lautsprecher“ |
| Webplayer fehlt in der Liste | Echo Radio am Echo öffnen, einmal **Musik** antippen, dann **Liste aktualisieren**; ggf. am Echo neu anmelden |
| Einzelne Funktionen gehen nicht | **Verbindung testen** – die Liste zeigt pro Befehl ✓ oder ✗ mit Fehlermeldung |

Im Protokoll (`adb logcat -s EchoRadio:*`) stehen alle Befehle an Music Assistant mit Antwort
(„MA …“), die Lautsprecher („MA-Player: …“) und die Meldungen des Webplayers („MA-Web: …“).
