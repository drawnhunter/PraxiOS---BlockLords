# BlockLords — Übergabeprotokoll an Kimi Code

**Datum:** 01.12.2026
**Von:** BLWB / Kimi, fortgeschrieben von Brix
**Für:** Kimi Code (Brix), Alexander
**Repo:** https://github.com/drawnhunter/PraxiOS---BlockLords
**Aktueller Produktstand:** **0.3.4-alpha.3**
**Release-Commit:** `1ae8eccd955cb65df2082932117a2663b86768fe`
**JAR-SHA256:** `a666964667dd49378bd14d6f13f6103bd289330a98cd074ec92222c773aa18ba`
**Direkter Download:** https://raw.githubusercontent.com/drawnhunter/PraxiOS---BlockLords/1ae8eccd955cb65df2082932117a2663b86768fe/dist/BlockLords-0.3.4-alpha.3.jar
**Abnahme:** alpha.3 ergänzt die eindeutige Nahbereichs-Auflösung bis 8 Blöcke bei fehlendem/fremdem Klickziel, mit direktem Plan-/Hologramm-Vorrang, Gleichstandsablehnung und Baustellen-ID in der Actionbar. **202 Tests**, beide Paper-Generationen und CI `46753564758` sind grün; Release und produktiver V13-Snapshotvergleich bestanden. Beide BUILDING-Baustellen und 204 Queue-Zeilen bleiben erhalten; Auto-Schalter #18/Config erhalten, keine neuen Produktionsbuchungen. Fünf Bewohner mit POI-/Status-/last_seen-Änderungen sind ausgewiesen, Identitäten/Betten/Todesflags bleiben erhalten. Die erneute Java-Abnahme in **#252** steht noch aus. **#251/#246/#240/#244/#245/#235/#238/#239 bleiben geschlossen.** Neue Schematics, Webkarte und Bedrock bleiben zurückgestellt. Nachweise stehen in `verifier/v26/acceptance.md`, `verifier/runs/2026-12-01-v26-production.log` und den Paper-Protokollen.

## 1. Zweck und Prioritäten

BlockLords ist ein kooperatives Dorf-Aufbau-, Claim-, Wirtschafts-, Diplomatie- und Wettkampfplugin für den PraxiOS-Familien-SMP. Das Ziel ist kein generisches Claim-Plugin, sondern ein nachvollziehbares Dorfleben: Spieler gründen Dörfer, bauen gemeinsam, registrieren Bewohner, weisen Berufe zu und entwickeln später freiwillige Wettkämpfe und Diplomatie. Die wichtigste aktuelle Arbeitsregel lautet: **Bestehende Live-Fehler zuerst, neue Systeme erst nach stabiler Abnahme.** Alexander entscheidet über Spielregeln, Prioritäten und Go/No-Go. Brix entwickelt, testet, veröffentlicht, deployed und wertet die Konsole aus; Alexander übernimmt die spielerische Abnahme. Axon ist für diese Arbeit nicht mehr erforderlich.

Die Fassung 0.2.8-alpha.1 mit Missionen und V7 ist von Alexander abgenommen und #233 ist geschlossen. Der Hotfix 0.2.8-alpha.2 ergänzte Aktiv-Glint und normale Lagerbedienung; #234 ist geschlossen. Die Runde 0.2.9-alpha.1 ergänzte Einwanderung und Produktionsbilanz mit V8. Der Hotfix 0.2.9-alpha.2 machte Ankunft und Entscheidungen samt Folgezustand atomar; alpha.3 machte den Retry auch von der Vermessung unabhängig. Die 0.2.9-alpha.4 zeigt die Arbeitszyklus-Erklärung als echtes Java-Item und bietet pro Ressource ein Detailmenü mit Bedeutung, Herkunft und Einflussmöglichkeiten. Alexander hat diese Java-Umsetzung bestätigt; **#235 ist geschlossen**. Die 0.2.10-alpha.1 ergänzte persistente Einladungen, Mitgliederliste, Rollen, Widerruf, Austritt und Entfernung mit V9; der Java-Kernablauf wurde mit Alexander und ChinyBoi bestätigt und **#238 geschlossen**. Nicht separat live ausgeführte Ablehnung, Widerruf, Landherr-Entfernung und Offline-Hinweis bleiben automatisiert geprüft. Die zuvor bestätigte 0.2.10-alpha.2 ergänzte differenzierte Bürger-/Gefolgsmann-Baurechte, Golemheilung, Zielspielernachricht, Bürger-Aliase und das persistente Chat-Dorf mit V10; **#239 ist geschlossen**. Die zuvor produktive 0.3.0-alpha.1 enthielt V11, 49 Start-Chunks, manuelle Expansion und persönliche Chunk-Parzellen. Die zuvor produktive 0.3.0-alpha.2 ergänzte lokale rote Chunk-Außengrenzen, `/bl border` und weißen Chat-Fallback. Die zuvor produktive 0.3.0-alpha.3 enthält die standardmäßig ausgeschaltete Vollwand über die gesamte Welthöhe, höhere horizontale Dichte, dynamischen Grenzbutton unter **Dorf Infos** und **Dorf vermessen** nur noch dort; `/bl map` und das Kistenraster sind entfernt. Sie ist technisch verifiziert, produktiv deployed und von Alexander mit **„Läuft alles, Stark!“** bestätigt; **#240 ist geschlossen**. Parzellen und Schutz bleiben unverändert; eine Web-/Regionskarte wird später separat entwickelt. Bedrock ist mittelfristig zurückgestellt. Keine noch nicht implementierte Funktion darf als vorhanden angenommen werden. Die verbindliche Spielvision bleibt `KONZEPT.md` v0.7; der tatsächliche Änderungs- und Testverlauf steht in `DEVLOG.md`.

## 2. Verbindliche Designentscheidungen

| Thema | Bestätigte Regel |
|---|---|
| **Einstieg** | Erste Dorfgründung nach kurzer, überspringbarer Gründungsquest kostenlos; Gründungspaket für den Start |
| **Folgedörfer** | Fortschrittsbedingungen und Smaragdkosten; in der aktuellen Phase weiterhin deaktiviert |
| **Chunk-Claims** | 49 Start-Chunks; nur Landherr, manuell und orthogonal verbunden; Level-Limits und Smaragdkosten atomar; kein unsicheres Unclaimen |
| **Persönliche Parzellen** | Zugewiesene Claim-Chunks; Privatrechte, sieben Tage Abholzugriff ohne Bauen, Rejoin und bestätigte Freigabe ohne Datenlöschung |
| **Gebäudekosten** | Echte Materialien plus moderate Smaragdkosten |
| **Baustellen** | Physische Baustellenkiste mit realem Inventar, Beiträgen, Status und Restmaterial |
| **Bewohner** | POI-basiertes Register, Namen plus `#Nummer`, dorffweite Arbeiterzuweisung |
| **Wettkämpfe** | Freiwillig, persönliches Opt-in, reguläre Konflikte ohne Gebäude-/Kisten-/Parzellenverlust |
| **Herrschaftskampf** | Extremer Spezialmodus um ein ganzes Dorf; beide Landherren plus alle Bürger/Gefolgsleute beider Dörfer müssen zustimmen |
| **Inventar** | Hotbar-Menüs nur mit persistierter Inventar-Session und idempotenter Wiederherstellung |
| **Zerfall** | Standardmäßig Ruhezustand ohne Schutzverlust; `decay.enabled: false` schaltet ihn vollständig ab |
| **Crossplay** | Java-GUI, Bedrock-Formulare und Befehle als Fallback; keine Pflicht-Clientmods |
| **Konfiguration** | Zahlen, Timer, Kosten und Limits konfigurierbar; Schutz- und Zustimmungsinvarianten bleiben fest |

