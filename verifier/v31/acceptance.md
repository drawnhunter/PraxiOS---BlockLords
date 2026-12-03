# Verifier v31 — 0.3.8-alpha.2 Builder-/Tür-Hotfix

Ausgang: Produktivfeedback aus **#257** auf 0.3.8-alpha.1. Bibliothek #33, Wohnhaus II #34 und Bauhütte #35 wurden abgeschlossen, aber Builder-Navigation, Tür-Weltabgleich und Nummernanzeige waren fehlerhaft.

## Umfang

- Spielerhinweise verwenden `Resident.displayLabel()` (zum Beispiel Olaf #24); interne Worker-IDs sind nur noch ausdrücklich so bezeichnete Diagnosewerte.
- Türen gelten trotz verändertem `open`/`powered` als gebaut. Material, Ausrichtung, Hälfte und übrige strukturelle Blockdaten bleiben verbindlich.
- Ein **fester sicherer Außenposten je Baustelle** ersetzt wechselnde Standplätze. Vier Kandidaten um das Queue-Footprint, Auswahl nach Sicherheit/Nähe und einmalig berechneter Reichweite bis zum weitesten Modellblock. Temporäres priorisiertes Paper-Movement-Goal hält den Posten und wird bei Pause/Schlaf/Abschluss entfernt.
- Zielhöhe ist ausdrücklich unbegrenzt. Kein Welthöhen-Scan, automatisches Teleportieren oder Chunk-Laden; bewusster Rückruf an denselben Posten bleibt erhalten.
- Standard-Path-Timeout 600 statt 100 Ticks. Produktiv muss diese eine Config-Zeile beim späteren Deployment kontrolliert aktualisiert werden.
- Forschung verlangt eine fertige Bibliothek. Bibliothekskiste und Dorfmenü öffnen denselben Katalog; bestehende Projekte bleiben erhalten.

## Automatisierte Kriterien

- Geöffnete/Redstone-geschaltete Tür bleibt nach erneutem Builderstart gebaut, wird nicht erneut als Ziel/Hologramm gewählt und verursacht keine Doppelbuchung.
- Falsches Material, falsche Ausrichtung oder Türhälfte bleiben blockiert.
- Unbegrenzte Zielhöhe bei modellabhängig begrenzter horizontaler Reichweite; tiefe Kellerstände und Footprint-Stände bleiben verboten.
- Standplatz-Hitbox und reale NPC-Hitbox dürfen den Zielblock nicht schneiden. Kollision/unsicherer Stand pausiert ohne Blockverbrauch oder Tod und entfernt das Goal; erst bewusster Rückruf an denselben Posten setzt den Bau fort.
- Zuweisung nennt Name/Bewohnernummer; FIFO, Worker-ID und Auto-Schalter unverändert.
- Forschung ohne Bibliothek abgelehnt, nach Bau über Dorfmenü und reale Kisteninteraktion geöffnet.
- Schlaf, Auto=false, Pause/Fortsetzen, Hammer/manuelle Hilfe/FAWE, Material und Abschluss ohne Regression.

## Technischer Stand 2026-12-03

- Java-21-Clean-Build bestanden: **234 Tests, 0 Failures, 0 Errors, 0 Skips**.
- Build-/Testprotokoll: `verifier/runs/2026-12-03-v31-build.log`.
- Build-JAR-SHA256: `60ebbae4bd293b321e1cd03aefaad4245f826f277e5ed560ca9e6a80a2d7db27`.
- Gezielte Vortests: 49 Tests ohne Failure/Error/Skip. Der Gesamtbuild ist maßgeblich.
- **Paper 26.3/Java 25 bestanden:** NPC-Laufweg 21,3036 Blöcke, fester Posten über den gesamten Bau, Kollisionspause ohne Block/Tod mit manuellem Rückruf, Tür-Wiederstart, 455 BUILDER-Blöcke/1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper263-navigation.log`.
- **Paper 1.21.11/Java 21 bestanden:** NPC-Laufweg 21,2980 Blöcke, fester Posten über den gesamten Bau, Kollisionspause ohne Block/Tod mit manuellem Rückruf, Tür-Wiederstart, 455 BUILDER-Blöcke/1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper121-navigation.log`.
- **CI/Release bestanden:** Code-Commit `31b1c7588fd1d58c2e3a5396f57577ba4aa0e13b`, CI `47063252177` grün; Prerelease `v0.3.8-alpha.2` auf diesem Commit; Build/Dist/Download/Produktiv-JAR hashgleich `60ebbae4bd293b321e1cd03aefaad4245f826f277e5ed560ca9e6a80a2d7db27`.
- **Produktivdeployment bestanden:** Paper 26.3/Java 25, beide Dörfer ACTIVE, Chunks 40/41, V14 integral/Foreign-Key-frei und unverändert. 24 Bewohner, 35 Gebäude und eine COLLECTING-Baustelle erhalten; keine neuen Audits, Produktionsbuchungen oder Bewohneränderungen. JAR hashgleich, Config bytegleich. Nachweis: `verifier/runs/2026-12-03-v31-production.log`.
- **Damit sind beide Paper-Matrizen und das Produktivdeployment bestanden.** Die sichtbare Live-Abnahme durch Alexander steht noch aus; #257 bleibt offen.

## Erforderliche echte Paper-Nachweise

1. Ein registrierter NPC startet mindestens 20 Blöcke entfernt und nähert sich real um mindestens 10 Blöcke, bevor der erste Builderblock entsteht.
2. Der normale `BuilderService`-Tick baut die reale Bibliothek einschließlich hohem Dach vom sicheren, horizontal nahen Basisstand; der Verifier verwendet dafür keine direkten `builderStep`-Aufrufe.
3. Beide gebauten Türhälften werden während des Baus geöffnet und powered gesetzt; Pause/Wiederstart darf weder Queuezustand noch Ziel/Hologramm zurücksetzen.
4. Vollständiger V31-Blockvergleich der Bibliothek: alle strukturellen Modellblöcke und Luftpositionen, zusätzlich genau die berechnete Reservekiste; nur bei korrekten Türen dürfen die im Test veränderten `open`/`powered`-Zustände abweichen. Materialreste null, Builder-Audits exakt gleich Queuegröße und genau ein Abschluss.
5. V14 integral/Foreign-Key-frei, Version `alexander-2026-12-02-v1`, kein ERROR/FAILED/Mismatch.

## Live-Abnahme durch Alexander nach Deployment

1. Automatische Zuweisung nennt den tatsächlichen Bewohner (zum Beispiel Olaf #24), nicht die interne Worker-ID.
2. Builder aus etwa 20–25 Blöcken Entfernung laufen lassen: kein vorzeitiger Wegfehler, kein ständiges Wechseln des Laufpunkts; bewusstes Rufen bleibt weiterhin möglich.
3. Reale Bibliothek oder ein anderes hohes Modell bauen: Der Builder darf Dachblöcke von einem sicheren, horizontal nahen Bodenplatz setzen und soll ohne manuelle Dachhilfe abschließen.
4. Während des Baus eine fertige Tür öffnen und den Builder erneut starten/rufen: kein neuer Türgeist, keine Doppelbuchung und kein erneutes Bauen der vorhandenen Hälften.
5. Forschung ohne Bibliothek bleibt verständlich gesperrt; nach dem Bau öffnen Bibliothekskiste und Dorfmenü denselben Katalog. Laufende Projekte bleiben erhalten.
6. Kurz Auto=false, Schlafpause, Hammer/manuelle Hilfe und Materialreste auf Regression prüfen. FAWE nur wenn im Live-Test gewünscht; kein erneuter Sichtnachweis wird aus automatisierten Läufen abgeleitet.

## Getrennte Folgeschritte

Arbeitsplatzitems mit direkter Bewohnerwahl, Kostenbalance sowie echte Gebäude-Upgrades/Bibliothek II mit internen Mini-Baustellen sind nicht Bestandteil dieses Hotfixes. Holzfäller 0.3.9 bleibt nach der stabilisierten 0.3.8-Runde und vor Militär geplant.

**Status:** Java-21-Clean-Build, beide Paper-Matrizen, CI/Release und Produktivdeployment bestanden; sichtbare Live-Abnahme durch Alexander steht noch aus. #257 bleibt offen.
