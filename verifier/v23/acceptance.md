# Verifier v23 — Bauhütte und Builder-NPC

Zielversion: **0.3.3-alpha.1**. Das Paket ergänzt eine Bauhütte mit **Werker**, den Builder-Beruf, Arbeiterlisten in den bestehenden Gebäudeinfo-Kisten und einen zeitlich begrenzten NPC-Autobau. #246 bleibt geschlossen; neue Schematics und NPC-Bibliotheken sind nicht enthalten.

## Automatisierte Kriterien

- V12→V13 erhält Dörfer, Gebäude, Arbeiter, IDs/AUTOINCREMENT, Beiträge und aktive Queues einschließlich Blockdaten, Zuständen, Quellen und Materialbasis. V1–V12 bleiben unverändert; Foreign Keys und Integrität sind frei von Verletzungen.
- `Worker.Job.BUILDER` und `ConstructionBlock.Source.BUILDER` werden persistent unterstützt. Bestehende Farmer/Miner und MANUAL/HAMMER/FAWE bleiben unverändert.
- Die Bauhütte besitzt einen echten `CRAFTER` mit `orientation=north_up`, `crafting=false`, `triggered=false`. Vorschau, FAWE, Hammer und NPC rotieren die Orientation mit den übrigen Blockdaten korrekt.
- Die vorhandene Gebäudeinfo-Kiste bleibt erhalten. Farm, Mine, Bauhütte und künftige `workplace`-Typen zeigen `Arbeiter #n` mit Villagername und Klickhinweis. Der Klick öffnet den vorhandenen Bewohnerdialog inklusive Kündigung; Zurück führt zur selben Gebäudekiste.
- Die Bauhütte besitzt einen persistenten, standardmäßig ausgeschalteten Build-auto-Schalter. Kiste und `/bl build auto <Bauhütten-ID> true|false` haben dieselbe Rechteprüfung und Wirkung. `false` stoppt alle Aufträge genau dieser Bauhütte und wird nicht durch FAWE umgangen.
- Ein Builder und ein Auftrag sind jeweils eindeutig zugewiesen; Dorf- und Rechteprüfung sowie Kaskaden bei Auftrag/Arbeiter/Bewohnerverlust bleiben erhalten.
- Der NPC setzt echte Einzelblöcke mit Quelle BUILDER und Villager-Akteur. Das Standardtempo beträgt 20 Ticks beziehungsweise einen Block pro Sekunde; kein Offline- oder Nachholbau.
- Nur lebende, geladene Villager im Arbeitsradius bauen. Weg-Timeout, fehlender Bewohner und Kollision erzeugen verständliche Zustände ohne Materialverbrauch; Reparaturruf verwendet einen sicheren Arbeitsplatz.
- Spieler, Hammer, NPC und FAWE teilen Queue und Kiste ohne doppelte Blöcke/Items. `autoBuilt` und die bewährte Kostenformel bleiben führend; Abschluss/XP erfolgen genau einmal, auch wenn der auftraggebende Spieler offline ist.
- `/bl build start` bleibt geführt. Ohne zugewiesenen Builder bleibt der parameterlose FAWE-Fallback erhalten; mit Builder respektiert parameterloses `auto` den Bauhütten-Schalter.
- Java-21-Clean-Build mit **189 Tests ohne Failure/Error/Skip**, `git diff --check`, Test-XML, Fat-JAR/V13, fehlende V14 und Hashabgleich.
- Paper 1.21.11/Java 21 und Paper 26.3/Java 25: echte V12→V13-Migration, beide bestehenden Schematic-Piloten, FAWE-Fundamentkontrolle und kompletter Bauhütten-Kontrollbau einschließlich Werker und erwarteter Luft. Alte Fachdaten bleiben erhalten.
- MockBukkit ist keine echte Navigations- oder Client-Sichtabnahme. Deployment erst nach Clean Build, Paper, CI und Prerelease mit Hash- und V12-Backups.

## Live-Abnahme durch Alexander

1. Bauhütte mit Werker bauen; über bestehendes Bewohnermenü einen freien Villager als Builder zuweisen.
2. Farm/Mine/Bauhütte über ihre normale Gebäudeinfo-Kiste öffnen: `Arbeiter #n` mit Villagername prüfen, Bewohnermenü öffnen und korrekt zurückkehren.
3. Builder einer geführten Baustelle zuweisen. In der Bauhüttenkiste Auto aktivieren oder `/bl build auto <Bauhütten-ID> true` verwenden: Name, Auftrag und **1 Block/Sekunde** werden sichtbar.
4. Villagerweg, Blockdaten/Ausrichtung, Kistenverbrauch und Zusammenarbeit mit Hammer/manueller Hilfe prüfen.
5. Kistenschalter beziehungsweise Befehl auf `false`: nur Builder dieser Bauhütte stoppen sicher; Zuweisung/Material bleiben erhalten und kein FAWE-Fallback umgeht den Schalter.
6. Pause/Fortsetzen, Weg blockiert/Reparaturruf sowie Bewohnerverlust ohne stille Nullaktivität oder Itemverlust prüfen.
7. Abschluss mit Restmaterial/Gebäude/XP und FAWE-Fallback ohne Builder prüfen. Neustart nur ausdrücklich fortsetzen, ohne doppelte Blöcke oder Items.