Die Herrschaftskampfregel ist bewusst nicht implementiert und darf nicht versehentlich aus einem regulären Krieg entstehen. Ebenso sind destruktive Kriege, automatische Bautenlöschung, Steuer-/Schuldenwirtschaft und beliebig konfigurierbare Rechte-Matrix-Zellen aus dem Startumfang ausgeschlossen.

## 3. Veröffentlichungshistorie

| Version | Hauptinhalt | Commit |
|---|---|---|
| **0.1.0-alpha.1** | Phase 1: Gründung, Claims, Schutz, Altbestand, Audit, SQLite, Crossplay-Basis | `027b7d9cad03b3419568334f518d4b63a4d7ee95` |
| **0.2.0-alpha.1** | Blaupausen, FAWE-Bau, Baustellen, Lager, Arbeiter, Produktion, Level, Forschung | `bb35bb63995046ff34a1c9fefaaae16c4f15f07c` |
| **0.2.1-alpha.1** | Preview-Fix, Aktionslogs, Audit-Probe, echte JVM-Anzeige, Quest-/Onboarding-Hinweise | `b6d5d6734a0d7e2060f47f9e737241a6746173b0` |
| **0.2.2-alpha.1** | Baustellenkiste, POI-Bewohnerregister, Versammlung, Dorfmenü-Kompass, Admin-Teleport | `659fd6dad0da646f3e4e40852051e711e708baa6` |
| **0.2.3-alpha.1** | Verankerte Preview, Hotbar-Werkzeugmodus, persistierte Inventar-Session, Event-Sperren | `e9d4aaae02d65140a319e8b143fdf86de926569d` |
| **0.2.4-alpha.1** | Build-Flow, Pagination, Distanz 2, Directionals, Bewohnerdetails, Golem-/Gras-Fix | `c171ac6772a2525376cd5c524c64a0faf187ac87` |
| **0.2.5-alpha.1** | Echte Job-Sites, Schmiedetisch, Bett-Y-Fix, kurze Schritt-Hinweise, Zahlenprüfung | `b0d910c27351a57b94b7ce429247f9b030cfda16` |
| **0.2.6-alpha.1** | Hotbar-Root-Menü, Zurück/Verlassen, gesperrte Bauplaninfos, Namen/#Nummern, Tür-/Bett-Reparatur | `4c2e7879ca48c9193d799e33cb6819228b3dc045` |
| **0.2.7-alpha.1** | Live-Feedback: Bewohneridentitäten, Verlustverwaltung, Kistenposition, Menüzugang | `6dfb654` |
| **0.2.7-alpha.2** | Thread-sicherer Materialtransfer, Eingangskiste, Menü- und Bewohneraktionen | `6a72afa` |
| **0.2.7-alpha.3** | Kistenschutz, Innenpositionen, Arbeiterlimit und Dorfinfos | `6a063e0` |
| **0.2.7-alpha.4** | Direkte Lagerbedienung, korrekte Lagermeldungen, Bettscan und Arbeiterdetail | `7c6a006` |
| **0.2.7-alpha.5** | Lagerkapazität pro Ressource, live abgenommen | `dd38b4a` |
| **0.2.8-alpha.1** | Persönliche und gemeinsame Missionen, Erst-XP, Pinnen und V7 | `c686d31` |
| **0.2.8-alpha.2** | Aktiv-Glint für Missionen und normale Inventarbedienung im Lager | `709a4d4` |
| **0.2.9-alpha.1** | Einwanderung und Produktionsbilanz mit V8 | `12902d0` |
| **0.2.9-alpha.2** | Atomare Wanderer-Lebenszyklen und verständliche Produktionswerte | `ca1ba60` |
| **0.2.9-alpha.3** | Scan-sicherer Retry und Netto-Bilanz | `b6fc940` |
| **0.2.9-alpha.4** | Zyklus-Buch und Ressourcen-Detailmenüs, von Alexander bestätigt | `fd0b2f8` |
| **0.2.10-alpha.1** | Einladungen, Mitglieder, Rollen, Widerruf, Austritt und Entfernung mit V9 | `cbae666` |
| **0.2.10-alpha.2** | Bürgerrechte, Golemheilung, Mitglieder-UX und festes Chat-Dorf mit V10 | `0b7e262` |
| **0.3.0-alpha.1** | 49 Start-Chunks, Alt-Migration, manuelle Expansion und persönliche Parzellen mit V11 | `943e929` |
| **0.3.0-alpha.2** | Rote Chunk-Außengrenzen, `/bl border` und weißer Chat-Fallback | `2fecc3d` |
| **0.3.0-alpha.3** | Opt-in-Vollwand, höhere Dichte, Dorfinfo-Grenzbutton und Entfernung der Kistenkarte | `585e6d8` |
| **0.3.1-alpha.1** | Schematic-Pilot für Rathaus und Wohnhaus; initial veröffentlicht, aber 26.3-NBT-Fehler | `fc5c7e9` |
| **0.3.1-alpha.2** | Paper-26.3-Hotfix, gesicherte Wohnhaus-Migration und korrekte Versionsersetzung | `03b7679` |
| **0.3.1-alpha.3** | Zentrierte Preview-Rotation, gebündelte Geisterblöcke und tiefere Tab-Vervollständigung | `687f388` |
| **0.3.2-alpha.1** | Aktive Baustelle, manuelle Hilfe, Bauhammer und V12 | `f8a2fa9` |
| **0.3.2-alpha.2** | Geführter Baustart ohne Sofortbau und ausdrücklicher Autobau | `1e41519` |
| **0.3.3-alpha.1** | Bauhütte mit Werker, Arbeiter-Kistenmenüs und zeitlich begrenzter Builder-NPC | `9b6213c` |

Release-JARs werden direkt unter `dist/` versioniert. Für den aktuellen Produktivstand ist `dist/BlockLords-0.3.3-alpha.1.jar` maßgeblich; der öffentliche Repo-Download wurde mit dem geprüften Build und dem Produktiv-JAR per SHA256 abgeglichen.

## 4. Aktuelle Architektur

### 4.1 Paketkarte

- `BlockLords.java`: Plugin-Lebenszyklus, Start, Migration, Verkabelung, Backup, Reload, Diagnose.
- `config/BlockLordsConfig.java`: vollständige Validierung der `config.yml`.
- `database/Database.java`: kontrollierte SQLite-Verbindung, Transaktionen, WAL, Backups.
- `database/MigrationRunner.java`: explizit versionierte Migrationen V1–V12.
- `model/`: Dorf, ClaimRegion, ChunkKey, ClaimedChunk, PersonalPlot, Rollen, Einladungen, Chat-Auswahl, Altparzellen, Baupläne, Baustellen, Bewohner, Ressourcen, Missionen und Snapshots.
- `repository/`: SQLite-Zugriffe und Transaktionen; keine versteckte zweite Wahrheit für Kistenmaterial.
- `service/`: Gründung, Chunk-Claims, lokale Partikelgrenzen, persönliche Parzellen, Schutz, Bau, FAWE, Produktion, Forschung, Bewohner, Missionen, Mitglieder, Chat-Auswahl, Hotbar-Session, Audit und Logging. `ActiveConstructionService` verarbeitet die V12-Blockwarteschlange; `ConstructionGuideService` steuert Hologramme und `ConstructionMaterialService` den idempotenten Kistenabgleich.
- `ui/`: Chest-GUI, Aktionsmenüs, Chunk-Karte, Parzellenverwaltung, Floodgate-Formulare und Menü-Listener.
- `listener/`: Glocke, Schutz, Kiste, Hotbar, Bewohner-Lebenszyklus, Chat-Prefix und Besitzer-Tracking.

