# Verifier v30 — echte Schematics und Stufe-II-Gebäude

Zielversion: **0.3.8-alpha.1**, Bus-Thema **#257**. Ausgang 0.3.7-alpha.1/V13. Alexander hat den Plan einschließlich Startbalance ausdrücklich freigegeben.

## Automatisierte Kriterien

- Zehn reale Sponge-v3-Modelle mit Original-/Content-Hashes, Maßen und exakten Blockdaten; null Entities und ausschließlich leere Blockentity-Inventare im Original, keine Blockentitydaten im ausgelieferten Import.
- V14 speichert `blueprint_version` für Gebäude/Baustellen. Bestandsdaten bleiben `legacy-v1`; neue Baustellen und abgeschlossene Gebäude behalten exakt ihre aktuelle Version.
- Kisten-, Job-Site-, Bett-, Queue-, Kosten-, Parzellen-, Builder-, Hammer-, manueller und FAWE-Pfad verwenden die persistierte Version. Keine nachträgliche Änderung bestehender Gebäude.
- Vier Rotationen einschließlich Directional, Crafter, Holzachsen, Zäune/Glasscheiben, Mauern, Türen/Betten, offene Eingänge, Drehpunkt und negative Chunk-Koordinaten.
- Genau eine reservierte Baustellenkiste; physische Modellkisten werden in der Bauqueue nur an dieser Position ausgelassen. Falsche Materialien bleiben unzulässig.
- Farm II/Mine II mit freigegebenen Kosten/XP/Level, allgemeiner Bibliotheksforschung, Stufe-I-Voraussetzung und transaktionalem Start ohne Doppelabbuchung.
- Stufe-II-Arbeiter und exakte Erträge; Stufe-I-Werte, Nahrung, Offline-/Lagerregeln und Berichtssummen bleiben konsistent.
- Java-21-Clean-Build mit allen bestehenden und neuen Tests ohne Failure/Error/Skip; Paper 1.21.11/Java21 und Paper 26.3/Java25 mit realen Schematic-/Rotations-/Bauwegen.

## Live-Abnahme durch Alexander

Nach Build, beiden Paper-Matrizen, CI/Release und ausdrücklicher Deploy-Freigabe:

1. Bestandsgebäude behalten ihre bisherigen Kisten-, Arbeitsplatz- und Bettpositionen; keine alte 5×5-Struktur wird ersetzt.
2. Neue Modelle in der Vorschau rotieren, verschieben und bestätigen; Rathaus/Lagerhaus mit offenem Eingang, keine verschluckten Blöcke oder Geisterreste nach Abbruch.
3. Bauhütte mit Werker, eindeutiger Kiste und zwei Betten; Builder, Hammer, manuelle Hilfe und privilegierter FAWE-Bau bleiben getrennt und rechnen exakt ab.
4. Neue reale Betten in Wohnhaus II, Farm/Mine und Bauhütte: Menüs zeigen vorhandene/freie/belegte Plätze wahrheitsgemäß; beschädigte oder ungeladene Betten nicht als frei.
5. Forschung: Wohnhaus-II-Bestand bleibt; Farm II/Mine II benötigen Bibliothek, Level 4 und passende Stufe I. Kosten, Dauer, Status und Bauplanfreischaltung prüfen; Doppelklick ohne Doppelabbuchung.
6. Farm II und Mine II bauen, Arbeiter zuweisen und freigegebene Online-/Offline-Erträge, Nahrungsverbrauch und Lager-voll-Verhalten kontrollieren.
7. Regression: Schmiede bleibt vorerst Programmplan; Auto-Schalter, Schlafpause, Rechte und Bestandsproduktion bleiben erhalten.

**Technischer Stand:** Finaler Java-21-Clean-Build bestanden: **230 Tests, 0 Failures, 0 Errors, 0 Skips**. JAR-SHA256 `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`. Frischer Import ist mit allen ausgelieferten Ressourcen und der Testpalette bytegleich. Nachweise: `verifier/runs/2026-12-02-v30-build.log` und `verifier/runs/2026-12-02-v30-import.json`. **Paper 26.3/Java 25 bestanden:** 10 Modelle × 4 Rotationen, alle 40 Vollblockvergleiche einschließlich Luftvolumen, V13→V14 mit `legacy-v1`-Bestand, keine ERROR-/BlockLords-/Verifierfehler. Nachweis: `verifier/runs/2026-12-02-v30-paper263-server.log`. **26.3-Builder bestanden:** Bauhütte mit 257 echten `builderStep`-Blöcken, exakt 32 Holz/16 Stein/4 Smaragde ohne Materialrest, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1` und alle 258 Zielpositionen einschließlich reservierter Kiste korrekt. Nachweis: `verifier/runs/2026-12-02-v30-paper263-builder.log`. **Paper 1.21.11/Java 21 bestanden:** 10 Modelle × 4 Rotationen, alle 40 Vollblockvergleiche einschließlich Luftvolumen, V13→V14 mit `legacy-v1`-Bestand, keine ERROR-/BlockLords-/Verifierfehler; nach Relight-Abwicklung TPS 20,0 in der 1-Minuten-Sicht. Nachweis: `verifier/runs/2026-12-02-v30-paper121-server.log`. **1.21.11-Builder bestanden:** Bauhütte mit 257 echten `builderStep`-Blöcken, exakt 32 Holz/16 Stein/4 Smaragde ohne Materialrest, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1` und alle 258 Zielpositionen einschließlich reservierter Kiste korrekt. Nachweis: `verifier/runs/2026-12-02-v30-paper121-builder.log`. **Release bestanden:** Code-Commit `7e5dcafaf1d141d50cde371e35dd565ecfe70349`, CI `46971136696` grün, Prerelease/Tag `v0.3.8-alpha.1` auf diesem Commit; Build/Dist/öffentlicher Download hashgleich `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`. **Produktivdeployment bestanden:** Paper 26.3/Java 25, V14 integral/Foreign-Key-frei, zehn Modelle als `alexander-2026-12-02-v1`, Schmiede ausdrücklich Legacy, beide Dörfer ACTIVE und TPS 20,2/20,2/20,2. Alle 32 Bestandsgebäude und zwei COLLECTING-Baustellen bleiben `legacy-v1`; alte Fachdaten/Kerndaten erhalten, sechs Produktions-/Upkeep-Buchungen exakt abgeglichen. JAR-Hash und Config bestätigt. Nachweis: `verifier/runs/2026-12-02-v30-production.log`. Die Live-Abnahme folgt erst nach Alexanders tatsächlicher Prüfung.

**Erste Live-Befunde, noch offen:** Alexander meldet eine falsche Builder-Nummer in der automatischen Zuweisungsmeldung (Text nennt #12, tatsächlich/Kiste #24) sowie unzuverlässige Wegfindung bereits über etwa 20–25 Blöcke. Diese Rückmeldungen werden nicht als bestandene Abnahme gewertet und benötigen einen separaten Hotfix.

**Status:** Produktivdeployment technisch verifiziert; spielerische Live-Abnahme und die gemeldeten Builder-Befunde offen, #257 bleibt offen.
