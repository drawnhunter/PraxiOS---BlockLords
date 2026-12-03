# BlockLords — Entwicklungsprotokoll

## 2026-11-23 — Konzept v0.6 final

- Deep Research und technische Gegenprobe auf Basis von `dd520df`, `6ff16ff` und `e3b8db1` abgeschlossen.
- Alle unkommentierten A-Empfehlungen und Restvorgaben durch Alexander bestätigt.
- Erste Gründung nach kurzer Quest kostenlos; Gründungspaket für den Einstieg.
- Reguläre Konflikte ohne Gebäude-, Container- oder Parzellenverlust.
- Zerfall standardmäßig als Ruhezustand mit unverändertem Schutz; `decay.enabled: false` als bestätigte Config-Alternative ohne Zerfall.
- **Herrschaftskampf als Extrem-Spezialmodus bestätigt:** Einsatz ist das gesamte Dorf. Erforderlich sind beide Landherren sowie alle registrierten Bürger und Gefolgsleute beider Dörfer. Privatbesitz und menschliche Mitglieder werden niemals übertragen. Der Dorftransfer muss atomar, auditierbar und nur nach eindeutigem Sieg erfolgen.
- Der vorhandene Projektserver wird Testserver. Deployment erfolgt durch Alexander/Axon; Entwicklung und GitHub-Bereitstellung getrennt davon.

## 2026-11-23 — 0.1.0-alpha.1, Phase 1 Fundament

### Implementiert

- Offizielle Gradle-Wrapper-Skripte ergänzt; Shadow/Fat-JAR und CI-Build eingerichtet.
- Java-21-Toolchain, Paper-API 1.21.11, FAWE-API 2.16.3 compileOnly, Floodgate-API 2.2.5 optional.
- SQLite-JDBC 3.54.1.0 einschließlich separatem `natives-android`-Classifier für Termux.
- Migration `V1__phase1_foundation.sql` für Dörfer, Mitglieder, Quests, Altparzellen, Blockbesitz, Features und Audit.
- Transaktionen, WAL, Busy-Timeout, kontrollierte DB-Ausführung, Backups mit `VACUUM INTO` und Aufbewahrungsrotation.
- Gründungsquest, Starterpaket, Namensprüfung, Claim-Limits, Zylinder- und Überlappungsregeln.
- Altbestand-Registrierung und neue Blockbesitz-Ereignisse; keine erfundene historische Besitzererkennung.
- Main-Thread-Cache für Schutzentscheidungen; DB und Scans auf getrennten Executors.
- Schutz für Block-/Container-/Entity-Interaktionen, Explosionen, Feuer, Kolben, Flüssigkeiten, Hoppers, Eimer und Mob-Griefing.
- Java-GUI, optionale native Floodgate-Formulare und Befehls-Fallback.
- Ruhezustand ohne Schutzänderung; Audit, Adminbefehle, Transfer und bestätigte Auflösung.

### Verifiziert

- `./gradlew clean build` erfolgreich mit Java 21.
- **10 Unit-Tests ohne Fehler:** Migration, Backup, Gründung, Claim-Überlappung, Mehr-Dorf-Sperre, Altparzellen, Blockbesitz, Region und Dorfnamen.
- Fat-JAR enthält `plugin.yml`, Config, Migration, JDBC-Service sowie Linux-aarch64- und Android-Natives.
- Echter Start auf **Paper 1.21.11 Build 132** ohne Floodgate: Migration, Aktivierung, Adminliste, Backup, Zerfallsprüfung und sauberes Beenden erfolgreich.
- Zweiter echter Start mit **Floodgate 2.2.5 Build 141**: Floodgate und BlockLords aktiv, keine fehlenden Klassen, Befehle und sauberes Beenden erfolgreich.
- Während der Laufzeitprüfung wurde eine optionale Floodgate-Klassenbindung beim Start ohne Floodgate gefunden und durch lazy Initialisierung korrigiert.

### Bekannte Grenzen / nächster Test durch Alexander und Axon

- Kein automatisierter echter Spieler-Client: Gründungsklicks, Chest-GUI und native Formulare müssen im manuellen Test auf dem OnePlus bestätigt werden.
- Mehr-Dorf-Claims bleiben in Phase 1 deaktiviert; die Regelprüfung für spätere Kernbedingungen ist lediglich vorbereitet.
- Rathaus ist in Phase 1 die Verwaltungsoberfläche; physische Blaupausen und Wirtschaft gehören zu Phase 2.
- Dorfvermessung erfasst nur geladene Chunks und kennzeichnet unvollständige Ergebnisse ausdrücklich.
- Offline-Produktion ist noch nicht implementiert; Ruhezustand betrifft derzeit Status und künftige Produktion.


## 2026-11-23 — 0.2.0-alpha.1, Phase 2 Wachstum und Wirtschaft

### Implementiert

- Migration `V2__phase2_economy.sql` für Gebäude, Baustellen, Materialbeiträge, Lager, Arbeiter, Produktion und Forschung.
- Acht Ressourcen mit kontrollierter Item-Zuordnung und kanonischer Rückgabe.
- Clientseitige Bauvorschau mit Kollisions- und Claim-Prüfung; keine Weltänderung vor Bestätigung.
- Baustellen mit Inventar- und Lagerfinanzierung, transaktionalen Beiträgen und Beitragsprotokoll mehrerer Spieler.
- FAWE-Bau mit sortierten Blocklagen und Undo-Versuch bei Fehlern; `/bl admin selftest` als direkte Diagnose.
- Rathaus, Wohnhaus, Farm, Mine, Lagerhaus, Bibliothek, Schmiede und Wohnhaus II als Startbaupläne.
- Virtueller Vorrat mit physischer Ein-/Auszahlung, Lagerkapazität und keiner Vernichtung von Überschuss.
- Sichere SQLite-Abzüge durch UPDATE-first statt negativem UPSERT; kein negativer Bestand und keine Teilbelastung bei fehlenden Kosten.
- Villager-Zuordnung für Bauer und Minenarbeiter; Berechnung unabhängig vom NPC-Pathfinding.
- Online-/Offline-Produktion mit Aktivitätsfenster, Vier-Stunden-Deckel, Nahrungsverbrauch und Kapazitätsgrenzen.
- Dorf-XP und Level 1–10; Bibliotheksforschung für Wohnhaus II.
- Gemeinsame Aktionsmenüs für Lager, Bauen, Baustellen, Arbeiter und Forschung auf Java und Bedrock; Befehle als Fallback.

### Verifiziert

- `./gradlew test shadowJar` und `./gradlew clean build` mit Java 21 erfolgreich.
- **20 Unit-Tests ohne Fehler**, davon neue Tests für Produktion, Lagerkapazität, Kostenatomarität, Baustellen und Levelgrenzen.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Migrationen V1 und V2, Aktivierung, Adminliste, Backup, Zerfallsprüfung und sauberer Shutdown erfolgreich.
- `/bl admin selftest RATHAUS 20 80 20` erzeugte über denselben FAWE-Baupfad wie im Spiel **99 Blöcke** und endete ohne Fehler.

### Bekannte Grenzen / nächster Folgeschritt

- Missionen und persönliche Parzellen sind noch nicht implementiert und bilden den nächsten Phase-2-Folgeschritt.
- Mehr-Dorf-Claims bleiben vorerst gesperrt; die Regelprüfung ist vorbereitet.
- Arbeiter-Laufwege sind weiterhin Vanilla-/NPC-Ambiente, keine eigene Navigationssimulation.
- Interaktive Klicks, Menüs, Arbeiterzuweisung und Produktion müssen von Axon auf dem OnePlus getestet werden.
- Militär, Diplomatie, reguläre Kriege und der bestätigte Herrschaftskampf folgen in Phasen 3–4.


## 2026-11-24 — 0.2.1-alpha.1, Diagnose und Bugfixpaket aus #202

### Implementiert

- Preview wird vor dem Bestätigen geschlossen; ausschließlich eigene, exakt übereinstimmende Ghost-Positionen werden ausgenommen. Fremde/neue Blöcke bleiben Kollisionen.
- FAWE-Bau erhält Aktions-ID, Welt-/Chunk-Prüfung, EditSession-/Queue-/Flush-Logs, Timeout und genau einen Ergebnis-Callback.
- Ungeladene Ziel-Chunks werden sofort und verständlich gemeldet, statt stumm zu warten.
- `logging.level: INFO|DEBUG` und `logging.action-timeout-seconds` sind konfigurierbar.
- Aktivierungslog verwendet `System.getProperty("java.version")` statt festem Text.
- `/bl admin auditselftest` schreibt eine eindeutige Probe und verlangt deren Nachweis beim Lesen; Audit-Fehler landen im Serverlog.
- Questtexte nennen konkrete Klickziele; geöffnete Questmenüs werden aktualisiert; fertige Arbeitergebäude verweisen auf `/bl workers`.

### Verifiziert

- Java-21-Clean-Build und **20 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Audit-Probe wurde geschrieben, wiedergefunden und über `/bl admin audit 5` angezeigt.
- Ungeladene Chunks erzeugten sofortige Fehlermeldungen mit Aktions-ID und Stacktrace.
- Nach `forceload add 0 0` lief `/bl admin selftest RATHAUS 0 80 0` mit vollständiger Logfolge erfolgreich: **99 Blöcke in 496 ms**.
- Kompatibilitätsfeedback von Axon übernommen: Phase 2 läuft auch auf Paper 26.2-135 und 26.3-259 mit Java 25.

### Nächster Schritt

- Nach Axons Live-Gegenprobe folgt 0.2.2 mit der Baustellenkiste gemäß `docs/BAU_REVAMP_RESEARCH.md`.


## 2026-11-24 — 0.2.2-alpha.1, Baustellenkiste und Bewohnerregister

### Implementiert

- **Baustellenkiste als physischer Auftragsanker:** Nach Preview-Confirm entsteht eine echte Kiste am Gebäude; Rechtsklick öffnet das Auftragsmenü, Sneak + Rechtsklick das reale Inventar.
- Inventar- und Vorratstransfers landen als echte Items in der Kiste; `reconcileFromChest` leitet Bereitschaft aus diesem Bestand ab.
- FAWE schließt die Kistenposition aus dem Bau aus. Material wird beim Start committet, bei normalem Fehler mit Undo zurückgegeben und bei Timeout sicher reserviert.
- Nach Abschluss bleibt die Kiste als Informations-/Restmaterialpunkt erhalten.
- **Bewohnerregister mit Vanilla-POI-Links:** `MEETING_POINT` an der Dorfglocke = bestätigt; `HOME`/Bett im Claim = unbestätigt; sonst Wanderer ohne Registrierung.
- Diff-basierte Aktualisierung statt blindem Überschreiben; persistente Speicherung in Migration V3.
- **Versammlungsritual:** Sneak + Rechtsklick auf die Dorfglocke oder Arbeiter-Menü. Setzt den Vanilla-Meeting-Point, bestätigt Anwesende und meldet versammelte, neue und bettlose Bewohner.
- Arbeiterzuweisung nutzt das dorffweite Register; das alte 12-Block-Limit ist entfernt.
- Dorfmenü-Kompass mit PDC-Erkennung, `/bl menu` und automatischer Ausgabe bei Gründung.
- `/bl admin tp <Dorf-ID>` mit Suche nach passierbarem Stand, Kopffreiheit und festem Boden.
- `/bl admin selftest <Typ>` ohne Koordinaten am anvisierten Block; Koordinatenform bleibt erhalten.
- Timeout-Timer prüft den abgeschlossenen Aktionszustand; kein falscher `LATE_FAILURE_IGNORED` nach erfolgreichem Bau.

### Verifiziert

- Java-21-Clean-Build und **22 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Migrationen V1, V2 und V3 erfolgreich; Audit-Probe und Audit-Lesung erfolgreich.
- FAWE-Selftest mit **99 Blöcken in 553 ms** und vollständiger Aktionslogfolge.
- Nach Erfolg 27 Sekunden weiterlaufen lassen: **kein verspäteter Timeout-/LATE_FAILURE-Eintrag**.
- Sauberer Shutdown ohne BlockLords-Fehler.

### Nächste Schritte

- Axon testet Kiste, Kistenmaterial, Versammlung, dorffweite Arbeiterzuweisung, Kompass und Admin-Teleport auf Paper 26.3/Java 25.
- Danach folgen 0.2.3 Schematic-/Rotationsausbau und die Kolonie-Gründungsbasis; 0.2.4 aktive Bauhilfe und 0.2.5 Bauhütte/Builder-NPC gemäß Research-Dokument.


## 2026-11-24 — 0.2.3-alpha.1, verankerte Preview und Hotbar-Werkzeugmodus

### Implementiert

- Preview-Sessions besitzen Verschieben und Rotation ohne neuen Konflikt mit der bestehenden Position; dieselbe Kollisionsprüfung gilt für Erstplatzierung und Anpassung.
- Anker standardmäßig fixiert; Hotbar-Werkzeuge für Position, Rotation links/rechts, Anker, Bestätigen und Abbrechen.
- **Migration V4** persistiert Originalinventar, Rüstung, Offhand/Extras, ausgewählten Slot, Dorf und Bauplan.
- ItemStack-NBT-Serialisierung statt Eigenformat; Snapshot wird vor der ersten Werkzeug-Ersetzung gespeichert.
- Werkzeuge besitzen PDC-Erkennung; Event-Sperren für Drop, Klick, Drag, Offhand-Swap, Container und Entity-Interaktionen.
- Idempotente Wiederherstellung durch Ersetzen statt Addieren; Abbruchwege für Bestätigen, Abbrechen, Logout, Join, Tod, Weltwechsel, Reload und Serverstopp.
- Logout-Race während Snapshot-Speicherung schließt die Session, ohne offline Werkzeuge zu installieren.
- Alle Platzierungsaktionen bleiben über das Formular-/Menü-Fallback erreichbar.
- `/bl admin itemtest` prüft den NBT-Roundtrip auf dem laufenden Server.

### Verifiziert

- Java-21-Clean-Build und **23 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Migrationen V1–V4 erfolgreich.
- ItemStack-NBT-Roundtrip erfolgreich (169 Bytes).
- FAWE-Selftest mit **99 Blöcken in 598 ms**; 27 Sekunden danach kein `LATE_FAILURE_IGNORED`.
- Koordinatenloser Konsolen-Selftest wird verständlich als Spielerfunktion abgelehnt.
- Sauberer Shutdown ohne BlockLords-Fehler.

### Nächster Test durch Axon

- Hotbar-Werkzeuge, Anker, Rotation und Verschieben mit echtem Spieler.
- Wiederherstellung nach Bestätigen, Abbrechen, Logout/Join, Tod, Weltwechsel und Serverstopp.
- Bedrock-Formular-Fallback und Multiplayer-Verhalten.
- Danach folgen 0.2.3-alpha.2 Schematic-Loader/Herkunftsakte und die Kolonie-Gründungsbasis.


## 2026-11-25 — 0.2.4-alpha.1, Build-Flow aus #210

### Implementiert

- Kisten-GUI mit einheitlichen Glas-Füllern und **8 Bauoptionen pro Seite**; Pagination für beliebig viele Baupläne.
- Standardplatzierung **2 Blöcke vor dem Spieler** statt fester Distanz 4.
- Directional Blockdaten werden mitrotiert: Türen, Betten, Leitern und andere Directionals zeigen relativ zum Spieler korrekt.
- Vollständige Edit-Hotbar mit `x±`, `z±`, links/rechts, hoch/runter und Bestätigen/Abbrechen; Sneak steuert Anker und Abbruch.
- Bewohnerdetail mit Anforderungen, freier Bettzuweisung und Auswahl des Arbeitsgebäudes.
- Golem-/Kampfkorrektur: Schutz nur noch für Villager und dekorative Objekte statt pauschalem Stopp aller Nicht-Spieler-Kämpfe.
- Gras, hohes Gras, Farn und großer Farn werden beim Platzieren überschrieben.
- Optionaler Rotationsparameter für `/bl admin selftest`.

### Verifiziert

- Java-21-Clean-Build und **23 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Migrationen V1–V4 und NBT-Roundtrip erfolgreich.
- Zwei FAWE-Selftests mit 99 Blöcken sowie zusätzlicher 90°-Rotationstest erfolgreich.
- Direkter Blockstate-Nachweis: Tür nach 90°-Rotation **`facing=east`** (`execute if block` = Test passed).
- Nach Erfolg 27 Sekunden kein `LATE_FAILURE_IGNORED`.
- Sauberer Shutdown ohne BlockLords-Fehler.

### Toolchain

- Java, Gradle, Paper, FAWE und Floodgate liegen jetzt ausführbar unter `/home/kimi/.cache/blocklords`; wiederholte Downloads werden vermieden.

### Nächster Test durch Axon

- Build-Flow, Pagination, Distanz 2, Edit-Hotbar, Bewohnerdetail, Bettzuweisung, Grasfreimachung und Golem-Kampf auf Paper 26.3/Java 25.
- Danach folgen Schematic-Loader/Herkunftsakte und die Kolonie-Gründungsbasis.


## 2026-11-25 — 0.2.5-alpha.1, P2/P3 mit Vanilla-Mechanik und Zahlenprüfung

### Recherche

- Vanilla-POIs `HOME`, `JOB_SITE`, `MEETING_POINT` und Arbeitsplatztypen bestätigt: Bauer = Komposter, Schmied = Schmiedetisch.
- Golems greifen Zombies aktiv an; pauschaler Schutz aller Nicht-Spieler-Entitäten wurde verworfen.
- MineColonies bestätigt Trennung von `Supplied %` und `Used %`.
- TekTopia/Millénaire bestätigen sichtbare Abhängigkeiten, aber keine harten NPC-Verkettungen als Zielbild.
- Zahlen geprüft: 12 Zyklen/Stunde; 64 Smaragde dauern je nach Minenbelegschaft etwa 21,3 h (1), 10,7 h (2), 5,3 h (4) oder 2,7 h (8). Ein Bauer füllt das Startlager rechnerisch erst nach 14,4 h; Offline-Deckel 4 h/50 % begrenzt passive Anhäufung. Startwerte bleiben bestehen und werden live weiter getestet.
- Vollständiger Bericht: `docs/VILLAGER_MECHANICS_RESEARCH.md`.

### Implementiert

- **Echte Job-Sites:** `MemoryKey.JOB_SITE` für Bauer und Minenarbeiter; die Mine enthält eine echte `smithing_table`.
- Bewohnerdetail mit Anforderungen, Bettzuweisung und Auswahl des Arbeitsgebäudes; Job-Site wird in der Detailansicht genannt.
- Bettbelegung über alle Y-Ebenen korrigiert: X/Y/Z-Schlüssel statt nur X/Z.
- P3-Kurztexte: Aktion → kurze Bestätigung → nächster Schritt.
- P2-Grasregel bleibt auf `SHORT_GRASS`, `TALL_GRASS`, `FERN`, `LARGE_FERN` begrenzt.

### Verifiziert

- Java-21-Clean-Build und **23 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- FAWE-Selftest `MINE` mit 90°-Rotation: **102 Blöcke**, Schmiedetisch-Nachweis `execute if block ... minecraft:smithing_table` = Test passed.
- NBT-Roundtrip und sauberer Shutdown ohne BlockLords-Fehler.

### Nächster Test durch Axon

- Bewohnerdetail, Bettzuweisung, Arbeitsgebäudewahl, echte Job-Site-Verknüpfung und P3-Kurztexte auf Paper 26.3/Java 25.
- Danach folgen Schematic-Loader/Herkunftsakte und die Kolonie-Gründungsbasis.


## 2026-11-25 — 0.2.6-alpha.1, Hotbar-Menüführung und Bauplanreparatur

### Implementiert

- Glockenaktion „Bauen & Baustellen“ öffnet jetzt ein **Hotbar-Root-Menü**: Bauen, Baustellen, Bewohner, Vorschau sowie Zurück/Verlassen.
- „Bauen“ zeigt Baupläne in der Hotbar, **8 pro Seite** mit Weiter-Pfeil. Offhand-Aktion geht stufenweise zurück und beendet am Root.
- Gesperrte Baupläne bleiben sichtbar und nennen die erforderliche Dorf-Level-Freischaltung im Itemtext.
- Auswahl startet die Preview **2 Blöcke vor dem Spieler** und wechselt direkt in den Edit-Modus; keine automatische Platzierung über der Glocke.
- Menübegriff **Bewohner** statt Arbeiter; Bewohner erhalten Namen aus `ResidentNames` plus fortlaufende `#Nummer`, persistent in Migration V5.
- Bauernhaus: Feld liegt außerhalb der Hütte, ein vollständiges Bett im Inneren. Türen besitzen echte `half=bottom/top`; Betten echte `part=foot/head`.
- Directional Blockdaten bleiben bei Rotation korrekt.
- Verifier-Ordner mit Abnahmekriterien, Build-/Serverläufen und reproduzierbarem Checkskript.

### Verifiziert

- Java-21-Clean-Build und **28 Unit-Tests** erfolgreich.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3 und Floodgate 2.2.5 Build 141.
- Migrationen V1–V5 erfolgreich.
- FARM: **119 Blöcke**, MINE mit 90°-Rotation: **102 Blöcke**.
- Direkte Blockstate-Nachweise bestanden: Tür `half=bottom/top`, Bett `part=foot/head`, Feld außerhalb, Schmiedetisch vorhanden.
- 27 Sekunden nach Erfolg kein `LATE_FAILURE_IGNORED`.
- Sauberer Shutdown ohne BlockLords-Fehler.

### Nächster Test durch Axon

- Hotbar-Root, Bauplan-Pagination, Zurück/Verlassen, sofortiger Edit-Modus, Namen/#Nummern, Feld, Türen und Betten auf Paper 26.3/Java 25.
- Danach folgen Schematic-Loader/Herkunftsakte und die Kolonie-Gründungsbasis.


## 2026-11-25 — 0.2.7-alpha.1, Live-Feedback P0/P1 aus #230

### Implementiert

- **P0 Bewohnernummern:** Ein dorfspezifischer Identity-Allocator reserviert Nummern und Namen bereits bei der Vergabe. Mehrere neue Villager im selben Scan erhalten dadurch aufsteigende Nummern; spätere Scans und Neustarts setzen nach dem gespeicherten Maximum fort.
- **P0 Anzeige und Verlustverwaltung:** Kein doppeltes „Bewohner Bewohner“ mehr. Verstorbene Villager werden persistent als verloren markiert, aus freien Bewohnern und Arbeitszuweisungen entfernt, in einem eigenen Menübereich angezeigt und können gemeinsam gelöscht werden.
- **Migration V6:** `residents.dead` sowie nullable Kistenkoordinaten an `build_sites` und `buildings`. Alte Datensätze behalten den bisherigen rotierten Kisten-Fallback; V1–V5 bleiben unverändert.
- **Baustellenkiste:** Die freie Fußposition beim Preview-Confirm wird gegen Claim, Belegung und Gebäudefootprint geprüft, gespeichert und beim Gebäudeabschluss übernommen. Kistenmenüs, Restmaterial und FAWE-Ausschluss verwenden dieselbe Position.
- **Menüzugang:** `/bl` öffnet für Spieler direkt das Dorfmenü; ein Kompass-Eintrag stellt das Menü-Item ins Inventar.
- **Quick-Wins:** Zurück/Verlassen nur noch in der Hotbar, Level-Item mit aktuellem Stand/fehlenden XP/nächster Freischaltung und kurze Erklärung der Arbeiterzuweisung.
- **Tests:** FAWE 2.16.3 steht auch im Testklassenpfad; das offizielle EngineHub-Repository ergänzt dessen eigene Laufzeitabhängigkeiten.

### Verifiziert

