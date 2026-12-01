# Verifier v21 — Aktive Baustelle und Bauhammer

Zielversion: **0.3.2-alpha.1**. Neue Spielerbaustellen entstehen lagenweise mit getrennten Werten für geliefertes Material und tatsächlich verbaute Blöcke. Manuelle Hilfe nutzt nicht kollidierende `BlockDisplay`-Hologramme; Hammer und FAWE verwenden dieselbe Warteschlange. Builder-NPC, Bauhütte und neue Schematics bleiben zurückgestellt.

## Automatisierte Kriterien

- Java-21-Clean-Build, `git diff --check` und **179 Tests** ohne Failure, Error oder Skip. Die Test-XML-Ergebnisse werden ausgewertet; `plugin.yml` und V12-SQL sind im Fat-JAR enthalten.
- V11→V12 erhält Dörfer, Baustellen, Gebäude und Fachdaten. `build_site_blocks` speichert Zielpositionen, Blockdaten, Zustand, Quelle und Beitragsvermerk; `build_site_material_baseline` speichert den tatsächlichen Startbestand der Kiste. Keine Änderung an V1–V11.
- Initialisierung erfolgt atomar mit `READY → BUILDING`. Reservierungen sind exklusiv, manuelle Beiträge werden pro Blockposition genau einmal gebucht und Abschluss/Löschen kaskadiert Queue und Baseline.
- FAWE-Batches verwenden echte Zielpositionen und rotierte Blockdaten. Baustellenkiste ist ausgeschlossen. Lagenreihenfolge ist Fundament → Wände → Dach. Fehler, Timeout, späte Callbacks und Abbruch an Batch-Grenzen erzeugen keine doppelten Blöcke oder Items.
- Der reale Vollautomatische Ablauf verbraucht exakt die bisherigen abstrakten Kosten und erzeugt Gebäude, Features und Dorf-XP genau einmal. `built/total` und `autoBuilt` werden getrennt gezählt.
- Der Sollbestand der Kiste ist `baseline - floor(required * autoBuilt / totalBlocks)`. Jede automatische Aktion und jeder Weltabgleich ist idempotent. Manuelle Blöcke verändern den Kistensoll nicht. Entfernen eines automatisch gebauten Blocks öffnet die Position erneut und korrigiert den Bestand korrekt.
- Direkte Inventaröffnungen, Klicks und Einzahlungen sind während `BUILDING` gesperrt. Der Queue-Zustand ist dafür führend, nicht ein veralteter `READY`-Cache. Nur Abbruch, Abschluss oder die Materialabstimmung verändern die Kiste.
- `BlockDisplay`-Guides haben korrekte Blockdaten, sind nicht kollidierend, unbeschädigbar, ohne Gravity und nicht persistent. Sie duplizieren nicht beim erneuten Anzeigen oder Chunk-Load und werden nach Erfolg, Abbruch, Entladung und Plugin-Stopp entfernt.
- Manuelle `BlockPlaceEvent`- und `BlockBreakEvent`-Abläufe prüfen Position, Blockdaten, Rechte und Mehrspieler-Duplikate. Falsche Blöcke werden nicht als Fortschritt akzeptiert. Abbruch gibt nur Restmaterial zurück und lässt reale Baublöcke stehen.
- Reload stellt Fortschritt und Kostenbasis aus SQLite wieder her, ohne Guides oder Beiträge zu duplizieren. Neue Baustellen starten tatsächlich, pausierte Baustellen erlauben manuelle Hilfe und Hammer.
- Config-Defaults und Tab-Vervollständigung für `construction.guide-enabled`, `construction.hammer-cooldown-ticks`, `/bl build start`, `pause` und `hammer` sind geprüft.
- Echte Kontroll läufe auf Paper 1.21.11/Java 21 und Paper 26.3/Java 25: V11→V12, beide Piloten, direkte FAWE-Kontrollbauten und Batchkontrollen, keine neuen BlockLords-Fehler, kein `Unsupported key`, kein unerwarteter Legacy-Fallback und keine späten FAWE-Ergebnisse. MockBukkit ist keine Client-Sichtabnahme.
- Erst nach Clean Build, Tests und Paper-Kontrollen erfolgen Push, CI, Prerelease und Deployment. Build, Dist, Download und Produktiv-JAR müssen denselben SHA256 besitzen. Backups und Datenintegritätsprüfungen bleiben erhalten.

## Live-Abnahme durch Alexander

1. Eine neue Baustelle mit vollem Material starten: Die aktive Baulage erscheint als Hologramme. Geliefert/benötigt und verbaut/gesamt sind getrennt sichtbar; die Kiste ist für direkte Inventarzugriffe gesperrt.
2. `/bl build hammer` und mehrere Blöcke setzen: Richtige Blockdaten/Ausrichtung, Klick-Cooldown, fortschreitende Lagen und kein doppelter Materialverbrauch.
3. Einen korrekten Block aus dem eigenen Inventar an einer Hologrammposition setzen: Hologramm verschwindet, Fortschritt steigt, Kiste wird nicht zusätzlich belastet. Falschen Block/falsche Richtung prüfen: verständliche Ablehnung und kein Fortschritt.
4. `/bl build pause`: Keine neuen automatischen Batches; manuelle Hilfe und Hammer bleiben möglich. `/bl build start` setzt fort. Nach Entfernen eines Baublocks erscheint dessen Anleitung erneut.
5. Nach Abbruch einer Baustelle werden nur verbleibende Kistenitems zurückgegeben; bereits gesetzte Blöcke bleiben stehen. Nach Abschluss bleiben Restmaterial, Gebäude, XP und Features korrekt.
6. Serverneustart während einer aktiven Baustelle: Fortschritt und Kostenbasis bleiben erhalten, keine doppelten Hologramme oder Items. Nach bewusstem Fortsetzen wird die nächste Lage korrekt gebaut.
7. Konsole auf alpha.1, V12, beide Piloten, keine neuen BlockLords-Fehler, kein `Unsupported key`, keinen unerwarteten Fallback und keine späten FAWE-Ergebnisse prüfen.

**Technischer Stand:** Java-21-Clean-Build in 7m 1s mit **179 Tests ohne Failure, Error oder Skip** bestanden; `git diff --check`, JAR-Version, V12 und Schematic-Ressourcen geprüft. JAR-SHA256: `a0c7d0f4a9fc6c68a72dd7e6c54c503a7889d417e04315febdb37eb699a1fc1b`. Paper 1.21.11/Java 21 und Paper 26.3/Java 25 bestehen jeweils V11→V12, beide Piloten und die isolierte Fundamentlage mit 25 Blöcken plus Luftkontrolle darüber. Beide Läufe haben saubere Shutdowns, keine neuen BlockLords-Fehler, keinen `Unsupported key`, keinen unerwarteten Fallback und keine späten FAWE-Ergebnisse. Integrität, Foreign Keys, alte Migrationszeilen und Fachdaten bleiben erhalten; beide neuen Tabellen sind leer. Nachweise in `verifier/runs/2026-12-01-v21-paper121-server.log` und `2026-12-01-v21-paper263-server.log`. Verworfene Testaufbau-/Snapshotprüfungen sind im `DEVLOG.md` dokumentiert und zählen nicht als bestanden. CI, Release, Deployment und sichtbare Abnahme stehen noch aus.
