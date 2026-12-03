# Verifier-Index

Dieser Index ist append-only. Jede Version erhält eigene Kriterien und reproduzierbare Prüfschritte.

## v1 — 2026-11-25

- Datei: `verifier/v1/acceptance.md`
- Zweck: Reparatur von Glocken-/Build-Flow, Bewohnernamen, Mine-Sichtbarkeit, Bauplanfeld, Türen und Betten.
- Prüfungen: statische Regeln, Unit-Tests, echter Paper-Start, FAWE-Bau und Blockstate-Nachweise.
- Laufprotokolle: `verifier/runs/`; jeder Lauf wird mit Zeit, Kommando, Exitcode und Ergebniswerten ergänzt.

## v2 — 2026-11-25

- Datei: `verifier/v2/acceptance.md`
- Zweck: P0/P1 aus Bus #230 — eindeutige Bewohnernummern, Verlustverwaltung, Kistenposition, `/bl`, Kompass, Level-/Arbeiterinfo und Hotbar ohne Offhand-Verlassen.
- Prüfungen: Batch- und Persistenztests, V5→V6-Upgrade, Unit-Tests, echter Paper-Start, Baustellenkiste und FAWE-Ausschluss.

## v3 — 2026-11-25

- Datei: `verifier/v3/acceptance.md`
- Zweck: Live-Hotfix aus Chat/Screenshots — Thread-sichere Kistenmaterialien, Eingangskiste, Menü-/Log-Korrekturen und Bewohneraktionen.
- Prüfungen: Contribute/Fund, Eingangsrotation, Identitätsreparatur, sichere Versammlung, Entfernen ohne Entity-Tod sowie Paper-/FAWE-Lauf.

## v4 — 2026-11-25

- Datei: `verifier/v4/acceptance.md`
- Zweck: Kistenschutz und bewusster Abbruch, Kiste innen, Komposter-/Job-Site-Position, Arbeiterlimit und Dorfinfos/XP.
- Prüfungen: Schutz und Itemrückgabe, Rotation, Arbeiterlimit, alte Config ohne Limit, vollständiger Build und Paper-/FAWE-Lauf.

## v5 — 2026-11-26

- Datei: `verifier/v5/acceptance.md`
- Zweck: Lagerlogik und direkte Lagerbedienung, Bettscan, Arbeiterdetail und Kisten-Zurück.
- Prüfungen: voller/leerer/normaler Lagerpfad, Links-/Rechtsklick-Mapping, vollständiger Build und Paper-/FAWE-Lauf.

## v6 — 2026-11-26

- Datei: `verifier/v6/acceptance.md`
- Zweck: Kapazität pro Ressource statt globalem Gesamtlimit.
- Prüfungen: getrennte Einlagerungs-/Produktionskapazitäten, voller/leerer/normaler Lagerpfad, vollständiger Build und Paper-/FAWE-Lauf.

## v7 — 2026-11-26

- Datei: `verifier/v7/acceptance.md`
- Zweck: Persönliche und gemeinsame Missionen mit echtem Fortschritt, Erst-XP, kostenlosem Ersetzen und angepinntem nächsten Schritt.
- Prüfungen: V6→V7-Upgrade, Lager-/Baustellenereignisse, Idempotenz, Mehrspieler, Wiederholungs-XP, Config-Defaults, MockBukkit-Menüfluss und Paper-/FAWE-Lauf.

## v8 — 2026-11-26

- Datei: `verifier/v8/acceptance.md`
- Zweck: Aktiv-Markierung von Missionen und normale Bearbeitung des eigenen Inventars im Lager.
- Prüfungen: Glint und Aktiv-Text, Bottom-Klicks/Drags, Shift-Einlagerung, obere Vorrat-Aktionen, Duplikatschutz und Paper-/FAWE-Lauf.

## v9 — 2026-11-26

- Datei: `verifier/v9/acceptance.md`
- Zweck: Einwanderung mit persistenter Wartezeit und atomarer Aufnahme sowie strukturierte Produktionsbilanz.
- Prüfungen: V7→V8-Upgrade, Bett-/Arbeitsplatzvoraussetzungen, Idempotenz, Tod/Retry, Identitätsvergabe, Offline-Grenze, Ruhezustand, Nahrungskapazität und Paper-/FAWE-Lauf.
- Produktivnachweis: `verifier/runs/2026-11-26-v9-production.log`; konsistente Pre-/Post-Snapshots mit Integrität `ok`, zwei Dörfern und Schema V7→V8. Visuelle Abnahme in Bus #235 offen.

## v10 — 2026-11-27

- Datei: `verifier/v10/acceptance.md`
- Zweck: Atomarer Retry nach Ablehnung/Tod, verständliche Produktionswerte inklusive Nahrungs-Netto und Konsolenspiegelung des Login-Berichts.
- Prüfungen: Snapshot-Atomarität, regulärer Prüflauf während Retry, vollständige/teilweise/fehlende Einlagerung, alte V8-Pausentexte, Spieler-/Logger-Gleichheit, vollständiger Build und Paper-/FAWE-Lauf.
- Laufprotokolle: `verifier/runs/2026-11-27-v10-server.log` und `2026-11-27-v10-production.log`; 89 Tests ohne Failure/Error/Skip, CI `46067863420`, Release-/Produktiv-Hash und konsistente V8-Snapshots geprüft. Visuelle Restabnahme in #235 offen.

## v11 — 2026-11-27

- Datei: `verifier/v11/acceptance.md`
- Zweck: Abgelaufene Dorfvermessung darf den 60-Sekunden-Retry nicht verändern; Netto-Aufschlüsselung und Arbeitszyklus-Erklärung gelten für alle Ressourcen.
- Prüfungen: Kontrollierte Scanner-Uhr, erhaltener Retry und Ankunft nach Refresh, atomare Entscheidungen, Netto bei Nahrung/Weizen/Stein, Login-/Logger-Text, vollständiger Build und Paper-/FAWE-Lauf.
- Laufprotokolle: `verifier/runs/2026-11-27-v11-server.log` und `2026-11-27-v11-production.log`; 90 Tests ohne Failure/Error/Skip, CI `46077094135`, Release-/Produktiv-Hash und konsistente V8-Snapshots geprüft. Visuelle Restabnahme in #235 offen.