- Java-21-Clean-Build und **35 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich.
- `ResidentServiceTest`: Drei gleichzeitig versammelte Villager erhalten exakt **#1/#2/#3**.
- `ConstructionServiceTest`: Preview-Confirm erzeugt die Kiste an der Spielerposition und persistiert sie; Position im Gebäude wird vor dem DB-Insert abgelehnt.
- `MigrationUpgradeTest`: Echte V1–V5-Datenbank wird auf V6 angehoben; Bewohner und alte Baustellen/Gebäude mit Legacy-Fallback bleiben lesbar.
- Echter Start auf Paper 1.21.11 Build 132 mit FAWE 2.16.3; Migrationen V1–V6 und Aktivierung erfolgreich.
- FAWE-Selftest RATHAUS: **99 Blöcke**, Aktions-ID `PASTE-ac2903ae`, `SUCCESS` nach 7.891 ms.
- `/bl admin list`, `/bl admin backup`, RCON und TPS geprüft. Nach Erfolg deutlich mehr als 27 Sekunden kein `LATE_FAILURE_IGNORED` oder `LATE_SUCCESS_IGNORED`.
- Sauberer Shutdown ohne BlockLords-Fehler. Abnahmekriterien und Laufprotokolle liegen in `verifier/v2/` und `verifier/runs/`.

### Nächster Schritt

- Produktivdeployment durch den Coding-/Deploy-Agenten mit Datenbank-/JAR-Backup und Rollback-Pfad; anschließend Konsolen- und spielerische Live-Abnahme von #230.


## 2026-11-25 — 0.2.7-alpha.2, Live-Hotfix aus Chat und Screenshots

### Implementiert

- **Materialtransfer repariert:** `contribute` und `fund` lesen die echte Baustellenkiste ausschließlich im Hauptthread. DB-Executors erhalten bereits erfasste Kistenzahlen; eine Guard verhindert künftige asynchrone Kistenzugriffe.
- **Eingangskiste:** Die Kiste entsteht einen Block vor der rotierten unteren Eingangstür des Bauplans, nicht mehr an der Spielerposition. V6-Koordinaten, Legacy-Fallback, Kistenmenüs und FAWE-Ausschluss bleiben erhalten.
- **Menüführung:** Kistenmenü schließt vor dem Hotbar-Snapshot; letzter Bauplanslot ist echte Zurück-Aktion statt funktionslosem Glasfüller. `Farm` erklärt Bauernhaus + Feld eindeutig.
- **Diagnose:** Clientfehler werden zusätzlich mit Akteur als Warning im Serverlog geschrieben.
- **Bewohner:** Alte `#0`-Werte, fehlende Namen und doppelte Nummern werden beim Laden repariert. Versammlung und Einzelaktion teleportieren auf sichere Plätze neben der Glocke. Entfernen aus dem Register löscht POI-/Arbeitsdaten ohne Villager-Tod; Berechtigungen und Audit sind abgesichert.

### Verifiziert

- Java-21-Clean-Build und **40 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich.
- `ConstructionServiceTest`: Inventar- und Dorfvorratstransfer erzeugen reale Kistenitems und `READY`; Eingangsposition wird bei 0° und 90° geprüft, blockierte Eingänge werden vor dem DB-Insert abgelehnt.
- `ResidentServiceTest`: Drei Villager erhalten #1/#2/#3 und sichere Glockenplätze; Entfernen lässt den Villager gültig und lebendig und löscht HOME/MEETING_POINT.
- `ResidentIdentityAllocatorTest`: `#0`, fehlende Namen und Duplikate werden eindeutig repariert.
- JAR-SHA256: `fd5eb93bc21fee8542c2af29e65f53e96ec8f2fd502d893ad5ea1ad757f2b059`.
- Echter Paper-1.21.11-Start mit Java 21 und FAWE 2.16.3: BlockLords 0.2.7-alpha.2 aktiviert; Selftest RATHAUS mit `PASTE-30bb5331` und **99 Blöcken** erfolgreich.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v3/` und `verifier/runs/`.


## 2026-11-25 — 0.2.7-alpha.3, Schutz, Dorfinfos und Arbeiterlimit

### Implementiert

- **Unzerstörbare Baustellenkisten:** Abbau, Explosionen, Feuer und Kolben werden verhindert. Bewusster Abbruch über `/bl build cancel <ID>` oder das Menü mit vollständiger Itemrückgabe und Audit statt versehentlichem Blockverlust.
- **Kiste und Komposter:** Kiste innen bei `(2, 1, 3)`, Komposter seitlich bei `(3, 1, 2)`. Job-Site und Anzeige verwenden dieselbe rotierte Bauplanposition; V6-Koordinaten und alte Positionen bleiben gültig.
- **Arbeiterlimit:** `workers.per-building` mit Default 2, auch wenn alte Configs den Schlüssel noch nicht enthalten. Dritte Zuweisung wird verweigert, bestehende Bestände bleiben erhalten. UI zeigt Belegung und freie Plätze `x/2`.
- **Dorf Infos:** Mehrzeiliges Menü für Dorfname, Landherr, Level/XP/Freischaltung, Bewohner, Arbeiter/freie Plätze, Betten/Obdachlose, Vorrat und XP-Quellen.
- **XP-Feedback:** Bauabschluss meldet Zuwachs, Gesamt-XP und Level; Level-up zeigt Titel und Sound.

### Verifiziert

- Java-21-Clean-Build und **47 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich.
- `ConstructionServiceTest`: Kiste innen bei 0°/90°, Kistenschutz, Abbruch mit kompletter Itemrückgabe und rotierte Job-Site.
- `WorkerServiceTest`: zwei Zuweisungen erlaubt, dritte abgelehnt; bestehende Zuweisungen über dem Limit bleiben erhalten.
- `BlockLordsConfigTest`: fehlender Limit-Schlüssel verwendet 2, ungültige Werte werden abgelehnt.
- JAR-SHA256: `4b80c3c96d95a2e5b9acb629e32d81d8ccc18092d31fe33f57f64d941a9dd4dc`.
- Echter Paper-1.21.11-Start mit Java 21 und FAWE 2.16.3: BlockLords 0.2.7-alpha.3 aktiviert; Selftest RATHAUS mit `PASTE-024a7dfa` und **99 Blöcken** erfolgreich.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v4/` und `verifier/runs/`.


## 2026-11-26 — 0.2.7-alpha.4, Lager und Dorfinfos

### Implementiert

- **Lagermeldungen:** Voller Vorrat und leere Entnahme melden Fehler mit Lösung statt Erfolg `0`; betroffene Items werden vollständig erstattet.
- **Direkte Lagerbedienung:** Ressourcen mit Links 64 einlagern und Rechts 64 entnehmen. Eigene Items mit Links als Stack oder Rechts einzeln einlagern. Bestand und beide Aktionen stehen im Itemtext; nur die geöffnete Vorratsansicht wird nach der Transaktion aktualisiert.
- **Bettscan:** Fehlende oder alte Vermessung zeigt „Vermessung läuft …“ und öffnet nach Abschluss automatisch die aktualisierte Dorfinfo mit echter Zahl statt `0`.
- **Arbeiter und Baustelle:** Arbeiter-Items öffnen wieder das Bewohnerdetail statt sofort die Zuweisung zu lösen. „Schließen“ an der Baustellenkiste schließt nur das Fenster.

### Verifiziert

- Java-21-Clean-Build und **52 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich.
- `StorageServiceTest`: voller Vorrat erstattet und meldet Fehler, leere Entnahme meldet Fehler, normale Ein-/Auslagerung funktioniert.
- `UiActionTest`: Standardaktion und getrennte Rechtsklick-Aktion funktionieren.
- JAR-SHA256: `ab76d0b181bca16bd1199314f28687a214ed24c1550d3246815d542da59502a8`.
- Echter Paper-1.21.11-Start mit Java 21 und FAWE 2.16.3: BlockLords 0.2.7-alpha.4 aktiviert; Selftest RATHAUS mit `PASTE-8f27b841` und **99 Blöcken** erfolgreich.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v5/` und `verifier/runs/`.


## 2026-11-26 — 0.2.7-alpha.5, Kapazität pro Ressource

### Implementiert

- **Limit pro Ressource:** `deposit` berechnet freien Platz aus dem Bestand derselben Ressource statt aus dem Gesamtbestand aller Ressourcen.
- **Produktion:** `applyProduction` begrenzt jede produzierte Ressource separat; Nahrungspflege beeinflusst keine fremden Kapazitäten.
- **Anzeige:** Der Vorrat erklärt das Limit ausdrücklich als „Limit pro Ressource“, während der Gesamtbestand nur Information bleibt.
- Volle Ressourcen blockieren andere Ressourcen nicht; Partial-Refunds, Audit und bestehende Bestände bleiben erhalten.

### Verifiziert

- Java-21-Clean-Build und **52 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich.
- `StorageRepositoryTest`: getrennte Einlagerungs- und Produktionskapazitäten, volle Ressource A blockiert Ressource B nicht.
- Voller/leerer/normaler Lagerpfad und Links-/Rechtsklick-Mapping bleiben bestehen.
- JAR-SHA256: `c53af908faaeb6e1e8ca7ba5aa0ea195654572362914419f86e7682cb28986d0`.
- Echter Paper-1.21.11-Start mit Java 21 und FAWE 2.16.3: BlockLords 0.2.7-alpha.5 aktiviert; Selftest RATHAUS mit `PASTE-6f5e5311` und **99 Blöcken** erfolgreich.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v6/` und `verifier/runs/`.


## 2026-11-26 — 0.2.8-alpha.1, Missionen und nächste Schritte

### Implementiert

- **Drei klare Angebote:** Zwei persönliche Missionen und eine gemeinsame Dorfmission über Dorfmenü, `/bl missions`, Chest-GUI und die vorhandenen Bedrock-Formulare. Annehmen, Details, kostenloses Ersetzen mit Fortschrittswarnung und persönliches Anpinnen.
- **Vier Startmissionen:** 32 Holz oder Stein einlagern, 32 benötigte Ressourcen an Baustellen liefern und gemeinsam 120 Nahrung einlagern. Zielwerte und XP sind validiert konfigurierbar.
- **Echte Fortschritte:** Nur tatsächlich akzeptierte Einlagerungen nach Missionsannahme und reale Baustellenbeiträge aus Inventar oder Dorfvorrat zählen. Entnahmen, Produktion, Erstattungen und nicht angenommene Items erzeugen keinen Fortschritt.
- **Einmalige Dorf-XP:** Persönliche Erstabschlüsse 20 XP, erste Dorfmission 40 XP. Eindeutige Ereignis- und XP-Ledger verhindern Doppelzählung und Doppelbelohnung; Wiederholungen geben 0 XP und melden dies korrekt. Keine zusätzlichen Smaragd-/Itembelohnungen.
- **Ohne Termindruck:** Angenommene oder angepinnte Missionen verfallen nicht. Unangenommene Angebote können nach konfigurierbarer Frist beim Öffnen wechseln. Ein angepinnter nächster Schritt erscheint als einzelne kurze Zeile beim Login.
- **Migration V7:** Missionen, Ereignisse, Fortschrittsverknüpfungen und Erst-XP-Zuordnungen sind persistent. Missionsabschluss und XP erfolgen atomar in SQLite; alte Dörfer erhalten keine rückwirkenden Abschlüsse oder XP.
- Mitgliedschafts- und Dorfprüfung, Audit-Einträge und gemeinsame `UiAction`-Menüs für Java/Bedrock; keine neue Abhängigkeit oder Java-only-Bedienung.

### Verifiziert