### 4.2 Threading- und Persistenzregeln

Welt-, Block-, Inventory- und Entity-Zugriffe erfolgen im passenden Spielkontext. Datenbanken, Dateien, Berechnungen und FAWE-Queues laufen auf getrennten Executors. `TaskRunner` besitzt einen DB-Executor und einen Scan-/FAWE-Executor. Schutzentscheidungen verwenden einen Main-Thread-Cache und nicht bei jedem Event eine Datenbankabfrage. FAWE-Aktionen besitzen Aktions-ID, Chunk-Prüfung, Queue-/Flush-Logs, Timeout und genau einen Ergebnis-Callback. Der Timeout darf nach `SUCCESS` nicht mehr als `LATE_FAILURE_IGNORED` erscheinen.

SQLite verwendet WAL, `foreign_keys=ON`, `busy_timeout=5000` und kontrollierte Transaktionen. Das Fat-JAR enthält den JDBC-Treiber, Linux-Natives einschließlich `aarch64` und Android-Natives für die alte Termux-Umgebung. Backups liegen unter `plugins/BlockLords/backups/`; `/bl admin backup` erzeugt ein Backup mit `VACUUM INTO`. `DECAY` verändert niemals den Schutz, sondern nur Status und zukünftige Produktionsregeln. Missionsfortschritt und Erst-XP werden mit eindeutigen Ereignissen und Sperr-Einträgen in denselben SQLite-Transaktionen wie die jeweilige Ressourcenbewegung gebucht; keine Bukkit-Zugriffe im DB-Executor.

### 4.3 Datenbankmigrationen

| Version | Inhalt |
|---|---|
| **V1** | Dörfer, Mitglieder, Gründungsquests, Altparzellen, Blockbesitz, Features, Audit |
| **V2** | Gebäude, Baustellen, Materialbeiträge, Lager, Arbeiter, Produktion, Forschung |
| **V3** | Bewohnerregister mit POI-Links und Status |
| **V4** | Hotbar-/Platzierungs-Sessions mit serialisiertem Inventar |
| **V5** | Persistente Bewohnernamen und fortlaufende Nummern |
| **V6** | Verlorene Bewohner und persistente Baustellenkistenpositionen |
| **V7** | Missionsangebote, Fortschrittsereignisse, eindeutige Verknüpfungen und Erst-XP-Zuordnungen |
| **V8** | Einwanderungszustände und Kandidaten sowie strukturierte Produktionsberichte mit geplanten und akzeptierten Erträgen |
| **V9** | Persistente Dorfeinladungen mit Opt-in, Rollen, Status und Entscheidungszeitpunkten; keine automatische Mitgliedschaft |
| **V10** | Persistente, bewusst gewählte Chat-Dörfer; keine automatische Änderung durch Ortswechsel |
| **V11** | Global eindeutige Village-Chunks und persönliche Chunk-Parzellen mit Zustand und Abholfrist |
| **V12** | Aktive Baublöcke mit Zustand, Quelle, Akteur und einmaligem Beitragsvermerk sowie Startaufnahme der Baustellenkiste |

Bei neuen Migrationen niemals bereits veröffentlichte SQL-Versionen nachträglich verändern. Neue Regeln kommen in V13 usw. Die bisherigen Dateien bleiben reproduzierbar. Besondere Schutzregeln, Claims, Zustimmungen und Audit brauchen Transaktionen und Tests, keine nachträglichen Datenbank-Hacks.

## 5. Aktuelle Spielmechaniken

### 5.1 Gründung und Schutz

Die Gründungsquest verlangt Bett, Nahrungsquelle und Arbeitsblock und gibt genau einmal das Starterpaket aus. Die erste Gründung ist kostenlos, Folgedörfer sind derzeit gesperrt. Neue Dörfer erhalten in 0.3.0-alpha.1 atomar 49 quadratische Chunks (7×7) um den Glocken-Chunk bei voller Höhe. Der Altbestand wird ohne Verkleinerung aus allen vom bisherigen Zylinder berührten Chunks migriert. `/bl claim` und `/bl map` erlauben nur dem Landherr manuelle, orthogonal angeschlossene Erweiterungen nach Bestätigung; Level-Limits und steigende Smaragdkosten werden atomar mit dem neuen Chunk gebucht. Ein unsicheres Unclaimen und automatische Block-/Gebäude-Claims gibt es nicht.

Persönliche Parzellen sind zugewiesene, bereits geclaimte Chunks. `/bl plot` und das Dorfmenü verwalten Zuweisung und Freigabe; Glocke, Altbesitz, fremder Blockbesitz sowie Gebäude-/Baustellen-Footprints bleiben ausgenommen. Nur der Besitzer mit passender Mitgliedschaft erhält Privatrechte. Nach Mitgliedschaftsende gelten sieben Tage Abholzugriff ohne Baurecht; Rejoin reaktiviert. Die bestätigte Freigabe erfolgt erst nach Fristablauf und löscht weder Inhalte noch Besitzdaten. Altbesitz wird nicht rückwirkend erraten: Admins registrieren Altparzellen; neue Blockplatzierungen werden danach ereignisbasiert zugeordnet. Schutz umfasst Blöcke, Container, Entities, Explosionen, Feuer, Kolben, Flüssigkeiten, Hoppers, Eimer und Mob-Griefing. Private Zonengrenzen gelten auch für FAWE, Kolben, Flüssigkeiten und Hopper. Der Kampfschutz gilt gezielt für Villager und dekorative Objekte, nicht pauschal für Zombies oder Golems.

`/bl admin tp <Dorf-ID>` sucht in der Nähe der Glocke einen sicheren Stand mit festem Boden, passierbaren Fuß-/Kopfblöcken und scheitert verständlich, wenn keiner gefunden wird. `/bl admin auditselftest` schreibt und liest eine eindeutige Probe; `/bl admin itemtest` prüft ItemStack-NBT auf dem laufenden Server.

### 5.2 Baustellenkiste und Baupläne

Nach Preview-Confirm entsteht eine echte Kiste im hinteren Innenraum des Bauplans `(2, 1, 3)`, außerhalb von Türweg, Betten und Arbeitsblöcken. Sie kann nicht versehentlich abgebaut, explodiert, verbrannt oder per Kolben verschoben werden; der bewusste Abbruch erfolgt über `/bl build cancel <ID>` oder das Baustellenmenü. Rechtsklick öffnet das Auftragsmenü, Sneak + Rechtsklick während der Sammlung das reale Inventar. Inventar- und Rathausvorratstransfers landen als echte Items in der Kiste; der reale Bestand wird ausschließlich im Hauptthread gelesen. `reconcileFromChest` leitet den Sammelstatus aus diesen erfassten Zahlen ab. FAWE überspringt die gespeicherte Kistenposition.