## v12 — 2026-11-29

- Datei: `verifier/v12/acceptance.md`
- Zweck: Zyklusinfo als echtes Java-Item und erklärendes Detailmenü für jede Produktionsressource; Bedrock-Abnahme zurückgestellt.
- Prüfungen: Zyklus-Buch, Detailwerte und Zurück-Navigation, Nahrung ohne echtes NPC-Backen, Smaragd-Chance, vollständiger Build und Paper-/FAWE-Lauf.
- Laufprotokolle: `verifier/runs/2026-11-29-v12-server.log` und `2026-11-29-v12-production.log`; 90 Tests ohne Failure/Error/Skip, CI `46274529603`, Release-/Produktiv-Hash und konsistente V8-Snapshots geprüft. Java-Umsetzung von Alexander bestätigt, #235 geschlossen; Bedrock zurückgestellt.

## v13 — 2026-11-29

- Datei: `verifier/v13/acceptance.md`
- Zweck: Persistente Dorfeinladungen, Mitgliederliste, Rollen, Austritt und Entfernung mit Rechte- und Bestandsschutz.
- Prüfungen: V8→V9 ohne Datenverlust, Opt-in, Hauptmitgliedschaft, Bestätigungen, Cache/Audit, Login-Sammelhinweis, Zweispieler-MockBukkit-Klickfluss, Pagination, vollständiger Build und Paper-/FAWE-Lauf.
- Laufprotokoll: `verifier/runs/2026-11-29-v13-server.log`; 103 Tests ohne Failure/Error/Skip, finaler V8→V9-Paper-Lauf, alle Mitgliederbefehle, `PASTE-1b76089d` mit 99 Blöcken in 14825 ms und sauberer Shutdown mit Exitcode 0.
- Produktivnachweis: `verifier/runs/2026-11-29-v13-production.log`; CI `46285873738` grün, Release-/Download-/Produktiv-Hash identisch, V8→V9 mit Integrität `ok`, beiden Dörfern und unveränderten Landherr-/Mitgliedszuordnungen.
- Live-Abnahme: `verifier/runs/2026-11-29-v13-acceptance.log`; echter Java-Kernablauf mit Alexander und ChinyBoi für Einladung/Annahme, Mitgliederliste, Rollenwechsel und Austritt bestätigt. #238 geschlossen. Ablehnen, Widerruf, Landherr-Entfernung und Offline-Hinweis bleiben automatisiert geprüft, aber nicht separat live belegt. Bedrock zurückgestellt; Folgewünsche werden separat geplant.

## v14 — 2026-11-29

- Datei: `verifier/v14/acceptance.md`
- Zweck: Bürger-Baurechte, Eisengolem-Heilung, Rollen-Zielnachricht, Bürger-Aliase und persistentes Chat-Dorf mit Paper-Prefix.
- Prüfungen: differenzierter Schutz, echte Entity-/Chat-Events, V9→V10 ohne Datenverlust, Auswahl/Fallbacks, Persistenz, Rechte-/Rollenwechsel, vollständiger Build und Paper-/FAWE-Lauf.
- Laufprotokoll: `verifier/runs/2026-11-29-v14-server.log`; 121 Tests ohne Failure/Error/Skip, V9→V10 auf echtem Paper, alle Mitglieder-/Chat-Befehle, `PASTE-3fe9d167` mit 99 Blöcken in 3519 ms und sauberer Shutdown mit Exitcode 0. Keine menschliche Chat-/Golem-Abnahme durch MockBukkit behauptet.
- Produktivnachweis: `verifier/runs/2026-11-29-v14-production.log`; CI `46298072544` grün, Release-/Download-/Produktiv-Hash identisch, V9→V10 mit Integrität `ok`, beiden Dörfern und unveränderten Landherr-/Mitglieds-/Einladungsdaten.
- Live-Abnahme: `verifier/runs/2026-11-29-v14-acceptance.log`; Alexander hat nach Tests quer durch die Version keine Fehler festgestellt und alpha.2 ausdrücklich bestätigt. #239 geschlossen; #235/#238 bleiben geschlossen, Bedrock zurückgestellt. Persönliche Parzellen werden separat geplant.

## v15 — 2026-11-29

- Datei: `verifier/v15/acceptance.md`
- Zweck: Vollständig chunkbasierte Dorfregionen, manuelle Expansion mit Level-Limits/Smaragdkosten sowie persönliche Chunk-Parzellen mit Abholfrist.
- Prüfungen: V10→V11 ohne Schutzverlust, 49 Start-Chunks, Karte/Befehl, atomare Kosten, Kollisionen, Privatrechte, Abholfrist, Rejoin, Freigabe, FAWE-/Altbesitz-Schutz und Paper-Lauf.
- Laufprotokoll: `verifier/runs/2026-11-29-v15-server.log`; 135 Tests ohne Failure/Error/Skip, echter V10-Snapshot mit exakt 39/41 MIGRATION-Chunks und zeilenidentisch erhaltenen V10-Fachtabellen, `PASTE-730359ca` mit 99 Blöcken in 9071 ms, 32 Sekunden ohne spätes Ergebnis und sauberer Shutdown mit Exitcode 0. Keine sichtbare Karten-/Parzellen-/Mehrspielerabnahme durch MockBukkit behauptet.
- Produktivnachweis: `verifier/runs/2026-11-29-v15-production.log`; CI `46316012910` grün, Release-/Download-/Produktiv-Hash identisch, V10→V11 auf Paper 26.3/Java 25, exakt 80 Alt-Chunks, Integrität `ok`, Landherren/Mitglieder/Einladungen/Chat-Auswahl unverändert, TPS 20,0/20,0/20,0. Java-/Mehrspielerabnahme durch Alexander offen; Bedrock zurückgestellt.

## v16 — 2026-11-30

