# Verifier v22 — Geführter Baustart

Zielversion: **0.3.2-alpha.2**. Alexanders Live-Test von alpha.1 zeigte, dass `/bl build start` bei vollem Material sofort den gesamten FAWE-Bau auslöste. Baustelle #18 wurde in etwa zwei Sekunden über fünf Batches mit 25/18/17/17/25 Blöcken als Mine #16 abgeschlossen. Hologramme, Hammer und manuelle Hilfe waren deshalb nicht praktisch abnehmbar. **#246 bleibt offen.**

## Automatisierte Kriterien

- `/bl build start` erzeugt beziehungsweise öffnet die V12-Queue und die aktive Baulage, ohne einen FAWE-Batch zu starten oder Material zu verbrauchen. Beim Rathaus sind zunächst 25 Fundament-Hologramme sichtbar; Fortschritt und `autoBuilt` bleiben null.
- Ein erneuter geführter Start auf einer pausierten Baustelle verändert Kiste und Fortschritt nicht und dupliziert keine Hologramme.
- Hammer und manuelle Hilfe funktionieren direkt nach diesem normalen Start, ohne vorbereitenden FAWE-Fehler. Bestehende Rechte, Blockdaten, Beitragsbuchung und Entfernen bleiben erhalten.
- `/bl build auto` und `startAutomatic(...)` erhalten den bisherigen vollautomatischen Ablauf mit exakten Kosten, einem Gebäude und einem Abschluss.
- Pause oder Wechsel zur Anleitung während eines Batches wirken an dessen Grenze. Die nächste Lage wird angezeigt; kein weiterer automatischer Batch startet ohne erneutes `auto`.
- Die echte Menüaktion **Automatisch bauen** ist von **Anleitung anzeigen** getrennt und ruft den korrekten Servicepfad. Hilfe und Tab-Vervollständigung enthalten `auto`.
- Keine V13-Migration, keine Änderung an V1–V12, Schematics, Kostenformel, Claims oder Parzellen. Keine Builder-NPCs oder Bauhütte.
- Java-21-Clean-Build mit **182 Tests ohne Failure/Error/Skip**, `git diff --check`, Test-XML-Auswertung, JAR-Version und V12-/Schematic-Ressourcen.
- Echte Paper-Kontrollen auf 1.21.11/Java 21 und 26.3/Java 25 mit beiden Piloten und FAWE-Batchkontrolle. Integrität, Foreign Keys und Fachdaten bleiben erhalten. MockBukkit ist keine Client-Sichtabnahme.
- Erst danach Commit, CI, Prerelease und Deployment. Build, Dist, Download und Produktiv-JAR müssen denselben SHA256 besitzen; V12-Backups und Bestandsdaten bleiben erhalten.

## Erneute Live-Abnahme durch Alexander

1. Eine neue Baustelle vollständig bestücken und `/bl build start` ausführen: Hologramme bleiben sichtbar; kein Block wird automatisch gebaut und kein Material verbraucht.
2. `/bl build hammer`: mehrere Blöcke mit korrekten Blockdaten, Cooldown und Materialverbrauch setzen. Einen korrekten und einen falschen Block manuell aus dem eigenen Inventar prüfen.
3. `/bl build auto`: FAWE baut lagenweise. `/bl build pause` stoppt nach dem aktuellen Batch; danach bleibt die nächste Anleitung sichtbar und `/bl build start` startet keinen Autobau.
4. Einen Baublock entfernen, Abbruch mit Restmaterial sowie vollständigen Abschluss mit Gebäude, XP und Features prüfen.
5. Neustart während einer aktiven Baustelle: Fortschritt, Materialbasis und Guides bleiben ohne Duplikate erhalten; `auto` setzt ausdrücklich fort.
6. Konsole auf alpha.2, V12, beide Piloten, keine neuen BlockLords-Fehler, kein `Unsupported key`, keinen unerwarteten Fallback und keine späten FAWE-Ergebnisse prüfen.

