# Verifier v18 — Schematic-Pilot für Rathaus und Wohnhaus

Zielversion: **0.3.1-alpha.1**. v17 bleibt historisch unverändert; das abgenommene Bus-Thema **#240 bleibt geschlossen** und wird für diese Runde nicht erneut geöffnet.

## Automatisierte Kriterien

- Java-21-Clean-Build, `git diff --check` und alle **157 Tests** bestehen ohne Failure, Error oder Skip. Die tatsächlichen Test-XML-Ergebnisse werden ausgewertet.
- `src/main/resources/blueprints/rathaus/` und `.../wohnhaus/` enthalten jeweils `main.schem`, `blueprint.yml` und `source.yml`. Die Ressourcen im Fat-JAR sind byteidentisch; `.schem` wird nicht als Textvorlage expandiert.
- `original-sha256` belegt den ursprünglichen FAWE-Export, `content-sha256` den ausgelieferten Inhalt. Die tatsächlichen Dateien stimmen mit der Inhaltsprüfsumme überein. Beim Rathaus wurden nur leere Standard-Blockentitydaten des Lesepults entfernt.
- Rathaus hat exakt **99**, Wohnhaus exakt **102** Nicht-Luft-Blöcke. Positionen und vollständige `BlockData.getAsString()`-Werte entsprechen dem bisherigen Programmplan; erwartete Zahlen wurden nicht zur Fehlervertuschung angepasst.
- `blueprint.yml` enthält Größe, Anker, Rotationszentrum, Eingang, Kistenposition, Job-Site, Betten, `build_order: layered`, Blockzahl und unveränderte Kosten. Türen bestehen aus passenden unteren/oberen Hälften; Wohnhaus enthält zwei gültige Bettpaare; die Kistenposition bleibt frei.
- `SchematicBlueprintLoader` lehnt Entities sowie Tile-Entity-/Inventardaten ab. Papers Standardmetadaten aus ID, Blockposition und leeren `components` werden nicht mit solchen Nutzdaten verwechselt; jede weitere NBT-Information bleibt verboten. Fehler bei Hash, Kosten, Dimension, Tür, Bett oder Datei führen nur beim betroffenen Piloten zum Legacy-Fallback und nennen einen verständlichen Grund. Fehlende Standarddateien werden aus dem JAR wiederhergestellt, vorhandene Dateien nicht überschrieben.
- `BlueprintCatalog` steuert FAWE, Preview, Baustellenkiste, Job-Sites und Parzellengeometrie. Andere Gebäude verwenden weiterhin `BlueprintBlocks`. Keine neue Laufzeitbibliothek, keine SQL-Migration und keine Änderung an Kosten, Vorrat, Schutz, Claims oder Parzellen.
- Echte Paper-1.21.11-/FAWE-2.16.3-Läufe mit V11 und alter Config: Beide Piloten werden in allen vier Rotationen gebaut. Tatsächliche Blockzahlen und repräsentative Tür-, Bett-, Job-Site- und Richtungszustände werden über Serverbefehle geprüft; die Baustellenposition bleibt im Selftest frei.
- Mindestens ein Bau liegt in negativen Koordinaten. Alle acht Bauten warten mindestens 32 Sekunden ohne spätes FAWE-Ergebnis; TPS und sauberer Shutdown mit Exitcode 0 werden protokolliert.
- Eine isolierte ungültige Testkopie des Rathausplans fällt nach Neustart kontrolliert auf den Legacy-Plan zurück, während Wohnhaus als Schematic aktiv bleibt. Der Loader verändert dabei keine Weltblöcke. Anschließend wird die gültige Testkonfiguration wiederhergestellt.
- MockBukkit, RCON und Serverbefehle ersetzen keine sichtbare Abnahme durch Alexander. Keine Bauhütte, kein Builder-NPC, kein Bauhammer, keine aktive Bau-Queue, keine neuen Gebäudetypen und keine Webkarte.

## Live-Abnahme durch Alexander

1. Baumenü öffnen und **Rathaus** sowie **Wohnhaus** nacheinander auswählen. Die bekannten Kosten, Vorschau und Materialregeln bleiben unverändert.
2. Beide Piloten jeweils in **0°, 90°, 180° und 270°** platzieren. Dach, Wände und Innenblöcke entsprechen dem bisherigen Erscheinungsbild; kein Plan wird unbeabsichtigt durch den Legacy-Fallback ersetzt.
3. Eingang in allen vier Richtungen prüfen: Tür besteht aus zwei Hälften, zeigt in die erwartete Richtung und lässt sich normal öffnen/schließen.
4. Beim Rathaus das **Lesepult** prüfen. Beim Wohnhaus beide **vollständigen Betten** samt Kopf-/Fußteil und Ausrichtung prüfen; Betten bleiben nutzbar und werden nicht doppelt oder falsch zusammengesetzt.
5. Eine Baustelle bestätigen: Die **Baustellenkiste** befindet sich weiterhin innen bei `(2,1,3)` in der jeweils richtigen Rotation, ist frei zugänglich und überdeckt weder Tür, Bett noch Arbeitsblock.
6. Material wie bisher aus Inventar und Dorfvorrat einzahlen und den Bau abschließen. Kosten, Beiträge, Restmaterial, XP und Missionen verhalten sich unverändert.
7. In der Nähe einer Chunk-Grenze und einer persönlichen Parzelle platzieren: Claim-Prüfung, Fremdbesitz, Parzellenschutz und Abbruchverhalten bleiben unverändert.
8. Für den kontrollierten Fallbacktest keine Live-Datei editieren: Der Agent belegt diesen Pfad nur mit einer isolierten Testkopie. Auf dem Produktivserver bleiben beide gültigen Pilotdateien aktiv.
9. Konsole auf `Schematic-Blaupause aktiviert: RATHAUS · 99 Blöcke` und `WOHNHAUS · 102 Blöcke`, unerwartete Fallbacks, Fehler und späte FAWE-Ergebnisse prüfen.

**Technischer Stand:** 157 Tests und Clean Build bestanden, JAR-SHA256 `7cad16a8e5a60afa67615a331c21cda951378cfe0a443eaa1d968d83a6f20aa7`. Beide Paper-Läufe sind mit Exitcode 0 beendet: 1.000 reale Pilotpositionen plus 125 Legacy-Positionen ohne Abweichung. V11 und Fachdaten bleiben erhalten; nur reguläre Produktions-Zeitstempel wurden aktualisiert. Nachweise in `verifier/runs/2026-11-30-v18-build.log` und `2026-11-30-v18-server.log`. CI `46437808945` und Prerelease `v0.3.1-alpha.1` erfolgreich, Download-/Dist-/Produktiv-Hash identisch.

**Nachtrag:** Die initiale Produktivaktivierung erzeugte auf Paper 26.3 viermal `Unsupported key: minecraft:bed`; alpha.1 wird deshalb nicht als final abgenommen. Der Hotfix **0.3.1-alpha.2** ist in v19 geprüft, produktiv deployed und von Alexander live abgenommen. **#244 ist geschlossen**, #240 bleibt geschlossen. Der tatsächlich manuell geprüfte Umfang und die automatisierten Zusatznachweise stehen in `verifier/v19/acceptance.md` und `verifier/runs/2026-11-30-v19-acceptance.log`.