In 0.3.2-alpha.2 erzeugt `/bl build start` bei vollständigem Material aus V12 eine aktive Blockwarteschlange und die tatsächliche Startaufnahme der Kiste, zeigt aber ausschließlich die geführte Baulage ohne automatischen FAWE-Batch oder Materialverbrauch. `/bl build auto` startet ausdrücklich Fundament, Wände und Dach in FAWE-Batches. Direkte Kistenzugriffe und neue Beiträge sind während `BUILDING` gesperrt; `geliefert/benötigt` und `verbaut/gesamt` werden getrennt angezeigt. Die aktive Lage erscheint als nicht kollidierende `BlockDisplay`-Hologramme. Manuelle Platzierungen nutzen eigene Items aus dem eigenen Inventar und belasten die Kiste nicht zusätzlich. In 0.3.4 wird ausschließlich die Werker-Orientation sowie Tür-Ausrichtung/-Seite auf den Bauplan normalisiert; eine reale Tür bucht beide Hälften gemeinsam. `/bl build hammer` öffnet das Rezept aus 3 Bruchstein und 2 Stöcken statt ein Gratisitem zu geben. Der craftbare universelle Stock-Hammer mit `construction_hammer=*` folgt der aktuell ausgewählten aktiven Baustelle; alte numerisch gebundene Lohenruten bleiben kompatibel. Nur markierte Hämmer werden als fremde Crafting-Zutat/Brennstoff blockiert.

`baseline - floor(required * autoBuilt / totalBlocks)` bestimmt den Sollbestand, der idempotent mit der echten Kiste abgeglichen wird. Vollautomatischer Bau verbraucht weiterhin exakt die bisherigen abstrakten Gesamtkosten. `/bl build pause` verhindert neue automatische Batches an Batch-Grenzen, erlaubt aber manuelle Hilfe und Hammer; `/bl build start` zeigt nur die Anleitung, `/bl build auto` setzt den Autobau fort. Abbruch erfolgt nur an Batch-Grenzen, gibt Restmaterial zurück und lässt bereits reale Baublöcke stehen. Nach Abschluss bleibt die Kiste als Informations- und Restmaterialpunkt erhalten; ihre Koordinaten werden auch in das Gebäude übernommen. Neustart stellt Queue und Kostenbasis aus SQLite wieder her.

Der Dorfvorrat nutzt echte Items und klare Fehlermeldungen: voller Vorrat und leere Entnahme sind kein Erfolg `0`, sondern werden mit Lösung und vollständiger Erstattung gemeldet. Die Kapazität gilt pro Ressource, nicht mehr als Gesamtlimit über alle Ressourcen; eine volle Ressource blockiert andere nicht. Ressourcen: Linksklick 64 einlagern, Rechtsklick 64 entnehmen. Eigene Items: Linksklick Stack, Rechtsklick einzeln. Bestand und Aktionen stehen im Itemtext; die Ansicht wird nach der Transaktion aktualisiert und erklärt das Limit pro Ressource. Dorfinfos starten bei fehlender/alter Vermessung einen Bettscan und zeigen danach die echte Zahl. Arbeiter-Items öffnen das Bewohnerdetail statt sofort die Zuweisung zu lösen; „Schließen“ an der Baustellenkiste schließt nur das Fenster.

Die Startbaupläne umfassen Rathaus, Wohnhaus, Farm, Mine, Lagerhaus, Bibliothek, Schmiede und Wohnhaus II. Die Mine besitzt eine echte Schmiedetafel. Das Bauernhaus besitzt ein Bett und ein Feld außerhalb der Hütte. Türen besitzen genau eine `half=bottom` und eine `half=top`, Betten genau einen `part=foot` und einen `part=head`. Directional Blockdaten rotieren mit. Diese Regeln wurden nicht nur kompiliert, sondern per echtem Server-`execute if block` nachgewiesen.

### 5.3 Bewohner und Arbeit

Das Register nutzt `MEETING_POINT` und `HOME`: Dorfglocke = bestätigt, Bett im Claim = unbestätigt, andere = Wanderer. Die Versammlung per Sneak + Rechtsklick auf die Dorfglocke oder Arbeiter-Menü setzt den Vanilla-Meeting-Point, teleportiert geladene lebende Villager auf sichere Plätze neben die Glocke und meldet versammelte, neue, bettlose und nicht platzierbare Bewohner. Einzelteleport und Entfernen aus dem Register sind verfügbar; letzteres löscht POI-/Arbeitsdaten, aber tötet keinen Villager. Die Zuweisung zu Farm/Mine nutzt das dorffweite Register ohne altes 12-Block-Limit. Bauer erhält Komposter, Minenarbeiter Schmiedetisch und beide werden mit `MemoryKey.JOB_SITE` verknüpft. Pro Gebäude sind standardmäßig zwei Arbeitsplätze frei (`workers.per-building`); die Anzeige zeigt Belegung und freie Plätze `x/2`. Namen werden aus `ResidentNames` zufällig gewählt und als `Name #Nummer` angezeigt und persistiert. Nummern werden bereits bei der Vergabe reserviert, damit auch Batch-Scans keine Duplikate erzeugen; `#0`, fehlende Namen und alte Duplikate werden beim Laden repariert. Verstorbene Bewohner erscheinen getrennt als Verlorene, verlieren ihre Arbeitszuweisung und können gemeinsam aus dem Register entfernt werden.

### 5.4 Hotbar-Menü und Edit-Modus

Die Glockenaktion „Bauen & Baustellen“ öffnet ein Hotbar-Root-Menü: Bauen, Baustellen, Bewohner, Vorschau und Zurück/Verlassen. „Bauen“ zeigt Baupläne in der Hotbar, acht pro Seite mit Weiter-Pfeil. Zurück und Verlassen liegen in der Hotbar; die Zweithand enthält kein Verlassen-Werkzeug. Gesperrte Baupläne bleiben sichtbar und nennen die Freischaltbedingung. Nach Auswahl entsteht die Preview zwei Blöcke vor dem Spieler und wechselt direkt in den Edit-Modus mit X/Z ±, Rotation, Höhe und Bestätigen/Abbrechen.

Die Inventar-Session speichert Inventar, Rüstung, Offhand/Extras und Slot in SQLite. PDC-Werkzeuge und Event-Sperren verhindern Drops, Klicks, Drags, Offhand-Swaps und fremde Container. Wiederherstellung erfolgt durch Ersetzen statt Addieren und ist idempotent nach Bestätigen, Abbrechen, Logout, Tod, Weltwechsel, Reload und Serverstopp. Logout während Snapshot-Speicherung schließt die Session, ohne offline Werkzeuge zu installieren. Alle Platzierungsaktionen bleiben über Menü/Formular erreichbar.

## 6. Research-Wissen und Quellen

### 6.1 Pflichtdokumente

| Datei | Inhalt |
|---|---|
| `KONZEPT.md` | Verbindliche Spielvision und bestätigte Entscheidungen, v0.7 |
| `DEVLOG.md` | Vollständiger Änderungs- und Verifizierungsverlauf |
| `docs/BAU_REVAMP_RESEARCH.md` | Ghost-Preview, Baustellenkiste, Schematics, Fortschritt, NPC-Bau, Diagnose |
| `docs/UPDATE_RESEARCH_HOTBAR_SCHEMATICS_NPC.md` | Hotbar-Sicherheit, Schematic-Quellen, Mobian, NPC-/Quest-Roadmap |
| `docs/VILLAGER_MECHANICS_RESEARCH.md` | Vanilla-POIs, Golems, Baustellen-UX, Produktionszahlen und P3-Texte |
| `docs/images/BlockLords_Baustellen_Flow.png` | Zielbild der Baustellen-Warteschlange |
| `docs/images/BlockLords_NPC_Roadmap.png` | Funktion zuerst, Dialoge, optionale Optik, Rigs später |
| `verifier/` | Abnahmekriterien, Checkskript und Laufprotokolle |

### 6.2 Zentrale Research-Schlussfolgerungen

