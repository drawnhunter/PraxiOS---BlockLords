# Verifier v17 — Opt-in-Vollwand und Dorfinfo-Bedienung

Zielversion: **0.3.0-alpha.3**, nach Alexanders Sichtfeedback zu alpha.2. v16 bleibt historisch unverändert; Bus #240 wurde mit der Abnahme geschlossen.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle Tests ohne Failure/Error/Skip.
- `chunks.borders.enabled` bleibt der technische Hauptschalter. `default-visible: false` bedeutet: Ohne ausdrückliche Aktivität werden keine Partikel erzeugt.
- `/bl border` und der Dorfinfo-Button verwenden denselben Laufzeit-Override. Erste Aktivierung schaltet ein, zweite aus; persönliche Wahl wird nicht in SQL gespeichert und endet beim Serverneustart.
- Die Anzeige verwendet zwei horizontale Punkte pro Block und einen vertikalen Punkt pro Block über die komplette Welthöhe von `getMinHeight()` bis ausschließlich `getMaxHeight()`. Keine relativen drei Höhenlinien mehr.
- Rote `DUST`-Partikel, zwölf Blöcke Sichtweite, Deduplikation und keine internen Dorf-Chunk-Gitter bleiben erhalten. Negative Koordinaten und gemeinsame Dorfgrenzen bleiben korrekt.
- Nur Opt-in erzeugt Partikel. Standard sind 20 Ticks Aktualisierung und höchstens 16000 Partikel pro Spieler/Aktualisierung; nächstgelegene Segmente haben Vorrang. Keine DB-, Block-, Höhen- oder Chunk-Ladevorgänge und keine Weltänderung.
- Alte Configs erhalten die neuen Defaults; Zahlen werden validiert. Reload/Shutdown kontrollieren den Timer weiterhin.
- `/bl map`, die Kistenkarte und `ChunkMapUiService` sind entfernt. `/bl claim` mit Vorschau und `confirm`, Kosten, Limits, Konflikte und Schutzregeln bleiben unverändert.
- Das Dorf-Root-Menü enthält weder **Chunk-Karte** noch ein doppeltes **Dorf vermessen**. **Dorf vermessen** bleibt ausschließlich unter **Dorf Infos** und verwendet weiterhin den gestaffelten Scanner.
- **Dorf Infos** enthält dynamisch **Dorfgrenze anzeigen** beziehungsweise **Dorfgrenze ausblenden**. Echte Menüaktionen wechseln den Sichtzustand und öffnen die aktualisierte Infoansicht; keine zweite Partikel-/Zustandslogik.
- Weißer Chat-Fallback und explizite Renderer-Farben bleiben erhalten. Keine neue Abhängigkeit oder SQL-Migration und keine Bedrock-Sichtabnahme.
- Echter Paper-1.21.11-/FAWE-Lauf: alpha.3 aktiv, `/bl border` und `/bl claim` registriert, kein Kartenmenü, FAWE-Selftest ohne spätes Ergebnis nach mindestens 32 Sekunden und sauberer Shutdown mit Exitcode 0.
- Geometrie-/MockBukkit-Tests und RCON sind keine menschliche Vollwand-, Menü- oder Chatsichtabnahme. Eine Webkarte bleibt ein späteres separates Projekt.

## Live-Abnahme durch Alexander

1. Nach Login beziehungsweise Neustart ohne Aktivierung an eine äußere Dorfgrenze gehen: Es erscheinen zunächst keine Partikel.
2. `/bl border` ausführen: Die rote Wand erscheint im Nahbereich über die volle Welthöhe und mit zwei Punkten pro Block entlang der Kante. Erneut ausführen: Sie verschwindet wieder.
3. Unter **Dorf Infos** auf **Dorfgrenze anzeigen** klicken: Dieselbe Wand erscheint; der Button wird zu **Dorfgrenze ausblenden**. Erneuter Klick blendet sie aus. Befehl und Button müssen denselben Zustand verwenden.
4. Innerhalb des Dorfes darf kein internes 16×16-Gitter erscheinen. Gemeinsame Grenzen zweier Dörfer dürfen sich nicht doppelt überlagern. Zwölf Blöcke Sichtweite und veränderte Position prüfen.
5. **Dorf Infos** enthält weiterhin **Dorf vermessen** und startet den bekannten Scan; das Root-Menü enthält weder Chunk-Karte noch doppeltes Vermessen. `/bl map` öffnet kein Kartenmenü mehr; `/bl claim` funktioniert weiterhin.
6. Nach bestätigter Expansion folgt die Außenwand dem neuen Rand. Anzeige und Button claimen nichts und buchen keine Smaragde.
7. Normale Chatnachrichten bleiben weiß; Dorf-/Rangfarben bleiben erhalten. TPS und Konsole während der aktivierten Vollwand auf Fehler oder auffällige Lastspitzen prüfen.

Das Bus-Thema #240 wurde mit Alexanders Bestätigung **„Läuft alles, Stark!“** geschlossen. Die Sichtabnahme wurde zusätzlich direkt im Chat geliefert. Bedrock bleibt zurückgestellt.