- Datei: `verifier/v16/acceptance.md`
- Zweck: Nahe rote Chunk-Außengrenzen ohne Weltänderung oder internes Gitter, persönlicher `/bl border`-Schalter und weißer Chat-Fallback.
- Prüfungen: negative Koordinaten, Außen-/Innenkanten, Sichtweite, Deduplikation, Entfernungssortierung, Partikelbudget, Config-Defaults, Schalter, Chat-Farben, vollständiger Build und Paper-/FAWE-Lauf. Sichtabnahme in #240 offen; Webkarte später separat, Bedrock zurückgestellt.
- Laufprotokoll: `verifier/runs/2026-11-30-v16-server.log`; 147 Tests ohne Failure/Error/Skip, alter V11-Stand ohne Border-Config, `/bl border` registriert, `PASTE-3347bb1d` mit 99 Blöcken in 2684 ms, 32 Sekunden ohne spätes Ergebnis, TPS 20,0/20,0/20,0, sauberer Shutdown mit Exitcode 0 und alle Pre-Tabellen zeilenidentisch. Keine menschliche Partikel-/Chatsichtabnahme behauptet.
- Produktivnachweis: `verifier/runs/2026-11-30-v16-production.log`; CI `46374682970` grün, Release-/Download-/Produktiv-Hash identisch, alpha.2 auf Paper 26.3/Java 25, keine neue Migration, Landherren/Mitglieder/Einladungen/Chat-Auswahl/Chunks/Parzellen unverändert, TPS 20,0/20,1/20,1. Sichtabnahme in #240 offen; Webkarte später separat, Bedrock zurückgestellt.

## v17 — 2026-11-30

- Datei: `verifier/v17/acceptance.md`
- Zweck: Standardmäßig deaktivierte Vollwand über die gesamte Welthöhe, höhere horizontale Dichte und Dorfinfo-Bedienung; Kistenkarte und `/bl map` entfernt.
- Prüfungen: Opt-in/Opt-out, Vollwand mit Partikelbudget, Config-Defaults, dynamische echte Menüaktionen, Vermessen nur in Dorf Infos, Claim-/Schutz-Regressionen, vollständiger Build und Paper-/FAWE-Lauf. Sichtabnahme in #240 offen; Webkarte später separat, Bedrock zurückgestellt.
- Laufprotokoll: `verifier/runs/2026-11-30-v17-server.log`; 147 Tests ohne Failure/Error/Skip, alter V11-Stand, `/bl border` und `/bl claim` registriert, kein Kartenmenü, `PASTE-1e9de6a2` mit 99 Blöcken in 13945 ms, 32 Sekunden ohne spätes Ergebnis, sauberer Shutdown mit Exitcode 0 und alle Pre-Tabellen zeilenidentisch. Keine menschliche Vollwandsichtabnahme behauptet.
- Produktivnachweis: `verifier/runs/2026-11-30-v17-production.log`; CI `46389562864` grün, Release-/Download-/Produktiv-Hash identisch, alpha.3 auf Paper 26.3/Java 25, keine neue Migration, Landherren/Mitglieder/Einladungen/Chat-Auswahl/Chunks 40/41/Parzellen unverändert, TPS 20,0/20,0/20,0.
- Live-Abnahme: `verifier/runs/2026-11-30-v17-acceptance.log`; Alexander bestätigt **„Läuft alles, Stark!“** und **#240 ist geschlossen**. Keine erfundene Aufschlüsselung der pauschalen Bestätigung; Webkarte später separat, Bedrock zurückgestellt.

## v18 — 2026-11-30

- Datei: `verifier/v18/acceptance.md`
- Zweck: Rathaus und Wohnhaus als echte Schematics mit Metadaten, Herkunfts-/Inhaltsprüfsumme und gemeinsamem `BlueprintCatalog`; Blockdaten und Spielregeln bleiben unverändert.
- Prüfungen: exakte 99/102 Blockdaten, Türen/Betten/Job-Site/Kiste, isolierte NBT-/Entity-/Metadaten-Fallbacks, vier Rotationen und negative Chunks, Clean Build, acht echte Paper-/FAWE-Bauten und kontrollierter Legacy-Lauf.
- Laufprotokolle: `verifier/runs/2026-11-30-v18-build.log` und `2026-11-30-v18-server.log`; 157 Tests ohne Failure/Error/Skip, 1.000 reale Pilotpositionen plus 125 Legacy-Positionen, vier Rotationen, negative Chunks, kontrollierter Fallback, V11 und Fachdaten unverändert. Nur reguläre Produktions-Zeitstempel wurden aktualisiert. CI, Release und Produktivdeployment wurden anschließend durchgeführt; #240 bleibt geschlossen.
- Nachtrag: CI `46437808945` und Prerelease `v0.3.1-alpha.1` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `7cad16a8e5a60afa67615a331c21cda951378cfe0a443eaa1d968d83a6f20aa7`. Die Produktivaktivierung zeigte auf Paper 26.3 viermal `Unsupported key: minecraft:bed`; alpha.1 wird deshalb nicht als final abgenommen und durch v19 ersetzt. Die finale Live-Abnahme von alpha.2 ist unten bei v19 dokumentiert.

## v19 — 2026-11-30

- Datei: `verifier/v19/acceptance.md`
- Zweck: Paper-26.3-Hotfix für Standard-Blockentity-Metadaten ohne Änderung an Blöcken, Kosten, Schutz, Claims oder V11.
- Prüfungen: alle Loader-Tests, exakte Reproduktion auf Paper 26.3/Java 25, gültige Standardmetadaten ohne alte NBT-Konvertierung, weiterhin verbotene Zusatzdaten, beide Paper-Generationen und alle Rotationen.
- Laufprotokolle: `verifier/runs/2026-11-30-v19-build.log`, `2026-11-30-v19-paper121-server.log`, `2026-11-30-v19-paper263-startup.log` und `2026-11-30-v19-paper263-server.log`; 159 Tests ohne Failure/Error/Skip. Beide Bauläufe bestehen mit je 1.125 Positionen, vier Rotationen, Legacy-Fallback und sauberem Shutdown. Kein `Unsupported key`, V11 und Fachdaten unverändert. CI, Release und Produktivdeployment sind im folgenden Nachweis dokumentiert.
- Produktivnachweis: `verifier/runs/2026-11-30-v19-production.log`; CI `46453134157` grün, Prerelease `v0.3.1-alpha.2`, Build-/Dist-/Download-/Produktiv-Hash `46d0b8f7…4288d`. Beide Piloten und Wohnhaus-Migration aktiv, kein `Unsupported key`, Integrität `ok`, V11 und 40/41 Chunks unverändert.
- Live-Abnahme: `verifier/runs/2026-11-30-v19-acceptance.log`; Alexander bestätigt Rathaus mit 99 Blöcken in 180° und Wohnhaus mit 102 Blöcken in 0°, korrekte Materialbuchungen und den Abschluss der Runde. Weitere Rotationen hat er bewusst nicht manuell wiederholt; sie bleiben automatisiert auf beiden Paper-Versionen belegt. **#244 ist geschlossen**, #240 bleibt geschlossen. Rotationsmittelpunkt, kurzlebige Preview-Anzeige und tiefere Tab-Vervollständigung sind separate UX-Folgepunkte.