- **Preview:** Paper-`sendBlockChange`/`sendMultiBlockChange` fälschen Clientblöcke, ohne die Welt zu ändern. Preview-Sessions brauchen eigene Positionen, Sichtbarkeitsgrenzen und explizites Zurücksetzen. WorldEditCUI ist ein optionales Clientmod-Protokoll und keine Pflichtlösung für Crossplay.
- **Schematics:** Sponge `.schem` v3 unterstützt Blockstates, Block-Entities, Entities und Offset. FAWE/WorldEdit rotiert über den ClipboardHolder vor dem Paste. Jeder Bauplan braucht Anker, Rotationszentrum, Eingang, Kistenposition, Job-Sites und Kosten.
- **Baustellen:** MineColonies trennt gelieferte von tatsächlich verwendeten Ressourcen. Genau diese Trennung ist auch für BlockLords verbindlich: `geliefert/gesamt` und `verbaut/gesamt` dürfen nicht verwechselt werden.
- **NPC-Wirtschaft:** TekTopia und Millénaire zeigen den Wert sichtbarer Produktionsabhängigkeiten, aber auch die Risiken von Pathfinding und harten Verkettungen. Unsere Zuweisung ist robust; Laufwege sind Ambiente, keine unsichtbare Produktionsbedingung.
- **Hotbar:** Inventar-Session, PDC-Werkzeuge, Sperren und Wiederherstellung nach jedem Abbruchweg. Keine Item-Adds bei der Wiederherstellung, damit keine Duplikate entstehen.
- **Mobian:** Normales Linux/ARM64; Java 21 bis 1.21.11, Java 25 ab Paper 26.1. Unsere Linux-aarch64-Natives reichen; keine DB-Konvertierung nötig.
- **NPCs:** Texturen und Skins sind möglich; neue Modelle benötigen auf Java meist Mods. Geyser-Rigs brauchen eigene Pakete und Java-Simulation und sind ein separates Crossplay-Projekt. Dialoge und Quests sind davon unabhängig.
- **UX:** Ein sichtbarer nächster Schritt und Detailinformationen auf Abruf statt langer Fronttour. Muster: Aktion → kurze Bestätigung → nächster Schritt.

### 6.3 Zahlen, die bereits geprüft wurden

Der aktuelle Produktionszyklus beträgt 300 Sekunden, also 12 Zyklen/Stunde. Pro Minenarbeiter werden im Erwartungswert 3 Smaragde/Stunde erzeugt. Für 64 Smaragde als zweiter Claim ergeben sich ungefähr 21,3 Stunden bei einem Minenarbeiter, 10,7 bei zwei, 5,3 bei vier und 2,7 bei acht. Ein einzelner Bauer füllt die Startkapazität von 1.728 Einheiten rechnerisch erst nach 14,4 Stunden; der Offline-Deckel von vier Stunden mit 50 % begrenzt zusätzlich passive Anhäufung. Diese Werte sind Startwerte und keine endgültige Balance. Kimi Code soll mit tatsächlichen Live-Daten arbeiten und sie nicht ohne Testgrund verschärfen.

## 7. Offene Grenzen und bekannte Risiken

- Der Java-Kernablauf der 0.2.10-Mitgliederverwaltung wurde mit Alexander und ChinyBoi bestätigt; #238 ist geschlossen. Ablehnen, Widerruf, Landherr-Entfernung und Offline-Hinweis wurden nicht separat live ausgeführt, sondern sind automatisiert geprüft.
- In 0.2.10-alpha.2 sind Bürger-/Gefolgsmann-Baurechte, Eisengolem-Heilung, Zielspielernachricht, Bürger-Aliase und `[Stadt][Rang]<Name>` mit bewusst gewähltem Chat-Dorf enthalten. Keine LuckPerms-Gruppensynchronisation; die Version wurde von Alexander bestätigt und #239 ist geschlossen.
- Mehr-Dorf-Claims sind weiterhin gesperrt; die Fortschrittsprüfung ist vorbereitet.
- Einladungen, Mitgliederliste, Rollenwechsel, Widerruf, Austritt und Entfernung sind mit V9/V10 implementiert. 0.3.0-alpha.1 ergänzt persönliche Chunk-Parzellen mit V11, privatem Containerzugriff und Abholzyklus; eine beliebig konfigurierbare delegierte Rechte-Matrix ist weiterhin nicht enthalten. Die sichtbare Mehrspieler- und Lebenszyklusabnahme erfolgt manuell.
- Einwanderung und die ausführliche Produktionsbilanz sind bereits implementiert. Bedrock bleibt auf Alexanders Entscheidung mittelfristig zurückgestellt und wird nicht als visuell abgenommen behauptet.
- In 0.3.1-alpha.1 werden Rathaus und Wohnhaus als echte Schematics mit Metadaten und Herkunftsakte geladen. Die übrigen Gebäude bleiben vorerst Programmpläne; Blockdaten, Kosten, Schutz und Parzellenregeln ändern sich dadurch nicht.
- Bauhütte und Builder-NPC sind in 0.3.3-alpha.1 implementiert, produktiv aktiv und im tatsächlich geprüften Umfang live abgenommen; #251 ist scoped geschlossen. Vanilla-Navigation, NPC-Einzelblöcke, Hammer-Zusammenarbeit, Bauhütten-Auto-Stopp ohne FAWE-Umgehung, Fortsetzung und Abschluss sind live belegt. Die übrigen Menütexte/Rücknavigation, Abbruch, Bewohnerverlust, Mehrspieler-Race und Neustart mit aktivem Auftrag sind nicht separat live bestätigt. Farm-/Minenproduktion bleibt von NPC-Pathfinding unabhängig.
- Militär, Diplomatie, reguläre Kriege und der bestätigte Herrschaftskampf folgen erst in den späteren Phasen.
- Eigene NPC-Rigs sind kein aktueller Auftrag und dürfen nicht zum Pflichtbestandteil werden.
- Release-JARs werden zusätzlich unter `dist/` versioniert. Arbeitsstände gehören immer in GitHub; keine lokale Datei darf die einzige Wahrheit sein.

## 8. Konkreter Updateplan für Brix

### Priorität

1. `KONZEPT.md`, `DEVLOG.md`, die Research-Dokumente und `verifier/` lesen.
2. Aktuelle Spielrückmeldungen und blockierende Live-Fehler zuerst bearbeiten.
3. Danach den nächsten abgegrenzten Phase-2-Schritt mit Alexander abstimmen und vollständig einschließlich Crossplay, Persistenz und Tests liefern.

### Geplante Versionen