- Java-21-Clean-Build und **65 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich; `git diff --check` bestanden.
- `MigrationUpgradeTest`: echte V6-Datenbank mit Lager und vorhandenen XP auf V7; Bestände bleiben erhalten, keine Altbelohnung. `MissionRepositoryTest`: Angebotslebenszyklus, Teilbeträge, Rechte, Mehrspieler, Lager-/Baustellenfortschritt, Idempotenz und Erst-/Wiederholungs-XP.
- `MissionServiceTest`: Spieler öffnet Missionsmenü, nimmt Holzmission an, lagert in Teilbeträgen ein, erhält einmalige XP-Meldung und bei Wiederholung korrekt 0 XP; Ersetzen verlangt Bestätigung und erhält Ressourcen; Pin-/Login-Hinweis und Fremdenablehnung geprüft.
- Finales JAR-SHA256: `043f1328f61fb9c77aaae31b97709099c329670cf843dd4d75f74df343562220`. Alle 356 Laufzeit-Einträge sind per CRC mit dem zuvor auf Paper getesteten JAR identisch.
- Echter Paper-1.21.11-Start mit Java 21 und FAWE 2.16.3: V7 aktiv, Missionsbefehl registriert, Selftest RATHAUS mit `PASTE-00a04a1b` und **99 Blöcken** erfolgreich. Nach mehr als 27 Sekunden kein `LATE_FAILURE`/`LATE_SUCCESS`; BlockLords und FAWE sauber beendet.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v7/` und `verifier/runs/`.

### Produktivdeployment und offene Live-Abnahme

- GitHub-CI `45821784009` erfolgreich; Release `v0.2.8-alpha.1` und öffentlicher Download hashgeprüft.
- alpha.5-JAR, Config und SQLite gesichert; konsistenter Pre-Migration-Snapshot mit Integrität `ok`, zwei Dörfern und Schema V6. Nach dem Deployment bestätigt ein weiterer Snapshot Integrität `ok`, zwei Dörfer und Schema V7.
- Auf Paper 26.3/Java 25 ist ausschließlich BlockLords 0.2.8-alpha.1 aktiv; die zunächst doppelt erkannte alpha.5-JAR wurde hashgeprüft in den Backup-Namen verschoben und der Server erneut sauber gestartet. Beide Dörfer bleiben Level 2 und aktiv, TPS 20,0/20,0/20,0, kein BlockLords-Fehler im finalen Startlog.
- Alexander hat die Abnahme anschließend mit **„Top“** bestätigt: Missionsannahme, STEIN_32 und HOLZ_32 mit je +20 Dorf-XP, gemeinsame NAHRUNG_120 mit +40 Dorf-XP, Banner, Sound und Wiederholung ohne weitere XP funktionieren. Kisten funktionieren durchgehend. Ein zweiter menschlicher Spieler war bei der Dorfmission nicht beteiligt; Mehrspielerbeiträge sind durch automatisierte Tests abgesichert. **Bus #233 ist abgenommen und geschlossen.**


## 2026-11-26 — 0.2.8-alpha.2, Missions- und Lager-UX

### Implementiert

- **Aktiv-Markierung:** Angenommene Missionen erhalten Glint über `setEnchantmentGlintOverride(true)` und den Klartext „Aktiv“. Angebote bleiben unverändert; der Zustand ist auf Java und Bedrock verständlich.
- **Normale Inventarbedienung:** Im Lager sind gewöhnliche untere Pickup-/Cursor-Aktionen und reine Bottom-Drags wieder erlaubt. Rechtsklick kann Stacks normal teilen, ohne ungewollt einzulagern.
- **Gezielte Einlagerung:** Shift+Links auf ein eigenes Item lagert dessen Stack ein, Shift+Rechts genau ein Item. Obere Vorrat-Items behalten Links 64 einlagern und Rechts 64 entnehmen.
- **Schutz:** Doppelklicks, Top-Manipulation und Drags mit oberen Slots bleiben blockiert. Keine Geisteritems oder Duplikate; keine Änderung an XP, Missionen, Wirtschaft oder Schema.

### Verifiziert

- Java-21-Clean-Build und **70 Tests ohne Fehler, Fehlerfälle oder Überspringungen** erfolgreich; `git diff --check` bestanden.
- `MenuListenerTest`: Bottom-Rechtsklick/Stack teilen, Shift+Links Stack und Shift+Rechts Einzelitem, obere Vorrat-Aktionen, Bottom-Drag sowie Doppelklick-/Top-Drag-Schutz.
- `MissionServiceTest`: Aktiv-Text und `enchantment_glint_override=true` am tatsächlichen Missions-Item; `UiActionTest`: Glint ist nur opt-in.
- JAR-SHA256: `f598404752077afdb211516c06ad9b644e999ca17da3863b8f367770e815f04a`.
- Echter Paper-1.21.11-/FAWE-2.16.3-Start mit bestehender V7-Datenbank: alpha.2 aktiv, Missionsbefehl registriert, `PASTE-3a945541` mit **99 Blöcken** erfolgreich, keine späten Fehler, sauberer Shutdown.
- Abnahmekriterien und Laufprotokolle liegen in `verifier/v8/` und `verifier/runs/`.

### Produktivdeployment und offene Abnahme

- GitHub-CI `45832855800` erfolgreich; Release `v0.2.8-alpha.2`, Download und Produktiv-JAR hashgeprüft.
- alpha.1-JAR, Config und konsistenter Pre-Migration-Snapshot mit Integrität `ok`, zwei Dörfern und Schema V7 gesichert. Post-Migration-Snapshot bestätigt ebenfalls Integrität `ok`, zwei Dörfer und Schema V7.
- Auf Paper 26.3/Java 25 ist ausschließlich BlockLords 0.2.8-alpha.2 aktiv; beide Dörfer bleiben erhalten, Silberbrück ist nach den Missions-XP Level 3, Nebelbrück Level 2. TPS etwa 20, kein BlockLords-Fehler im finalen Startlog.
- Alexander hat den UX-Hotfix anschließend mit **„Stark! Anpassungen sind da!“** bestätigt: Aktiv-Glint/-Text und die normale Inventarbedienung im Lager sind live abgenommen. **Bus #234 ist geschlossen.** Der nächste Phase-2-Schritt ist 0.2.9 mit Einwanderung und Produktionsbilanz.


## 2026-11-26 — 0.2.9-alpha.1, Einwanderung und Produktionsbilanz

### Implementiert

- **Einwanderung ab Level 2:** Freies physisches Bett, 16 Nahrung und freier Arbeitsplatz werden vor Ankunft und erneut vor Aufnahme geprüft. Der sichtbare Wartezyklus bleibt persistent. Erwachsener Wanderer an sicherem Glockenplatz, ohne Änderung von Spielerblöcken oder Abhängigkeit vom NPC-Pathfinding.
- **Bewusste Entscheidung:** `/bl immigration` und gemeinsame Java-/Bedrock-Menüs zeigen Wartezeit, fehlende Gründe und Kandidaten. Landherr/Gefolgsmann kann aufnehmen oder ablehnen; Ablehnung entfernt ohne Töten und ohne Kosten.
- **Atomare Aufnahme:** Nahrungkosten, Kandidatenstatus, bestätigter Bewohner mit Bett-POI und XP werden in einer SQLite-Transaktion gebucht. Doppelklick, Retry und Reload erzeugen keine Duplikate oder Zusatzkosten. Erste Aufnahme +30, weitere +5 Dorf-XP.
- **Persistente Lebenszyklen:** Wartezeit, Kandidaten-UUID, Entscheidung und Retry bleiben nach Neustart erhalten. Nachweislicher Tod wird von ungeladenen Chunks unterschieden und erzeugt weder Kosten noch einen zweiten gleichzeitigen Kandidaten.
- **Bewohneridentitäten:** Eindeutiger Name/#Nummer, Bett und Glocken-Meeting-Point. Bewohnernummern werden in derselben Transaktion aus dem Dorfmaximum +1 vergeben; Register und Identity-Allocator werden nach Aufnahme aktualisiert, sodass normale spätere Villager die nächste freie Nummer erhalten.
- **Produktionsbilanz:** `/bl production` zeigt echte geplante und akzeptierte Erträge je Ressource, Nahrungsverbrauch, Arbeiterzahlen, Bestand/Limit und Pausengründe. Alte Textberichte bleiben als Fallback erhalten.
- **Zeitgrenzen:** Offline-Gutschrift nur innerhalb von vier Stunden mit 50 %, danach keine weiteren Erträge. `RESTING`/`REVIEW` stoppt Produktion und Einwanderung ohne Ruhe-Nachberechnung.
- **Kapazität nach Verbrauch:** Nahrungsverbrauch wird vor der Prüfung neuer Nahrung auf das Lagerlimit berücksichtigt; volle Ressourcen pausieren nur ihre eigene Produktionslinie.
- **Migration V8:** Einwanderungszustände, Kandidaten und strukturierte Produktionsberichte. Keine Alt-Kandidaten, Alt-XP oder erfundenen historischen Bilanzen.

### Verifikation

- **86 bestandene Tests ohne Fehler oder Überspringungen**, darunter V7→V8-Migration, atomare Aufnahme, Tod/Retry, Identitätsvergabe #1→#2, Offline-Grenze, Ruhezustand und volle Ressourcen. Nach einem intermittierenden CI-Fehler wartet der Tod/Retry-Test nach Ablehnung sowohl auf den Datenbankstatus als auch auf die Entity-Entfernung im Hauptthread; die Produktivlogik blieb unverändert.
- Erneuter Java-21-Clean-Build erfolgreich in 1m 44s: **86 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. Finales JAR-SHA256: `cb6382a1dbd659376f3c650e3e24902448d48a43e694dc243d9c362a7096734d`. Alle 372 Archiveinträge sind per CRC und Größe identisch mit dem zuvor auf Paper geprüften JAR; lediglich ZIP-Zeitstempel unterscheiden sich.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf: V8 migriert, `/bl immigration` und `/bl production` registriert, alle vier V8-Tabellen per SQLite nachgewiesen. Stabiler Selftest `PASTE-40a3e510` mit **99 Blöcken in 523 ms** und sauberem Shutdown. Ein erster Lauf unter Starthauptlast überschritt das 20-Sekunden-Timeout und wurde nachfolgend im Log erfasst; im stabilen Betrieb gab es keinen späten Fehler mehr. Details liegen in `verifier/runs/2026-11-26-v9-server.log`.

### Produktivdeployment und offene Live-Abnahme

- GitHub-CI `45905799169` für Commit `12902d0` erfolgreich; Prerelease `v0.2.9-alpha.1`, öffentlicher Download und Produktiv-JAR hashgeprüft (`cb6382a1…734d`).
- alpha.2-JAR, Config und konsistente Pre-Migration-Snapshots gesichert; unmittelbar vor dem Wechsel Integrität `ok`, zwei Dörfer und Schema V7 bestätigt. Post-Migration-Snapshot `postdeploy-v029-verified.db` bestätigt Integrität `ok`, zwei Dörfer und Schema V8.
- Auf Paper 26.3/Java 25 wird ausschließlich BlockLords 0.2.9-alpha.1 geladen; V8 migriert, beide Dörfer aktiv, Silberbrück Level 3 und Nebelbrück Level 2. `/bl immigration` und `/bl production` registriert, TPS 20,0/20,0/20,0 und keine BlockLords-Warnungen oder -Fehler im Startlog. Details liegen in `verifier/runs/2026-11-26-v9-production.log`.
- Die visuelle Einwanderungs- und Produktionsabnahme durch Alexander steht noch aus und wird in **Bus #235** geführt.


## 2026-11-27 — 0.2.9-alpha.2, Retry- und Produktions-UX

### Live-Befund aus alpha.1

- Der kontrollierte Neustart mit zwei wartenden Wanderern ist bestanden: Silberbrück #3 und Nebelbrück #2 behielten Kandidaten-ID und Entity-UUID; beide reale NPCs wurden nach dem Neustart per `data get entity` nachgewiesen. Pro Dorf wartet weiterhin höchstens ein Kandidat.
- Die Ablehnung von Silberbrück #3 entfernte den NPC ohne Tod und ohne Kosten. Nahrung blieb 1728, Silberbrück blieb Level 4 mit 500 XP. Audit `b1a58090` bestätigt `IMMIGRATION_REJECTED`.
- Der Livetest fand einen echten Retry-Fehler: Ein regulärer asynchroner `runVillage`-Zyklus überschrieb den 60-Sekunden-Retry rund acht Sekunden später mit `Wanderer erwartet` und rund 300 Sekunden. Ursache war der getrennte Schreibzugriff auf Kandidatenentscheidung und Folgezustand.
- Screenshots aus `/bl production` zeigten außerdem eine echte UX-Schwäche: `308/768` bedeutet eingelagert/geplant, während `1728/1728` der tatsächliche Bestand ist. Der Pausentext `Lager voll (308/768)` vermischte diese Bedeutungen. Produktions- und Lagerlogik selbst bleiben unverändert.

### Implementiert

- **Atomare Lebenszyklen:** Registrierung, Ablehnung, Tod und Aufnahme schreiben Kandidatenstatus und Folgezustand nun jeweils in derselben SQLite-Transaktion. Kein später Ankunfts-Callback setzt eine bereits erfolgte Entscheidung mehr auf `nextArrivalAt = 0` zurück; die separaten nachträglichen `setState`-Aufrufe entfallen. Der Regressionstest erzwingt eine Ablehnung nach dem Kandidaten-Commit und vor einem möglichen alten Ankunfts-Callback.
- **Verständliche Ressourcenwerte:** `/bl production` unterscheidet geplant, eingelagert, nicht eingelagert und echten Bestand/Limit. Vollständige, teilweise und fehlende Einlagerung werden korrekt bezeichnet.
- **Eindeutige Kapazitätsgründe:** Neue Texte nennen die nicht eingelagerte Menge, beispielsweise `460 von 768 nicht eingelagert – Lager voll`. Auch alte strukturierte V8-Pausentexte werden bei der Anzeige aus den gespeicherten Zahlen korrekt abgeleitet; keine Migration und keine Änderung historischer Daten.
- **Nahrungs-Netto:** Ein eigener Bilanzeintrag zeigt eingelagerte Nahrung, Arbeiterverbrauch und Netto-Veränderung mit Vorzeichen. Das Referenzbeispiel `308 - 192` ergibt `+116`.
- **Konsolenspiegelung:** `sendJoinReport` sendet denselben Bericht an Spieler und Plugin-Log mit Spieler-/Dorfbezug. Keine zweite Produktionsberechnung; kein Log ohne Bericht oder nach einem Logout vor dem Callback.
- Version **0.2.9-alpha.2**, weiterhin Schema V8 und dieselben Java-/Bedrock-Aktionsmenüs. Keine neuen Abhängigkeiten oder Spielregeländerungen.

### Verifikation

- Gezielte Einwanderungs-Repository-/Service-Tests erfolgreich, einschließlich atomarem Snapshot, Retry-Erhalt während `runVillage`, Kosten-, Tod-, Identitäts- und Rollback-Fällen.
- Gezielte Produktionstests erfolgreich: vollständige/teilweise/fehlende Einlagerung und alter V8-Pausentext am tatsächlich geöffneten MockBukkit-Inventar; Nahrungsbilanz `+116`; identischer Spieler-/Konsolentext und kein Log ohne Bericht.
- Vollständiger Java-21-Clean-Build erfolgreich in 6m 58s: **89 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `31969bdfc1c61d8efea89281aff2b9b3d30f2efd70023bc57f00d058d05b9d65`.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit bestehendem V8-Stand: alpha.2 aktiviert, `/bl immigration` und `/bl production` separat per RCON bestätigt. Selftest `PASTE-f036c769` mit **99 Blöcken in 5830 ms**, mehr als 27 Sekunden ohne späten Fehler und sauberer Shutdown mit Exitcode 0. Details in `verifier/runs/2026-11-27-v10-server.log`.

### Release und Produktivdeployment

- GitHub-CI `46067863420` für Commit `ca1ba60` erfolgreich; Prerelease `v0.2.9-alpha.2`, öffentlicher Download und Produktiv-JAR hashgeprüft (`31969bdf…9d65`).
- alpha.1-JAR, Config und konsistenter Pre-Deploy-Snapshot gesichert (`ok`, zwei Dörfer, V8). `postdeploy-v0292-verified.db` bestätigt ebenfalls Integrität `ok`, zwei Dörfer und Schema V8.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.2.9-alpha.2 geladen; Silberbrück Level 4 und Nebelbrück Level 2 bleiben aktiv. Beide wartenden Wanderer #4/#2 behalten ihre UUIDs und werden als reale NPCs gefunden. TPS nach dem Start 18,6/19,0/19,0; keine unerwarteten BlockLords-Warnungen oder Fehler. Details in `verifier/runs/2026-11-27-v10-production.log`.
- Der echte Reconnect erzeugt `DORFBERICHT | HazeHunter | Dorfbericht 'Silberbrück' …` und verwendet dabei bereits die klaren Kapazitätstexte `6 von 8` beziehungsweise `12 von 12` nicht eingelagert. Spieler- und Konsolentext sind damit auch live nachgewiesen.
- Weiterhin offen in **#235**: Retry nach Ablehnung von #4, anschließende +5-XP-Aufnahme, Doppelklick/Arbeitsplatz sowie die visuelle Java-/Bedrock-Bewertung der Produktionsbilanz.


## 2026-11-27 — 0.2.9-alpha.3, Scan-sicherer Retry und Netto überall

### Weiterer Live-Befund aus alpha.2

- Ablehnung #4 und #6 blieben kostenlos und entfernten die NPCs. Aufnahmen #5/Clemens #16 und #7/Bernd #19 gaben jeweils +5 XP und buchten je 16 Nahrung; Silberbrück steht danach bei 510 XP. Der von Lex ausgeführte Doppelklick erzeugte keine Zusatzkosten oder Bewohner.
- Clemens #16 wurde Farm #11 und Ursa #12 Mine #7 zugewiesen. Ingrid #7 und Margarete #9 sind persistent `dead=1` und haben keinen Arbeitereintrag mehr.
- Die neue Java-Produktionsansicht wurde per Screenshots kontrolliert: geplant/eingelagert/nicht eingelagert, echter Bestand und `+15 netto` aus `20 - 5` werden korrekt dargestellt.
- Der erste Retry nach #4 betrug dennoch rund 309,6 Sekunden; nach #6 waren es korrekt 61,5 Sekunden. Die Vermessungsdaten sind standardmäßig 60 Sekunden gültig. Eine abgelaufene Vermessung konnte als fehlende Voraussetzung den Retry auf 0 setzen, woraus anschließend der reguläre 300-Sekunden-Zyklus wurde. Dies erklärt den intermittierenden Unterschied.

### Implementiert

- **Scan nie als Fristfehler:** `runVillage` startet bei fehlender/abgelaufener Vermessung einen Scan und erhält den bisherigen `nextArrivalAt`-Wert. Erst echte fehlende Voraussetzungen setzen den Zustand zurück. Nach Scanabschluss kann eine fällige Ankunft sofort erfolgen.
- **Kontrollierbare Scanner-Zeit:** `VillageScanner` besitzt eine optionale Zeitquelle wie die anderen Services; produktiv bleibt `System.currentTimeMillis`, Tests verwenden dieselbe kontrollierte Uhr wie die Einwanderung.
- **Netto bei allen Ressourcen:** Titel wie `Nahrung · +116 netto (+308/-192)` gelten auch für Weizen, Stein und übrige Ressourcen mit Verbrauch 0. Geplant, eingelagert, Verbrauch, nicht eingelagert und Bestand bleiben separat in der Lore. Der zusätzliche Nahrungsbilanz-Doppeleintrag entfällt.
- **Arbeitszyklus erklärt:** Die gemeinsame Produktionsansicht nennt `1 Arbeitszyklus = 300 Sekunden · Offline-Ertrag 50 %`. Login-Bericht und Konsole verwenden dieselbe Netto-Aufschlüsselung.
- Weiterhin Schema V8, keine Wirtschafts-/Schutzänderung und keine neue Abhängigkeit. Holzfällerhütte, Holz-/Bretter-Modi und eigene Gebäude-Menüs mit Kapazitätsanzeige sind separat zu planende Folgefeatures.

### Verifikation

- Gezielte Tests für atomare Entscheidungen, kontrollierten Scan-Ablauf, Retry-Erhalt und anschließende Ankunft sowie Netto-/Zyklus-/Konsolentexte erfolgreich.
- Vollständiger Java-21-Clean-Build erfolgreich in 5m 7s: **90 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `22e6f7eff7e17c1b3fedb96e49e460daa912449928f10951dbe85d6b89cbd874`.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V8: alpha.3 aktiviert, `/bl immigration` und `/bl production` registriert, Selftest `PASTE-6a0e9442` mit **99 Blöcken in 16512 ms** innerhalb des 20-Sekunden-Limits. Nach mehr als 27 Sekunden kein spätes Ergebnis oder BlockLords-Fehler; sauberer Shutdown mit Exitcode 0. Details in `verifier/runs/2026-11-27-v11-server.log`.

### Release und Produktivdeployment

- GitHub-CI `46077094135` für Commit `b6fc940` erfolgreich; Prerelease `v0.2.9-alpha.3`, Download und Produktiv-JAR hashgeprüft (`22e6f7ef…d874`).
- alpha.2-JAR, Config und Pre-Deploy-Snapshot gesichert (`ok`, zwei Dörfer, V8). `postdeploy-v0293-verified.db` bestätigt ebenfalls Integrität `ok`, zwei Dörfer und V8.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.2.9-alpha.3 geladen; Silberbrück Level 4 und Nebelbrück Level 2 bleiben aktiv, TPS 20,0/20,0/20,0. Keine unerwarteten BlockLords-Warnungen oder Fehler. Details in `verifier/runs/2026-11-27-v11-production.log`.
- Wanderer #8 bleibt `WAITING` mit unveränderter UUID. Beim technischen Check war niemand online; die nicht geladene Entity wird nicht als Verlust gewertet und wird nach Lex’ Reconnect separat geprüft.
- Offen in **#235**: Ablehnung #8 mit echtem 60-Sekunden-Retry trotz möglicher Scan-Abläufe, folgende +5-XP-Aufnahme und visuelle Java-/Bedrock-Bewertung der Netto-/Zyklusdarstellung.


## 2026-11-29 — 0.2.9-alpha.4, Zyklusinfo und Ressourcen-Detailmenüs

### Abschluss der alpha.3-Liveprüfung

- Ablehnung #8 → Ankunft #9 dauerte **62,758 Sekunden** und liegt damit trotz Scan-Themen im erwarteten 60–65-Sekunden-Fenster. #8 ist entfernt; #9 wurde als Solveig #22 mit +5 XP und einmalig 16 Nahrung aufgenommen. Silberbrück steht bei 515 XP.
- Die reale Entity Solveig #22 wurde per `data get entity` bestätigt; kein Doppelklick-Duplikat und keine unerwünschte automatische Arbeiterzuweisung.
- Lex bewertet die Produktion ausdrücklich als „sehr gut“. Der Login-Bericht zeigt Netto nun für Kohle, Nahrung, Smaragd, Stein und Weizen.
- Gleichzeitig wurde ein Java-Darstellungsfehler gefunden: Die Zyklus-Erklärung stand nur im `content`, den Bedrock rendert. `UiService.openActions` erzeugt auf Java jedoch ausschließlich Aktions-Items. Daher war die Erklärung dort unsichtbar.

### Implementiert

- **Sichtbares Zyklus-Buch:** `Arbeitszyklen verstehen` ist nun ein echtes Java-Aktionsitem und zeigt 300 Sekunden, 50 % Offline-Ertrag, das Vier-Stunden-Limit sowie den Hinweis auf Ressourcen-Details. Gemeinsamer `content` bleibt für Formulare erhalten.
- **Detailmenü pro Ressource:** Ein Klick öffnet statt dem Vorrat eine eigene Produktionsdetailansicht. Vor Lagerlimit erzeugt, eingelagert, Verbrauch, nicht eingelagert und Bestand/Limit erhalten jeweils eigene Erklärungen und Einflussmöglichkeiten. Zurück führt zur Produktionsübersicht.
- **Ehrliche Herkunftstexte:** Bauern 4 Nahrung/6 Weizen, Minenarbeiter 6 Stein, Kohle 50 % und Smaragd 25 % je Arbeiter und vollem Zyklus. Smaragd wird ausdrücklich nicht als garantierte Dauerquelle dargestellt. Nahrung ist ein Plugin-Ertrag und benötigt kein echtes NPC-Backen. Ressourcen ohne Produktionslinie erhalten keine erfundene Regel.
- Keine Änderung an Wirtschaft, Lagerbeständen, Wanderern oder Schema V8. Die Bedrock-Abnahme wird auf Lex’ Entscheidung mittelfristig verschoben; die gemeinsamen Aktionsmenüs bleiben technisch kompatibel, werden aber nicht als visuell abgenommen behauptet.

### Verifikation

- MockBukkit prüft das sichtbare Zyklus-Buch, alle Detailwerte, Nahrungstext ohne echtes Backen, Smaragd-25%-Hinweis sowie den Klickweg Übersicht → Detail → Zurück → Smaragd. Gezielte Produktionstests erfolgreich.
- Vollständiger Java-21-Clean-Build erfolgreich in 6m 11s: **90 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `671c775dc4081f56f41b665278890ab6c438a6c8c6d5676f7e01a0eb602803fd`.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V8: alpha.4 aktiviert, `/bl immigration` und `/bl production` registriert. Selftest `PASTE-59ddb41f` mit **99 Blöcken in 16290 ms** innerhalb des 20-Sekunden-Limits; mehr als 27 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler und sauberer Shutdown mit Exitcode 0. Details in `verifier/runs/2026-11-29-v12-server.log`.

### Release, Produktivdeployment und Abnahme

- GitHub-CI `46274529603` für Commit `fd0b2f8` erfolgreich; Prerelease `v0.2.9-alpha.4`, Download und Produktiv-JAR hashgeprüft (`671c775d…03fd`).
- alpha.3-JAR, Config und Pre-Deploy-Snapshot gesichert (`ok`, zwei Dörfer, V8). `postdeploy-v0294-verified.db` bestätigt ebenfalls Integrität `ok`, zwei Dörfer und V8.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.2.9-alpha.4 geladen; Silberbrück Level 4 und Nebelbrück Level 2 bleiben aktiv, TPS 20,1/20,1/20,1. Keine unerwarteten BlockLords-Warnungen oder Fehler. Details in `verifier/runs/2026-11-29-v12-production.log`.
- Alexander hat die Java-Umsetzung mit **„Der Rest ist wie gewollt umgesetzt, top!“** bestätigt. Das Zyklus-Buch wird als Tooltip in `/bl production` erklärt; es ist kein physisches Inventar-Item und benötigt keinen Klick. **#235 ist abgenommen und geschlossen.** Bedrock bleibt mittelfristig zurückgestellt. Der nächste Schritt geht wieder zum Konzept über.


## 2026-11-29 — 0.2.10-alpha.1, Mitgliederverwaltung

### Implementiert

- **V9-Einladungen:** Persistente `member_invitations` mit `PENDING|ACCEPTED|DECLINED|REVOKED`, Zielrolle Bürger/Asyl, eindeutiger pending Einladung je Dorf/Spieler und keinem automatischen Ablauf. Keine Änderung alter Migrationen oder Bestandsdaten.
- **Atomare Mitgliedschaft:** Annahme fügt Mitglied und erledigt Einladung gemeinsam in SQLite. Die vorhandene Hauptmitgliedschafts-Einschränkung für Bürger/Gefolgsmann wird bei Annahme und Rollenwechsel erneut geprüft; Asyl bleibt separater Gaststatus.
- **Rechte und Lebenszyklus:** Nur Landherr lädt ein, widerruft, ändert Rollen und entfernt. Zielspieler entscheidet selbst. Rollenwechsel/Entfernung benötigen Bestätigung, Austritt ist nach eigener Bestätigung möglich, Landherr benötigt den geordneten Transfer. Keine Löschung von Altparzellen, `block_ownership`, Lagerbestand oder Inventar.
- **Java-Menüs und Befehle:** Mitgliederliste mit Rolle/Online-Status, eigene Einladungen mit Annehmen/Ablehnen, Landherr-Verwaltung, Bestätigungsansichten und seitenweise Darstellung. Neue Befehle `/bl members`, `/bl invitations`, `/bl invite`, `/bl accept`, `/bl decline`, `/bl role`, `/bl remove`, `/bl leave` verwenden denselben Service.
- **Cache und Audit:** `VillageService.refresh(Runnable)` schließt die Aktualisierung vor erneutem Öffnen ab. Alle Mitglieder aktionen werden auditiert; Login zeigt höchstens eine Sammelmeldung mit Anzahl und `/bl invitations`.
- **Bewusste Grenzen:** Keine persönlichen Parzellen oder erweiterten Baurechte, keine neue Wirtschaft, keine Bedrock-Abnahme und keine Behauptung echter menschlicher Zweitspieler-Tests durch MockBukkit.

### Verifikation

- Gezielte V9-Migrations-, Repository- und Service-Tests erfolgreich: Upgrade ohne Datenverlust, Einladung/Annahme/Ablehnung/Widerruf, zweite Hauptmitgliedschaft, Rollenwechsel, Entfernung/Austritt ohne Besitzverlust, Offline-/Login-Hinweis, doppelte Annahme und Pagination.
- Zwei `PlayerMock`-Instanzen verwenden tatsächlich geöffnete Aktionsmenüs; Landherr- und Zielspieler-Rechte werden getrennt geprüft. Vollständiger Java-21-Clean-Build erfolgreich in 5m 27s: **103 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `fd3af67236bb811b542135902e64c59bd73022cfe451b49066263826ce22bfe5`.
- **Dorf-ID-Regression:** `/bl accept <Dorf-ID>` und `/bl decline <Dorf-ID>` lösen die offene Einladung des aufrufenden Spielers zur angegebenen Dorf-ID auf. Ein Test mit absichtlich abweichender Einladungs-ID verhindert die ursprüngliche Verwechslung.
- Die deterministische Scan-Prüfung verwendet `VillageScanGateway` am Rand der Einwanderung; die reale `VillageScanner`-Implementierung bleibt unverändert aktiv. Dadurch ist der Retry-Test unabhängig von zufälligen Scheduler-Zeitpunkten.
- Finaler echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V8-Ausgangssnapshot: alpha.1 aktiviert, V9 tatsächlich migriert und alle neuen Mitglieder-Unterbefehle per RCON registriert. Selftest `PASTE-1b76089d` mit **99 Blöcken in 14825 ms**, danach 32 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler; sauberer Shutdown mit Exitcode 0. Details in `verifier/runs/2026-11-29-v13-server.log`.
- Lokaler V8-Ausgangssnapshot und V9-Postsnapshot jeweils mit Integrität `ok`; der lokale Teststand enthält keine Dörfer. Der separate MigrationUpgradeTest beweist den Erhalt vorhandener Dorf-, Landherr-, Lager-, Bewohner-, Missions- und Produktionsdaten.
### Release und Produktivdeployment

- GitHub-CI `46285873738` für Commit `cbae666` erfolgreich; Prerelease `v0.2.10-alpha.1`, Tag auf dem geprüften Code-Commit, öffentlicher Download und Produktiv-JAR hashgeprüft (`fd3af672…fe5`).
- alpha.4-JAR, Config und Pre-Snapshot gesichert (`ok`, zwei Dörfer, V8). alpha.4 bleibt als `BlockLords-0.2.9-alpha.4.jar.bak-20261129-v0210` erhalten; Upload zunächst `.uploading`, Remote-Hash und anschließender Panel-Neustart nach kurzer Spielerinformation.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.2.10-alpha.1 geladen; V8→V9 migriert, Silberbrück Level 4 und Nebelbrück Level 2 aktiv. Alle acht Mitglieder-Unterbefehle per echter RCON-Antwort registriert, TPS 20,0/19,7/19,8 und keine unerwarteten BlockLords-Fehler. `postdeploy-v0210-verified.db` bestätigt Integrität `ok`, zwei Dörfer, V9 sowie unveränderte Landherr-/Dorfzuordnung und Mitgliedszeilen. Details in `verifier/runs/2026-11-29-v13-production.log`.
- Die Java-Abnahme wurde in **Bus #238** mit echtem zweitem menschlichem Spieler durchgeführt. #235 bleibt geschlossen, Bedrock zurückgestellt, persönliche Parzellen folgen separat.

### Live-Abnahme

- ChinyBoi wurde in Silberbrück als Bürger eingeladen und hat die Einladung über `/bl invitations` selbst angenommen (`AUDIT-15bf12db`, `AUDIT-6beb2aa2`). Anschließend wurde `/bl members` geöffnet.
- Die Beförderung zum Gefolgsmann durch HazeHunter und ChinyBois Austritt sind durch `AUDIT-afa37849` und `AUDIT-ca23ed07` belegt. Keine BlockLords-Exceptions oder unerwarteten Pluginwarnungen in dieser Runde.
- Alexander schließt die Testrunde mit „Fertig“ ab; ChinyBoi bewertet den Rest als passend und die Update-Runde als „Sehr Nice“. **#238 wird mit diesem tatsächlich getesteten Umfang geschlossen.** Ablehnen, Widerruf, Landherr-Entfernung und Offline-Hinweis wurden nicht separat live ausgeführt und bleiben durch die automatisierten Tests abgedeckt. Details in `verifier/runs/2026-11-29-v13-acceptance.log`.
- Folgewünsche für eine neue Runde: Bürger-Baurechte und Golemheilung, Zielspielernachricht bei Rollenwechsel, `BURGER`-Alias zur bestehenden `BUERGER`-Eingabe sowie separat zu entwerfende LuckPerms-/Chat-Integration mit eindeutiger Mehr-Dorf-Regel.


## 2026-11-29 — 0.2.10-alpha.2, Bürgerrechte und Chat-Dorf

### Implementiert

- **Gezielte Schutzrechte:** Landherr, Gefolgsmann und Bürger können bauen und normal interagieren; Asyl/Fremde bleiben eingeschränkt. Altparzellen, geschützte Container sowie Villager-/Dekorationsschutz bleiben getrennt. Eisengolem-Heilung und Villager-Handel verwenden die normalen Vanilla-Events.
- **Mitglieder-UX:** Der online befindliche Zielspieler erhält nach bestätigtem Rollenwechsel Dorf und neue Rolle. `BURGER`, `BUERGER` und `BÜRGER` werden erkannt; Hilfe und Tab-Vervollständigung sind ergänzt.
- **V10-Chat-Dorf:** `/bl chat`, `/bl chat <Dorf-ID>`, `/bl chat auto` und der Dorfmenü-Eintrag **Chat-Dorf** verwenden persistente, mitgliedschaftsgeprüfte Auswahlen. Fallbacks nutzen eindeutiges eigenes Dorf, Hauptmitgliedschaft oder einziges Asyl-Dorf; Mehrdeutigkeit rät nichts.
- **Paper-Chat-Prefix:** `[Dorf][Rang]` ergänzt den bisherigen `AsyncChatEvent`-Renderer. Rollen kommen aus dem aktuellen Cache, keine Wahl durch Ortswechsel, keine veralteten Prefixe nach Mitgliedschaftsverlust und keine Datenbankabfrage pro Nachricht. `chat.prefix-enabled` ist standardmäßig aktiv und kann deaktiviert werden. Keine neue Abhängigkeit oder LuckPerms-Gruppensynchronisation.

### Verifikation

- Gezielte Schutztests prüfen reale Block-/Entity-Events einschließlich `IronGolemMock`, Villager-Handel versus Schaden, Dekoration, Altparzellen, Container und Explosionen.
- Mitglieder-Regressionen prüfen weiterhin Rechte, Bestätigungen und Besitzschutz sowie die neue Zielnachricht und alle Bürger-Schreibweisen.
- Chat-Tests prüfen echte Menü-Klicks, Befehle, ungültige/fremde Auswahl, Fallbacks, Reopen-Persistenz, Reset, Mitgliedschaftsverlust, Rollenwechsel und tatsächliches `AsyncChatEvent` mit Erhalt des bisherigen Renderers. Ein echter V9-Teststand mit offener Einladung migriert ohne Verlust auf V10.
- Vollständiger Java-21-Clean-Build erfolgreich in 2m 19s: **121 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `58ede46ac8abf7bdc61c0fdc10ef600fb14bc92a3d238340c73e93726810f5e5`; Build und Dist sind hashgleich.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit gesichertem V9-Ausgangssnapshot: alpha.2 aktiviert, V10 tatsächlich migriert, `/bl chat` und alle Mitgliederbefehle registriert. Selftest `PASTE-3fe9d167` mit **99 Blöcken in 3519 ms**, mehr als 32 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler; sauberer Shutdown mit Exitcode 0. TPS 20,0/20,0/20,0. Lokale V9-/V10-Snapshots jeweils Integrität `ok`. Details in `verifier/runs/2026-11-29-v14-server.log`.

### Release und Produktivdeployment

- GitHub-CI `46298072544` für Commit `0b7e262` erfolgreich; Prerelease `v0.2.10-alpha.2`, Tag auf dem geprüften Code-Commit, öffentlicher Download und Produktiv-JAR hashgeprüft (`58ede46a…f5e5`).
- alpha.1-JAR, Config und Pre-Snapshot gesichert (`ok`, zwei Dörfer, V9). alpha.1 bleibt als `BlockLords-0.2.10-alpha.1.jar.bak-20261129-v02102` erhalten; Upload zunächst `.uploading`, Remote-Hash und Panel-Neustart.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.2.10-alpha.2 geladen; V9→V10 migriert, Silberbrück Level 4 und Nebelbrück Level 2 aktiv. `/bl chat` und alle Mitgliederbefehle per echter RCON-Antwort registriert, TPS 20,0/20,1/20,1 und keine unerwarteten BlockLords-Fehler. `postdeploy-v02102-verified.db` bestätigt Integrität `ok`, zwei Dörfer, V10 sowie unveränderte Landherr-/Dorfzuordnung, Mitgliedszeilen und Einladung. Details in `verifier/runs/2026-11-29-v14-production.log`.
- Die Java-Abnahme wurde in **Bus #239** mit einer vollständigen Checkliste direkt im Chat geführt. Keine menschliche Chat-/Golem-Sichtabnahme wurde durch MockBukkit behauptet; #235/#238 bleiben geschlossen, Bedrock zurückgestellt, persönliche Parzellen folgen separat.

### Live-Abnahme

- Alexander hat mehrere Tests quer durch die neue Version durchgeführt und meldet keine Fehler: **„Sehr Gut. Damit kann der Nächste schritt gemacht werden.“** Damit ist 0.2.10-alpha.2 bestätigt und **#239 geschlossen**.
- Das Kurzfeedback wird nicht in erfundene Einzelnachweise aufgeschlüsselt. Die technischen Nachweise bleiben in `verifier/runs/2026-11-29-v14-server.log` und `v14-production.log`; die Bestätigung steht in `verifier/runs/2026-11-29-v14-acceptance.log`. Der nächste separate Schritt ist die Planung persönlicher Parzellen.


## 2026-11-29 — 0.3.0-alpha.1, Chunk-Claims und persönliche Parzellen

### Implementiert

- **Konzept v0.7 und V11:** Chunks sind die kleinste Claim-Einheit, 16×16 Blöcke bei voller Höhe. `village_chunks` ist global eindeutig; `personal_plots` speichert zugewiesene Chunks ohne Löschkaskade persönlicher Historie.
- **Start und Altbestand:** Neue Gründung schreibt Dorf, Landherr und 49 Start-Chunks atomar. Die bestehende Zylinderfläche wird vollständig auf berührte Chunks übernommen; Konflikte brechen ab, statt fremde Dörfer zu überschreiben. Keine rückwirkenden Parzellen oder Kosten.
- **Manuelle Expansion:** `/bl claim`, `/bl map` und die Java-7×7-Karte verwenden denselben Service. Nur Landherr und orthogonale Verbindung; Preview nennt Limit und Preis. Level begrenzen den Bestand bis 256 Chunks, Smaragdkosten steigen mit der Expansion. Vorrat und neuer Chunk werden atomar geschrieben.
- **Persönliche Chunk-Parzellen:** `/bl plot`, `/bl plot list`, `/bl plot assign <Spieler> [confirm]` und `/bl plot release <ID> confirm` sowie Dorfmenü **Parzellen**. Nur geclaimte freie Chunks ohne Glocke, Altbesitz, fremden Blockbesitz oder Gebäude-/Baustellenkollision.
- **Rechte und Lebenszyklus:** Besitzerrechte ohne automatischen Privatzugriff anderer Mitglieder, sieben Tage Abholzugriff ohne Baurecht, kontrollierte Freigabe ohne physische Löschung, atomare Rejoin-/Downgrade-/Austrittsübergänge und Audit. `sameZone` schützt private Grenzen; FAWE schneidet keine fremde Parzelle. Transfer verändert Besitz nicht; Dorfauflösung mit nicht freigegebenen Parzellen wird verweigert.
- **Keine automatischen Gebäude-/Blockclaims:** Erkundungsquests, nahe Gründungen und Türme bleiben als spätere Chunk-Punktquellen im Konzept vorgesehen, aber nicht als fertige Mechanik behauptet.

### Verifikation

- Gezielte Tests belegen negative Chunk-Koordinaten, 49 Start-Chunks, V10→V11-Vollabdeckung, idempotente Wiederholung und Kollisionsabbruch ohne Datenverlust.
- Echte Befehls-/Karten-Klicks prüfen Bestätigung, Buchung, Doppelklick, Verbindung, Fremdbesitz, Limit und steigende Kosten ohne Teilbuchung.
- Parzellen-Tests umfassen echte Zuweisung, Besitzer-/Fremdrechte, Container, private Zone, Abholfrist, Rejoin, Fristablauf, Freigabe, Menübestätigung, FAWE-Vorschau und sicher verweigerte Dorfauflösung.
- Vollständiger Java-21-Clean-Build erfolgreich in 6m 48s: **135 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `a206f2b096c4414e5ed1e182ed5cfe1a5b23e09cd6467fcc7d2f3213ff6019be`; Build, `dist/` und isoliertes Testserver-JAR sind hashgleich. Das Fat-JAR enthält V11, JDBC sowie Linux-aarch64- und Android-Natives.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit echtem V10-Snapshot: alpha.1 aktiviert, V11 tatsächlich migriert, Silberbrück exakt 39 und Nebelbrück exakt 41 MIGRATION-Chunks. `/bl claim`, `/bl map`, `/bl plot` und bisherige Befehle registriert. Selftest `PASTE-730359ca` mit **99 Blöcken in 9071 ms**, danach 32 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler; sauberer Shutdown mit Exitcode 0. Details in `verifier/runs/2026-11-29-v15-server.log`.
- Der verifizierte V11-Postsnapshot hat Integrität `ok`, keine Foreign-Key-Verletzung, exakt 80 Chunks, keine neuen Parzellen und keine manuellen Claims. Sämtliche V10-Fachtabellen einschließlich Dörfer, Landherren, Mitglieder, Einladungen, Chat-Auswahl, Lager, Bewohner, Missionen und Produktionsdaten sind zeilenidentisch erhalten.

### Release und Produktivdeployment

- GitHub-CI `46316012910` für Commit `943e929b861414921b80398618611e55cc8e8d5f` erfolgreich; Prerelease `v0.3.0-alpha.1`, Tag auf dem geprüften Code-Commit, öffentlicher Download und Produktiv-JAR hashgeprüft (`a206f2b0…6019be`).
- Frischer Live-Pre-Snapshot per JDBC `VACUUM INTO` mit Integrität `ok`, zwei Dörfern und V10; alpha.2-JAR und Config gesichert. Der normale `/bl admin backup`-Aufruf erzeugte keine nachweisbare Datei oder Fehlermeldung; das Deployment wurde deshalb mit dem bereits vorhandenen Online-Snapshot-Helfer abgesichert, nicht ohne Backup fortgesetzt.
- Upload zunächst `.uploading`, Remote-Hash geprüft, alpha.2 als `BlockLords-0.2.10-alpha.2.jar.bak-20261129-v030` deaktiviert erhalten und kontrollierter Panel-Neustart nach 60 Sekunden Ingame-Ankündigung.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.3.0-alpha.1 geladen; V10→V11 migriert, Silberbrück Level 4 und Nebelbrück Level 2 aktiv. Neue und bisherige Befehle per echten RCON-Antworten registriert, TPS 20,0/20,0/20,0 und keine BlockLords-Exceptions. Details in `verifier/runs/2026-11-29-v15-production.log`.
- Produktiver Post-Snapshot mit Integrität `ok`, Foreign Keys ohne Verletzung, V11 und exakt 39/41 MIGRATION-Chunks. Landherren, Dorfpositionen, Mitglieder, Einladungen und Chat-Auswahl unverändert; keine rückwirkenden Parzellen oder manuellen Claims durch den Agenten.
- Die sichtbare Java-/Mehrspielerabnahme durch Alexander steht noch aus. Sie erhält ein separates Bus-Thema und die vollständige Checkliste direkt im Chat; #235/#238/#239 bleiben geschlossen, Bedrock zurückgestellt.


## 2026-11-30 — 0.3.0-alpha.2, sichtbare Chunk-Grenzen und Chat-Farbfix

### Implementiert

- **Lokale rote Partikelgrenzen:** Nur äußere Dorf-Chunk-Kanten zu Wildnis oder anderen Dörfern erscheinen als drei niedrige Lagen roter `DUST`-Partikel. Keine internen 16×16-Gitterlinien, keine doppelten Kanten zwischen Dörfern und keine Weltänderung.
- **Begrenzte Main-Thread-Anzeige:** Standardmäßig zwölf Blöcke horizontale Sichtweite, Aktualisierung alle zehn Ticks und höchstens 600 Partikel pro Spieler und Aktualisierung. Ausschließlich Cache-Lookups, keine Datenbank-, Block-, Höhen- oder Chunk-Ladevorgänge. Nächstgelegene Segmente haben Vorrang.
- **Persönlicher Schalter:** `/bl border` blendet die Anzeige für den Spieler bis zum erneuten Umschalten oder Serverneustart aus/ein. Hilfe, Tab-Vervollständigung, Reload und kontrollierter Shutdown sind ergänzt. Alte Configs erhalten sichere Defaults; keine neue Migration.
- **Chat bleibt lesbar:** Ein neutraler äußerer Component-Container verhindert die Vererbung des dunkelgrauen Prefix-Stils. Ungefärbte Nachrichten erhalten Weiß als Fallback, ausdrücklich vergebene Renderer-Farben bleiben erhalten.
- **Bewusste Trennung:** Kistenkarte und Parzellenregeln bleiben unverändert. Eine Webkarte für Dörfer und Regionen wird als späteres separates Plugin-/Webprojekt vorgesehen, nicht als vorhandene Funktion dieser Version.

### Verifikation

- Gezielte Tests für äußere/interne Kanten, negative Koordinaten, Sichtweitenfilter, Deduplikation zwischen Dörfern und Entfernungssortierung erfolgreich.
- Befehls-/Service-Tests für persönlichen Schalter, globale Deaktivierung und Spielerzwang sowie Config-Defaults/-Grenzen erfolgreich.
- Chat-Regressionen prüfen weißen Fallback und erhaltene explizite Renderer-Farben. Keine menschliche Partikel- oder Chatsichtabnahme wird daraus abgeleitet.
- Vollständiger Java-21-Clean-Build erfolgreich in 2m 27s: **147 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `0dbe696b31e6d126af0feb395ccd9181646a71669ad6aef1deff1cb3044a6e9b`; Build, `dist/` und isoliertes Testserver-JAR sind hashgleich.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V11 und alter Config ohne `chunks.borders`: alpha.2 aktiviert, `/bl border` und bisherige Befehle registriert, keine neue Migration. Selftest `PASTE-3347bb1d` mit **99 Blöcken in 2684 ms**, danach 32 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler; TPS 20,0/20,0/20,0 und sauberer Shutdown mit Exitcode 0. Post-Snapshot Integrität `ok`, Foreign Keys ohne Verletzung und alle Pre-Tabellen zeilenidentisch. Details in `verifier/runs/2026-11-30-v16-server.log`.

### Release und Produktivdeployment

- GitHub-CI `46374682970` für Commit `2fecc3d4129af709c3770629d0873efb9352d368` erfolgreich; Prerelease `v0.3.0-alpha.2`, Tag auf dem geprüften Code-Commit, öffentlicher Download und Produktiv-JAR hashgeprüft (`0dbe696b…a6e9b`).
- Frischer Live-Pre-Snapshot per JDBC `VACUUM INTO` mit Integrität `ok`, zwei Dörfern, V11 und exakt 39/41 Chunks; alpha.1-JAR und Config gesichert. Upload zunächst `.uploading`, Remote-Hash geprüft, alpha.1 als `BlockLords-0.3.0-alpha.1.jar.bak-20261130-v0302` deaktiviert erhalten und kontrollierter Panel-Neustart nach 60 Sekunden Ingame-Ankündigung.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.3.0-alpha.2 geladen; keine neue Migration, Silberbrück Level 4 und Nebelbrück Level 2 aktiv. `/bl border` und bisherige Befehle per echten RCON-Antworten registriert, TPS 20,0/20,1/20,1 und keine BlockLords-Exceptions. Details in `verifier/runs/2026-11-30-v16-production.log`.
- Produktiver Post-Snapshot mit Integrität `ok`, Foreign Keys ohne Verletzung und V11. Landherren, Dorfpositionen, Mitglieder, Einladungen, Chat-Auswahl, Chunks und persönliche Parzellen unverändert. Keine sichtbare Partikel- oder Chatabnahme durch den Agenten behauptet.
- Die Java-Sichtabnahme durch Alexander bleibt in Bus #240 offen und wird zusätzlich direkt im Chat geliefert; Webkarte später separat, Bedrock zurückgestellt.


## 2026-11-30 — 0.3.0-alpha.3, Opt-in-Vollwand und Dorfinfo-Bedienung

### Implementiert

- **Standardmäßig aus:** `chunks.borders.default-visible: false` verhindert Partikel bis zur ausdrücklichen Aktivierung. Erster `/bl border`-Aufruf schaltet ein, zweiter aus; Laufzeit-Overrides bleiben ohne SQL-Präferenz und enden beim Serverneustart.
- **Volle Welthöhe und dichtere Kante:** Zwei horizontale Punkte pro Block und ein vertikaler Punkt pro Block von `getMinHeight()` bis ausschließlich `getMaxHeight()` statt drei relativen Höhenlinien. Zwölf Blöcke Sichtweite, Deduplikation und keine internen Gitter bleiben erhalten.
- **Opt-in-Lastbremse:** Aktualisierung standardmäßig alle 20 Ticks und höchstens 16000 Partikel pro Spieler/Aktualisierung; nächstgelegene Segmente zuerst. Weiterhin ausschließlich Cache-Lookups, keine Block-/Höhen-/Chunk-Ladevorgänge und keine Weltänderung.
- **Kistenkarte entfernt:** `/bl map`, `ChunkMapUiService`, Kartenmenü und Kartentest sind entfernt. `/bl claim` mit Bestätigung, Kosten, Limits und Schutzregeln bleibt unverändert.
- **Dorfinfo-Bedienung:** Der Root enthält weder Chunk-Karte noch doppeltes Vermessen. **Dorf vermessen** bleibt unter **Dorf Infos**; dort schaltet ein dynamischer Button **Dorfgrenze anzeigen/ausblenden** mit demselben Servicezustand um.
- **Bewusste Trennung:** Weißer Chat-Fallback, Parzellen und Schutz bleiben unverändert. Keine neue Abhängigkeit oder SQL-Migration; Webkarte später separat, keine Bedrock-Sichtabnahme.

### Verifikation

- Gezielte Tests für initial deaktivierte Anzeige, Opt-in/Opt-out, globale Deaktivierung und neue Config-Defaults erfolgreich.
- Echte `ActionMenuHolder`-Klicks bestätigen: Root ohne Karte/doppeltes Vermessen, Dorfinfo mit Vermessen und dynamischem Grenzbutton mit wechselndem Zustand.
- Bestehende Claim-, Geometrie-, Schutz-, Parzellen- und Chat-Tests bleiben erfolgreich. Keine menschliche Vollwand-, Menü- oder Chatsichtabnahme wird daraus abgeleitet.
- Vollständiger Java-21-Clean-Build erfolgreich in 1m 53s: **147 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `e1d4c8228e3506eb2c8ea60f035137f25579eb4bb224ffaa47f6602eeb73b704`; Build, `dist/` und isoliertes Testserver-JAR sind hashgleich.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V11 und alter Config: alpha.3 aktiviert, `/bl border` und `/bl claim` registriert, `/bl map` nur noch Hilfefallback ohne Kartenmenü, keine neue Migration. Selftest `PASTE-1e9de6a2` mit **99 Blöcken in 13945 ms**, danach 32 Sekunden ohne spätes Ergebnis oder BlockLords-Fehler; sauberer Shutdown mit Exitcode 0. Post-Snapshot Integrität `ok`, Foreign Keys ohne Verletzung und alle Pre-Tabellen zeilenidentisch. Details in `verifier/runs/2026-11-30-v17-server.log`.

### Release und Produktivdeployment

- GitHub-CI `46389562864` für Commit `585e6d838ac65a7ce65666b3f59d7d336d9ec3b1` erfolgreich; Prerelease `v0.3.0-alpha.3`, Tag auf dem geprüften Code-Commit, öffentlicher Download und Produktiv-JAR hashgeprüft (`e1d4c822…b704`).
- Frischer Live-Pre-Snapshot per JDBC `VACUUM INTO` mit Integrität `ok`, zwei Dörfern, V11 und aktuell 40/41 Chunks; alpha.2-JAR und Config gesichert. Upload zunächst `.uploading`, Remote-Hash geprüft, alpha.2 als `BlockLords-0.3.0-alpha.2.jar.bak-20261130-v0303` deaktiviert erhalten und kontrollierter Panel-Neustart nach 60 Sekunden Ingame-Ankündigung.
- Auf Paper 26.3/Java 25 wird ausschließlich 0.3.0-alpha.3 geladen; keine neue Migration, Silberbrück Level 4 und Nebelbrück Level 2 aktiv. `/bl border` und `/bl claim` registriert, `/bl map` nur noch Hilfefallback ohne Kartenmenü, TPS 20,0/20,0/20,0 und keine BlockLords-Exceptions. Details in `verifier/runs/2026-11-30-v17-production.log`.
- Produktiver Post-Snapshot mit Integrität `ok`, Foreign Keys ohne Verletzung und V11. Landherren, Dorfpositionen, Mitglieder, Einladungen, Chat-Auswahl, Chunks 40/41 und persönliche Parzellen unverändert. Keine sichtbare Vollwand-, Menü- oder Chatabnahme durch den Agenten behauptet.
- Alexander hat die Version nach den Sichtprüfungen mit **„Läuft alles, Stark!“** bestätigt. Opt-in-Vollwand, höhere Partikeldichte, Dorfinfo-Bedienung, entfernte Kistenkarte und weiße Chatdarstellung sind damit abgenommen; **#240 ist geschlossen**. Die pauschale Bestätigung wird nicht in unbelegte Einzelnachweise zerlegt. Details in `verifier/runs/2026-11-30-v17-acceptance.log`; Webkarte später separat, Bedrock zurückgestellt.


## 2026-11-30 — 0.3.1-alpha.1, Schematic-Pilot für Rathaus und Wohnhaus

### Implementiert

- **Echte Pilotdateien:** Beide bisherigen Programmpläne wurden auf Paper 1.21.11 mit FAWE 2.16.3 gebaut und als Sponge-Schematics exportiert. Rathaus enthält 99, Wohnhaus 102 Blöcke; die vollständigen Positionen und Blockdaten stimmen mit `BlueprintBlocks` überein. Beim Rathaus wurden ausschließlich leere Standard-Blockentitydaten des Lesepults entfernt. `source.yml` trennt Herkunfts- und Inhaltsprüfsumme.
- **Validierter Loader:** `SchematicBlueprintLoader` liest Dimensionen, Anker, Rotationszentrum, Eingang, Baustellenkiste, Job-Site, Bettpaare, Kosten und Baufolge. Entities und zusätzliche Tile-Entity-/Inventardaten werden abgelehnt; Papers Standardmetadaten aus ID, Blockposition und leeren `components` sind davon ausgenommen. Ungültige Dateien, Hashes oder Metadaten aktivieren nur für den betroffenen Piloten den verständlich protokollierten Legacy-Fallback.
- **Gemeinsamer Katalog:** `BlueprintCatalog` versorgt FAWE-Bau, Vorschau, Baustellenkiste, Job-Sites und Parzellengeometrie mit denselben Offsets. Alle übrigen Gebäude bleiben bei `BlueprintBlocks`. Keine neue Laufzeitbibliothek, keine SQL-Migration und keine Änderung an Kosten, Schutz, Vorrat, Claims oder Parzellen.
- **Bewusste Grenzen:** Keine Bauhütte, kein Builder-NPC, kein Bauhammer, keine aktive Bau-Queue, keine neuen Gebäudetypen und keine Webkarte. Die sichtbare Abnahme durch Alexander steht noch aus.

### Verifikation

- Zehn gezielte Loader-/Katalogtests prüfen exakte Blockdaten und Metadaten, isolierte Hash-/Kosten-/Dimensions-/Tür-/Bett-Fallbacks, Wiederherstellung fehlender Dateien, NBT-/Entity-Ablehnung mit Loggrund sowie alle vier Rotationen über negative Chunk-Grenzen. Papers Standard-Blockentity-Metadaten sind ausdrücklich enthalten.
- Vollständiger Java-21-Clean-Build erfolgreich in 1m 44s: **157 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `7cad16a8e5a60afa67615a331c21cda951378cfe0a443eaa1d968d83a6f20aa7`; Build, `dist/` und isoliertes Testserver-JAR sind hashgleich. Details in `verifier/runs/2026-11-30-v18-build.log`.
- Echte Paper-1.21.11-/FAWE-2.16.3-Läufe mit V11 und alter Config: Beide Piloten werden in vier Rotationen gebaut. Alle **1.000 Positionen** der acht Bauten stimmen einschließlich erwarteter Luft, Türen, Betten und Lesepult; zusätzlich stimmen alle **125 Positionen** des kontrollierten Legacy-Baus. Keine späten FAWE-Ergebnisse oder BlockLords-Fehler, beide Server beenden mit Exitcode 0. TPS 20,0/19,8/19,8 im Hauptlauf; der zweite Start liegt bei 16,7/16,7/16,7. Details in `verifier/runs/2026-11-30-v18-server.log`.
- Ungültige Rathaus-Metadaten führen nur dort zum verständlich protokollierten Legacy-Fallback; Wohnhaus bleibt als Schematic aktiv. Post-Snapshot: V11, Integrität `ok`, Foreign Keys ohne Verletzung und unveränderte Fachdaten. Nur die regulären Laufzeit-Zeitstempel in `production_state` und `production_reports` wurden aktualisiert; Status und alle übrigen Werte sind identisch. CI, Release und Produktivdeployment folgen. MockBukkit und RCON werden nicht als sichtbare Ingame-Abnahme ausgegeben.


## 2026-11-30 — 0.3.1-alpha.2, Paper-26.3-Hotfix

### Implementiert

- alpha.1 wurde mit CI `46437808945` und Prerelease `v0.3.1-alpha.1` veröffentlicht und zunächst produktiv aktiviert. Dabei zeigten sich auf Paper 26.3 viermal `Unsupported key: minecraft:bed`; derselbe Fehler wurde auf einem isolierten Paper 26.3/Java 25 reproduziert. alpha.1 wird deshalb nicht als final abgenommen.
- Der Loader liest die tatsächlich vorhandenen Tile-Entity-Einträge über `LinearClipboard.getTileEntities()` und ruft für die Validierung nicht mehr `getFullBlock()` oder die alte NBT-Konvertierung auf. Gespeicherte Blockentity-Einträge und Entities sind verboten. Die vier leeren Standard-Bett-Tags wurden ohne Änderung der Bett-Blockzustände aus dem ausgelieferten Wohnhaus-Schematic entfernt; der Original-Export und sein Herkunfts-Hash bleiben erhalten.
- Unverändert bleiben Schematics, Kosten, Blöcke, Katalog, Vorschau, Schutz, Parzellen und Schema V11. Es gibt keine neue Abhängigkeit.
- Die Projektversion ist nun ausdrücklicher Input von `processResources`, damit `plugin.yml` bei Versionswechseln nicht mehr aus einem veralteten Up-to-date-Cache stammt. Der Verifier prüft die Version direkt im Fat-JAR.

### Verifikation

- Alle zwölf Loader-Tests einschließlich NBT-/Entity-Ablehnung und exakter Pilotdaten bestehen mit dem Hotfix. Die Ressourcenmigration ersetzt nur die exakt bekannte alpha.1-Wohnhaus-Datei bei unveränderter `blueprint.yml` und erhält sie als Backup; veränderte Nutzerdaten bleiben unangetastet.
- Der 26.3-Start mit der ehemaligen alpha.1-Datei aktualisiert das Wohnhaus nachweislich mit Backup. Beide Piloten werden aktiviert, ohne `Unsupported key` oder Legacy-Fallback. Nachweis in `verifier/runs/2026-11-30-v19-paper263-startup.log`.
- Vollständiger Java-21-Clean-Build erfolgreich in 1m 26s: **159 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `46d0b8f7598c747fce5998ff4a88306f6691474716960787a94a25e1d9e4288d`; `plugin.yml` und Schematic-Ressourcen im Fat-JAR sind geprüft. Details in `verifier/runs/2026-11-30-v19-build.log`.
- Der vollständige Paper-1.21.11-Lauf ist bestanden: 1.000 reale Pilotpositionen in vier Rotationen plus 125 Legacy-Positionen, keine BlockLords-Fehler, TPS 20,0/19,9/19,9 und V11 mit unveränderten Fachdaten. Nachweis in `verifier/runs/2026-11-30-v19-paper121-server.log`.
- Auch der vollständige Paper-26.3-Lauf ist bestanden: 1.000 reale Pilotpositionen in vier Rotationen plus 125 Legacy-Positionen, kein `Unsupported key` und keine BlockLords-Fehler. TPS 20,0/19,8/19,8 im Hauptlauf; beide Server beenden mit Exitcode 0. V11 bleibt erhalten, nur reguläre Produktions-Zeitstempel werden aktualisiert. Nachweis in `verifier/runs/2026-11-30-v19-paper263-server.log`. CI, Release und Produktivnachweis folgen; die sichtbare Abnahme steht weiterhin aus.

### Release und Produktivdeployment

- GitHub-CI `46453134157` für Commit `03b7679414ab181f1e4764bfe1acec6ed103dfd7` erfolgreich; Prerelease `v0.3.1-alpha.2`, Tag auf dem geprüften Code-Commit, Download-, Dist- und Produktiv-JAR per SHA256 identisch (`46d0b8f7…4288d`).
- Frischer Live-Pre-Snapshot per JDBC `VACUUM INTO` mit Integrität `ok`, zwei Dörfern, V11 und aktuell 40/41 Chunks. alpha.1-JAR, Config und Original-Wohnhausdatei separat gesichert. Upload zunächst `.uploading`, Remote-Hash zusätzlich per Panel-Download bestätigt, alpha.1 als `BlockLords-0.3.1-alpha.1.jar.bak-20261130-v0312` deaktiviert erhalten und Neustart nach 60 Sekunden Ingame-Ankündigung.
- Auf Paper 26.3/Java 25 wird ausschließlich alpha.2 geladen. Beide Piloten sind aktiv, die Wohnhaus-Migration mit Backup ist protokolliert, `Unsupported key` und Legacy-Fallback treten nicht mehr auf. Silberbrück Level 4 und Nebelbrück Level 2 bleiben aktiv, TPS 20,8/20,8/20,8. Keine neue SQL-Migration und keine neuen BlockLords-Fehler.
- Produktiver automatischer Backup-Snapshot heruntergeladen und lokal geprüft: Integrität `ok`, Foreign Keys ohne Verletzung, V11 und exakt 40/41 Chunks. Landherren, Mitglieder, Einladungen, Chat-Auswahl, Parzellen und übrige Fachdaten unverändert. Details in `verifier/runs/2026-11-30-v19-production.log`.
- Die vollständige Java-Checkliste wurde in **#244** und direkt im Chat bereitgestellt. Alexander hat alpha.2 anschließend live abgenommen; **#244 ist geschlossen**, #240 bleibt geschlossen.

### Live-Abnahme und Folgepunkte

- Alexander bestätigt den Abschluss der Runde ausdrücklich mit „dann sind wir durch“. Das Rathaus wurde live in 180° mit 99 Blöcken in 799 ms gebaut; Erscheinungsbild, Vorrat, Kiste und Tür bestätigt er ausdrücklich. Das Wohnhaus wurde in 0° mit 102 Blöcken in 203 ms gebaut und ist nach seiner Rückmeldung fertig. Beide Baustellen erhielten `{HOLZ=32, STEIN=16}`; `BUILDING_COMPLETED` ist für beide protokolliert.
- Weitere Rotationen hat Alexander bewusst nicht manuell wiederholt. Die vollständigen automatisierten Nachweise auf Paper 1.21.11 und Paper 26.3 bleiben maßgeblich dafür; nicht separat live ausgeführte Schutz- und Detailprüfungen werden nicht als menschliche Einzelnachweise aufgeschlüsselt.
- Die abschließende Gegenprobe bestätigt alpha.2 und TPS 20,0/20,0/20,0 ohne `Unsupported key`, unerwarteten Legacy-Fallback, neue BlockLords-Exceptions oder späte FAWE-Ergebnisse. Details in `verifier/runs/2026-11-30-v19-acceptance.log`.
- Als spätere, nicht blockierende UX-Punkte sind notiert: Rotation um den sichtbaren Gebäudemittelpunkt, gelegentlich kurz fehlende clientseitige Preview-Blöcke beim Verschieben und Tab-Vervollständigung für tiefere Unterbefehle wie `/bl build fund`. Die ersten beiden Punkte ordnet Alexander ausdrücklich als Komfortverbesserungen ein. Kein stiller Zusatzumbau an Kosten, Schutz, Claims, Parzellen oder V11; Bedrock bleibt zurückgestellt.


## 2026-11-30 — 0.3.1-alpha.3, Platzierungs- und Tab-UX

### Implementiert

- **Zentrierte Rotation:** `ChunkGeometry.rotateAroundCenter` bestimmt aus den tatsächlichen X/Z-Grenzen des aktiven Katalogs einen ganzzahligen zentralen Blockpivot. Die `BuildLocation` wird beim Drehen so verschoben, dass dieser Pivot an derselben Weltposition bleibt. Vier Drehungen führen zur Ausgangslage zurück; negative Offsets und rechteckige Pläne werden unterstützt. Exportanker und Schematic-Dateien bleiben unverändert.
- **Gebündelte Vorschau:** `ConstructionService` verwendet Paper-`sendMultiBlockChange` für dieselben validierten Zielpositionen und rotierten Blockdaten. Ein `PlayerMoveEvent` frischt eine vorhandene Vorschau in derselben Welt höchstens alle zehn Ticks erneut auf. Es gibt keinen permanenten Scheduler, keine DB-/Chunk-Ladevorgänge und keine Weltänderung durch diese Pakete.
- **Tiefere Tab-Vervollständigung:** Bau-, Lager-, Arbeiter-, Forschungs- und Admin-Unterbefehle schlagen ihre tatsächlich akzeptierten Aktionen sowie Bauplantypen und Ressourcen vor. Präfixe bleiben unabhängig von Groß-/Kleinschreibung; tiefere Adminvorschläge verlangen weiterhin `blocklords.admin`.
- **Bewusste Grenzen:** Keine neue Bibliothek, SQL-Migration, Kosten-/Schutzänderung oder Integration weiterer Schematics. Alexander verschiebt deren Übernahme ausdrücklich, bis Stil, Anzahl und Größe final sind. Keine Backports oder neue Altversionsmigration; Backup- und Datenintegritätsprüfungen bleiben erhalten.

### Verifikation

- Neue Geometrietests prüfen vier Rotationen mit festem Pivot, Rückkehr zum Ausgangsort sowie negative Offsets. Die echte Baustellen-Integration bestätigt eine zentriert rotierte Vorschau und prüft persistierte `BuildLocation`, Rotation und Kistenposition gegen konkrete Koordinaten.
- Ein `PlayerMock` zeichnet die tatsächlichen Mehrblockpakete auf. Ein echtes `PlayerMoveEvent` korrigiert eine simulierte clientseitige Überschreibung erst nach zehn Ticks und nicht bei jedem Event; die reale Welt bleibt unverändert. Der Tab-Callback wird direkt mit Unterbefehlen, Enum-Werten, Präfixen und Adminrechten geprüft.
- Vollständiger Java-21-Clean-Build erfolgreich in 6m 1s: **165 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `ac8691761fd595d04dfd85627313308b4ff4c5cf8a1bae8639e40d586f5b2179`; `plugin.yml` und Schematic-Ressourcen im Fat-JAR sind geprüft. Details in `verifier/runs/2026-11-30-v20-build.log`.
- Der erste Paper-Kontrollversuch auf einer neu erzeugten, weit entfernten Fläche wurde durch einen Chunk-Watchdog unterbrochen und zählt nicht als bestanden. Die strengen Fehlerkriterien bleiben unverändert.
- Paper 1.21.11/Java 21 ist vollständig bestanden: Rathaus 90° mit 99 Blöcken, Wohnhaus 270° mit 102 Blöcken, alle 250 Kontrollpositionen, 32 Sekunden ohne spätes Ergebnis und sauberer Shutdown. TPS 18,2/18,2/18,2 auf dem lokalen Testserver; V11 und Fachdaten unverändert. Nachweis in `verifier/runs/2026-11-30-v20-paper121-server.log`.
- Paper 26.3/Java 25 ist vollständig bestanden: Rathaus 90° mit 99 Blöcken, Wohnhaus 270° mit 102 Blöcken, alle 250 Kontrollpositionen, 32 Sekunden ohne spätes Ergebnis und sauberer Shutdown. TPS 16,3/16,3/16,3 auf dem lokalen Testserver; V11 und Fachdaten unverändert. Nachweis in `verifier/runs/2026-11-30-v20-paper263-server.log`.
- Verworfene Infrastrukturversuche werden nicht als bestanden gezählt: zunächst ein Chunk-Watchdog auf einer neu erzeugten Fläche, danach eine falsche Windows-Konsolendekodierung und ein Watchdog durch das vorbereitende `fill`. Der bestandene Lauf verwendet die etablierten v19-Positionen und -Rotationen ohne neue Chunks oder `fill`, korrekte CP1252-Dekodierung und unverändert strenge Fehlerkriterien. CI, Prerelease, Produktivnachweis und sichtbare Abnahme folgen.

### Release und Produktivdeployment

- GitHub-CI `46500776597` für Commit `687f3888686acfd94d18f56d56883433de950457` erfolgreich; Prerelease `v0.3.1-alpha.3`, Tag auf dem geprüften Code-Commit. Build-, Dist-, öffentlicher Download- und Produktiv-JAR sind per SHA256 identisch (`ac869176…2179`).
- alpha.2-JAR und Config wurden separat gesichert. Der Upload erfolgte zunächst als `.uploading` und wurde remote per Hash bestätigt. Der frische Pre-Snapshot per JDBC `VACUUM INTO` hat Integrität `ok`, zwei Dörfer, Schema V11 und 40/41 Chunks; Neustart nach 60 Sekunden Ingame-Ankündigung. alpha.2 bleibt als `BlockLords-0.3.1-alpha.2.jar.bak-20261130-v0313` erhalten.
- Produktiv ist ausschließlich alpha.3 auf Paper 26.3/Java 25 aktiv. Beide Piloten laden ohne `Unsupported key` oder Legacy-Fallback. Silberbrück Level 4 und Nebelbrück Level 2 bleiben ACTIVE, TPS 20,1/20,1/20,1. Keine neue SQL-Migration und keine neuen BlockLords-Fehler.
- Der Post-Snapshot bestätigt Integrität `ok`, Foreign Keys ohne Verletzung, Schema V11 und unveränderte Landherren, Mitglieder, Einladungen, Chat-Auswahl, Claims, Parzellen und übrige Fachdaten. Vier reguläre Offline-Produktions-/Upkeep-Transaktionen sind transaktionsweise mit Lager und Produktionssummen abgeglichen: netto +5 Nahrung, +12 Weizen und +3 Stein in Silberbrück. Keine Spieleraktion durch den Agenten. Details in `verifier/runs/2026-11-30-v20-production.log`.
- Die sichtbare Java-Abnahme wurde in **#245** und direkt im Chat bereitgestellt; #240/#244 bleiben geschlossen. Weitere Schematics bleiben bis zu Alexanders ausdrücklicher Freigabe zurückgestellt.

### Live-Abnahme

- Alexander bestätigt **„Alles Sauber!“** und bewertet die wiederkehrenden Preview-Blöcke als **„absolut perfekt“**. Zentriertes Drehen, Ablehnen/Bestätigen und weitreichende Tab-Vervollständigung sind damit sichtbar abgenommen. Nicht jeder Befehl wurde einzeln manuell getestet; die vollständige Optionsmatrix bleibt durch die Tab-Callback-Tests abgedeckt.
- Minenbaustelle #17 wurde mit `{HOLZ=16, STEIN=32, SMARAGD=4}` bestückt und mit 102 Blöcken in 754 ms als Mine #15 abgeschlossen. Die Kollisionsprüfung funktionierte. Abschließende Konsole: TPS 20,0/20,0/19,9 ohne neue BlockLords-Exceptions, `Unsupported key`, unerwarteten Fallback oder späte FAWE-Ergebnisse.
- Die einzelne POI-Meldung betraf den Schmiedetisch, den Alexander selbst an eine andere Stelle im Raum versetzt hat, weil die provisorische Vorlage ihn direkt vor die Eingangstür setzt. Damit liegt kein Pluginfehler vor. Für das spätere Schematic-Layout wird ein freier Türweg notiert. **#245 ist geschlossen**; Details in `verifier/runs/2026-11-30-v20-acceptance.log`.


## 2026-12-01 — 0.3.2-alpha.1, aktive Baustelle und Bauhammer (in Prüfung)

### Implementiert

- **V12-Blockwarteschlange:** `build_site_blocks` speichert Zielpositionen, vollständige rotierte Blockdaten, Zustand, Quelle, Akteur und Beitragsvermerk. `build_site_material_baseline` hält die tatsächliche Startaufnahme der Kiste fest. Initialisierung, Reservierung, einmalige Beitragsbuchung und Kaskadenlöschung sind transaktional.
- **Aktive Baulagen:** `ActiveConstructionService` verarbeitet Fundament, Wände und Dach in FAWE-Batches. Start, Pause, Fortsetzen, Weltabgleich, Abbruch an Batch-Grenzen und genau einmaliger Abschluss mit Features/XP verwenden dieselbe Queue.
- **Manuelle Bauanleitung:** `ConstructionGuideService` zeigt die aktive Lage als nicht kollidierende `BlockDisplay`-Hologramme mit echten Blockdaten. `ConstructionListener` prüft reale Platzierungen, Rechte, Duplikate und Entfernen. Guides sind nicht persistent und werden nach Erfolg, Abbruch, Entladung und Stopp ohne Duplikate entfernt oder erneut erzeugt.
- **Bauhammer:** PDC-Werkzeug auf `BLAZE_ROD` mit Baustellen-ID, `/bl build hammer`, Menüaktion und konfigurierbarer Cooldown. Hammerplatzierungen erhalten Quelle, Besitzer und Audit. Manuelle Hilfe und Hammer sind auch während einer Pause möglich.
- **Idempotente Kiste:** Automatischer Fortschritt berechnet `baseline - floor(required * autoBuilt / totalBlocks)`. Vollautomatischer Bau verbraucht exakt die bisherigen Kosten; manuelle Blöcke verändern den Soll nicht. Die echte Kiste wird nach jeder Aktion abgeglichen, inklusive Entfernen, Fehler und Neustart.
- **Schutz und UI:** Während `BUILDING` sind direkte Kistenzugriffe, Klicks und Beiträge gesperrt. Der aktive Queue-Zustand ist führend. Menü und Befehle zeigen `geliefert/benötigt`, `verbaut/gesamt`, Lage, Start/Fortsetzen, Pause, Hammer und Abbruch. `/bl admin selftest … batch` prüft die FAWE-Lagenfunktion ohne Spielerbaustelle.
- **Bewusste Grenzen:** Keine Builder-NPCs, Bauhütte oder neuen Schematics. Bestehende Schematics, Kosten, Freischaltungen, Claims, Parzellen und Abschluss-Features bleiben erhalten.

### Verifikation

- V11→V12-Migration, Reservierung und einmalige Beitragsbuchung bestehen ihre echten SQLite-Tests. Vollautomatischer Bau erzeugt exakt die erwarteten Kosten und einen einmaligen Abschluss.
- Manuelle Hilfe bleibt ohne zusätzliche Kistenbelastung und verhindert falsche Blöcke. Hammer funktioniert auch pausiert, Cooldown und Entfernen mit korrekter Erstattung sind nachgewiesen.
- Guide-Lifecycle, Reload ohne doppelte Hologramme, Abbruch mit Restmaterial und physische Kistensperre bestehen ihre MockBukkit-Tests. Config-Defaults und Tab-Vervollständigung sind ergänzt.
- Vollständiger Java-21-Clean-Build erfolgreich in 7m 1s: **179 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `a0c7d0f4a9fc6c68a72dd7e6c54c503a7889d417e04315febdb37eb699a1fc1b`; V12 und Schematic-Ressourcen im Fat-JAR sind geprüft. Details in `verifier/runs/2026-12-01-v21-build.log`.
- Paper 1.21.11/Java 21 ist bestanden: Rathaus-Fundament 90° mit exakt 25 Blöcken, `BATCH-c7510e27` in 8941 ms, 25 reale Fundamentpositionen und darüber weiterhin Luft. V11→V12 bleibt integral und Foreign-Key-frei; beide neue Tabellen sind leer, Fachdaten und alte Migrationen bleiben unverändert. TPS 17,4/17,4/17,4 und sauberer Shutdown. Nachweis in `verifier/runs/2026-12-01-v21-paper121-server.log`.
- Paper 26.3/Java 25 ist bestanden: dieselben 26 Positionen und Luftkontrolle, `BATCH-e3afc702` in 1521 ms, beide Piloten und V12 aktiv, kein `Unsupported key`, kein unerwarteter Legacy-Fallback und keine späten FAWE-Ergebnisse. TPS 18,1/18,1/18,1 und sauberer Shutdown. Der Nachweis auf den unveränderten Pre-/Post-Snapshots bestätigt exakt eine V12-Migrationszeile, zwei leere neue Tabellen und unveränderte Altdaten. Nachweis in `verifier/runs/2026-12-01-v21-paper263-server.log`.
- Verworfene Testaufbauten zählen nicht als bestanden: zunächst Luftprüfung auf einem bereits gebauten Kontroll-Rathaus, danach ein Chunk-Watchdog beim Generieren einer neuen Fläche. Der bestandene Test nutzt bereits generierte Chunks, leert die bekannte Kontrollfläche vorher gezielt und prüft die Ausgangsluft. Ein falscher Snapshotvergleich, der die erwartete V12-Migration als Zähländerung ablehnte, wurde ohne erneuten erfolgreichen Serverlauf auf den vorhandenen Originalsnapshots korrigiert. CI, Release und Deployment werden im folgenden Abschnitt nachgewiesen; die sichtbare Abnahme steht weiterhin aus.

### Release und Produktivdeployment

- GitHub-CI `46602246977` auf Commit `f8a2fa92dc0b0b4b9984647f5fc26f10973f959c` ist erfolgreich. Prerelease `v0.3.2-alpha.1` und Tag zeigen auf denselben Commit. Build, `dist/`, öffentlicher Download und Produktiv-JAR haben SHA256 `a0c7d0f4a9fc6c68a72dd7e6c54c503a7889d417e04315febdb37eb699a1fc1b`.
- Frischer V11-Live-Snapshot per JDBC `VACUUM INTO`: Integrität `ok`, Foreign Keys frei, zwei Dörfer und 40/41 Chunks. alpha.3-JAR und Original-Config wurden lokal und remote gesichert. Die temporär erhöhte Backup-Aufbewahrung wurde nach beiden Snapshots bytegleich zurückgesetzt. Upload zunächst als `.uploading`, erneuter Download und Hashabgleich vor dem Dateiwechsel; Neustart nach 60 Sekunden Ingame-Ankündigung, niemand war online.
- Paper 26.3/Java 25 lädt ausschließlich alpha.1 und wendet `V12__active_construction.sql` einmal an. Beide Piloten laden, Silberbrück Level 5 und Nebelbrück Level 2 bleiben ACTIVE, TPS 20,0/20,0/20,0. Kein `Unsupported key`, kein Legacy-Fallback und keine neue BlockLords-Exception. Die bereits bekannten OSHI-/JNA-, Essentials- und Geyser-Startmeldungen sind keine BlockLords-Regressionen.
- Der produktive V12-Snapshot ist integral und Foreign-Key-frei. Beide neuen Tabellen sind leer, die alte `COLLECTING`-Baustelle ist unverändert. V1–V11-Migrationen, Landherren, Dorfpositionen, Mitglieder, Einladungen, Chat-Auswahl, Chunks 40/41, Parzellen und übrige Fachdaten sind identisch; es gab keine neuen Produktions-/Upkeep-Transaktionen. Keine Testbaustelle oder andere Fachaktion auf Produktivdaten durch den Agenten. Details in `verifier/runs/2026-12-01-v21-production.log`.
- Die sichtbare Java-Abnahme durch Alexander wird in **Bus-Thema #246** und direkt im Chat bereitgestellt; das Thema bleibt bis zu seiner Bestätigung offen, #240/#244/#245 bleiben geschlossen.


## 2026-12-01 — 0.3.2-alpha.2, geführter Baustart (in Prüfung)

### Live-Befund aus alpha.1

- Alexander konnte Hologramme, Bauhammer und manuelle Hilfe nach `/bl build start` nicht praktisch testen, weil die Mine bei vorhandenem Material unmittelbar fertiggestellt wurde.
- Das Live-Log bestätigt den Ablauf: Baustelle #18 erhielt `{HOLZ=16, STEIN=32, SMARAGD=4}`. Nach `/bl build start` folgten ohne weitere Spieleraktion fünf Batches mit 25/18/17/17/25 Blöcken und anschließend `BUILDING_COMPLETED` für Mine #16 in etwa zwei Sekunden.
- Ursache ist die Implementierung von `ActiveConstructionService.start()`: neue Baustellen wurden ausdrücklich auf `paused = false` gesetzt und sofort an `resumeNext()` übergeben. Kein Datenbank-, Kosten- oder FAWE-Fehler, sondern eine ungeeignete Startsteuerung für die geführte Abnahme.

### Implementiert

- `/bl build start` initialisiert und öffnet nun ausschließlich den geführten Zustand: Weltabgleich und aktive Hologramme ohne automatischen Batch oder Materialverbrauch. Auch bei einer bereits pausierten Baustelle bleibt dieser Aufruf geführt.
- `/bl build auto` und `ConstructionService.startAutomatic(...)` erhalten den bisherigen vollautomatischen FAWE-Bau einschließlich exakter Kosten, XP und einmaligem Abschluss.
- Das Menü trennt **Anleitung anzeigen** und **Automatisch bauen**. Pause endet an Batch-Grenzen und zeigt die nächste Anleitung; Hammer und manuelle Hilfe bleiben möglich. Hilfe, Fehlertexte und Tab-Vervollständigung kennen `auto`.
- Keine V13-Migration, keine neuen Schematics, keine Kosten-/Claim-/Parzellenänderung und keine Builder-NPCs.
- Neue Tests decken den normalen geführten Start mit 25 Fundament-Guides bei null Batchaufrufen und unveränderter Kiste, expliziten Auto-Start/Pause/Fortsetzen, echte Menüaktionen und den unveränderten vollautomatischen Abschluss ab.

### Verifikation

- Der erste gezielte Testlauf kompilierte alle Haupt- und Testquellen; 13 von 14 ausgewählten Tests bestanden sofort. Der einzige Fehler war eine falsch aus der Mine übernommene Lagenzahl im neuen Wechseltest. Der Test leitet die Rathaus-Lagen nun aus demselben validierten Katalog ab und berücksichtigt die ausgeschlossene Baustellenkiste. Kein Produktcode wurde wegen dieser Testannahme geändert.
- Vollständiger Java-21-Clean-Build erfolgreich in 13m 56s: **182 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `fe8dfb0022b2838e4f517fa9b439babc8472550aa9586acafbe7863237eef356`. Build und `dist/` sind hashgleich; `plugin.yml`, V12, fehlende V13 und unveränderte Schematic-Ressourcen sind im Fat-JAR geprüft. Details in `verifier/runs/2026-12-01-v22-build.log`.
- Paper 1.21.11/Java 21 ist bestanden: alpha.2 aktiv, beide Piloten, `BATCH-b97aa74f` mit 25 Blöcken in 5525 ms, 25 reale Fundamentpositionen plus Luftkontrolle darüber. TPS 18,6/18,6/18,6, 32 Sekunden ohne späte Ergebnisse und sauberer Shutdown. V12 bleibt integral und Foreign-Key-frei; Queue und Materialbasis leer, Fachdaten unverändert. Nachweis in `verifier/runs/2026-12-01-v22-paper121-server.log`.
- Paper 26.3/Java 25 ist bestanden: alpha.2 und beide Piloten aktiv, `BATCH-29e504a8` mit 25 Blöcken in 6270 ms sowie identische Fundament-/Luftkontrolle. TPS 17,9/17,9/17,9, sauberer Shutdown, kein `Unsupported key`, kein unerwarteter Legacy-Fallback und keine neuen BlockLords-Fehler. V12 und Fachdaten bleiben unverändert. Nachweis in `verifier/runs/2026-12-01-v22-paper263-server.log`.
### Release und Produktivdeployment

- GitHub-CI `46635154990` auf Commit `1e41519514762de41795643366ea0cdc07c79cdf` ist erfolgreich. Prerelease `v0.3.2-alpha.2` und Tag zeigen auf denselben Commit. Build, `dist/`, öffentlicher Download und Produktiv-JAR haben SHA256 `fe8dfb0022b2838e4f517fa9b439babc8472550aa9586acafbe7863237eef356`.
- Frischer V12-Live-Snapshot mit Integrität `ok`, Foreign Keys frei, zwei Dörfern, 40/41 Chunks, leerer Queue/Materialbasis und keiner laufenden Baustelle. alpha.1-JAR und Original-Config wurden gesichert; alpha.1 bleibt remote als `BlockLords-0.3.2-alpha.1.jar.bak-20261201-v0322` erhalten. Upload gestuft und per Remote-Download hashgeprüft, Neustart nach 60 Sekunden Ankündigung bei null Spielern.
- Paper 26.3/Java 25 lädt ausschließlich alpha.2 ohne neue SQL-Migration. Beide Piloten und Dörfer bleiben aktiv, TPS 20,1/20,1/20,1, kein `Unsupported key`, kein Legacy-Fallback und keine neue BlockLords-Exception. Die Original-Config wurde nach dem Post-Snapshot bytegleich wiederhergestellt und erneut validiert.
- Der V12-Post-Snapshot bestätigt unveränderte Migrationszeilen, Landherren, Dorfpositionen, Mitglieder, Einladungen, Chat-Auswahl, Chunks 40/41, Parzellen und übrige Fachdaten. Keine neuen Produktions-/Upkeep-Transaktionen, keine Testbaustelle oder andere Fachaktion durch den Agenten. Details in `verifier/runs/2026-12-01-v22-production.log`.
### Live-Abnahme

- Alexander bewertet die geführte Baustelle als **„für mein verständnis voller erfolg“**. Hologramme sind **„siiick“**, die Layerstaffelung ausdrücklich **„sehr gut“**. Hammer, falsche Blöcke, halb vorhandene Tür, ausdrücklicher Autobau und vollständiger Abschluss sind live bestätigt.
- Baustelle #19 (WOHNHAUS) mit `{HOLZ=32, STEIN=16}` erreichte exakt 102 Blöcke: **43 CONSTRUCTION_HAMMER + 2 CONSTRUCTION_MANUAL + 3 FAWE-Batches mit 16/16/25 = 57 Blöcken**. Genau ein `BUILDING_COMPLETED` für Wohnhaus #17. Ein falscher `grass_block` wurde verständlich als nicht passend zu Cobblestone abgelehnt.
- Keine BlockLords-Exception, kein `Unsupported key`, kein Legacy-Fallback und keine späten FAWE-Ergebnisse. Abschlusskontrolle: alpha.2, beide Dörfer ACTIVE, TPS 20,0/20,0/19,9.
- **Nicht separat live ausgeführt:** Pause/Fortsetzen, Entfernen/Wiederanzeige, Abbruch, Neustart mit aktiver Queue und manuelle Mehrspieler-Race-Tests. Diese Punkte bleiben automatisiert abgedeckt. Alexander verschiebt den Neustarttest ausdrücklich als seltenen späteren Praxisfall; kein erfolgreicher Neustarttest wird behauptet.
- Alexanders Verständnis des späteren Autobaus entspricht dem Plan: Ein Builder-NPC soll zeitlich limitiert (x Blöcke/Sekunde) aus derselben Queue und Kiste bauen. Das ist ein separater Folgeschritt, kein Fehler des aktuellen direkten `auto`-Modus.
- **#246 ist mit diesem ausdrücklich abgegrenzten Umfang geschlossen**; #240/#244/#245 bleiben geschlossen. Vollständige Abnahmeakte in `verifier/runs/2026-12-01-v22-acceptance.log`.


## 2026-12-01 — 0.3.3-alpha.1, Bauhütte und Builder-NPC (abgenommen)

### Bestätigte Ausgestaltung

- Alexander bestätigt das Bauhütten-/Builder-Paket mit **Werker (`CRAFTER`)** statt Steinsäge. Keine neue Schematic-Datei; der kontrollierte Programmbauplan bleibt provisorisch.
- Die bereits vorhandene Gebäudeinfo-Kiste bleibt der Einstieg. Keine neue Sneak-Funktion: Farm, Mine, Bauhütte und künftige `workplace`-Typen zeigen zusätzlich `Arbeiter #n` mit Villagername und Klickhinweis. Der Klick öffnet den vorhandenen Bewohnerdialog inklusive Kündigung; Zurück führt zur Gebäudekiste.
- Nur die Bauhütte erhält den persistenten **Build-auto-Schalter**. Kiste und `/bl build auto <Bauhütten-ID> true|false` steuern alle dort angestellten Builder; keine neue Farm-/Minen-Produktionssteuerung.