## v20 — 2026-11-30

- Datei: `verifier/v20/acceptance.md`
- Zweck: Zentrierte Gebäuderotation ohne Exportanker-Verschiebung, gebündelte und begrenzt aufgefrischte Client-Vorschau sowie tiefere Tab-Vervollständigung. Keine Integration weiterer Schematics, neue Abhängigkeit oder SQL-Migration.
- Prüfungen: ganzzahliger Pivot bei vier Rotationen, rechteckige/negative Offsets, persistierte rotierte Baustelle, aufgezeichnete `sendMultiBlockChange`-Pakete, echtes `PlayerMoveEvent` mit Zehn-Tick-Grenze, reale Welt unverändert sowie tiefe Befehls-/Enum-/Rechtevorschläge.
- Build-Protokoll: `verifier/runs/2026-11-30-v20-build.log`; Java-21-Clean-Build in 6m 1s mit **165 Tests ohne Failure/Error/Skip**, JAR-SHA256 `ac869176…2179`, JAR-Version und unveränderte Schematic-Ressourcen geprüft. Erster Paper-Versuch auf neu erzeugten Chunks durch Watchdog verworfen.
- Paper-1.21.11-Nachweis: `verifier/runs/2026-11-30-v20-paper121-server.log`; Rathaus 90°/99 Blöcke, Wohnhaus 270°/102 Blöcke, 250 Kontrollpositionen, 32 Sekunden ohne spätes Ergebnis, sauberer Shutdown, V11 und Fachdaten unverändert.
- Paper-26.3-Nachweis: `verifier/runs/2026-11-30-v20-paper263-server.log`; ebenfalls 99/102 Blöcke und 250 Kontrollpositionen, 32 Sekunden ohne spätes Ergebnis, sauberer Shutdown, kein `Unsupported key`, V11 und Fachdaten unverändert. Verworfene Watchdog-/Kodierungsversuche zählen nicht als bestanden.
- Produktivnachweis: `verifier/runs/2026-11-30-v20-production.log`; CI `46500776597` und Prerelease `v0.3.1-alpha.3` erfolgreich, Build-/Dist-/Download-/Produktiv-Hash `ac869176…2179`. Beide Piloten und Dörfer aktiv, TPS 20,1/20,1/20,1, kein `Unsupported key`, Integrität `ok`, V11 und 40/41 Chunks. Vier reguläre Offline-Produktions-/Upkeep-Transaktionen exakt mit Lager und Produktionssummen abgeglichen; übrige Fachdaten unverändert. Sichtbare Abnahme in **#245** bestätigt und geschlossen; #240/#244 bleiben geschlossen.
- Live-Abnahme: `verifier/runs/2026-11-30-v20-acceptance.log`; Alexander bestätigt zentriertes Drehen, Ablehnen/Bestätigen, weitreichende Tab-Vervollständigung und wiederkehrende Geisterblöcke. Mine #15 wurde mit 102 Blöcken in 754 ms abgeschlossen. Nicht jeder Befehl wurde manuell getestet. Die POI-Meldung betrifft den von Alexander selbst versetzten Schmiedetisch und ist kein Pluginfehler; freier Türweg wird für das finale Layout notiert.

## v21 — 2026-12-01

- Datei: `verifier/v21/acceptance.md`
- Zweck: Aktive lagenweise Baustelle mit persistenter V12-Blockwarteschlange, manueller Hilfe, Bauhammer und idempotentem Kistenabgleich. Keine Builder-NPCs oder neuen Schematics.
- Prüfungen: V11→V12, exklusive Reservierungen, einmalige manuelle Beiträge, exakte Vollkosten, manuelle Hilfe ohne Doppelbelastung, Hammer während Pause, Entfernen mit Erstattung, Guide-Lifecycle, Reload, Kistensperre, Abbruch und Abschluss.
- Build-Protokoll: `verifier/runs/2026-12-01-v21-build.log`; Java-21-Clean-Build in 7m 1s mit **179 Tests ohne Failure/Error/Skip**, JAR-SHA256 `a0c7d0f4…1fc1b`, V12 und Schematic-Ressourcen geprüft.
- Paper-Nachweise: `verifier/runs/2026-12-01-v21-paper121-server.log` und `2026-12-01-v21-paper263-server.log`; jeweils V11→V12, beide Piloten, 25 reale Fundamentblöcke plus Luftkontrolle, 32 Sekunden ohne späte Ergebnisse und sauberer Shutdown. Alte Migrationen und Fachdaten bleiben unverändert, neue Queue und Materialbasis sind leer. Verworfene Testaufbau-/Snapshotprüfungen zählen nicht als bestanden.
- Produktivnachweis: `verifier/runs/2026-12-01-v21-production.log`; CI `46602246977` und Prerelease `v0.3.2-alpha.1` erfolgreich, Build-/Dist-/Download-/Produktiv-Hash `a0c7d0f4…1fc1b`. Paper 26.3/Java 25 mit V12 und beiden Piloten, TPS 20,0/20,0/20,0. Beide Dörfer, Chunks 40/41, alte `COLLECTING`-Baustelle und übrige Fachdaten bleiben erhalten; neue Queue und Materialbasis leer. Die sichtbare Java-Abnahme erfolgt in **#246** und steht noch aus; #240/#244/#245 bleiben geschlossen.

## v22 — 2026-12-01