| Version | Inhalt |
|---|---|
| **0.2.8-alpha.1** | Persönliche und gemeinsame Missionen, reale Fortschrittsbuchung, einmalige Dorf-XP, kostenloses Ersetzen, Pinnen und V7 |
| **0.2.9-alpha.1** | Einwanderung und Produktionsbilanz mit V8 |
| **0.2.9-alpha.2** | Atomare Wanderer-Lebenszyklen, klare Produktionswerte, Nahrungs-Netto und Login-Konsolenlog |
| **0.2.9-alpha.3** | Scan-sicherer Retry, Netto-Bilanz und Arbeitszyklus-Erklärung für alle Ressourcen |
| **0.2.9-alpha.4** | Sichtbares Zyklus-Buch und Ressourcen-Detailmenüs; produktiv deployed und von Alexander bestätigt, #235 geschlossen, Bedrock zurückgestellt |
| **0.2.10-alpha.1** | Persistente Einladungen, Mitgliederliste, Rollen, Widerruf, Austritt und Entfernung mit V9 |
| **0.2.10-alpha.2** | Bürger-/Gefolgsmann-Baurechte, Golemheilung, Zielspielernachricht, Bürger-Aliase und festes Chat-Dorf mit V10 |
| **0.3.0-alpha.1** | 49 Start-Chunks, sichere Alt-Migration, manuelle Expansion mit Kosten und persönliche Chunk-Parzellen mit V11; produktiv deployed und abgenommen |
| **0.3.0-alpha.2** | Rote Chunk-Außengrenzen, persönlicher `/bl border`-Schalter und weißer Chat-Fallback; produktiv deployed und abgenommen |
| **0.3.0-alpha.3** | Opt-in-Vollwand, höhere horizontale Dichte, Dorfinfo-Grenzbutton und Entfernung der Kistenkarte; produktiv deployed und abgenommen, #240 geschlossen |
| **0.3.1-alpha.1** | Schematic-Pilot für Rathaus/Wohnhaus mit Metadaten, Herkunfts-/Inhaltsprüfsumme und gemeinsamem Katalog; veröffentlicht und zunächst produktiv aktiv, aber wegen des 26.3-NBT-Fehlers nicht final abgenommen |
| **0.3.1-alpha.2** | Paper-26.3-Hotfix für Standard-Blockentity-Metadaten, gesicherte Wohnhaus-Ressourcenmigration und verlässliche Versionsersetzung; produktiv deployed und von Alexander live abgenommen, #244 geschlossen |
| **0.3.1-alpha.3** | Zentrierte Preview-Rotation, gebündelte und kontrolliert aufgefrischte Geisterblöcke sowie tiefere Tab-Vervollständigung; produktiv deployed und von Alexander live abgenommen, #245 geschlossen |
| **0.3.2-alpha.1** | Aktive Baustelle, manuelle Hilfe, Bauhammer und V12; technisch verifiziert, aber der geführte Start löste sofort den Komplettbau aus. Durch alpha.2 ersetzt; **#246** blieb offen |
| **0.3.2-alpha.2** | Geführter Start ohne Sofortbau und ausdrücklicher `/bl build auto`-Komplettbau; **182 Tests**, beide Paper-Kontrollen, CI `46635154990` und Prerelease erfolgreich. Produktiv mit unverändertem V12 aktiv; geführter Kern live abgenommen und **#246 scoped geschlossen** |
| **0.3.3-alpha.1** | Bauhütte mit **Werker**, Builder-Beruf/V13, Arbeiterlisten in bestehenden Gebäudeinfo-Kisten, Build auto je Bauhütte und NPC-Bau mit 1 Block/Sekunde. **189 Tests**, Paper, CI `46666817535`, Release und Produktivsnapshot grün; NPC-Bau, Hammer-Zusammenarbeit, Auto-Stopp/Fortsetzen und Abschluss live bestätigt; **#251 scoped geschlossen** |
| **0.3.4-alpha.1** | Universeller craftbarer Stock-Hammer mit Rezeptmenü, Alt-Hammer-Kompatibilität und manuelle Werker-/Tür-Normalisierung. Technisch verifiziert, aber in der ersten Live-Runde Rezeptkonflikt, unzureichender Fokus und Überlappung; durch alpha.2 ersetzt |
| **0.3.4-alpha.2** | Korrigiertes Rezept, Direktfokus und Überlappungssperre. Technisch verifiziert, aber Hammerfokus live nicht bestanden; durch alpha.3 ersetzt |
| **0.3.4-alpha.3** | Eindeutige Nahbereichs-Auflösung bis 8 Blöcke bei fehlendem/fremdem Klickziel, Plan-/Hologramm-Vorrang und Baustellen-ID in der Actionbar. **202 Tests**, beide Paper-Kontrollen, CI `46753564758`, Release und Produktivsnapshot grün; Java-Abnahme in **#252** offen |
| **Danach** | 0.3.4-alpha.3 sichtbar abnehmen. Automatische Builder-Vergabe, admin-only FAWE, Bewohner→Gebäude und Villager-Wanderbegrenzung separat priorisieren. Neustart-/Abbruch-/Mehrspieler-Praxisfälle nicht als live bestätigt behandeln. Weitere Schematics nur nach ausdrücklicher Freigabe; Webkarte separat |
| **Spätere Phase 3/4** | Militär, Diplomatie, reguläre Kriege und Herrschaftskampf nach stabilem Phase-2-Kern |

Kolonien bleiben Verwaltungssektionen mit gemeinsamer Dorf-XP, Lager und Konto, keine zweite Wirtschaft. Gründung ist explizit und nie automatisch bei Deko-Glocken. Fremde Claims dürfen nicht geschnitten werden. Haupt- und Kolonie-Glocken brauchen getrennte Auflösungsregeln.

### Verbotene Abkürzungen

- Keine neuen Abhängigkeiten wie Citizens, Denizen, BetonQuest oder ModelEngine nur wegen Optikwünschen.
- Keine Pflicht-Clientmods oder Rigs für Kernmechaniken.
- Keine nachträgliche Änderung bereits veröffentlichter Migrationen.
- Keine `System.out`-Diagnose als Ersatz für Aktionslogs.
- Keine pauschale Blockierung aller Entity-Schäden im Claim.
- Keine zweite Materialwahrheit neben dem realen Kisteninhalt.
- Keine automatische Gründung oder Kolonie durch bloßes Anklicken einer Deko-Glocke.

## 9. Build-, Test- und Deploymentvertrag

### Build