### Implementiert

- V13 erweitert Worker-Job und Blockquelle um `BUILDER`, führt eindeutige `builder_assignments` und persistente `builder_workplaces` ein. V12-Arbeiter, IDs/Sequenzen und aktive Queue-Daten bleiben nachweislich erhalten; V1–V12 bleiben unverändert.
- Bauhütte mit Werker, Builder-Beruf über das vorhandene Worker-/Resident-System und ein Auftrag pro Builder/Baustelle. Werker-Orientation wird gemeinsam mit übrigen Blockdaten in Vorschau, FAWE, Hammer und NPC rotiert.
- `BuilderService` steuert Zuweisung, Bauhütten-Auto, Villager-Lebenszyklus, Navigation/Reparaturruf und Status. Standardtempo 20 Ticks beziehungsweise ein Block pro Sekunde, kein Offline-/Nachholbau.
- NPC-Einzelblöcke verwenden Quelle `BUILDER`, Villager-Akteur, dieselbe Queue/Kiste und `autoBuilt`-Kostenformel. Spieler/Hammer/NPC/FAWE können keine doppelten Blöcke oder Items erzeugen. Der Abschluss bleibt auch bei offline auslösendem Spieler genau einmalig.
- Ohne zugewiesenen Builder bleibt parameterloser FAWE-Sofortbau erhalten. Mit Builder respektiert parameterloses `auto` den Bauhütten-Schalter; `/bl build start` bleibt geführt.

