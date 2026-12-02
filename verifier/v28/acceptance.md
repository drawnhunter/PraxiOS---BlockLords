# Verifier v28 — automatische Builder-Auftragskette

Zielversion: **0.3.6-alpha.1**, Bus-Thema **#254**. Aus der bestätigten 0.3.5-Live-Runde hervorgegangener Folgepatch. #253 ist mit dem tatsächlich bestätigten Umfang scoped geschlossen; der Nicht-OP-Sicht-/Permissionstest wurde bewusst ausgelassen.

## Automatisierte Kriterien

- Geführter Start, `/bl build auto` ohne vorhandene Zuweisung und Auto-Schalter auf true verwenden einen gemeinsamen automatischen Dispatcher. Nur freie BUILDER-Arbeiter desselben Dorfs aus Auto-aktivierten Bauhütten werden ausgewählt.
- Auswahl und Insert erfolgen in derselben SQLite-Transaktion. Vorhandene Site-/Worker-Zuweisungen und UNIQUE-Regeln verhindern Doppelvergaben; manuelle Zuweisungen werden nicht ersetzt.
- Pro Dorf läuft höchstens eine automatische Vergabesequenz. Nach jedem Callback wird die älteste verfügbare Site erneut bestimmt; Worker werden aufsteigend nach ID ausgewählt. Überlappende Start-/Auto-/Abschlussereignisse dürfen die FIFO-Reihenfolge nicht vertauschen.
- Nach tatsächlich gespeichertem NPC-Abschluss löst ein Erfolgs-Callback die Folgevergabe aus. `completing` und laufende FAWE-Batches sind ausgeschlossen; kein Doppelabschluss oder vorzeitiger Wechsel.
- Offline auslösender Spieler: `feedback=null` bleibt zulässig. Die Folgezuweisung verwendet verantwortliche UUID/Auditnamen und keinen erfundenen Online-Spieler; kein Offline-/Nachholbau und kein neues Neustartverhalten.
- Auto=false bleibt je Bauhütte verbindlich. Manuelle Zuweisung bleibt möglich, Sneak nur für den zugewiesenen Builder und ohne Auto-Bypass. Bestehende Meldung nennt die Hütte des zugewiesenen Builders.
- Kein Kandidat: Anleitung/Kiste/Fortschritt bleiben unverändert; verständlicher Hinweis ohne Fehlermeldungsflut bei automatischer Kette.
- `/bl build fawe` bleibt permissionbasiert/auditiert und löst keine NPC-Zuweisung aus. Kein normaler FAWE-Fallback.
- `BUILDER_AUTO_ASSIGNED` enthält Site, Worker und Bauhütte. Gleiche Queue, Materialformel, NPC-Einzelblöcke, manuelle Hilfe und Hammerfunktionen.
- Keine neue Migration, Abhängigkeit, Schematic- oder Kostenänderung. V13 bleibt, V14 fehlt; beide Schematic-Ressourcen bleiben hashgleich.
- Java-21-Clean-Build mit erwarteten **210 Tests ohne Failure/Error/Skip**, `git diff --check`, Fat-JAR und Version/Permission geprüft.
- Paper 1.21.11/Java 21 und 26.3/Java 25: Rezept, Crafting-/Brennstoffschutz, Werker-/Tür-Blockdaten und komplette Bauhütte mit 99 Blöcken/125 Positionen. Keine Client-/Sichtabnahme durch den externen Verifier.

## Live-Abnahme durch Alexander

1. Bauhütte #18 für den Test ausdrücklich auf Auto=true setzen; vorherigen false-Zustand nicht durch den Agenten ändern. Eine bestückte Baustelle über **Anleitung starten** starten: freier Builder wird ohne manuelle Zuweisung übernommen, Meldung/Audit nennen Worker, Site und Hütte; kein FAWE-Batch.
2. Zwei wartende Baustellen und nur einen freien Auto-Builder: älteste Site zuerst. Nach gespeichertem Abschluss übernimmt derselbe freie Builder automatisch die nächste Site. IDs/Reihenfolge und exakte Materialbuchung prüfen.
3. Zwei freie Auto-Builder und zwei wartende Sites: eindeutige Verteilung nach Site-/Worker-ID, kein Worker auf zwei Sites. Falls gewünscht zweiten Auto-Hüttenarbeiter verwenden; #24/#25 haben derzeit keine Builder und sollen nicht als verfügbar gemeldet werden.
4. Auto=false der betroffenen Hütte: keine neue automatische Auswahl/Fortsetzung; manuell zugewiesener Builder bleibt pausiert, Sneak startet keinen Bypass. Andere Hütten bleiben unabhängig.
5. Hammer/manuelle Hilfe während NPC-Bau sowie `/bl build fawe` an ausdrücklich gewählter Testbaustelle als Regression; keine NPC-Doppelzuweisung durch FAWE und weiterhin `ADMIN_FAWE_AUTOBUILD`.

**Technischer Stand:** 29 gezielte Tests bestanden. Dabei wurde eine reale FIFO-Race überlappender Dispatch-Anfragen gefunden und durch eine serielle, nach jedem Callback neu priorisierte Vergabe pro Dorf behoben. Verworfene Testaufbauten waren zunächst READY statt BUILDING im Repositorytest sowie ein asynchroner Gebäude-Cache im Offline-Kettentest. Vollständiger Java-21-Clean-Build in 3m 29s mit **210 Tests, 0 Failures, 0 Errors, 0 Skipped** bestanden; `git diff --check` grün. JAR-SHA256 `675f453319ced4b2adbbcf22b57823dff60385cdc82f3c79085508d17f1e88b7`, Build/Dist hashgleich. Fat-JAR, Version, FAWE-Permission, V13/keine V14 und Schematic-Hashes geprüft. Paper 1.21.11/Java 21 bestanden: `PASTE-42654dde`, 99 Blöcke/125 Positionen in 4541 ms, TPS 18,5/18,5/18,5, sauberer Shutdown. Paper 26.3/Java 25 bestanden: `PASTE-9909d80a`, 99 Blöcke/125 Positionen in 1647 ms, TPS 19,7/19,7/19,7, sauberer Shutdown. Beide Datenbanken V13, integral/Foreign-Key-frei, keine unerlaubten Fachdatenänderungen. Nachweise: `verifier/runs/2026-12-02-v28-build.log`, `2026-12-02-v28-paper121-server.log` und `2026-12-02-v28-paper263-server.log`. CI, Release und Produktivnachweis werden erst nach tatsächlichem Ergebnis ergänzt.