- Datei: `verifier/v22/acceptance.md`
- Zweck: Geführter Start ohne Sofortbau, ausdrücklicher Autobau über `/bl build auto` und kontrollierter Wechsel an Batch-Grenzen. Keine neue Migration oder Kostenänderung.
- Live-Befund: alpha.1 schloss Baustelle #18 in etwa zwei Sekunden über fünf Batches ab; Hologramme, Hammer und manuelle Hilfe waren dadurch nicht praktisch abnehmbar. **#246 bleibt offen.**
- Prüfungen: 25 Fundament-Hologramme bei null Batchaufrufen/Materialverbrauch nach `start()`, unverändert exakter Komplettbau über `auto`, Pause/Fortsetzen nur durch die jeweils ausdrückliche Aktion, echte Menüaktionen und Tab-Vervollständigung.
- Build-Protokoll: `verifier/runs/2026-12-01-v22-build.log`; Java-21-Clean-Build in 13m 56s mit **182 Tests ohne Failure/Error/Skip**, JAR-SHA256 `fe8dfb00…f356`, Build/Dist hashgleich, V12 und fehlende V13 geprüft.
- Paper-Nachweise: `verifier/runs/2026-12-01-v22-paper121-server.log` und `2026-12-01-v22-paper263-server.log`; jeweils beide Piloten, 25 reale Fundamentblöcke plus Luftkontrolle, 32 Sekunden ohne späte Ergebnisse, sauberer Shutdown und unveränderte V12-Fachdaten.
- Produktivnachweis: `verifier/runs/2026-12-01-v22-production.log`; CI `46635154990` und Prerelease `v0.3.2-alpha.2` erfolgreich, Build-/Dist-/Download-/Produktiv-Hash `fe8dfb00…f356`. Paper 26.3/Java 25 ohne neue Migration, beide Piloten und Dörfer aktiv, TPS 20,1/20,1/20,1, Chunks 40/41 und übrige Fachdaten unverändert.
- Live-Abnahme: `verifier/runs/2026-12-01-v22-acceptance.log`; Alexander bestätigt den geführten Kern als **„voller Erfolg“**: Hologramme/Layer, Hammer, falsche Blöcke, Tür, explizites Auto und 43 Hammer + 2 manuell + 57 FAWE = 102 Blöcke mit einem Wohnhaus-Abschluss. **#246 ist scoped geschlossen.** Keine separaten manuellen Pause-/Entfernen-/Abbruch-/Neustart-/Mehrspieler-Race-Tests; Neustart ausdrücklich verschoben. #240/#244/#245 bleiben geschlossen.

## v23 — 2026-12-01

- Datei: `verifier/v23/acceptance.md`
- Zweck: Bauhütte mit Werker, V13/Builder-Beruf, Arbeiterlisten in normalen Gebäudeinfo-Kisten, Build auto je Bauhütte und NPC-Autobau mit 1 Block/Sekunde. Keine neuen Schematics oder NPC-Bibliotheken.
- Gezielte Prüfungen: 44 Tests grün für V12→V13 inklusive IDs/aktiver Queue, Werker-Orientation, Kisten-/Bewohnernavigation, persistenten Bauhütten-Schalter, NPC-Materialfluss und Offline-Abschluss.
- Build-Protokoll: `verifier/runs/2026-12-01-v23-build.log`; Java-21-Clean-Build in 5m 16s mit **189 Tests ohne Failure/Error/Skip**, JAR-SHA256 `a6482f30…aabc`, Build/Dist hashgleich, V13 und fehlende V14 geprüft.
- Paper-Nachweise: `verifier/runs/2026-12-01-v23-paper121-server.log` und `2026-12-01-v23-paper263-server.log`; jeweils echte V12→V13-Migration, Fundament-/Luftkontrolle und komplette Bauhütte mit 99 Blöcken/125 Positionen einschließlich Werker. Erster 26.3-Chunk-Watchdog verworfen; bestandener Lauf nach V12-Snapshotwiederherstellung auf Bestandschunks.
- Produktivnachweis: `verifier/runs/2026-12-01-v23-production.log`; CI `46666817535` und Prerelease `v0.3.3-alpha.1` erfolgreich, Build-/Dist-/Download-/Produktiv-Hash `a6482f30…aabc`. V13 aktiv, Arbeiter/IDs und Fachdaten erhalten, TPS 20,0/20,0/20,0. Vier Produktions-/Upkeep-Buchungen samt Berichtsdaten exakt abgeglichen.
- Live-Abnahme: `verifier/runs/2026-12-01-v23-acceptance.log`; Alexander bestätigt NPC-Navigation/-Abschluss, Hammer-Zusammenarbeit, Auto-Stopp ohne FAWE-Umgehung, Fortsetzung und Reparaturruf. Baustellen #21/#22 enthalten 102 Builder- beziehungsweise 98 Builder- plus 4 Hammer-Blöcke und jeweils exakten Verbrauch von 32 Holz/16 Stein. **#251 ist scoped geschlossen**; nicht separat live getestete Menüdetails, Restmaterial-/XP-Anzeige, Abbruch, Bewohnerverlust, Mehrspieler-Race und Neustart sind ausdrücklich abgegrenzt. #240/#244/#245/#246 bleiben geschlossen.

## v24 — 2026-12-01

- Datei: `verifier/v24/acceptance.md`
- Zweck: universeller craftbarer Stock-Hammer mit Rezeptmenü, Alt-Hammer-Kompatibilität, Schutz nur des Spezialitems sowie manuelle Werker-/Tür-Normalisierung ohne Materialschuld. Keine neue Migration oder Abhängigkeit.
- Prüfungen: 18 gezielte Tests; finaler Java-21-Clean-Build mit **196 Tests ohne Failure/Error/Skip** in 15m 26s, JAR-SHA256 `3dc8d01e…49cc`, Build/Dist hashgleich, V13 und fehlende V14 geprüft.
- Paper-Nachweise: `verifier/runs/2026-12-01-v24-paper121-server.log` und `2026-12-01-v24-paper263-server.log`. Beide bestehen Rezept-Registry/Choice-Positionen, PDC/Glanz/Serialisierung, Crafting-/Brennstoffschutz, Werker-/Tür-Normalisierung und komplette Bauhütte mit 99 Blöcken/125 Positionen. `PASTE-b103b32d` 1743 ms beziehungsweise `PASTE-2fb55fbf` 795 ms, jeweils TPS 20,0/20,0/20,0 und sauberer Shutdown. Kein Anspruch einer Client-Crafting- oder Sichtabnahme durch den externen Verifier.
- CI/Release/Produktiv: CI `46713097588` und Prerelease auf Commit `5f19cae…bac0` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `3dc8d01e…49cc`. Paper 26.3/Java 25, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1, V13 ohne neue Migration. Pre-/Post-Snapshot integer/Foreign-Key-frei, Fachdaten und Auto-Schalter #18 erhalten, Config bytegleich; +6 Nahrung/−2 Upkeep/+3 Stein exakt abgeglichen. Details in `verifier/runs/2026-12-01-v24-production.log`.
- Live-Abnahme in **#252** steht noch aus und wird nicht aus dem externen Verifier abgeleitet; #251/#246 bleiben geschlossen.
- Erste Live-Runde: `verifier/runs/2026-12-01-v24-live-round.log`. Werker/Türen/Alt-Hammer/Builder-Abschlüsse bestanden, aber Rezeptkonflikt mit Steinspitzhacke, unzureichender Direktfokus und Überlappung #28/#29 führten zu alpha.2. Keine Schlussabnahme von alpha.1.