### Verifikation bisher

- 44 gezielte Tests bestanden: V12→V13 mit Bestandsarbeitern/IDs/aktiver Queue, V13-Kaskaden, Werkerdaten und Rotation, Config-/Tab-Defaults, Arbeiter-Kistenmenü und Rücknavigation, persistenter Bauhütten-Schalter, NPC-Einzelblöcke mit exaktem Materialfluss sowie Offline-Abschluss.
- Verworfene Testaufbauten waren ein Java-Typfehler und eine fehlende Klammer in neuen Tests sowie die zunächst falsche Crafter-Eigenschaft `facing`; Paper verwendet `orientation`. Diese Versuche zählen nicht als bestanden.
- Vollständiger Java-21-Clean-Build erfolgreich in 5m 16s: **189 Tests, 0 Failures, 0 Errors, 0 Skipped**; `git diff --check` bestanden. JAR-SHA256: `a6482f3081a44bb63c1f20a643a4670f230b3c22d47063a3122f982cf967aabc`. Build und `dist/` sind hashgleich; `plugin.yml`, V13, fehlende V14 und unveränderte Schematic-Ressourcen sind im Fat-JAR geprüft. Details in `verifier/runs/2026-12-01-v23-build.log`.
- Paper 1.21.11/Java 21 ist bestanden: echte V12→V13-Migration, `BATCH-e7182110` mit 25 Fundamentblöcken in 4230 ms und `PASTE-feb4f3ec` für die komplette Bauhütte mit 99 Blöcken in 192 ms. Alle 26 Fundament-/Luft- und 125 Bauhüttenpositionen einschließlich Werker stimmen. TPS 18,9/18,9/18,9, sauberer Shutdown, V13 integral und Foreign-Key-frei; alte Fachdaten unverändert, neue Builder-Tabellen leer. Nachweis in `verifier/runs/2026-12-01-v23-paper121-server.log`.
- Der erste 26.3-Versuch erreichte V13 und den Fundamentbatch, geriet danach aber beim Generieren eines neuen Bauhütten-Testchunks in einen Watchdog und zählt nicht als bestanden. Der Fehlversuch wurde erhalten, der lokale Testserver auf seinen echten V12-Pre-Snapshot zurückgesetzt und die Bauhütte auf eine bereits generierte Kontrollfläche verlegt.
- Paper 26.3/Java 25 ist anschließend vollständig bestanden: erneute echte V12→V13-Migration, `BATCH-abfe2b0c` mit 25 Blöcken in 1352 ms, `PASTE-853a2c32` mit 99 Bauhüttenblöcken in 196 ms sowie alle 151 Positionen. TPS 19,7/19,7/19,7, sauberer Shutdown, kein `Unsupported key`, kein unerwarteter Fallback und keine neuen BlockLords-Fehler. V13/Fachdaten bleiben erhalten. Nachweis in `verifier/runs/2026-12-01-v23-paper263-server.log`.
### Release und Produktivdeployment

