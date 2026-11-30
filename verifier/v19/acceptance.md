# Verifier v19 — Paper-26.3-Hotfix für Standard-Blockentity-Metadaten

Zielversion: **0.3.1-alpha.2**. Der Schematic-Pilot aus v18 bleibt unverändert. alpha.1 wurde nach den erfolgreichen Java-21- und Paper-1.21.11-Tests veröffentlicht und zunächst deployt, erzeugte aber auf Paper 26.3 viermal `Unsupported key: minecraft:bed`. Diese Runde behebt ausschließlich diesen Kompatibilitätsfehler.

## Automatisierte Kriterien

- Java-21-Clean-Build, `git diff --check` und alle **159 Tests** bestehen ohne Failure, Error oder Skip. Die tatsächlichen Test-XML-Ergebnisse werden ausgewertet. Die Projektversion ist ausdrücklicher Input von `processResources`; `plugin.yml` im Fat-JAR muss exakt `0.3.1-alpha.2` enthalten.
- Die bereits durch alpha.1 ausgelieferte Wohnhaus-Datei wird nur bei exakt bekanntem SHA256 und unveränderter `blueprint.yml` mit Backup auf die bereinigte Datei aktualisiert. Veränderte Nutzerdaten werden nicht überschrieben. Diese Ressourcenmigration ist keine SQL-Migration.
- `SchematicBlueprintLoader` prüft die tatsächlich vorhandenen Tile-Entity-Einträge über `LinearClipboard.getTileEntities()` und ruft für die Validierung nicht mehr `getFullBlock()` oder die alte NBT-Konvertierung auf. Es gibt keine neue Abhängigkeit, SQL-Migration oder Änderung an Bauplänen und Spielregeln.
- Gespeicherte Blockentity-Einträge und Entities sind verboten. Die vier leeren Standard-Bett-Tags aus dem Wohnhaus-Export wurden ohne Änderung der Blockzustände entfernt; `original-sha256` bleibt erhalten, `content-sha256` beschreibt die bereinigte Datei. Alle weiteren NBT-Zusatzdaten werden abgelehnt und führen nur beim betroffenen Piloten zu einem verständlich protokollierten Legacy-Fallback.
- Die alpha.1-Fehler werden auf dem isolierten **Paper 26.3/Java 25** reproduziert. Derselbe Server muss mit alpha.2 beide Schematics ohne `Unsupported key` oder andere neue BlockLords-Fehler aktivieren.
- Auf Paper 1.21.11 und Paper 26.3 werden beide Piloten in allen vier Rotationen gebaut. Alle **1.000 Positionen** einschließlich erwarteter Luft, Türen, Betten und Lesepult stimmen. Der isolierte Legacy-Lauf prüft weitere **125 Positionen**.
- Mindestens 32 Sekunden ohne späte FAWE-Ergebnisse, sauberer Shutdown mit Exitcode 0 und keine neue Migration oder Änderung an V11-Fachdaten. Reguläre Produktions-Zeitstempel sind davon getrennt.
- alpha.2 wird erst nach erfolgreichem Clean Build, Unit-Tests, Paper-1.21.11-/26.3-Läufen und GitHub-CI veröffentlicht und deployt. Build, Dist, Download und Produktiv-JAR müssen denselben SHA256 besitzen.
- Produktiv bestätigen das Startlog beide Piloten mit 99/102 Blöcken, kein Legacy-Fallback und **kein `Unsupported key`**. Bestehende fremde Warnungen von JNA/Termux, Essentials oder AuthMe werden nicht als neue BlockLords-Fehler gewertet.
- MockBukkit und RCON sind keine sichtbare Abnahme durch Alexander. Keine Bauhütte, kein Builder-NPC, kein Bauhammer, keine aktive Bau-Queue und keine Webkarte.

## Live-Abnahme durch Alexander