## v25 — 2026-12-01

- Datei: `verifier/v25/acceptance.md`
- Zweck: Hotfix für Steinspitzhacken-Rezeptkonflikt, Hammer-Direktfokus einschließlich Hologramm-PDC, Sneak-Pause/Fortsetzen und Baustellenüberlappungssperre. Keine neue Migration oder Abhängigkeit.
- Prüfungen: 31 gezielte Tests; finaler Clean Build mit **200 Tests ohne Failure/Error/Skip** in 6m 36s, JAR-SHA256 `e9579fb9…02a22`, Build/Dist hashgleich, V13 und fehlende V14.
- Paper: `verifier/runs/2026-12-01-v25-paper121-server.log` und `2026-12-01-v25-paper263-server.log`. `PASTE-642fd6ba` 4030 ms/TPS 19,2 beziehungsweise `PASTE-8988a8e2` 2688 ms/TPS 19,6; beide 99 Blöcke/125 Positionen, Rezept-/Event-/Blockdatenprüfung und sauberer Shutdown. Keine Client- oder Sichtabnahme durch den Verifier.
- CI/Release/Produktiv: CI `46739982630` und Prerelease auf Commit `b74f344…c8d1` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `e9579fb9…02a22`. Paper 26.3/Java 25, beide Dörfer ACTIVE, TPS 20,4/20,4/20,4, V13 ohne neue Migration. Snapshots integer/Foreign-Key-frei, Fachdaten/Auto-Schalter #18 erhalten, Config bytegleich; keine neuen Transaktionen. Details in `verifier/runs/2026-12-01-v25-production.log`.
- Die erneute Live-Abnahme in **#252** steht noch aus und wird nicht aus dem externen Verifier abgeleitet; #251/#246 bleiben geschlossen.
- Zweite Live-Runde: `verifier/runs/2026-12-01-v25-live-round.log`. Rezept und Überlappungssperre bestanden, aber Baustelle #31 erzeugte keine Hammerblöcke; kein Planziel/fremder Untergrund und durchschlagene Hologramme. alpha.2 ist nicht final abgenommen; alpha.3 ergänzt den eindeutigen Nahbereichs-Fokus.

## v26 — 2026-12-01

- Datei: `verifier/v26/acceptance.md`
- Zweck: eindeutige Nahbereichs-Auflösung bis 8 Blöcke bei fehlendem/fremdem Klickziel, mit direktem Plan- und Hologramm-Vorrang, Gleichstandsablehnung und Baustellen-ID in der Actionbar. Keine neue Migration oder Abhängigkeit.
- Gezielte Prüfungen: 33 Tests bestehen nach Korrektur eines fehlenden Java-Imports. Finaler Build mit **202 Tests ohne Failure/Error/Skip** in 10m 54s, JAR-SHA256 `a6669646…18ba`, Build/Dist hashgleich.
- Paper: `verifier/runs/2026-12-01-v26-paper121-server.log` und `2026-12-01-v26-paper263-server.log`. `PASTE-782aaf50` 4421 ms/TPS 19,0 beziehungsweise `PASTE-6644bc1b` 2517 ms/TPS 18,6; beide 99 Blöcke/125 Positionen, Rezept-/Event-/Blockdatenprüfung und sauberer Shutdown. V13 integral/Foreign-Key-frei.
- CI/Release/Produktiv: CI `46753564758` und Prerelease auf Commit `1ae8ecc…68fe` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `a6669646…18ba`. Paper 26.3/Java 25, beide Dörfer ACTIVE, TPS 20,3/20,3/20,3, V13 ohne neue Migration. Baustellen #30/#31 und 204 Queue-Zeilen zeilenidentisch erhalten; Auto-Schalter/Config erhalten, keine neuen Transaktionen. Fünf Bewohner mit geänderten POI-/Status-/last_seen-Feldern sind ausdrücklich ausgewiesen; Identitäten/Betten/Todesflags erhalten. Details in `verifier/runs/2026-12-01-v26-production.log`.
- Erneute Live-Abnahme in **#252 bestätigt und scoped geschlossen**; #251/#246 bleiben geschlossen. Nahbereichsfokus und vorherige Rezept-/Überlappungs-/Werker-/Tür-/Alt-Hammer-Funktionen bestätigt. Der alte Sneak-FAWE-Pfad ist ausdrücklich nicht abgenommen und wird in v27 ersetzt; die dadurch abgeschlossenen Wohnhäuser #26/#27 bleiben reale Ereignisse. Abnahmeakte: `verifier/runs/2026-12-02-v26-acceptance.log`.

## v27 — 2026-12-02