- GitHub-CI `46666817535` auf Commit `9b6213c932c341ab13743eeb5b21301d93b692b1` ist erfolgreich. Prerelease `v0.3.3-alpha.1` und Tag zeigen auf denselben Commit. Build, `dist/`, öffentlicher Download und Produktiv-JAR haben SHA256 `a6482f3081a44bb63c1f20a643a4670f230b3c22d47063a3122f982cf967aabc`.
- Frischer V12-Live-Snapshot mit Integrität `ok`, Foreign Keys frei, zwei Dörfern und keiner laufenden Queue. alpha.2-JAR/Config gesichert, alpha.2 als `BlockLords-0.3.2-alpha.2.jar.bak-20261201-v0331` erhalten; gestufter Upload mit Remote-Hash und Neustart nach 60 Sekunden Ankündigung bei null Spielern.
- Paper 26.3/Java 25 lädt ausschließlich alpha.1 und wendet `V13__builder_npc.sql` genau einmal an. Beide Piloten/Dörfer bleiben aktiv, TPS 20,0/20,0/20,0, kein `Unsupported key`, kein Legacy-Fallback und keine neue BlockLords-Exception. Original-Config nach dem Post-Snapshot bytegleich wiederhergestellt.
- V13-Post-Snapshot: Integrität `ok`, Foreign Keys frei, Arbeiter/IDs, V1–V12-Migrationen, Landherren, Mitglieder, Einladungen, Chat-Auswahl, Chunks 40/41, Parzellen und übrige Fachdaten unverändert. Bestehende Queue sowie neue Builder-Zuweisungen/-Schalter bleiben leer; keine Testbaustelle durch den Agenten.
- Vier reguläre Produktions-/Upkeep-Transaktionen sind exakt mit Lager, Produktionssummen, aktuellem Berichtstext und Berichtsressourcen abgeglichen: +6 Nahrung, −2 Upkeep, +3 Stein, +1 Smaragd; netto +4 Nahrung, +3 Stein, +1 Smaragd. Keine pauschale Ausnahme für veränderte Berichtsdaten. Details in `verifier/runs/2026-12-01-v23-production.log`.
- Die Java-Abnahme wurde in **#251** und direkt im Chat bereitgestellt und anschließend von Alexander bestätigt; #240/#244/#245/#246 bleiben geschlossen.

### Live-Abnahme

- Alexander bestätigt die Runde mit **„ich bin soweit zufrieden“**. Baustelle #21 wurde von 15:41:18 bis 15:43:03 mit exakt **102 `CONSTRUCTION_BUILDER`-Ereignissen** abgeschlossen; die Materialabgleiche ergeben exakt 32 Holz/16 Stein, danach genau ein `BUILDING_COMPLETED` für Wohnhaus #19. Die sichtbare Vanilla-Navigation und der Abschluss werden ausdrücklich von Alexander bestätigt.
- An Baustelle #22 funktionierte ein frisch ausgegebener Hammer mit vier Blöcken; der vorherige Fehler lag am alten baustellenbezogenen Werkzeug. `/bl build auto 18 false` stoppte den laufenden Auftrag, parameterloses `auto` wurde ohne FAWE-Batch abgelehnt und `auto 18 true` setzte denselben Auftrag fort. **98 Builder- + 4 Hammer-Blöcke = 102 Blöcke**, erneut exakt 32 Holz/16 Stein und genau ein Abschluss für Wohnhaus #20.
- Der Weg-Timeout wurde verständlich gemeldet; Alexander bestätigt den Reparaturruf per Enderperle und die anschließende Fortsetzung. Abschlusskontrolle: alpha.1, beide Dörfer ACTIVE, TPS 20,0/20,0/20,0, keine BlockLords-Exception in der ausgewerteten Folge.
- **Abgrenzung:** Sichtbare Menütexte/Rücknavigation in allen drei Arbeiterhütten, Restmaterial-/XP-Anzeige, Abbruch, Bewohnerverlust, Mehrspieler-Race und Neustart mit aktivem Builder-Auftrag sind nicht separat live bestätigt. Diese Fälle bleiben automatisiert abgedeckt beziehungsweise offen und werden nicht aus Alexanders Zufriedenheit als Einzelnachweise abgeleitet.
- Als separate Folgearbeiten sind notiert: universeller craftbarer Hammer mit Rezept-Kistenmenü, tolerantere manuelle Ausrichtung einschließlich Mehrblock-Türen, automatische Builder-Vergabe nach Finanzierung/Start, parameterloser FAWE-Bau später admin-only, direkter Gebäudezugang aus dem Bewohnermenü und eine Villager-Wanderbegrenzung. Keine dieser Erweiterungen ist Bestandteil von alpha.1.
- **#251 ist mit diesem Umfang scoped geschlossen.** Vollständige Abnahmeakte in `verifier/runs/2026-12-01-v23-acceptance.log`.


## 2026-12-01 — 0.3.4-alpha.1, universeller Bauhammer und manuelle Platzierungs-UX (in Prüfung)

### Bestätigte Ausgestaltung und Implementierung

- Alexander hat den kleinen UX-Patch mit **GO** freigegeben. `ConstructionHammerRecipe` erzeugt einen billigen `STICK` mit Namen, Glanz und `construction_hammer=*`. Das shaped Rezept verwendet 3 Bruchstein und 2 Stöcke, wird beim Start registriert, beim Shutdown entfernt und über das Menü im Recipe Book freigeschaltet.
- Der universelle Hammer besitzt keine Baustellen-ID und verwendet die aktuell im bestehenden Baustellenmenü ausgewählte aktive Baustelle. Alte numerisch gebundene Lohenruten bleiben kompatibel und werden nicht auf eine andere Auswahl umgeleitet. Ungültige IDs werden ohne Exception erklärt.
- `/bl build hammer` sowie der Baustellenmenüpunkt öffnen nur noch das Rezept statt ein Gratisitem zu geben. Der allgemeine Baumenüzugang funktioniert ohne Baustelle. Java zeigt ein 45-Slot-3×3-Rezeptfenster mit Rücknavigation; Bedrock erhält eine kompakte Textform.
- `ConstructionListener` blockiert ausschließlich markierte Hämmer als Crafting-Zutat und Ofenbrennstoff. Normale Stöcke und Lohenruten bleiben unverändert.
- Die manuelle Platzierung normalisiert nur `CRAFTER` und `Door`, weiterhin bei identischem Material und unverändertem Schutz. Eine reale Türplatzierung erfasst die vorhandene andere Hälfte desselben Bauplans gemeinsam als MANUAL, ohne zusätzliche Kistenbelastung oder Materialschuld. Reservierte/falsche Gegenstücke werden abgelehnt.
- Keine neue Migration, Schematic-Datei, Abhängigkeit oder Änderung an Queue, Kostenformel, NPC-/FAWE-Bau, automatischer Builder-Vergabe, Villager-Wanderung oder Farm-/Minenproduktion.

### Verifikation bisher

- 18 gezielte Tests bestehen für Baustellenwechsel, Alt-Hämmer, Rezeptlayout/-registry, PDC/Glanz, Schutz nur für markierte Items, Werker-Orientation, beide Türhälften ohne Kistenverbrauch und Menü/Rücknavigation ohne Gratisitem.
- Verworfene Aufbauten: zunächst Papers Enum `Bisected.Half.BOTTOM` fälschlich als `LOWER` bezeichnet, danach im neuen Bauhüttentest die korrekte Level-2-Freischaltung nicht hergestellt. Beide Fehler lagen im neuen Testcode beziehungsweise Testaufbau und wurden ohne Änderung der Spielregeln korrigiert.
- Erster vollständiger Java-21-Clean-Build in 2m 54s mit **196 Tests ohne Failure/Error/Skip** bestanden; `git diff --check` grün. JAR-SHA256 `a60f2f534e7203f4179c83c891c06d5db471b5c8e70115f5d91965e184bc770e`. Details in `verifier/runs/2026-12-01-v24-build.log`.
- Für echte Paper-Läufe wird ein separates, nur auf dem isolierten Testserver installiertes Verifier-Plugin verwendet. Es prüft Rezept-Registry, PDC-Serialisierung, Crafting-/Brennstoffschutz sowie echte Werker-/Tür-Normalisierung und stellt Originalblöcke wieder her. Kein Testbefehl wird in das Produktiv-Plugin eingebaut.
- Finaler Clean Build nach Review und bereinigtem Rezepttest: **196 Tests, 0 Failures, 0 Errors, 0 Skipped** in 15m 26s unter gleichzeitiger Paper-Last. Finale JAR-SHA256 `3dc8d01e06ae1097d8f14375b308cc7c592433d10994b18de665565c3b8149cc`; Build und Dist hashgleich. Details in `verifier/runs/2026-12-01-v24-build.log`.
- Paper 1.21.11/Java 21 bestanden: Rezeptpositionen über Papers normalisierte Shape `[abc, def, ghi]`, PDC/Glanz/Serialisierung, Crafting-/Brennstoffschutz durch echten Event-Dispatch, Werker-/Tür-Normalisierung mit Weltwiederherstellung. `PASTE-b103b32d` mit 99 Blöcken in 1743 ms, alle 125 Positionen, TPS 20,0/20,0/20,0, sauberer Shutdown und V13 integral. Nachweis in `verifier/runs/2026-12-01-v24-paper121-server.log`.
- Paper 26.3/Java 25 bestanden mit derselben Matrix: `PASTE-2fb55fbf` mit 99 Blöcken in 795 ms, 125 Positionen, TPS 20,0/20,0/20,0, sauberer Shutdown, keine neue Migration oder Fachdatenänderung außerhalb erlaubter Produktionslaufzeit. Nachweis in `verifier/runs/2026-12-01-v24-paper263-server.log`.
- Verworfene Paper-Aufbauten waren unnormalisierte Shape-Erwartungen, eine spielerlose Werkbank und eine nicht leere Bestandsfläche. Der bestandene Lauf nutzt bekannte Chunks, semantische RecipeChoice-Positionsprüfung, ein kontrolliertes CraftingInventory für den echten Event-Dispatch und gezieltes Leeren derselben 5×5-Fläche. Keine Client- oder Sichtabnahme wird daraus abgeleitet.
### Release und Produktivdeployment

- GitHub-CI `46713097588` auf Commit `5f19cae480cb6e3bcde8be53b74ee1e267afbac0` ist erfolgreich; Prerelease `v0.3.4-alpha.1` zeigt auf denselben Commit. Build, Dist, öffentlicher Download, gestufter Remote-Upload und Produktiv-JAR haben SHA256 `3dc8d01e06ae1097d8f14375b308cc7c592433d10994b18de665565c3b8149cc`.
- Vor dem Deployment: kein Spieler online, konsistenter V13-Snapshot mit Integrität `ok`, Foreign Keys frei, keine laufende Queue; der aktivierte Auto-Schalter der Bauhütte #18 bleibt erhalten. alpha.1-JAR und Original-Config gesichert.
- alpha.1 wurde als `BlockLords-0.3.3-alpha.1.jar.bak-20261201-v0341` erhalten. Remote-Hash vor dem Dateiwechsel, kontrollierter Neustart nach 60 Sekunden Ankündigung und `save-all`. Keine gestufte Restdatei.
- Paper 26.3/Java 25 lädt 0.3.4-alpha.1, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1. Keine neue Migration, kein `Unsupported key`, kein Legacy-Fallback und keine BlockLords-Exception. Original-Config bytegleich; Produktiv-JAR erneut hashgeprüft.
- Post-Snapshot mit Integrität `ok`, Foreign Keys frei, V13 und unveränderten Fachdaten einschließlich Auto-Schalter. Drei reguläre Buchungen (+6 Nahrung, −2 Upkeep, +3 Stein) wurden exakt mit Bericht, Produktionssummen und Lager abgeglichen; netto +4 Nahrung/+3 Stein. Keine Fach- oder Testaktion auf Produktivdaten durch den Agenten.
- Produktivnachweis in `verifier/runs/2026-12-01-v24-production.log`. Die sichtbare Java-Abnahme erfolgt in **#252** und steht noch aus; #251/#246 bleiben geschlossen.


## 2026-12-01 — 0.3.4-alpha.2, Rezept-, Fokus- und Überlappungs-Hotfix (in Prüfung)

### Live-Befund aus alpha.1

- Alexander bestätigte Werker, beide manuellen Türhälften, Alt-Hammer-Meldung und gemischte Builder-Abschlüsse. Gleichzeitig verdrängte das ursprüngliche Rezept die Steinspitzhacke, der Hammer folgte nur der letzten Menüauswahl statt eines eindeutigen Direktfokus und Baustellen #28/#29 konnten überlappen; beide wurden regulär abgebrochen.
- Die erste Runde wird daher nicht als Schlussabnahme gewertet. Details in `verifier/runs/2026-12-01-v24-live-round.log`. **#252 bleibt offen.**

### Implementiert