**Technischer Stand:** Java-21-Clean-Build in 5m 16s mit **189 Tests ohne Failure/Error/Skip** bestanden; `git diff --check`, JAR-Version, V13, fehlende V14 und unveränderte Schematic-Ressourcen geprüft. JAR-SHA256: `a6482f3081a44bb63c1f20a643a4670f230b3c22d47063a3122f982cf967aabc`; Build und Dist sind hashgleich. Paper 1.21.11 und 26.3 bestehen jeweils echte V12→V13-Migration, 25 Fundamentblöcke plus Luftkontrolle und die komplette Bauhütte mit 99 Blöcken/125 Positionen einschließlich Werker. Beide Shutdowns sind sauber, V13/Fachdaten bleiben erhalten, neue Builder-Tabellen sind leer. Der erste 26.3-Versuch wurde durch einen neuen Testchunk/Watchdog verworfen; der erfolgreiche Lauf nutzt nach V12-Snapshotwiederherstellung Bestandschunks. Nachweise in `verifier/runs/2026-12-01-v23-paper121-server.log` und `2026-12-01-v23-paper263-server.log`. CI `46666817535` auf Commit `9b6213c932c341ab13743eeb5b21301d93b692b1` ist grün; Prerelease `v0.3.3-alpha.1` zeigt auf denselben Commit.

**Produktivstand:** alpha.1 ist auf Paper 26.3/Java 25 aktiv, V13 wurde genau einmal angewendet, beide Piloten/Dörfer bleiben aktiv, TPS 20,0/20,0/20,0. Pre-/Post-Snapshots haben Integrität `ok`, keine Foreign-Key-Verletzung und erhaltene Arbeiter/IDs, V1–V12-Migrationen und Fachdaten. Queue und neue Builder-Tabellen sind leer. Vier reguläre Produktions-/Upkeep-Buchungen sowie aktuelle Berichtsressourcen/-texte sind exakt mit Lager und Produktionssummen abgeglichen: netto +4 Nahrung, +3 Stein, +1 Smaragd. Keine Testbaustelle durch den Agenten. Nachweis in `verifier/runs/2026-12-01-v23-production.log`. Die Java-Abnahme in **#251** ist abgeschlossen; #240/#244/#245/#246 bleiben geschlossen.

**Ergebnis der Live-Abnahme:** Alexander bestätigt die Runde mit „ich bin soweit zufrieden“. Baustelle #21 erreichte mit exakt 102 NPC-Einzelblöcken und 32 Holz/16 Stein genau einen Wohnhausabschluss. Alexander bestätigt ausdrücklich die sichtbare Wegfindung und den erfolgreichen NPC-Abschluss. An Baustelle #22 setzte ein frisch ausgegebener Hammer vier Blöcke; `auto 18 false` stoppte den Auftrag ohne weitere Blöcke, parameterloses `auto` wurde ohne FAWE-Fallback abgelehnt, `auto 18 true` setzte fort. 98 Builder- plus 4 Hammer-Blöcke ergaben exakt 102 Blöcke, 32 Holz/16 Stein und genau einen zweiten Wohnhausabschluss. Der Weg-Timeout wurde verständlich gemeldet; der Reparaturruf per Enderperle wurde von Alexander bestätigt. Abschlusskontrolle: alpha.1, beide Dörfer ACTIVE, TPS 20,0/20,0/20,0.

Nicht separat live bestätigt sind die sichtbaren Menütexte/Rücknavigation in allen drei Arbeiterhütten, Restmaterial-/XP-Anzeige, Abbruch, Bewohnerverlust, Mehrspieler-Race und Neustart mit aktivem Builder-Auftrag. Diese Fälle werden nicht aus den automatisierten Tests als Live-Nachweis übernommen. Universeller craftbarer Hammer, tolerantere manuelle Ausrichtung, automatische Builder-Vergabe, admin-only FAWE, Gebäudezugang aus dem Bewohnermenü und Villager-Wanderbegrenzung sind separate Folgearbeiten. Vollständige Abgrenzung in `verifier/runs/2026-12-01-v23-acceptance.log`; **#251 ist scoped geschlossen**.
