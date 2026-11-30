# Verifier v20 — Platzierungs- und Tab-UX

Zielversion: **0.3.1-alpha.3**. Diese kleine Runde behebt die drei UX-Beobachtungen aus der abgenommenen alpha.2. Die Integration weiterer eigener Schematics bleibt ausdrücklich zurückgestellt, bis Alexander Stil, Anzahl und Größe der Modelle final festgelegt hat. Es gibt keine Backports oder neue Altversionsmigration.

## Automatisierte Kriterien

- Java-21-Clean-Build, `git diff --check` und alle **165 Tests** bestehen ohne Failure, Error oder Skip. Die tatsächlichen Test-XML-Ergebnisse werden ausgewertet; `plugin.yml` im Fat-JAR enthält exakt `0.3.1-alpha.3`.
- `ChunkGeometry.rotateAroundCenter` berechnet einen ganzzahligen zentralen Blockpivot aus den tatsächlichen X/Z-Grenzen des Katalogs. Vier aufeinanderfolgende 90°-Drehungen erhalten Welt und Y, halten den Pivot an derselben Weltposition und führen zum Ausgangsort zurück. Rechteckige Pläne und negative Offsets sind ebenfalls geprüft.
- Die zentriert rotierte Vorschau wird durch `ConstructionService` bestätigt. Persistierte `BuildLocation`, Rotation und Baustellenkiste müssen den konkret erwarteten Koordinaten entsprechen. `FaweBuilder`, Kosten, Schutz, Claims und Parzellenregeln bleiben unverändert.
- Die Vorschau verwendet `sendMultiBlockChange` mit denselben validierten Zielpositionen und rotierten Blockdaten wie zuvor. Ein `PlayerMock` zeichnet die tatsächlichen Pakete auf. Ein echtes `PlayerMoveEvent` frischt sie erst nach zehn Ticks erneut auf, nicht bei jedem Bewegungs-Event und nicht ohne aktive Vorschau. Die reale Welt bleibt unverändert.
- `PlayerMoveEvent` löst keine Datenbank-, Chunk-Lade- oder Welt-Schreibzugriffe aus. Es gibt keinen permanenten Preview-Scheduler. Die clientseitige Sichtbarkeit wird zusätzlich von Alexander im Java-Spiel abgenommen und nicht aus MockBukkit abgeleitet.
- `/bl build`, `preview`, `storage`, `workers`, `research` und tiefere Adminbefehle liefern die tatsächlich akzeptierten Unterbefehle und Enum-Werte. Präfixfilterung und Adminrechte werden direkt über den realen Tab-Callback geprüft. Bestehende Bestätigungen und Mitgliederbefehle bleiben erhalten.
- Keine neue Laufzeitbibliothek, SQL-Migration oder Änderung an `.schem`, `blueprint.yml`, Kosten, Gebäudefunktionen, Claims, Parzellen oder Schutzregeln. Die Schematic-Dateien und ihre Inhaltsprüfsummen bleiben byteidentisch.
- Echte Kontroll läufe auf Paper 1.21.11/Java 21 und Paper 26.3/Java 25: beide Piloten aktiv, direkter FAWE-Kontrollbau, keine neuen BlockLords-Fehler, kein `Unsupported key`, kein unerwarteter Legacy-Fallback und keine späten FAWE-Ergebnisse. Diese Kontrollen ersetzen nicht die neuen UX-Tests und keine manuelle Clientabnahme.
- Erst nach Clean Build, Tests und Paper-Kontrollen erfolgen Push, CI, Prerelease und Deployment. Build, Dist, Download und Produktiv-JAR müssen denselben SHA256 besitzen. Backups und Datenintegritätsprüfungen bleiben trotz Testserver erhalten.

## Live-Abnahme durch Alexander