- Neues Rezept `WCW /  S  /  S ` mit zwei Holzbrettern, einem Bruchstein und zwei Stöcken; Recipe-Book-Key und bestehende universelle Items bleiben erhalten.
- Direktklick auf eine Position einer aktiven Baustelle wählt diese und setzt im selben Aufruf den nächsten Block. Fremde/fehlende Klickziele verändern nichts. Ein Hologramm-`BlockDisplay` wird über sein gültiges `construction_guide`-PDC erkannt und auf dieselbe Baustelle aufgelöst.
- Sneak+Rechtsklick verwendet vorhandene Pause-/Autobau-Pfade einschließlich FAWE-Batchgrenzen und Bauhütten-Auto-Schalter. Alte numerisch gebundene Lohenruten bleiben unverändert.
- Eine cachebasierte Karte aller vorhandenen rotierten Baustellenpositionen sperrt Überlappungen bei Vorschau, Verschieben, Rotation und Bestätigung mit ID/Koordinate. `putIfAbsent` toleriert historische Altüberlappungen; nicht überlappende Baustellen bleiben zulässig und die Bestätigung validiert erneut.
- Keine neue Migration, Abhängigkeit oder Änderung an Queue, Kosten, NPC-/FAWE-Bau oder bestehenden Schematics.

### Verifikation bisher

- **31 gezielte Tests** bestehen für Rezept, Direktfokus statt Menüauswahl, fremde Klickziele, Sneak-Pause/Fortsetzen, Hologramm-PDC, Alt-Hammer und Überlappungssperre mit zulässiger nicht überlappender Baustelle.
- Verworfene neue Testaufbauten waren eine checked Repository-Exception in einer Lambda sowie eine doppelt vorhandene alte Shape-Assertion. Kein Produktionsfehler in diesen Versuchen.
- Erster Clean Build vor der Hologramm-Erweiterung mit **199 Tests** in 7m 9s bestanden. Finaler Build mit **200 Tests ohne Failure/Error/Skip** in 6m 36s bestanden. JAR-SHA256 `e9579fb985fe08c87db87e9d3f1b0485ae09bffcfbe5b2cfbbffb6ea26302a22`; Build/Dist hashgleich. Details in `verifier/runs/2026-12-01-v25-build.log`.
- Paper 1.21.11/Java 21 bestanden: `PASTE-642fd6ba` mit 99 Blöcken in 4030 ms, 125 Positionen, TPS 19,2/19,2/19,2 und sauberer Shutdown. Paper 26.3/Java 25: `PASTE-8988a8e2` mit 99 Blöcken in 2688 ms, 125 Positionen, TPS 19,6/19,6/19,6 und sauberer Shutdown. Beide bestehen das neue Rezept, Event-/Brennstoffschutz und Werker-/Tür-Blockdaten; V13 bleibt integral und Foreign-Key-frei. Nachweise in `verifier/runs/2026-12-01-v25-paper121-server.log` und `2026-12-01-v25-paper263-server.log`.
### Release und Produktivdeployment

- GitHub-CI `46739982630` auf Commit `b74f344129a7df99e370ecd024b4882bb1e3c8d1` ist erfolgreich; Prerelease `v0.3.4-alpha.2` zeigt auf denselben Commit. Build, Dist, öffentlicher Download, Remote-Upload und Produktiv-JAR haben SHA256 `e9579fb985fe08c87db87e9d3f1b0485ae09bffcfbe5b2cfbbffb6ea26302a22`.
- Vor Deployment: kein Spieler online, konsistenter V13-Snapshot, Integrität `ok`, Foreign Keys frei, keine aktive Queue. Silberbrück Level 6, Nebelbrück Level 2, Auto-Schalter #18 aktiviert. alpha.1-JAR und Original-Config gesichert.
- alpha.1 bleibt als `BlockLords-0.3.4-alpha.1.jar.bak-20261201-v0342` erhalten. Remote-Hash vor Dateiwechsel, gestufte Umbenennung ohne Restdatei, Neustart nach 60 Sekunden Ankündigung und `save-all`.
- Paper 26.3/Java 25 lädt alpha.2, beide Dörfer ACTIVE, TPS 20,4/20,4/20,4. Keine neue Migration oder BlockLords-Exception; Config bytegleich und Produktiv-JAR erneut hashgeprüft.
- Post-Snapshot integer, Foreign-Key-frei, V13, Fachdaten und Auto-Schalter unverändert; keine neuen Produktions-/Upkeep-Transaktionen. Keine Testaktion auf Produktivdaten und kein externer Verifier auf dem Produktivserver. Details in `verifier/runs/2026-12-01-v25-production.log`.
- Die erneute sichtbare Java-Abnahme erfolgt in **#252** und steht noch aus; #251/#246 bleiben geschlossen.


## 2026-12-01 — 0.3.4-alpha.3, Nahbereichs-Fokus-Hotfix (in Prüfung)

### Live-Befund aus alpha.2

- Rezept und Überlappungssperre wurden live bestätigt. Baustelle #30 wurde bei Überlappung korrekt abgelehnt; die anschließende Baustelle #31 ist lediglich angrenzend und zulässig.
- Bei #31 erschienen keine `CONSTRUCTION_HAMMER`-Blöcke. Der Client lieferte teils kein Planziel, teils fremden Untergrund; Hologramme wurden nach Alexanders Beobachtung durchschlagen. Seine Position stand unmittelbar vor der Baustelle, aber außerhalb der gespeicherten Planpositionen.
- Die zweite Runde ist deshalb nicht final abgenommen. Details in `verifier/runs/2026-12-01-v25-live-round.log`.

### Implementiert

- Direkte Plan-Treffer und der bestehende Hologramm-PDC-Pfad bleiben vorrangig. Bei verfehltem oder fremdem Klickziel wird die eindeutig nächstgelegene aktive Baustelle derselben Welt bis 8 Blöcke zur vollständigen 3D-Bounding-Box verwendet.
- Ein Gleichstand mehrerer Baustellen und jede Position außerhalb der Reichweite werden ohne Welt-, Auswahl- oder Materialänderung abgelehnt. Die Actionbar zeigt die tatsächlich verwendete Baustellen-ID.
- Keine Rückkehr zur unbeschränkten globalen/letzten Menüwahl. Alte ID-Hämmer, Schutz, Cooldown, Materialverbrauch, Sneak-Pause und Bauhütten-Auto bleiben unverändert. Keine neue Migration, Abhängigkeit, Rezept- oder Schematic-Änderung.

### Verifikation bisher

- 33 gezielte Tests bestehen für direkten Fokus, Nahbereich nach Zielverfehlung, zu große Entfernung, Gleichstand, Hologramm-PDC, Sneak-Steuerung, Rezept, Werker/Tür und Überlappung. Ein verworfener Versuch fehlte zunächst nur der Java-Import `Location`; danach wurde dieselbe Matrix erfolgreich wiederholt.
- Vollständiger Build mit **202 Tests ohne Failure/Error/Skip** in 10m 54s bestanden. JAR-SHA256 `a666964667dd49378bd14d6f13f6103bd289330a98cd074ec92222c773aa18ba`; Build/Dist hashgleich. Details in `verifier/runs/2026-12-01-v26-build.log`.
- Paper 1.21.11/Java 21 bestanden: `PASTE-782aaf50` mit 99 Blöcken in 4421 ms, 125 Positionen, TPS 19,0/19,0/19,0 und sauberer Shutdown. Paper 26.3/Java 25: `PASTE-6644bc1b` mit 99 Blöcken in 2517 ms, 125 Positionen, TPS 18,6/18,6/18,6 und sauberer Shutdown. Beide bestehen Rezept, Event-/Brennstoffschutz und Werker-/Tür-Blockdaten; V13 bleibt integral/Foreign-Key-frei. Nachweise in `verifier/runs/2026-12-01-v26-paper121-server.log` und `2026-12-01-v26-paper263-server.log`.
### Release und Produktivdeployment

- GitHub-CI `46753564758` auf Commit `1ae8eccd955cb65df2082932117a2663b86768fe` ist erfolgreich; Prerelease `v0.3.4-alpha.3` zeigt auf denselben Commit. Build, Dist, Download, Remote-Upload und Produktiv-JAR haben SHA256 `a666964667dd49378bd14d6f13f6103bd289330a98cd074ec92222c773aa18ba`.
- Vor dem Neustart war HazeHunter online; Ankündigung 60 Sekunden vorher. Konsistenter V13-Snapshot mit zwei BUILDING-Baustellen #30/#31, 204 Queue-Zeilen, keinen Builder-Aufträgen und aktiviertem Auto-Schalter #18. alpha.2-JAR und Original-Config gesichert.
- alpha.2 bleibt als `BlockLords-0.3.4-alpha.2.jar.bak-20261201-v0343` erhalten. Remote-Hash vor dem Wechsel, gestufte Umbenennung, `save-all` und Neustart.
- Paper 26.3/Java 25 lädt alpha.3, beide Dörfer ACTIVE, TPS 20,3/20,3/20,3. Keine neue Migration oder BlockLords-Exception; Config bytegleich und JAR erneut hashgeprüft. Beide Baustellen und alle 204 Queue-Zeilen sind zeilenidentisch erhalten; keine neuen Produktionsbuchungen.
- Der vorhandene periodische POI-Abgleich änderte bei fünf Bewohnern Status/Meeting-Point/last_seen. Alle 24 Identitäten, Namen, Nummern, Betten, first_seen und Todesflags bleiben erhalten; kein Löschen und keine neuen Todesfälle. Diese Laufzeitaktivität wird ausdrücklich ausgewiesen und für die spätere Villager-Lebenszyklusverbesserung getrennt. Details in `verifier/runs/2026-12-01-v26-production.log`.
- Die Java-Abnahme des Nahbereichs-Fokus ist in **#252** bestätigt; #252 ist scoped geschlossen, #251/#246 bleiben geschlossen. Der alte Sneak-FAWE-Pfad ist dagegen nicht abgenommen und wird in 0.3.5-alpha.1/#253 ersetzt. Abnahmeakte: `verifier/runs/2026-12-02-v26-acceptance.log`.


## 2026-12-02 — 0.3.5-alpha.1, FAWE-Rechte und Builder-only-Sneak (in Prüfung)

### Anlass und bestätigte Ausgestaltung

- Alexander bestätigt den 0.3.4-Hammerumfang einschließlich Nahbereichs-Toleranz ausdrücklich; #252 wird mit diesem Umfang geschlossen. Die erfolgreichen FAWE-Abschlüsse der Wohnhäuser #26/#27 sind reale Ereignisse, aber keine Bestätigung des alten Sneak-Verhaltens und werden nicht zurückgerollt.
- FAWE soll für normale Spieler nicht erreichbar sein. Für Entwicklung und Notfälle bleibt ein ausdrücklicher Befehl mit OP-Recht oder eigener Permission erhalten. Sneak+Rechtsklick steuert ausschließlich den zugewiesenen Builder.

### Implementiert

- `/bl build fawe` verlangt `blocklords.fawe` (`default: op`). `ConstructionService.startFaweAutomatic` prüft die Permission selbst, auditiert `ADMIN_FAWE_AUTOBUILD` und verwendet danach den vorhandenen aktiven FAWE-Batchpfad samt Rollen-/Schutzprüfungen.
- Parameterloses `/bl build auto` hat keinen FAWE-Fallback mehr. Es benötigt eine ausgewählte Baustelle und deren Builder und startet ausschließlich über `BuilderService.startSelectedAutomatic`. Ohne Builder erscheint nur ein Hinweis.
- Sneak+Rechtsklick mit dem universellen Hammer fokussiert zunächst wie bisher die eindeutige Baustelle. Ohne Zuweisung bleibt es ohne Welt-/Materialänderung beim Hinweis. Ein aktiver Builder-Auftrag wird pausiert; erneutes Sneak setzt ausschließlich den Builder fort. Der persistente Bauhütten-Schalter bleibt erhalten und `auto=false` kann nicht umgangen werden.
- `/bl build auto <Bauhütten-ID> true|false` bleibt unverändert. Der normale Menüpunkt „Automatisch bauen“ ist entfernt, `fawe` erscheint nur mit Permission in der Tab-Vervollständigung. Hammer- und Rezepttexte benennen die Builder-Steuerung.
- Keine neue Migration, Abhängigkeit, Schematic-, Materialformel- oder NPC-Einzelblockänderung. Rezept, Nahbereichsfokus, Überlappungssperre, Alt-Hämmer, Werker/Türen und V13 bleiben unverändert.

### Verifikation bisher

- Gezielte Tests bestehen mit echtem BUILDER-Arbeiter, echter Bauhütte und echter Auftragszuweisung für Sneak-Pause/Fortsetzen, Auto=false, fehlenden Builder, FAWE-Permission/-Audit, Menüentfernung und Tab-Sichtbarkeit.
- Java-21-Clean-Build in 2m 11s mit **205 Tests, 0 Failures, 0 Errors, 0 Skipped** bestanden; `git diff --check` grün. JAR-SHA256 `852d85da7998bfb01d2d12d40ac7b03238ee3b0b0c0ab8cc162f072893d03d8a`, Build/Dist hashgleich. Fat-JAR enthält Version/Permission, V13, keine V14 und unveränderte Schematic-Ressourcen. Details: `verifier/runs/2026-12-02-v27-build.log` und `verifier/v27/check.sh`.
- Paper 1.21.11/Java 21 bestanden: Rezept-/Event-/Blockdatenprüfung, `PASTE-8b9852eb` mit 99 Blöcken in 3651 ms, alle 125 Positionen, TPS 19,8/19,8/19,8, sauberer Shutdown.
- Paper 26.3/Java 25 bestanden: dieselbe Matrix, `PASTE-71b3465c` mit 99 Blöcken in 908 ms, 125 Positionen, TPS 20,0/20,0/20,0, sauberer Shutdown. Beide Datenbanken bleiben V13, integral und Foreign-Key-frei; keine unerlaubten Fachdatenänderungen.
- Vorab-Sichtung Produktivserver: alpha.3-Hash `a6669646…18ba`, null Spieler, TPS 20,0/20,0/20,0, V13-Snapshot integer/Foreign-Key-frei, beide Dörfer ACTIVE, Chunks 40/41. Keine offenen Baustellen, Queue-Zeilen oder Builder-Aufträge; Bauhütten-Auto #18 bleibt aktiviert. Dieser Stand wird unmittelbar vor dem Deployment erneut geprüft.
### Release und Produktivdeployment

- GitHub-CI `46838586032` auf Code-Commit `5e0abfdc231adcedf688020dbcdf5cb964334b80` erfolgreich; Prerelease `v0.3.5-alpha.1` und Tag zeigen auf denselben Commit. Build, Dist, öffentlicher Download, Remote-Upload und Produktiv-JAR haben SHA256 `852d85da7998bfb01d2d12d40ac7b03238ee3b0b0c0ab8cc162f072893d03d8a`.
- Unmittelbar vor Deployment erneut V13-Snapshot integer/Foreign-Key-frei, null Spieler, keine offenen Baustellen, Queue-Zeilen oder Builder-Aufträge. Beide Dörfer ACTIVE, Chunks 40/41, Auto-Schalter #18 aktiviert. alpha.3-JAR und Original-Config gesichert; Neustart nach 60 Sekunden Ankündigung und `save-all`.
- alpha.3 als `BlockLords-0.3.4-alpha.3.jar.bak-20261202-v0351` erhalten; gestufter Wechsel über `BlockLords.jar.uploading`, keine Restdatei. Remote-JAR vor Wechsel durch Rückdownload hashgeprüft.
- Paper 26.3/Java 25 lädt 0.3.5-alpha.1, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1 per echtem RCON. Beide Piloten aktiv; keine neue Migration, kein `Unsupported key`, kein Legacy-Fallback und keine BlockLords-Exception. Bekannte OSHI-/JNA- und Essentials-Meldungen bleiben unverändert.
- Post-Snapshot V13 integral/Foreign-Key-frei, Config bytegleich, alle nicht zur Laufzeit gehörenden Tabellen zeilenidentisch. Keine Baustellen-, Queue- oder Builderaufträge verloren; Auto-Schalter #18 erhalten. Alle 24 Bewohnerdatensätze einschließlich POI-/Status-/last_seen-Feldern zeilenidentisch.
- Drei reguläre Buchungen (+2 Nahrung, −2 Unterhalt, +3 Stein) mit netto +3 Stein exakt gegen Bericht, Produktionssummen und Lager geprüft. Keine Testaktion mit Produktivdaten und kein externer Verifier auf dem Produktivserver. Details: `verifier/runs/2026-12-02-v27-production.log`.
- Die sichtbare Java-Abnahme in **#253 ist scoped bestätigt und geschlossen**; #252/#251/#246 bleiben geschlossen. Bestätigt wurden Punkte 2/3/5 und der Auto-Stopp ohne FAWE-Bypass; Punkt 1 wurde bewusst ausgelassen. Abnahmeakte: `verifier/runs/2026-12-02-v27-acceptance.log`.


## 2026-12-02 — 0.3.6-alpha.1, automatische Builder-Auftragskette (in Prüfung)

### Live-Abschluss 0.3.5 und bestätigter Folgeauftrag

- Baustelle #32 wurde als MINE #28 mit **15 NPC-Blöcken + 87 FAWE-Blöcken = 102 Blöcken** und exakt **16 Holz, 32 Stein, 4 Smaragd** abgeschlossen. `/bl build fawe` schrieb ausdrücklich `ADMIN_FAWE_AUTOBUILD`; keine neue BlockLords-Exception.
- Alexander bestätigt automatische Builder-Vergabe beim geführten Start und eine **Auftragskette nach gespeichertem Abschluss**: älteste wartende Baustelle desselben Dorfs zuerst, freie Auto-Builder aufsteigend nach Arbeiter-ID. Umsetzung in **#254**.
- Beide vorhandenen Builder gehören aktuell zu Bauhütte #18; #24/#25 haben keine Builder. Die Auto=false-Meldung nennt deshalb weiterhin konkret die Hütte des zugewiesenen Builders, aber verständlicher. Auto=false von #18 wird nicht heimlich geändert.

### Implementiert

- `BuilderAssignmentRepository.assignAutomatic` wählt und bucht in derselben SQLite-Transaktion: aktive BUILDING-Site, BUILDER desselben Dorfs, Auto=true, freie Worker-/Site-Zuordnung. Bestehende UNIQUE-Regeln bleiben letzte Sperre; manuelle Zuweisungen werden nicht überschrieben.
- `BuilderService` besitzt einen ereignisbasierten Dispatcher für geführten Start, ausdrückliches Auto ohne Zuweisung, Auto-Schalter auf true und gespeicherten Builder-Abschluss. Pro Dorf läuft eine Sequenz; nach jedem Callback wird die älteste verfügbare Site erneut gewählt. Keine zusätzliche DB-Suche pro Tick.
- Automatische Zuweisungen aktualisieren bestehende Caches, schreiben `BUILDER_AUTO_ASSIGNED` mit Site/Worker/Hütte und starten denselben NPC-/Queue-/Kistenpfad. Kein Kandidat lässt Anleitung, Kiste und Fortschritt unverändert.
- Der Builder-Abschluss erhält einen Erfolgs-Callback erst nach persistiertem Gebäudeabschluss und Entfernung des alten SiteState. `completing`/FAWE-inFlight sind ausgeschlossen; kein Doppelabschluss oder vorzeitiger Wechsel.
- Offline auslösende Spieler bleiben über `feedback=null`, verantwortliche UUID und Auditnamen unterstützt. Welt-/Materialabgleich und NPC-Start besitzen einen null-sicheren UUID-Pfad; kein Offline-/Nachholbau oder neues Neustartverhalten.
- Auto=false bleibt je Bauhütte verbindlich. Manuelle Zuweisung, Sneak und privilegierter FAWE-Testbau bleiben getrennt; `/bl build fawe` löst keine NPC-Zuweisung aus und es gibt keinen normalen FAWE-Fallback.
- Keine neue Migration, Abhängigkeit, Schematic-, Materialformel-, Kosten- oder NPC-Einzelblockänderung.

### Verifikation bisher

- **29 gezielte Tests** bestehen: 27 aktive Baustelle/Builder/FAWE/UI sowie 2 Migration/Repository. Neu sind automatischer Start, Auto-Aktivierung mit zwei Sites/Buildern, FIFO-Reihenfolge, offline gespeicherter Abschluss mit Folgeauftrag und FAWE ohne NPC-Doppelzuweisung; Repositorytests decken Auto=false, belegte Worker und Dorf-Trennung ab.
- Ein erster Testlauf fand eine reale FIFO-Race überlappender Dispatch-Anfragen. Die Vergabe wurde pro Dorf serialisiert und wählt nach jedem Callback erneut die älteste verfügbare Site; derselbe Testlauf ist danach bestanden. UNIQUE-Regeln verhinderten bereits vorher Doppelvergaben.
- Verworfene Testaufbauten: zunächst READY statt BUILDING im Repositorytest sowie ein nicht abgewarteter asynchroner Gebäude-Cache im Offline-Kettentest. Keine Spielregeländerung durch diese Testkorrekturen.
- Vollständiger Java-21-Clean-Build in 3m 29s mit **210 Tests, 0 Failures, 0 Errors, 0 Skipped** bestanden; `git diff --check` grün. JAR-SHA256 `675f453319ced4b2adbbcf22b57823dff60385cdc82f3c79085508d17f1e88b7`, Build/Dist hashgleich. Fat-JAR, Version, FAWE-Permission, V13/keine V14 und unveränderte Schematic-Ressourcen geprüft. Details: `verifier/runs/2026-12-02-v28-build.log` und `verifier/v28/check.sh`.
- Paper 1.21.11/Java 21 bestanden: `PASTE-42654dde`, 99 Blöcke/125 Positionen in 4541 ms, TPS 18,5/18,5/18,5, sauberer Shutdown. Paper 26.3/Java 25 bestanden: `PASTE-9909d80a`, 99 Blöcke/125 Positionen in 1647 ms, TPS 19,7/19,7/19,7, sauberer Shutdown. Beide V13-Datenbanken integral/Foreign-Key-frei, keine unerlaubten Fachdatenänderungen.
### Release

- GitHub-CI `46856091032` auf Code-Commit `1e5b5ac2bb5179b3f5bfacea45d55d40464b6010` erfolgreich. Prerelease `v0.3.6-alpha.1` und Tag zeigen auf denselben Commit; Build/Dist/öffentlicher Download haben SHA256 `675f453319ced4b2adbbcf22b57823dff60385cdc82f3c79085508d17f1e88b7`.
### Produktivdeployment

- Neustart nach 60 Sekunden Ankündigung und `save-all`, null Spieler. Frischer V13-Pre-Snapshot integer/Foreign-Key-frei, Farm #6 COLLECTING, keine BUILDING-/Queue-/Builderaufträge, Auto=false #18 erhalten. 0.3.5-JAR und Original-Config gesichert.
- 0.3.5-alpha.1 als `BlockLords-0.3.5-alpha.1.jar.bak-20261202-v0361` erhalten; gestufter Wechsel ohne Restdatei. Build/Dist/Download/Remote-Upload/Produktiv SHA256 `675f453319ced4b2adbbcf22b57823dff60385cdc82f3c79085508d17f1e88b7`.
- Paper 26.3/Java 25 lädt 0.3.6-alpha.1, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1 per echtem RCON. Beide Piloten aktiv; keine neue Migration, kein `Unsupported key`, kein Legacy-Fallback und keine BlockLords-Exception. Bekannte OSHI-/JNA-/Essentials-Meldungen unverändert.
- Post-Snapshot V13 integral/Foreign-Key-frei, Config bytegleich, nicht zur Laufzeit gehörende Tabellen zeilenidentisch. Alle 24 Bewohnerdatensätze einschließlich POI-/Status-/last_seen erhalten; Farm #6 und Auto=false #18 unverändert.
- Vier reguläre Buchungen (+2 Nahrung, −2 Unterhalt, +3 Stein, +1 Kohle) exakt gegen Bericht, Produktionssummen und Lager geprüft. Keine Testaktion mit Produktivdaten und kein externer Verifier produktiv installiert. Details: `verifier/runs/2026-12-02-v28-production.log`.
### Live-Abnahme