- Datei: `verifier/v27/acceptance.md`
- Zweck: FAWE ausschließlich über `/bl build fawe` mit `blocklords.fawe` und Audit; normaler Autobau ohne FAWE-Fallback, Sneak+Rechtsklick nur für zugewiesene Builder einschließlich Auto=false. Keine neue Migration, Abhängigkeit, Materialformel- oder Schematic-Änderung.
- Prüfungen: gezielte echte Builder-/Bauhütten-/Auftragstests, finaler Java-21-Clean-Build mit **205 Tests ohne Failure/Error/Skip**, JAR-SHA256 `852d85da…d03d8a`, Build/Dist hashgleich, V13, fehlende V14 und Permission im Fat-JAR.
- Paper: `verifier/runs/2026-12-02-v27-paper121-server.log` und `2026-12-02-v27-paper263-server.log`. `PASTE-8b9852eb` 3651 ms/TPS 19,8 beziehungsweise `PASTE-71b3465c` 908 ms/TPS 20,0; beide 99 Blöcke/125 Positionen, Rezept-/Event-/Blockdatenprüfung und sauberer Shutdown. Keine Client-/Sichtabnahme durch den Verifier.
- CI/Release/Produktiv: CI `46838586032` und Prerelease auf Commit `5e0abfd…4b80` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `852d85da…d03d8a`. Paper 26.3/Java 25, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1, V13 ohne neue Migration, Config bytegleich und alle 24 Bewohnerdatensätze erhalten. Keine offenen Bau-/Builderaufträge; +2 Nahrung/−2 Unterhalt/+3 Stein exakt abgeglichen. Rollback alpha.3 erhalten. Details in `verifier/runs/2026-12-02-v27-production.log`.
- Die sichtbare Java-Abnahme in **#253 ist scoped bestätigt und geschlossen**: Punkte 2/3/5 und Auto-Stopp ohne FAWE-Bypass; Punkt 1 bewusst ausgelassen. MINE #28 aus 15 NPC- plus 87 FAWE-Blöcken mit exakten 16 Holz/32 Stein/4 Smaragd. Abnahmeakte: `verifier/runs/2026-12-02-v27-acceptance.log`. #252/#251/#246 bleiben geschlossen.

## v28 — 2026-12-02

- Datei: `verifier/v28/acceptance.md`
- Zweck: transaktionale automatische Builder-Vergabe beim geführten Start, ausdrücklichem Auto und Auto-Schalter sowie FIFO-Auftragskette nach gespeichertem NPC-Abschluss; offline-sicherer UUID-/Auditpfad. Keine neue Migration, Abhängigkeit, Materialformel- oder Schematic-Änderung.
- Gezielte Prüfungen: **29 Tests** für automatischen Start, Dorf-Trennung, Auto=false, freie/belegte Worker, zwei Sites/Builder, FIFO-Stabilität überlappender Anfragen, offline Folgevergabe und FAWE ohne NPC-Doppelzuweisung bestanden. Eine reale FIFO-Race wurde durch serielle Vergabe pro Dorf mit erneuter Priorisierung nach jedem Callback behoben.
- Finaler Java-21-Clean-Build mit **210 Tests ohne Failure/Error/Skip** in 3m 29s, JAR-SHA256 `675f4533…e88b7`, Build/Dist hashgleich, V13/keine V14 und unveränderte Schematic-Ressourcen.
- Paper: `verifier/runs/2026-12-02-v28-paper121-server.log` und `2026-12-02-v28-paper263-server.log`; `PASTE-42654dde` 4541 ms/TPS 18,5 beziehungsweise `PASTE-9909d80a` 1647 ms/TPS 19,7. Beide 99 Blöcke/125 Positionen, Rezept-/Event-/Blockdatenprüfung und sauberer Shutdown. Keine Client-/Sichtabnahme durch den Verifier.
- CI/Release/Produktiv: CI `46856091032` und Prerelease auf Code-Commit `1e5b5ac…b6010` erfolgreich; Build-/Dist-/Download-/Produktiv-Hash `675f4533…e88b7`. Paper 26.3/Java 25, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1, V13 ohne neue Migration, Config bytegleich, alle 24 Bewohnerdatensätze und Auto=false #18 erhalten. +2 Nahrung/−2 Unterhalt/+3 Stein/+1 Kohle exakt abgeglichen. Details in `verifier/runs/2026-12-02-v28-production.log`.
- **Live-Abnahme #254 bestätigt und scoped geschlossen:** #33→#12, #34→#13, nach WOHNHAUS #29 automatisch #35→#12. #33/#34 jeweils 102 Blöcke mit exakt 32 Holz/16 Stein; #35 119 Blöcke mit exakt 16 Holz/8 Stein; BUILDER+HAMMER ohne FAWE. Auto-Stopp/Fortsetzen bestanden, keine offenen Aufträge, Auto=true #18 erhalten. Alexander: „top. für mich gibts nichts zu ändern.“ Schlafstatus und Wechsel nach manuellem Stopp nur zurückgestellte Ideen. Abnahmeakte: `verifier/runs/2026-12-02-v28-acceptance.log`; #253/#252/#251/#246 bleiben geschlossen.

## v29 — 2026-12-02

- Datei: `verifier/v29/acceptance.md`
- Zweck: Menüaufteilung Produktion/Vorrat/Gebäude, Bewohner-/Gebäude-Hover mit echten Job-/Bett-/Kapazitätsdaten, Bewohner→Gebäude, Schlafstatus und sichere konfigurierbare Wanderbegrenzung. Keine neue Migration, Abhängigkeit oder Schematic-Integration.
- Gezielte Prüfungen für Menü-/Rücknavigation, keine Duplikate, FOOT-/HEAD-Betten, Schäden/ungeladene Chunks, Schlaf/Wake/Auto=false, Config-Defaults/Validierung, reale Chunk-Distanz, sichere auditierte Rückholung/Cooldown und unregistrierte Entities. Ein erster Gesamtbuild mit 217 Tests hatte 0 Failures/Errors, aber 1 Skip und wurde verworfen. Der korrigierte Schlaftest bestand danach mit 1 Test ohne Failure/Error/Skip.
- Finaler Java-21-Clean-Build in 7m 13s mit **217 Tests ohne Failure/Error/Skip**, JAR-SHA256 `c6281442…5132`, Fat-JAR, V13 ohne V14 und unveränderte Schematics geprüft.
- Paper 1.21.11 nach verworfenem Tool-Timeout bestanden: `PASTE-9c783b1d`, 99 Blöcke/125 Positionen, 5434 ms/TPS 17,9 und sauberer Shutdown. CI `46888628384` auf Commit `5888b574…80d7` erfolgreich.
- Paper 26.3 bestanden: `PASTE-255d26fc`, 99 Blöcke/125 Positionen, 1601 ms/TPS 18,3 und sauberer Shutdown. Prerelease und Tag auf Code-Commit `5888b574…80d7`.
- Öffentlicher Download und Produktiv hashgleich `c6281442…5132`. Produktiv Paper 26.3/Java25, beide Dörfer ACTIVE, TPS 20,2, V13 ohne neue Migration, Config bytegleich, alte Fach-/Auditdaten erhalten, Auto=true #18 unverändert. Keine neuen Produktions-/Audit-/Bewohneränderungen. Details: `verifier/runs/2026-12-02-v29-production.log`.
- **Live-Abnahme #256 scoped bestätigt und geschlossen:** Punkte 1/2/3/4/6 bestätigt, Punkt 5 nur eingeschränkt manuell geprüft. #36 automatisch #12 zugewiesen, WOHNHAUS #32 mit 102 BUILDER-Blöcken, exakt 32 Holz/16 Stein, ohne FAWE. V13-Snapshot integer, keine offenen Aufträge, Auto=true #18 erhalten. Abnahmeakte: `verifier/runs/2026-12-02-v29-acceptance.log`; #254/#253/#252/#251/#246 bleiben geschlossen. Nächster Schritt: kontrollierte Integration aller Schematics und getrennter Holzfäller-/V14-Fachschritt vor Militär.