1. Eine ausreichend freie Vorschau platzieren und viermal um 90° drehen: Der mittige Bereich bleibt stehen; nach vier Drehungen ist die ursprüngliche Ausrichtung wiederhergestellt. Keine große freie Drehfläche um einen Eckanker mehr erforderlich.
2. Während des Verschiebens und Drehens auf Geisterblöcke stellen und durch die Vorschau laufen: Kurz überschriebene Blöcke werden zeitnah erneut angezeigt. Nach Abbrechen bleibt die reale Welt unverändert.
3. Eine zentriert rotierte Vorschau bestätigen und mit Material aus Inventar/Dorfvorrat abschließen: Tür, Kiste und Gebäude entsprechen der Vorschau; Kosten, XP und Schutzverhalten bleiben unverändert.
4. Tab-Vervollständigung prüfen: `/bl build f…` ergänzt `fund`, `/bl build preview …` schlägt Gebäudetypen vor, `/bl storage withdraw …` schlägt Ressourcen vor; auch `workers`, `research` und berechtigte Admin-Unterbefehle prüfen.
5. Konsole auf alpha.3, beide Piloten, keine neuen BlockLords-Fehler, kein `Unsupported key`, keinen unerwarteten Fallback und keine späten FAWE-Ergebnisse prüfen.

**Technischer Stand:** Java-21-Clean-Build in 6m 1s mit **165 Tests ohne Failure, Error oder Skip** bestanden; `git diff --check`, JAR-Version und Schematic-Ressourcen geprüft. JAR-SHA256: `ac8691761fd595d04dfd85627313308b4ff4c5cf8a1bae8639e40d586f5b2179`. Paper 1.21.11 und Paper 26.3 sind jeweils mit Rathaus 90°/99 Blöcken, Wohnhaus 270°/102 Blöcken, allen 250 Kontrollpositionen, 32 Sekunden ohne späte Ergebnisse, sauberem Shutdown und unveränderten V11-Fachdaten bestanden. Kein `Unsupported key`, kein unerwarteter Legacy-Fallback und keine neuen BlockLords-Fehler. Verworfene Infrastrukturversuche durch neue Chunks, falsche Konsolendekodierung und ein vorbereitendes `fill` sind in `DEVLOG.md` dokumentiert und zählen nicht als bestanden. Der bestandene 26.3-Lauf nutzt die etablierten v19-Positionen ohne `fill`.

**CI und Produktivstand:** CI `46500776597` und Prerelease `v0.3.1-alpha.3` erfolgreich; Build, Dist, Download und Produktiv-JAR sind hashgleich. alpha.3 ist auf Paper 26.3/Java 25 aktiv, beide Piloten und Dörfer bleiben aktiv, TPS 20,1/20,1/20,1. Pre-/Post-Snapshots haben Integrität `ok`, keine Foreign-Key-Verletzung, Schema V11 und 40/41 Chunks. Vier reguläre Offline-Produktions-/Upkeep-Transaktionen wurden exakt mit Lager und Produktionssummen abgeglichen; alle übrigen Fachdaten bleiben unverändert. Nachweis in `verifier/runs/2026-11-30-v20-production.log`. Die sichtbare Abnahme wurde in **#245** erteilt; #240/#244 bleiben geschlossen.

## Abnahmeergebnis

**0.3.1-alpha.3 ist von Alexander im Java-Spiel abgenommen; #245 ist geschlossen.** Alexander meldet „Alles Sauber!“ und bewertet die wiederkehrenden Preview-Blöcke als „absolut perfekt“. Weitere Verbesserungen sind an dieser Stelle nicht erforderlich.

- Zentriertes Drehen, Ablehnen, Bestätigen und weitreichende Tab-Vervollständigung sind sichtbar bestätigt. Nicht jeder Befehl wurde einzeln manuell getestet; die Optionsmatrix bleibt durch die direkten Tab-Callback-Tests abgedeckt.
- Kurzzeitig verschwundene Geisterblöcke sind tatsächlich wieder erschienen.
- Minenbaustelle #17 wurde mit `{HOLZ=16, STEIN=32, SMARAGD=4}` bestückt und mit 102 Blöcken in 754 ms als Mine #15 abgeschlossen. Die Kollisionsprüfung funktionierte.
- Abschließende Konsole: alpha.3 aktiv, TPS 20,0/20,0/19,9, keine neuen BlockLords-Exceptions, kein `Unsupported key`, kein unerwarteter Fallback und keine späten FAWE-Ergebnisse.
- Die einzelne POI-Meldung betraf den Schmiedetisch, den Alexander selbst an eine andere Stelle im Raum versetzt hat. Die provisorische Vorlage platziert ihn direkt vor der Eingangstür. Damit liegt kein Pluginfehler vor; für das spätere Schematic-Layout ist der freie Türweg notiert.

Details stehen in `verifier/runs/2026-11-30-v20-acceptance.log`.
