# Verifier v13 — Mitgliederverwaltung

Zielversion: **0.2.10-alpha.1**, Phase 2 gemäß `KONZEPT.md` v0.6. v12 bleibt unverändert erhalten.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle bisherigen und neuen Tests ohne Failure, Error oder Skip.
- Echte V8→V9-Migration erzeugt `member_invitations` und verändert bestehende Dörfer, Landherr, Bewohner, Missionen, Lager, Produktion und XP nicht.
- Einladungen sind nur `BUERGER` oder `ASYL`, persistent, ohne automatische Mitgliedschaft und ohne Zeitverfall. Doppelte pending Einladungen, Selbsteinladung und falsche Zielspieler werden sicher abgelehnt.
- Annahme schreibt Mitgliedschaft und Einladungsstatus atomar. Die vorhandene partielle Hauptmitgliedschafts-Einschränkung wird erneut geprüft; eine zweite Hauptmitgliedschaft über Dörfer hinweg schlägt fehl, ohne die andere Einladung zu erledigen.
- Nur Landherr lädt ein, widerruft, ändert Rollen und entfernt Mitglieder. Keine Landherr-Selbstentfernung; geordneter Transfer bleibt separat.
- Rollenwechsel und Entfernung benötigen Bestätigung. Austritt ist nach eigener Bestätigung möglich. `joined_at` bleibt bei Rollenwechsel erhalten.
- Entfernung/Austritt löscht nur die Mitgliedschaft, niemals Altparzellen, `block_ownership`, Lagerbestand oder Spielerinventar.
- Jede Schreibung aktualisiert den Dorfcache vor erneutem Öffnen; Missions- und bestehende Verwaltungsrechte lesen denselben Cache.
- Die bestehenden Wanderer-Retry-/Scan-Regeln bleiben aktiv; `VillageScanGateway` erlaubt einen deterministischen Test von veralteter/frischer Vermessung ohne Timing-Abhängigkeit, während `VillageScanner` weiterhin die reale Implementierung ist.
- Login zeigt höchstens eine Sammelmeldung mit Anzahl und `/bl invitations`, bei Offline-Spielern keine Meldung. Einladungen überleben Neustart und doppelte Klicks.
- Mitglieder-/Einladungslisten zeigen Namen, Rollen und Online-Status, respektieren Rechte und funktionieren über mehrere Seiten ohne Inventarüberlauf.
- Java-Menüs und Befehle verwenden denselben `MemberService`; `/bl accept <Dorf-ID>` und `/bl decline <Dorf-ID>` lösen die Dorf-ID gegen die offenen Einladungen des Spielers auf statt sie mit einer Einladungs-ID zu verwechseln. Bedrock wird mittelfristig zurückgestellt und nicht als visuell abgenommen behauptet.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V8→V9, Befehlsregistrierung, Selftest ohne späten Fehler und sauberem Shutdown.

## Live-Abnahme durch Alexander

1. Neues Bus-Thema nach Deployment. Im Dorfmenü `Mitglieder` öffnen, vorhandenen Landherr und Rollen prüfen.
2. Sofern ein zweiter Spieler verfügbar ist: Einladung als Bürger/Asyl senden, Zielspieler nimmt über `/bl invitations` an; Mitgliederliste und Rechte prüfen.
3. Rollenwechsel mit Bestätigung, Widerruf, Austritt und Entfernung nach Möglichkeit prüfen. Ohne zweiten menschlichen Spieler wird diese Live-Abnahme nicht durch MockBukkit ersetzt.
4. Persönliche Daten bleiben nach Austritt/Entfernung erhalten; keine Parzellenfunktion wird vor der separaten Folgeversion behauptet.
5. Das Thema bleibt bis zur ausdrücklichen Bestätigung offen. Anschließend folgt die separate Parzellen-Planung.