- Alexander bestätigt **„top. für mich gibts nichts zu ändern.“** Auto=true vergab #33→Arbeiter #12 und #34→Arbeiter #13 in fester Reihenfolge; #35 wartete. Auto=false stoppte, erneutes Auto=true setzte ohne Doppelzuweisung fort.
- Nach gespeichertem WOHNHAUS #29 aus #33 wurde Arbeiter #12 automatisch #35 zugewiesen. Danach entstanden genau einmal WOHNHAUS #30 und FARM #31.
- Exakte Live-Bilanzen: #33 = 37 BUILDER + 65 HAMMER = 102 Blöcke, 32 Holz/16 Stein; #34 = 89 BUILDER + 13 HAMMER = 102 Blöcke, 32 Holz/16 Stein; #35 = 55 BUILDER + 64 HAMMER = 119 Blöcke, 16 Holz/8 Stein. Keine Rückgaben und keine FAWE-Batches.
- Abschluss-Snapshot V13 integral/Foreign-Key-frei, keine offenen BUILDING-/Queue-/Builderaufträge; Auto=true #18 als Spielerzustand erhalten. Silberbrück Level 7, Nebelbrück Level 2, Chunks 40/41. 0.3.6-alpha.1 aktiv, TPS 20,0/20,0/19,9, keine neue BlockLords-Exception.
- Der optionale OP-FAWE-Test wurde nicht erneut live durchgeführt und wird nicht als erneute Sichtabnahme behauptet; #253 und automatisierte Tests bleiben der Nachweis.
- Schlaf-Erkennung statt Wegfehler und optionaler Builderwechsel nach manuellem Stopp sind nur dokumentierte spätere Ideen. Alexander wünscht dafür jetzt ausdrücklich keine Extrarunde; beides ist nicht implementiert.
- **#254 scoped abgenommen und geschlossen.** Abnahmeakte: `verifier/runs/2026-12-02-v28-acceptance.log`. #253/#252/#251/#246 bleiben geschlossen.


## 2026-12-03 — 0.3.8-alpha.2, Builder-/Tür-Hotfix (produktiv, Live-Abnahme #257 offen)

- Livefeedback aus #257: Bibliothek #33, Wohnhaus II #34 und Bauhütte #35 abgeschlossen; Builder-Nummernanzeige, 20–25-Block-Navigation, hohes Dach und geöffnete Tür beim Weltabgleich beanstandet.
- Spielerhinweise nutzen `Resident.displayLabel()`; Worker-IDs bleiben gekennzeichnete Diagnosewerte. Manuelle/automatische Vergabe und Lösung sind konsistent beschriftet.
- `BuilderService` verwendet **einen festen sicheren Außenposten je Baustelle** statt wechselnder Arbeitsplätze. Vier Kandidaten um das Queue-Footprint, Auswahl nach sicherer Lage und Nähe. Die Reichweite wird einmal bis zum weitesten Modellblock bestimmt, Zielhöhe unbegrenzt. Ein temporäres priorisiertes Paper-Movement-Goal hält den Posten und wird bei Pause/Schlaf/Auftrag/Abschluss entfernt. Kein Welthöhen-Scan, automatisches Teleportieren oder Chunk-Laden; bewusster Rückruf bleibt erhalten. Timeout-Default 600 Ticks.
- **NPC-Sicherheit:** Standplatz- und reale Villager-Hitbox werden geprüft. Zielblock-Kontakt oder unsicherer Stand pausiert ohne Blockverbrauch oder Schaden und entfernt das Goal; danach wird bewusst an denselben Posten zurückgerufen und der Bau fortgesetzt.
- `ActiveConstructionService.matchesTarget` ignoriert ausschließlich `open`/`powered` bei korrekten Türen; Material, Ausrichtung, Hälfte und übrige Blockdaten bleiben verbindlich. Weltabgleich, manuell, Hammer, Builder und FAWE-Batch verwenden denselben Vergleich.
- Forschung verlangt eine fertige Bibliothek; deren Kiste öffnet denselben Katalog wie das Dorfmenü. Bestehende Projekte, Kosten, Schematics und V14 unverändert; keine V15-Migration.
- Finaler Java-21-Clean-Build: **234 Tests, 0 Failures, 0 Errors, 0 Skips**. JAR-SHA256 `60ebbae4bd293b321e1cd03aefaad4245f826f277e5ed560ca9e6a80a2d7db27`; Fat-JAR/Version/V14 ohne V15/zehn Schematics geprüft. Nachweis: `verifier/runs/2026-12-03-v31-build.log`.
- **Paper 26.3/Java 25 vollständig bestanden:** NPC-Laufweg 21,3036 Blöcke, fester Posten über den gesamten Bau, absichtlich erzeugte Kollision mit sicherer Pause ohne Block/Tod und manuellem Rückruf, Tür open+powered ohne Reset. Bibliothek: 455 normale Builder-Tick-Blöcke, 1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper263-navigation.log`.
- **Paper 1.21.11/Java 21 vollständig bestanden:** NPC-Laufweg 21,2980 Blöcke, fester Posten über den gesamten Bau, Kollisionspause ohne Block/Tod mit manuellem Rückruf, Tür open+powered ohne Reset. Bibliothek: 455 normale Builder-Tick-Blöcke, 1452 Positionen plus Reservekiste, exakte Kosten, Goal-Freigabe, V14 integral/Foreign-Key-frei, 455 BUILDER-Audits und genau ein Abschluss. Nachweis: `verifier/runs/2026-12-03-v31-paper121-navigation.log`.
- **CI/Release bestanden:** Code-Commit `31b1c7588fd1d58c2e3a5396f57577ba4aa0e13b`, CI `47063252177` grün; Prerelease `v0.3.8-alpha.2`; Build/Dist/Download/Produktiv-JAR hashgleich `60ebbae4bd293b321e1cd03aefaad4245f826f277e5ed560ca9e6a80a2d7db27`.
- **Produktivdeployment bestanden:** Paper 26.3/Java 25, beide Dörfer ACTIVE, Chunks 40/41, V14 integral/Foreign-Key-frei. 24 Bewohner, 35 Gebäude und eine COLLECTING-Baustelle erhalten; keine neuen Audits, Produktionsbuchungen oder Bewohneränderungen. JAR hashgleich, Config bytegleich. Nachweis: `verifier/runs/2026-12-03-v31-production.log`.
- **Damit sind beide Paper-Matrizen und das Deployment bestanden.** Die sichtbare Live-Abnahme steht noch aus. Kostenbalance, direkte Arbeitsplatzwahl und echte Gebäude-Upgrades/Bibliothek II sind separate Folgeschritte. **#257 bleibt offen.**

## 2026-12-02 — 0.3.8-alpha.1, echte Schematics und Stufe-II-Gebäude (produktiv, Live-Abnahme #257 offen)

### Bestätigter Umfang

- Bus-Thema **#257**. Alexander liefert elf Sponge-v3-Exporte und gibt reale Bettzahlen, Farm II/Mine II als eigenständige Ausbaustufen sowie die vorgeschlagene Startbalance ausdrücklich frei.
- 0.3.8 integriert zehn Modelle: Rathaus, Wohnhaus I/II, Bauhütte, Farm I/II, Mine I/II, Lagerhaus und Bibliothek. `Schreinerhaus` ist nur der Dateiname des elften Modells und folgt als Holzfällerhaus separat in 0.3.9. Die Schmiede bleibt bis zum späteren Export ausdrücklich Legacy.

### Implementiert

- Reproduzierbarer Import mit Original-/Content-SHA256, exakten Maßen/Blockdaten und Metadaten für Eingang, reservierte Kiste, Job-Site und reale Bettpaare. Entities sind nicht vorhanden; alle Original-Inventarlisten sind leer und Blockentitydaten werden im ausgelieferten Import entfernt.
- **V14:** `blueprint_version` auf Gebäuden und Baustellen. Bestand bleibt `legacy-v1`; neue Sites und fertige Gebäude behalten ihre aktuelle Version durch Queue, Builder, Hammer, manuelle Hilfe, FAWE, Abschluss, Parzellen, Kisten, Job-Sites und Betten. Gespeicherte Sollkosten laufender Sites bleiben maßgeblich.
- Verbindliche Standard-Schematics ohne stillen Legacy-Fallback. Bekannte 0.3.7-Piloten werden nur mit passendem Datei-/Metadatenhash und Backups aktualisiert; unbekannte lokale Anpassungen werden nicht überschrieben.
- Offene Eingänge für Rathaus/Lagerhaus, echte Einzel-/Doppelkisten, eindeutige Queue-Auslassung der Baustellenkiste. Vier Rotationen inklusive Directional, Crafter, Holzachsen, Zäune/Glasscheiben, Mauern, Türen/Betten und geometrischem Drehpunkt.
- Manuelle Hilfe normalisiert technisch notwendige Verbindungs-/Mehrblockzustände nur innerhalb der Baustelle; falsche Materialien und Fremdblöcke bleiben unverändert.
- Allgemeiner Forschungskatalog für Wohnhaus II, Farm II und Mine II. Kosten und Start sind transaktional; Abschluss setzt das Feature des tatsächlichen Projekts. Farm/Mine II benötigen Bibliothek, Level 4 und passende Stufe I.
- Farm II: 32 Holz/16 Stein/4 Smaragde, 80 XP, 12 Weizen + 8 Nahrung je Arbeiter/Zyklus. Mine II: 32 Holz/48 Stein/8 Smaragde, 100 XP, 12 Stein + 1 Kohle + 50 % Smaragdchance. Zwei Arbeiterplätze und reale vier Betten je neuem Stufe-II-Modell.
- Die DB-Jobwerte bleiben unverändert kompatibel; die Ertragsstufe wird aus `worker.buildingId → Building.type` abgeleitet. Bestehende Stufe-I-Werte, Nahrung, Offline-/Lagerregeln und Berichte bleiben erhalten.

### Verifikation bisher

- Finaler Java-21-Clean-Build bestanden: **230 Tests, 0 Failures, 0 Errors, 0 Skips**; `git diff --check` grün. JAR-SHA256 `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`, Build/Dist hashgleich.
- Frischer Import mit allen ausgelieferten Ressourcen und der Testpalette bytegleich. V13→V14, atomare Forschung, Versionserhalt, reale Blockzustände, Rotationen und beide Produktionsstufen automatisiert geprüft.
- **Paper 26.3/Java 25 bestanden:** 10 Modelle × 4 Rotationen, 40/40 Vollblockvergleiche inklusive Luftvolumen; V13→V14, Bestand `legacy-v1`, keine ERROR-/BlockLords-/Verifierfehler. Details: `verifier/runs/2026-12-02-v30-paper263-server.log`.
- **26.3-Builder bestanden:** Bauhütte mit 257 echten `builderStep`-Blöcken, exakt 32 Holz/16 Stein/4 Smaragde ohne Rest, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1`; alle 258 Zielpositionen einschließlich reservierter Kiste korrekt. Details: `verifier/runs/2026-12-02-v30-paper263-builder.log`.
- **Paper 1.21.11/Java 21 bestanden:** 10 Modelle × 4 Rotationen, 40/40 Vollblockvergleiche inklusive Luftvolumen; V13→V14, Bestand `legacy-v1`, keine ERROR-/BlockLords-/Verifierfehler, nach Relight-Abwicklung TPS 20,0/12,3/12,3. Details: `verifier/runs/2026-12-02-v30-paper121-server.log`.
- **1.21.11-Builder bestanden:** Bauhütte mit 257 echten `builderStep`-Blöcken, exakt 32 Holz/16 Stein/4 Smaragde ohne Rest, 257 BUILDER-Audits, genau ein Abschluss, Version `alexander-2026-12-02-v1`; alle 258 Zielpositionen einschließlich reservierter Kiste korrekt. Details: `verifier/runs/2026-12-02-v30-paper121-builder.log`.
- Damit sind Build, beide Paper-Matrizen und beide Builder technisch bestanden.

### Release

- Code-Commit `7e5dcafaf1d141d50cde371e35dd565ecfe70349`; GitHub-CI `46971136696` auf exakt diesem Commit erfolgreich.
- Prerelease `v0.3.8-alpha.1` und Tag zeigen auf denselben Code-Commit. Öffentlicher Source-Tarball enthält das Dist-JAR; Build/Dist/Download SHA256 `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`.

### Produktivdeployment und Live-Abnahme

- Nach Alexanders Freigabe bei null online Spielern angekündigt, gespeichert und kontrolliert neu gestartet. Altes JAR, Original-Config, Blueprint-Bestand und konsistente V13-Datenbank vorab gesichert; Produktiv-JAR erneut hashgeprüft.
- Paper 26.3/Java 25 lädt **0.3.8-alpha.1**, V14 integral/Foreign-Key-frei, zehn Modelle als `alexander-2026-12-02-v1`, Schmiede ausdrücklich Legacy. Beide Dörfer ACTIVE, Chunks 40/41, TPS 20,2/20,2/20,2, keine neue BlockLords-Exception.
- Alle 32 Bestandsgebäude und zwei bereits offene COLLECTING-Baustellen bleiben `legacy-v1`; Kisten-/Bett-/Identitäts-/Dorf-Kerndaten erhalten, Auto=true #18 unverändert. Keine BUILDING-/Queue-/Builderaufträge. Sechs automatische Produktions-/Upkeep-Buchungen stimmen exakt mit Produktions- und Lagerdeltas überein; keine neuen Audits. Vier Bewohner mit regulären POI-/Status-/last_seen-Änderungen ausgewiesen.
- Produktiv-JAR hashgleich `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`, Config bytegleich. Vollständiger Nachweis: `verifier/runs/2026-12-02-v30-production.log`. **Die sichtbare Live-Abnahme durch Alexander in #257 steht noch aus; kein vorzeitiger Abschluss.**
- Erste Live-Befunde bleiben offen: Die automatische Zuweisung soll im Text #12 statt des tatsächlich zugewiesenen Olaf #24 nennen; zudem ist die Wegfindung über etwa 20–25 Blöcke unzuverlässig. Keine bestandene Abnahme daraus ableiten; die Befunde sind für einen Builder-Hotfix vorgemerkt.

## 2026-12-02 — 0.3.7-alpha.1, Bewohner-, Gebäude- und Menü-UX (produktiv, scoped abgenommen, #256 geschlossen)

### Bestätigter Umfang

- Alexander gibt die Runde mit **„Top, Coding Frei!“** frei. Bus-Thema **#256**.
- Produktion aus dem Hauptmenü in den Vorrat, neuer Hauptbereich Gebäude; Gebäude aus Bewohner entfernen, doppelte Arbeiteranzeige bereinigen und echte Bett-/Job-/Kapazitäts-Hover anzeigen.
- Bewohner→Arbeitsplatzgebäude, sichere Wanderbegrenzung und der zuvor notierte Schlafstatus als Hotfix innerhalb dieser regulären Runde.
- Kein Builderwechsel nach manuellem Stopp. Keine neue Migration, Abhängigkeit oder Schematic-Integration. Der Holzfäller wird als eigene Forst-/Wirtschaftsrunde nach 0.3.7 und **vor Militär** geführt, sobald die gelieferten Schematics geprüft sind; konkrete Ertragswerte und die erforderliche Worker-Migration werden dort geplant.

### Implementiert

- Hauptmenü ersetzt Produktion durch Gebäude. Vorrat enthält Produktion mit echtem Rücksprungziel; direkter `/bl production`-Fallback bleibt. Produktions-Ressourcendetails behalten denselben Rückweg.
- Seitenweise Gebäudeübersicht und Bewohnerliste. Gebäude werden aus Bewohner entfernt und jeder Bewohner nur einmal angezeigt. Bewohner-Hover enthalten Bett, arbeitslos oder Beruf/Gebäude sowie Builder-Auftrag/Status.
- Gebäude-Hover enthalten reale Arbeitsplatzbelegung/Namen und Schlafplätze. `ConstructionService.beds` leitet Fuß/Kopf aus den tatsächlichen `BlueprintCatalog`-Blockdaten und Rotationen ab. Nur korrekte physische FOOT-/HEAD-Hälften zählen als frei; beschädigte/ungeladene Betten werden ehrlich markiert, ohne Chunks zu laden.
- Bewohnerdetail öffnet den tatsächlich zugewiesenen Arbeitsplatz. Neue Rücksprungziele erhalten Bewohner→Gebäude→Bewohner und Gebäudeliste→Gebäude→Liste einschließlich Auto-Schalter-/Worker-Navigation.
- Builder erkennen `isSleeping` oder Pose SLEEPING vor Weg-/Materialprüfung. Status `SCHLAEFT` beziehungsweise „Schläft – arbeitet nach dem Aufwachen weiter“; Path-/Blocktimer werden zurückgesetzt, Zuweisung/Auto/Queue/Material bleiben erhalten. Aufwachen setzt automatisch fort, Auto=false bleibt PAUSIERT.
- ResidentService nutzt seinen bestehenden Scan für die Wanderbegrenzung. Nur registrierte lebende Villager; Distanz zum nächsten tatsächlichen Claim-Chunk, Soft-Rückweg und sichere auditierte Hard-Rückholung mit Cooldown. Rückziel Arbeitsplatz/Bett/Meeting-Point/Glocke, keine ungeladenen/anderen Welten, Fahrzeuge oder Schlafenden. Unregistrierte Entities bleiben unverändert.
- WorkerService liefert den vorhandenen Arbeitsplatz als Rückziel; Safe-Location-Suche überspringt ungeladene Chunks. Keine neue Scheduler-/Datenbanklast pro Tick.
- Config-Defaults für alte Dateien: enabled=true, Soft=32, Hard=96, Hard-Return=true, Cooldown=100 Ticks. Hard<=Soft wird verweigert. Produktiv-Config muss nicht umgeschrieben werden.

### Verifikation bisher

- Erster gezielter Lauf mit 54 relevanten Tests: 51 bestanden, drei neue Assertions schlugen fehl. MockBukkit setzt Pose SLEEPING nicht als `isSleeping`; die Produktionsprüfung berücksichtigt nun beide eindeutigen Schlafsignale. Die Bett-/Rückkehrtests laden ihre Mock-Chunks nun ausdrücklich. Ein fehlender vollqualifizierter Pose-Name wurde korrigiert.
- Erster vollständiger Build: 217 Tests, 0 Failures/Errors, aber **1 Skip** beim Schlaftest; deshalb kein bestandener Gesamtnachweis. Der verworfene Lauf bleibt außerhalb des finalen Buildprotokolls erhalten.
- Der Mock-Abbruch wurde zur Diagnose in einen AssertionError umgewandelt und zeigte `BlockMock.isPassable()` im Wake-Navigationstest. Die Schlafbedingung ist nun intern testbar; nach Aufwachen prüft der Test einen realen Folgeblock über denselben `builderStep` wie der NPC-Tick, ohne nicht implementierte Mock-Navigation.
- Der gezielte Schlaftest bestand anschließend mit **1 Test, 0 Failures, 0 Errors, 0 Skips**. Weitere Tests decken Config-Defaults/Validierung, reale Chunk-Distanz, FOOT-/HEAD-Betten, schlafende Villager in der Wanderlogik, Menü-/Bett-/Job-Hover und Navigation ab.
- Finaler Java-21-Clean-Build in 7m 13s mit **217 Tests, 0 Failures, 0 Errors, 0 Skips** bestanden; `git diff --check` grün. JAR-SHA256 `c62814424ae58ada0069d91e27571fd1324d56e42921d8ac1199b43f56545132`. Fat-JAR/Version/Permission, V13 ohne V14, `BuildingBed` und unveränderte Schematic-Ressourcen geprüft. Details: `verifier/runs/2026-12-02-v29-build.log` und `verifier/v29/check.sh`.
- Erster Paper-1.21.11-Versuch durch 300-Sekunden-Tool-Timeout im normalen Minecraft-Registry-Start verworfen; kein BlockLords-Fehler im Log/Thread-Dump. Wiederholung mit ausreichendem Timeout bestanden: `PASTE-9c783b1d`, 99 Blöcke/125 Positionen in 5434 ms, TPS 17,9/17,9/17,9, komplette Rezept-/Event-/Blockdatenmatrix und sauberer Shutdown; V13 integral/Foreign-Key-frei.
- GitHub-CI `46888628384` auf Code-Commit `5888b574d79491063a88f8528fe68c1ac35980d7` erfolgreich.
- Paper 26.3/Java 25 bestanden: `PASTE-255d26fc`, 99 Blöcke/125 Positionen in 1601 ms, TPS 18,3/18,3/18,3, komplette Matrix und sauberer Shutdown; V13 integral/Foreign-Key-frei.

### Release

- Prerelease `v0.3.7-alpha.1` und Tag zeigen auf Code-Commit `5888b574d79491063a88f8528fe68c1ac35980d7`; CI `46888628384` grün.
- Öffentlicher Download ist mit Build/Dist hashgleich: `c62814424ae58ada0069d91e27571fd1324d56e42921d8ac1199b43f56545132`.

### Produktivdeployment

- Neustart nach 60 Sekunden Ankündigung bei einem online Spieler und `save-all`. Frischer V13-Snapshot integer/Foreign-Key-frei, keine offenen BUILDING-/Queue-/Builderaufträge, Auto=true #18 erhalten. 0.3.6-JAR und Original-Config gesichert.
- 0.3.6-alpha.1 als `BlockLords-0.3.6-alpha.1.jar.bak-20261202-v0371` erhalten; gestufter Wechsel ohne Restdatei. Build/Dist/Download/Remote-Upload/Produktiv SHA256 `c62814424ae58ada0069d91e27571fd1324d56e42921d8ac1199b43f56545132`.
- Paper 26.3/Java 25 lädt 0.3.7-alpha.1, beide Dörfer ACTIVE, TPS 20,2/20,2/20,2 per echtem RCON. Beide Piloten aktiv; keine neue Migration, kein `Unsupported key`, kein Legacy-Fallback und keine BlockLords-Exception.
- Post-Snapshot V13 integral/Foreign-Key-frei, Config bytegleich, alte Fach-/Auditdaten zeilenidentisch. Keine neuen Produktions-/Upkeep-Buchungen, keine neuen Audits und keine Bewohneränderungen. Auto=true #18 unverändert.
### Live-Abnahme

- Alexander bestätigt **1/2/3** („bis hierhin alles sauber“), **4** („4 ist so auf jeden fall nice“) und den stabilen Regressionsbau **6**. Versammlung mit 9 Bewohnern ohne Platzfehler.
- **5 nur eingeschränkt live geprüft:** kein RESIDENT_WANDER_RETURN und keine vollständige manuelle Soft-/Hard-Grenzabnahme. Automatisierte Tests bleiben der Nachweis; keine vollständige Live-Bestätigung behauptet.
- #36 wurde automatisch an Arbeiter #12 vergeben und als WOHNHAUS #32 abgeschlossen: **102 BUILDER-Blöcke**, exakt **32 Holz/16 Stein**, keine Rückgaben, kein FAWE und genau ein Abschluss.
- Abschluss-Snapshot V13 integral/Foreign-Key-frei, keine offenen BUILDING-/Queue-/Builderaufträge; Auto=true #18 erhalten, Silberbrück Level 7, Nebelbrück Level 2, Chunks 40/41. 0.3.7 aktiv, TPS 20,0, keine neue BlockLords-Exception.
- **#256 scoped abgenommen und geschlossen.** Abnahmeakte: `verifier/runs/2026-12-02-v29-acceptance.log`; #254/#253/#252/#251/#246 bleiben geschlossen.
- Nächste separate Runde: alle gelieferten Schematics kontrolliert integrieren; Bauhütte mit Werker/Kiste/Tür validieren, Holzfällerhaus anschließend mit neuem Beruf/Produktion/V14 vor Militär.