**Technischer Stand:** Java-21-Clean-Build in 13m 56s mit **182 Tests ohne Failure/Error/Skip** bestanden; `git diff --check`, JAR-Version, V12, fehlende V13 und unveränderte Schematic-Ressourcen geprüft. JAR-SHA256: `fe8dfb0022b2838e4f517fa9b439babc8472550aa9586acafbe7863237eef356`; Build und Dist sind hashgleich. Nachweis in `verifier/runs/2026-12-01-v22-build.log`. Der erste gezielte Lauf hatte lediglich eine falsch aus der Mine übernommene Lagenzahl im neuen Rathaus-Test; die Erwartung wird nun aus dem Katalog abgeleitet. Paper 1.21.11/Java 21 und 26.3/Java 25 bestehen jeweils beide Piloten, 25 reale Fundamentblöcke plus Luftkontrolle, sauberen Shutdown und unveränderte V12-Fachdaten. Keine neuen BlockLords-Fehler, kein `Unsupported key`, kein unerwarteter Fallback und keine späten FAWE-Ergebnisse. Nachweise in `verifier/runs/2026-12-01-v22-paper121-server.log` und `2026-12-01-v22-paper263-server.log`. CI `46635154990` auf Commit `1e41519514762de41795643366ea0cdc07c79cdf` ist grün; Prerelease `v0.3.2-alpha.2` zeigt auf denselben Commit.

**Produktivstand:** alpha.2 ist auf Paper 26.3/Java 25 aktiv, ohne neue SQL-Migration. Beide Piloten und Dörfer sind aktiv, TPS 20,1/20,1/20,1. Build, Dist, öffentlicher Download und Produktiv-JAR sind hashgleich. Pre-/Post-Snapshots haben Integrität `ok`, keine Foreign-Key-Verletzung und unverändertes V12; Queue und Materialbasis bleiben leer. Sämtliche Migrationszeilen, Claims 40/41, Mitglieder und übrige Fachdaten bleiben erhalten, ohne neue Produktions-/Upkeep-Transaktionen oder Testbaustelle durch den Agenten. Nachweis in `verifier/runs/2026-12-01-v22-production.log`. Die scoped Java-Abnahme ist erteilt und **#246 ist geschlossen**; #240/#244/#245 bleiben geschlossen.

## Abnahmeergebnis

Alexander bewertet die geführte Baustelle als **„für mein verständnis voller erfolg“**. Hologramme und Layerstaffelung werden ausdrücklich gelobt; Hammer, falsche Blöcke, halb vorhandene Tür, expliziter Autobau und vollständiger Abschluss sind live bestätigt.

Baustelle #19 (WOHNHAUS) wurde mit `{HOLZ=32, STEIN=16}` bestückt und mit **43 Hammerblöcken + 2 manuellen Blöcken + 57 FAWE-Blöcken = 102 Blöcken** genau einmal als Wohnhaus #17 abgeschlossen. Ein falscher `grass_block` wurde verständlich abgelehnt. Keine BlockLords-Exception, kein `Unsupported key`, kein Fallback und keine späten FAWE-Ergebnisse; abschließend TPS 20,0/20,0/19,9.

**Nicht separat live ausgeführt:** Pause/Fortsetzen, Entfernen/Wiederanzeige, Abbruch, Neustart mit aktiver Queue und manuelle Mehrspieler-Race-Tests. Diese Punkte bleiben automatisiert abgedeckt. Alexander verschiebt den Neustarttest ausdrücklich als seltenen späteren Praxisfall; er wird nicht als bestanden ausgegeben.

Der spätere Builder-NPC soll wie von Alexander verstanden zeitlich limitiert (x Blöcke/Sekunde) aus derselben Queue und Kiste bauen. Das ist ein separater Folgeschritt. Vollständige Abnahmeakte: `verifier/runs/2026-12-01-v22-acceptance.log`.