1. **Rathaus und Wohnhaus** jeweils in **0°, 90°, 180° und 270°** platzieren. Das bekannte Erscheinungsbild und die bisherigen Kosten bleiben erhalten.
2. Eingang und Richtung prüfen: Beide Türhälften sind vorhanden, öffnen/schließen normal und zeigen in die korrekte Richtung.
3. Beim Rathaus das **Lesepult** prüfen. Beim Wohnhaus beide vollständigen Betten samt Kopf-/Fußteil und Ausrichtung prüfen.
4. Eine Baustelle bestätigen: Die **Baustellenkiste** bleibt innen bei `(2,1,3)` in korrekter Rotation, ohne Tür, Bett oder Arbeitsblock zu überdecken.
5. Material aus Inventar und Dorfvorrat einzahlen und den Bau abschließen. Kosten, Beiträge, Restmaterial, XP und Missionen verhalten sich unverändert.
6. In der Nähe einer Chunk-Grenze und einer persönlichen Parzelle platzieren: Claim-Prüfung, Fremdbesitz, Parzellenschutz und Abbruchverhalten bleiben unverändert.
7. Keine Live-Datei für den Fallbacktest editieren. Dieser Pfad ist ausschließlich in der isolierten Testumgebung nachgewiesen.
8. Konsole auf beide aktivierten Piloten, **kein `Unsupported key`**, keinen unerwarteten Legacy-Fallback und keine späten FAWE-Ergebnisse prüfen.

**Technischer Stand:** alpha.1-Fehler auf Paper 26.3 reproduziert; 159 Tests und Clean Build bestanden. Beide vollständigen Bauläufe bestehen mit je 1.125 geprüften Positionen und sauberem Shutdown: Paper 1.21.11 (`verifier/runs/2026-11-30-v19-paper121-server.log`) und Paper 26.3 (`verifier/runs/2026-11-30-v19-paper263-server.log`). Kein `Unsupported key`, V11 und Fachdaten bleiben erhalten. CI `46453134157` und Prerelease `v0.3.1-alpha.2` erfolgreich, Build-/Dist-/Download-/Produktiv-Hash identisch. alpha.2 ist produktiv aktiv; Migration und Backup bestätigt, Integrität `ok`, 40/41 Chunks und keine neue SQL-Migration. Details in `verifier/runs/2026-11-30-v19-production.log`.

## Abnahmeergebnis

**0.3.1-alpha.2 ist von Alexander im Java-Spiel abgenommen; #244 ist geschlossen.** Alexander bestätigt den fertigen Wohnhaus-Bau und den Abschluss der Runde ausdrücklich mit „dann sind wir durch“. #240 bleibt geschlossen.

- Rathaus live in 180°: Baustelle #13, `{HOLZ=32, STEIN=16}`, `PASTE-b24ec653` mit 99 Blöcken in 799 ms und `BUILDING_COMPLETED`. Alexander bestätigt Erscheinungsbild, Vorrat, Kiste und funktionierende Tür.
- Wohnhaus live in 0°: Baustelle #14, `{HOLZ=32, STEIN=16}`, `PASTE-e59caf1d` mit 102 Blöcken in 203 ms und `BUILDING_COMPLETED`. Alexander bestätigt den fertigen Bau und die abgeschlossene Runde.
- Die übrigen Rotationen wurden auf Alexanders ausdrückliche Entscheidung nicht noch einmal manuell gebaut. Alle vier Rotationen beider Piloten und der kontrollierte Fallback bleiben durch die beiden automatisierten Paper-Läufe belegt. Nicht separat live ausgeführte Listenpunkte werden nicht als einzelne manuelle Nachweise ausgegeben.
- Abschließende Konsole: ausschließlich alpha.2 aktiv, TPS 20,0/20,0/20,0, kein `Unsupported key`, kein unerwarteter Legacy-Fallback, keine neuen BlockLords-Exceptions und keine späten FAWE-Ergebnisse.
- Separat für eine spätere UX-Planung notiert: Drehung um den sichtbaren Gebäudemittelpunkt, kurzzeitig fehlende clientseitige Preview-Blöcke beim Verschieben und tiefere Tab-Vervollständigung ab dem zweiten Befehlswort. Alexander bestätigt die beiden Preview-Punkte als nicht blockierende Komfortverbesserungen; die Tab-Beobachtung ist die letzte Anmerkung dieser ansonsten abgeschlossenen Runde.

Details und zeitliche Einordnung stehen in `verifier/runs/2026-11-30-v19-acceptance.log`.