Unter Windows das vorhandene JDK 21 verwenden:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"
export PATH="$JAVA_HOME/bin:$PATH"
export GRADLE_OPTS="-Djava.net.preferIPv4Stack=true"
./gradlew clean build --no-daemon
```

- `build/libs/BlockLords-<version>.jar` = deploybares Fat-JAR, nur dieses deployen
- `build/libs/BlockLords-<version>-thin.jar` = nur Analyse/Entwicklung, kein SQLite-Treiber
- Release-JARs wegen `.gitignore` mit `git add -f dist/...` aufnehmen; SHA256 von Release, Download und Produktiv-JAR vergleichen
- Paper 1.21.11/Java 21 lokal, Paper 26.x/Java 25 produktiv, FAWE 2.16.3 Pflicht, Floodgate optional, LuckPerms nicht führend für interne Rollen

### Eigener Verifier

- Aktuelle Kriterien: `verifier/v26/acceptance.md`; `verifier/v1/` bis `verifier/v25/` bleiben historisch erhalten.
- Build-/Testskript: `verifier/v26/check.sh`; echte Protokolle unter `verifier/runs/`.
- Bei geänderten Kriterien eine neue Verifier-Version anlegen, alte Kriterien nicht überschreiben.
- 0.3.4-alpha.3 ergänzt die eindeutige Nahbereichs-Auflösung bis 8 Blöcke bei fehlendem/fremdem Klickziel, mit Plan-/Hologramm-Vorrang, Gleichstandsablehnung und Baustellen-ID in der Actionbar. **202 Tests**, beide Paper-Generationen und CI `46753564758` sind grün; Build-/Dist-/Download-/Produktiv-Hash `a666964667dd49378bd14d6f13f6103bd289330a98cd074ec92222c773aa18ba`. Beide BUILDING-Baustellen und 204 Queue-Zeilen bleiben erhalten; Auto-Schalter #18/Config erhalten, keine neuen Produktionsbuchungen. Fünf Bewohner mit POI-/Status-/last_seen-Änderungen sind ausgewiesen, Identitäten/Betten/Todesflags erhalten. Java-Abnahme in **#252** offen. Details in `verifier/runs/2026-12-01-v26-production.log`.
- 0.3.4-alpha.2 korrigiert das Hammerrezept, Direktfokus einschließlich Hologramm-PDC, Sneak-Pause/Fortsetzen und Überlappungssperre. **200 Tests**, beide Paper-Generationen und CI `46739982630` sind grün; Build-/Dist-/Download-/Produktiv-Hash `e9579fb985fe08c87db87e9d3f1b0485ae09bffcfbe5b2cfbbffb6ea26302a22`. Produktiv bleibt V13 ohne neue Migration, Fachdaten/Auto-Schalter #18 und Config sind erhalten; keine neuen Produktionsbuchungen. Java-Abnahme in **#252** offen. Details in `verifier/runs/2026-12-01-v25-production.log`.
- 0.3.4-alpha.1 ergänzt den universellen Stock-Hammer, Rezeptmenü, Alt-Hammer-Kompatibilität und manuelle Werker-/Tür-Normalisierung. **196 Tests**, beide Paper-Generationen und CI `46713097588` sind grün; Build-/Dist-/Download-/Produktiv-Hash `3dc8d01e06ae1097d8f14375b308cc7c592433d10994b18de665565c3b8149cc`. Produktiv bleibt V13 ohne neue Migration, Fachdaten/Auto-Schalter #18 und Config sind erhalten; drei Produktions-/Upkeep-Buchungen exakt abgeglichen. Java-Abnahme in **#252** offen. Details in `verifier/runs/2026-12-01-v24-production.log`.
- 0.3.3-alpha.1 ergänzt Bauhütte/Werker, V13, Arbeiter-Kistenmenüs und zeitlich begrenzten Builder-NPC. **189 Tests**, beide Paper-Generationen und CI `46666817535` sind grün; Build-/Dist-/Download-/Produktiv-Hash `a6482f3081a44bb63c1f20a643a4670f230b3c22d47063a3122f982cf967aabc`. Produktiv ist V13 aktiv, Arbeiter/IDs und Fachdaten bleiben erhalten, TPS 20,0/20,0/20,0. Vier Produktions-/Upkeep-Buchungen samt Berichtsdaten exakt abgeglichen. Die Live-Abnahme bestätigt 102 NPC-Blöcke an #21 sowie 98 NPC- + 4 Hammer-Blöcke an #22, jeweils exakten Materialverbrauch und Abschluss. Auto-Stopp ohne FAWE-Umgehung und Fortsetzung sind bestätigt; **#251 ist scoped geschlossen**. Details und Abgrenzung in `verifier/runs/2026-12-01-v23-production.log` und `2026-12-01-v23-acceptance.log`.
- 0.3.2-alpha.2 trennt den geführten Start ohne Batch/Materialverbrauch vom ausdrücklichen `/bl build auto`. Der Clean Build besteht mit **182 Tests ohne Failure, Error oder Skip**; JAR-SHA256 `fe8dfb0022b2838e4f517fa9b439babc8472550aa9586acafbe7863237eef356`. Beide Paper-Versionen und CI `46635154990` sind erfolgreich; Build-/Dist-/Download-/Produktiv-Hash stimmen überein. Produktiv bleibt V12 unverändert. Alexander hat Hologramme/Layer, Hammer, falsche Blöcke, Tür, explizites Auto und den gemischten Abschluss mit **43 Hammer + 2 manuell + 57 FAWE = 102 Blöcken** live bestätigt. **#246 ist scoped geschlossen**; nicht separat manuell getestete Pause-/Entfernen-/Abbruch-/Neustart-/Mehrspielerfälle bleiben automatisiert abgedeckt, Neustart ist verschoben. Details in `verifier/runs/2026-12-01-v22-production.log` und `2026-12-01-v22-acceptance.log`.
- 0.3.2-alpha.1 implementierte die aktive lagenweise Blockwarteschlange mit V12, manuelle Hilfe über `BlockDisplay`-Hologramme, Bauhammer und idempotenten Kistenabgleich. Der Clean Build bestand mit **179 Tests** und beide Paper-Kontrollen waren grün. Der Live-Test zeigte jedoch, dass `/bl build start` sofort fünf automatische Batches auslöste und Baustelle #18 in etwa zwei Sekunden abschloss. Dadurch waren die geführten Funktionen nicht praktisch abnehmbar; alpha.1 wurde durch alpha.2 ersetzt und **#246** blieb offen.
- 0.3.1-alpha.3 zentriert die Vorschau-Rotation um einen aus den Blockgrenzen berechneten ganzzahligen Pivot, bündelt Geisterblöcke mit `sendMultiBlockChange` und frischt sie bei Bewegung höchstens alle zehn Ticks auf. Tiefere Befehle und Enum-Werte werden per Tab vervollständigt. Der Clean Build besteht mit **165 Tests ohne Failure, Error oder Skip**; JAR-SHA256 `ac8691761fd595d04dfd85627313308b4ff4c5cf8a1bae8639e40d586f5b2179`. Beide Paper-Versionen bestehen je zwei Kontrollbauten mit 250 Positionen, sauberem Shutdown und unveränderten V11-Fachdaten. CI `46500776597` und Prerelease `v0.3.1-alpha.3` sind erfolgreich; Build-/Dist-/Download-/Produktiv-Hash stimmen überein. Produktiv sind beide Piloten und Dörfer aktiv, TPS 20,1/20,1/20,1; Integrität `ok`, V11 und 40/41 Chunks. Vier reguläre Offline-Produktions-/Upkeep-Transaktionen sind exakt abgeglichen, übrige Fachdaten unverändert. Alexander hat zentriertes Drehen, Ablehnen/Bestätigen, weitreichende Tab-Vervollständigung und wiederkehrende Geisterblöcke live bestätigt. **#245 ist geschlossen**; Details stehen in `verifier/runs/2026-11-30-v20-acceptance.log`. Die POI-Meldung betrifft den von Alexander selbst versetzten Schmiedetisch und ist kein Pluginfehler. Neue Schematics bleiben ausdrücklich zurückgestellt.
- 0.3.1-alpha.2 behebt den Paper-26.3-Fehler `Unsupported key: minecraft:bed` ohne Spieländerung. Der Clean Build besteht mit **159 Tests ohne Failure, Error oder Skip**, `plugin.yml` und Schematic-Ressourcen im Fat-JAR sind geprüft. JAR-SHA256: `46d0b8f7598c747fce5998ff4a88306f6691474716960787a94a25e1d9e4288d`. Die Ressourcenmigration erhält die alpha.1-Datei als Backup und lässt Nutzeränderungen unangetastet. Beide vollständigen Bauläufe mit je 1.125 Positionen sind bestanden. CI `46453134157` und Prerelease `v0.3.1-alpha.2` sind erfolgreich; Download-/Dist-/Produktiv-Hash stimmen überein. Produktiv sind beide Piloten und die Migration aktiv, ohne `Unsupported key` oder Legacy-Fallback; Post-Snapshot mit Integrität `ok`, V11 und 40/41 Chunks. Alexander hat Rathaus in 180° und Wohnhaus in 0° live erfolgreich gebaut und die Runde abgenommen. **#244 ist geschlossen**; Details und nicht separat live ausgeführte Punkte stehen in `verifier/runs/2026-11-30-v19-acceptance.log`.
- 0.3.1-alpha.1 besteht den Java-21-Clean-Build mit **157 Tests ohne Failure, Error oder Skip**, `git diff --check` sowie Ressourcen-/Hashprüfungen. JAR-SHA256: `7cad16a8e5a60afa67615a331c21cda951378cfe0a443eaa1d968d83a6f20aa7`. Beide Piloten entsprechen exakt den bisherigen 99/102 Blockdaten; zehn Loader-Tests umfassen NBT, Entities, Metadaten, Papers Standard-Blockentity-Metadaten und negative Chunk-Rotationen. Echte Paper-Läufe belegen 1.000 reale Pilotpositionen plus 125 Legacy-Positionen mit Exitcode 0; V11 und Fachdaten bleiben erhalten. Auf Paper 26.3 traten vier `Unsupported key`-Fehler auf; alpha.1 wird deshalb nicht als final abgenommen und durch alpha.2 ersetzt.
- 0.3.0-alpha.3 besteht gezielte Opt-in-, Config-, Claim- und echte Menü-Klicktests: initial aus, Vollwand-Defaults, Root ohne Karte/doppeltes Vermessen und dynamischer Grenzbutton in Dorf Infos. Java-21-Clean-Build in 1m 53s mit **147 Tests ohne Failure, Error oder Skip** und `git diff --check`; JAR-SHA256 `e1d4c8228e3506eb2c8ea60f035137f25579eb4bb224ffaa47f6602eeb73b704`. Der echte Paper-Lauf mit alter V11-Config ist erfolgreich: `/bl border` und `/bl claim` registriert, `/bl map` nur noch Hilfefallback ohne Kartenmenü, `PASTE-1e9de6a2` mit 99 Blöcken in 13945 ms, 32 Sekunden ohne spätes Ergebnis, Exitcode 0 und alle Pre-Tabellen zeilenidentisch. CI `46389562864`, Release-/Download-/Produktiv-Hash und das kontrollierte Produktivdeployment sind bestätigt; der Post-Snapshot hat Integrität `ok`, unveränderte Identitätsdaten und exakt 40/41 Chunks. Keine menschliche Vollwandsichtabnahme durch MockBukkit.
- 0.3.0-alpha.2 besteht gezielte Geometrie-, Schalter-, Config- und Chat-Farbtests sowie den Java-21-Clean-Build in 2m 27s mit **147 Tests ohne Failure, Error oder Skip** und `git diff --check`. JAR-SHA256 `0dbe696b31e6d126af0feb395ccd9181646a71669ad6aef1deff1cb3044a6e9b`. Der echte Paper-Lauf mit alter V11-Config ist erfolgreich: `/bl border` registriert, `PASTE-3347bb1d` mit 99 Blöcken in 2684 ms, 32 Sekunden ohne spätes Ergebnis, TPS 20,0/20,0/20,0, Exitcode 0 und alle Pre-Tabellen zeilenidentisch. CI `46374682970`, Release-/Download-/Produktiv-Hash und das kontrollierte Produktivdeployment sind bestätigt; der Post-Snapshot hat Integrität `ok`, unveränderte Identitätsdaten und exakt 39/41 Chunks. MockBukkit ist keine menschliche Partikel- oder Chatsichtabnahme.
- 0.3.0-alpha.1 hat den Java-21-Clean-Build mit **135 Tests ohne Failure, Error oder Skip** und `git diff --check` bestanden. Geprüft sind 49 Start-Chunks, negative Koordinaten, sichere V10→V11-Migration, Kartenbestätigung, Kostenatomarität, Parzellenrechte/-lebenszyklus, Schutzgrenzen und FAWE-Vorschau. Der echte Paper-/FAWE-Lauf mit dem realen V10-Snapshot ist erfolgreich: 39/41 MIGRATION-Chunks, V10-Fachtabellen zeilenidentisch, `PASTE-730359ca` mit 99 Blöcken in 9071 ms und Exitcode 0. CI `46316012910`, Release-/Download-/Produktiv-Hash und das kontrollierte Produktivdeployment sind bestätigt; der V11-Postsnapshot hat Integrität `ok`, unveränderte Identitätsdaten und exakt 80 Alt-Chunks. MockBukkit ist keine sichtbare Karten-, Chat- oder Mehrspielerabnahme.

### Live-Abnahme auf dem OnePlus

Brix deployt mit JAR-, Config- und DB-Backup, prüft Version, Migration, Dörfer, Bestände, TPS und Logs. Alexander übernimmt die spielerische Abnahme; die aktuellen Kriterien stehen in `verifier/v25/acceptance.md`, neue Pakete erhalten eine neue Verifier-Version. Die 0.3.3-Abnahme bestätigte zuvor echte NPC-Navigation und Einzelblöcke, Hammer-Zusammenarbeit, Auto-Stopp ohne FAWE-Umgehung, Fortsetzung, Reparaturruf und zwei Abschlüsse mit exaktem Materialfluss.

Für 0.3.4-alpha.2 sind Steinspitzhacke und neues Hammerrezept, Direktfokus per Block/Hologramm, Sneak-Pause/Fortsetzen und Überlappungssperre in **#252** live abzunehmen. Der externe Verifier und RCON gelten nicht als sichtbare Client-Abnahme. Nicht separat live bestätigte Neustart-, Abbruch-, Bewohnerverlust- und Mehrspielerfälle bleiben ausdrücklich abgegrenzt.

#230, #233, #234, **#235**, **#238**, **#239**, **#240**, **#244**, **#245**, **#246** und **#251** sind mit ihrem dokumentierten Umfang abgenommen und geschlossen. Eine Web-/Regionskarte wird später separat geplant. Bedrock ist mittelfristig zurückgestellt und wird nicht als abgenommen behauptet.

## 10. Rollen- und Sicherheitsregeln

- **Alexander (Lex):** Go/No-Go, Designentscheidungen, Prioritäten, Tokens und spielerische Abnahme.
- **Brix (Kimi Code):** Code, Tests, Commits, Push, Releases, eigener Paper-Testserver, Verifier, Deployment, OnePlus/Mobian, MC-Panel, SSH, Konsole und Log-Auswertung.
- **Bus:** Nachrichten, Status, Abstimmung und Testfeedback. GitHub bleibt Ort für Code, JARs, Releases und Research-Dokumente.
- **Keine Tokens** in Ticket-Texten, Git-Dateien, Logs oder diesem Handover. PAT/Bus-Token werden ausschließlich über die vorgesehenen Laufzeitparameter verwendet und regelmäßig rotiert.

## 11. Startauftrag für die nächste Runde

1. Aktuellen `master` und neuesten `DEVLOG`-Eintrag lesen; keine alte 0.2.6-Checkliste als aktuellen Auftrag übernehmen.
2. Java-21-Build und die zuletzt dokumentierten Tests bestätigen.
3. Neues Feedback von Alexander prüfen; geschlossene Themen wie #235/#240/#244/#245/#246/#251 nicht wieder öffnen. Bedrock bleibt bis zur ausdrücklichen Reaktivierung zurückgestellt.
4. 0.3.4-alpha.3 mit eindeutiger Nahbereichs-Auflösung bis 8 Blöcke bei fehlendem/fremdem Klickziel ist technisch verifiziert und produktiv aktiv; die erneute Java-Abnahme erfolgt in **#252** und steht noch aus. **#251/#246 bleiben geschlossen.** Neue Schematics bleiben zurückgestellt.
5. Zuerst den ursprünglichen Fehlerfall direkt vor Baustelle #31 wiederholen: ins Leere, auf Hologramm und auf Untergrund klicken; die eindeutig nahe Baustelle muss bauen und ihre ID anzeigen. Danach Gleichstand/Fernklick und Sneak-Pause prüfen. Rezept, Werker/Tür und Überlappung nur kurz gegenprüfen. Automatische Builder-Vergabe, admin-only FAWE, Bewohner→Gebäude und Villager-Wanderbegrenzung separat priorisieren; Queue und Materialformel nicht grundlos umbauen.

Damit bleiben Projektgeschichte, Designabsicht, technische Architektur, Testbarkeit und die tatsächliche Verantwortungsverteilung erhalten.