## v30 — 2026-12-02

- Datei: `verifier/v30/acceptance.md`
- Zweck: zehn echte Sponge-v3-Modelle, V14-Bauplanversionen für Bestandsschutz, reale Betten/Blockdaten/Rotationen, Farm II/Mine II, allgemeine Forschung und Stufe-II-Produktion. Schmiede bleibt bis zum Export Legacy; Holzfäller folgt als 0.3.9/V15.
- Finaler Java-21-Clean-Build mit **230 Tests ohne Failure/Error/Skip**, JAR-SHA256 `6b65f089…fbf`, Build/Dist hashgleich. Frischer Import ist mit allen Ressourcen und Testpalette bytegleich. Nachweise: `verifier/runs/2026-12-02-v30-build.log` und `2026-12-02-v30-import.json`.
- Paper 26.3/Java 25 bestanden: **40/40** reale Vollblockvergleiche (10 Modelle × 4 Rotationen) inklusive Luftvolumen, V13→V14 mit `legacy-v1`-Bestand und sauberem Shutdown. Nachweis: `verifier/runs/2026-12-02-v30-paper263-server.log`.
- 26.3-Builder bestanden: 257 echte `builderStep`-Blöcke, exakt 32 Holz/16 Stein/4 Smaragde, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1` und 258/258 Zielpositionen. Nachweis: `verifier/runs/2026-12-02-v30-paper263-builder.log`.
- Paper 1.21.11/Java 21 bestanden: **40/40** reale Vollblockvergleiche (10 Modelle × 4 Rotationen) inklusive Luftvolumen, V13→V14 mit `legacy-v1`-Bestand und sauberem Shutdown; TPS 20,0/12,3/12,3. Nachweis: `verifier/runs/2026-12-02-v30-paper121-server.log`.
- 1.21.11-Builder bestanden: 257 echte `builderStep`-Blöcke, exakt 32 Holz/16 Stein/4 Smaragde, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1` und 258/258 Zielpositionen. Nachweis: `verifier/runs/2026-12-02-v30-paper121-builder.log`.
- CI/Release bestanden: CI `46971136696` auf Code-Commit `7e5dcafaf1d141d50cde371e35dd565ecfe70349`; Prerelease/Tag `v0.3.8-alpha.1` auf demselben Commit, Build/Dist/Download SHA256 `6b65f089…fbf`.
- Produktivdeployment bestanden: Paper 26.3/Java25, V14 integral/Foreign-Key-frei, zehn Modelle aktiv, Schmiede Legacy, beide Dörfer ACTIVE, Chunks 40/41, 32 Bestandsgebäude und zwei COLLECTING-Baustellen als `legacy-v1` erhalten. JAR hashgleich, Config bytegleich, sechs Produktions-/Upkeep-Buchungen exakt abgeglichen. Nachweis: `verifier/runs/2026-12-02-v30-production.log`. **Live-Abnahme #257 steht noch aus; das Thema bleibt offen.**

## v31 — 2026-12-03

- Datei: `verifier/v31/acceptance.md`.
- Zweck: eindeutige Builder-Namen, fester Außenbauposten mit modellabhängiger Reichweite, temporäres priorisiertes Goal, Kollisionspause mit bewusstem Rückruf, Türzustände ohne Fortschrittsreset und Forschung erst mit realer Bibliothek. Keine neue Migration, Kosten- oder Schematic-Änderung.
- Java-21-Clean-Build mit **234 Tests ohne Failure/Error/Skip**, JAR-SHA256 `60ebbae4…db27`, V14 ohne V15 und Fat-JAR/Schematics geprüft. Nachweis: `verifier/runs/2026-12-03-v31-build.log`.
- Paper 26.3/Java25 vollständig bestanden: fester Posten, 21,3036 Blöcke Laufweg, Kollisionspause ohne Block/Tod mit Rückruf, Tür-Wiederstart, 455 Builder-Blöcke/1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper263-navigation.log`.
- **Paper 1.21.11/Java 21 vollständig bestanden:** fester Posten, 21,2980 Blöcke Laufweg, Kollisionspause ohne Block/Tod mit Rückruf, Tür-Wiederstart, 455 Builder-Blöcke/1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper121-navigation.log`. **Damit sind beide Paper-Matrizen bestanden.**
- **CI/Release/Produktiv bestanden:** CI `47063252177` auf `31b1c758…e13b`, Prerelease `v0.3.8-alpha.2`; Build/Dist/Download/Produktiv-JAR SHA256 `60ebbae4…db27`. Produktiv Paper 26.3/Java25, V14 integral/Foreign-Key-frei, 24 Bewohner/35 Gebäude/eine COLLECTING-Baustelle erhalten, keine neuen Audits, Produktionsbuchungen oder Bewohneränderungen; Config bytegleich. Nachweis: `verifier/runs/2026-12-03-v31-production.log`. **Live-Abnahme #257 steht noch aus.**
