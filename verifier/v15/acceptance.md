# Verifier v15 — Chunk-Claims und persönliche Chunk-Parzellen

Zielversion: **0.3.0-alpha.1**, nach bestätigter alpha.2 und geschlossenem #239. v14 bleibt historisch unverändert. Konzept: **v0.7**.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle bisherigen und neuen Tests ohne Failure/Error/Skip.
- `ChunkKey` verwendet `floorDiv`, auch bei negativen Koordinaten. Die kleinste Claim-Einheit ist ein Chunk mit 16×16 Blöcken und voller Höhe.
- Neue Gründung schreibt Dorf, Landherr und exakt 49 Start-Chunks atomar. Keine doppelten oder global kollidierenden Chunks.
- V10→V11 übernimmt jeden vom bisherigen Zylinder berührten Chunk, ohne die alte Schutzfläche zu verkleinern. Wiederholung ist idempotent; Konflikt zwischen Dörfern bricht ohne Überschreibung ab.
- Migration verändert Landherr, Mitglieder, Einladungen, Chat-Auswahl, Lager, Bewohner, Missionen und Produktionsdaten nicht und erzeugt keine rückwirkenden Parzellen oder Kosten.
- `/bl claim` und `/bl map` verwenden denselben Service. Die 7×7-Java-Karte zeigt eigenes/fremdes Dorf, Altbesitz, Parzelle und claimbare Chunks; Bestätigung nennt Preis und Limit.
- Nur Landherr claimt, nur orthogonale Verbindung, kein automatischer Claim durch Bewegung, einzelne Blöcke oder fertige Gebäude. Kein unsicheres Unclaimen in dieser Version.
- Level-Limits und Expansionspreise folgen den validierten Config-Stufen bis 256 Chunks. Der Preis steigt mit der Expansionsanzahl; kein Level-Up verteuert rückwirkend einen Chunk.
- Smaragdabbuchung und Chunk-Einfügung sind atomar. Fehlender Bestand, Limit, Kollision, Doppelklick und Konkurrenz erzeugen keine Teilbuchung.
- Persönliche Parzellen verwenden nur bereits geclaimte Chunks. Nur Landherr weist einem dortigen Bürger/Gefolgsmann zu; Glocke, Altbesitz, fremder Blockbesitz und registrierte Gebäude/Baustellen bleiben geschützt.
- Besitzer kann bei bestehender Mitgliedschaft bauen, interagieren und eigene Container nutzen; andere Mitglieder erhalten keinen automatischen Privatzugriff. Admin-Bypass bleibt erhalten.
- `FORMER` erlaubt sieben Tage Abholen ohne Blockänderung; nach Frist gibt es keine automatische Löschung. Erst bestätigte Freigabe setzt `RELEASED`. Physische Inhalte und `block_ownership` bleiben erhalten.
- Austritt, Entfernung, Downgrade, Rejoin und Reaktivierung aktualisieren Mitgliedschaft und Parzellenstatus atomar; Audit enthält Zuweisung, Fristbeginn, Reaktivierung und Freigabe.
- `sameZone` schützt private Grenzen gegen Kolben/Flüssigkeiten/Hopper. FAWE darf keine fremde persönliche Parzelle schneiden; vorhandene Explosions-/Feuer-/Mob-Schutzregeln bleiben aktiv.
- Dorftransfer überträgt keine persönliche Parzelle; Dorfauflösung mit nicht freigegebenen Parzellen wird ohne Datenverlust verweigert.
- Echter Paper-1.21.11-/FAWE-Lauf mit V10→V11, `/bl claim`, `/bl map`, `/bl plot`, bisherigen Befehlen, keinem Pluginfehler, keinem späten Ergebnis und sauberem Shutdown mit Exitcode 0.
- Keine neue Abhängigkeit, keine Bedrock-Sichtabnahme und keine Behauptung bereits fertiger Erkundungs-/Turm-/Gründungsquests für Chunk-Punkte. Diese Ideen bleiben separat für spätere Freischaltquellen vorgesehen.

## Live-Abnahme durch Alexander

1. Neue Gründung beziehungsweise Bestand prüfen: 7×7-Chunks, keine fremde Überschreibung und keine fehlende alte Schutzfläche.
2. `/bl map` am Dorfrand öffnen und `/bl claim` verwenden: Verbindung, Vorschau, Limit, Preis und Bestätigung prüfen. Smaragde werden genau einmal abgebucht.
3. Nicht angrenzender, fremder oder bereits geclaimter Chunk wird ohne Buchung abgelehnt; fehlende Smaragde erzeugen keinen Teil-Claim.
4. Landherr weist einen freien geclaimten Chunk als Parzelle zu. Besitzer kann bauen und eigene Container verwenden; andere Mitglieder bleiben ausgeschlossen.
5. Glocke, Altparzelle, fremder Blockbesitz und Gebäude-/Baustellen-Footprints dürfen nicht zugewiesen oder durch FAWE überschrieben werden.
6. Nach Austritt/Entfernung kann der frühere Besitzer seine Inhalte während der Frist ohne Bau-/Abbaurecht erreichen. Kein automatisches Löschen nach Fristablauf.
7. Rejoin reaktiviert die Parzelle ohne neue Zuweisung. Erst nach Frist und erneuter Bestätigung wird freigegeben; Besitzdaten und physische Inhalte bleiben erhalten.
8. Neustart erhält Chunks, Parzellen, Chat-Auswahl und bisherige Spielregeln. Kein Ortswechsel verändert die Chat-Dorfwahl.

Das neue Bus-Thema bleibt bis zu Alexanders Bestätigung offen. Die vollständige Abnahmeliste wird zusätzlich direkt im Chat geliefert. Bedrock bleibt zurückgestellt.
