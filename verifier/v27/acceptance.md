# Verifier v27 — FAWE-Rechte und Builder-only-Sneak

Zielversion: **0.3.5-alpha.1**. Umsetzung der letzten FAWE-/Sneak-Rückmeldung aus #252; neues Thema **#253**. #252 ist mit dem bestätigten Hammerumfang geschlossen. Keine neue Migration, Abhängigkeit, Schematic- oder Kostenänderung.

## Automatisierte Kriterien

- `/bl build fawe` verlangt `blocklords.fawe` (plugin.yml `default: op`). `ConstructionService.startFaweAutomatic` prüft die Permission selbst, schreibt `ADMIN_FAWE_AUTOBUILD` und verwendet danach den bestehenden aktiven FAWE-Batchpfad.
- Parameterloses `/bl build auto` besitzt keinen FAWE-Fallback mehr. Es benötigt eine ausgewählte Baustelle und einen zugewiesenen Builder und nutzt `BuilderService.startSelectedAutomatic`; ohne Builder keine Welt-/Materialänderung.
- `/bl build auto <Bauhütten-ID> true|false` bleibt unverändert. Deaktiviertes Bauhütten-Auto wird weder durch normalen `auto`- noch durch Sneak-Zugriff umgangen.
- Sneak+Rechtsklick ohne zugewiesenen Builder erzeugt keinen FAWE-Batch und keinen Baublock. Mit aktivem Builder pausiert es nur den NPC-Auftrag; Zuweisung und persistenter Auto-Schalter bleiben erhalten. Erneutes Sneak setzt ausschließlich über den BuilderService fort.
- Ein echter BUILDER-Arbeiter, eine echte Bauhütte und eine echte Auftragszuweisung bestätigen Pause, Fortsetzen und `auto=false` ohne zusätzliche FAWE-Batches.
- Das normale Baustellenmenü enthält kein `Automatisch bauen`/FAWE mehr. `fawe` erscheint in der Tab-Vervollständigung nur mit Permission; normale Builder-Unterbefehle bleiben verfügbar.
- Bestätigte Hammerfokus-, Rezept-, Überlappungs-, Werker-/Tür- und Alt-Hammer-Funktionen bleiben unverändert.
- Java-21-Clean-Build mit **205 Tests ohne Failure/Error/Skip**, `git diff --check`, Fat-JAR, V13, fehlende V14, Permission im plugin.yml und unveränderte Schematic-Ressourcen.
- Paper 1.21.11/Java 21 und 26.3/Java 25 bestehen weiterhin Rezept, Crafting-/Brennstoffschutz, Werker-/Tür-Blockdaten und komplette Bauhütte mit 99 Blöcken/125 Positionen. Keine Client-/Sichtabnahme durch den externen Verifier.

## Live-Abnahme durch Alexander

1. Als normaler Nicht-OP ohne `blocklords.fawe`: `fawe` darf weder im Baustellenmenü noch in der Tab-Vervollständigung erscheinen. `/bl build fawe` wird verweigert und `/bl build auto` ohne Builder startet keinen FAWE-Batch.
2. Ohne zugewiesenen Builder Sneak+Rechtsklick verwenden: nur Hinweis, kein FAWE und kein automatischer Gebäudeabschluss.
3. Mit zugewiesenem Builder und aktiviertem Bauhütten-Auto: Sneak pausiert nur den Villager; erneutes Sneak setzt ihn fort. Hammer und manuelle Hilfe bleiben unabhängig möglich.
4. Bauhütten-Auto deaktivieren: Sneak darf weder Builder noch FAWE starten. Zuweisung, Fortschritt und Material bleiben erhalten.
5. Als OP beziehungsweise mit `blocklords.fawe`: `/bl build fawe` funktioniert ausdrücklich für Entwicklung/Notfall und erscheint als `ADMIN_FAWE_AUTOBUILD` im Audit. Keine normale Menüfunktion wird daraus abgeleitet.

**Technischer Stand:** Gezielte Tests bestehen für echten Builder-only-Sneak inklusive Auto=false, FAWE-Verbot ohne Builder, Permission/OP-Pfad, Menüentfernung und Tab-Sichtbarkeit. Vollständiger Java-21-Clean-Build in 2m 11s bestanden: **205 Tests, 0 Failures, 0 Errors, 0 Skipped**, `git diff --check` grün; JAR-SHA256 `852d85da7998bfb01d2d12d40ac7b03238ee3b0b0c0ab8cc162f072893d03d8a`, Build/Dist hashgleich. `verifier/runs/2026-12-02-v27-build.log` und `verifier/v27/check.sh` prüfen außerdem Fat-JAR, Permission, V13, fehlende V14 und unveränderte Schematic-Ressourcen. Paper 1.21.11/Java 21 bestanden: Rezept-/Event-/Blockdatenprüfung, `PASTE-8b9852eb` mit 99 Blöcken/125 Positionen in 3651 ms, TPS 19,8/19,8/19,8 und sauberer Shutdown. Paper 26.3/Java 25 bestanden: dieselbe Matrix, `PASTE-71b3465c` mit 99 Blöcken/125 Positionen in 908 ms, TPS 20,0/20,0/20,0 und sauberer Shutdown. Beide Datenbanken bleiben V13, integral und Foreign-Key-frei; Fachdaten außerhalb erlaubter Produktionslaufzeit sind unverändert. Nachweise: `verifier/runs/2026-12-02-v27-paper121-server.log` und `2026-12-02-v27-paper263-server.log`. Keine Client-/Sichtabnahme durch den externen Verifier.

**CI, Release und Produktiv bestanden:** CI `46838586032` und Prerelease `v0.3.5-alpha.1` auf Code-Commit `5e0abfdc231adcedf688020dbcdf5cb964334b80`; Build/Dist/öffentlicher Download/Remote-Upload/Produktiv hashgleich mit `852d85da7998bfb01d2d12d40ac7b03238ee3b0b0c0ab8cc162f072893d03d8a`. Neustart nach 60 Sekunden Ankündigung und `save-all`, alpha.3 als `BlockLords-0.3.4-alpha.3.jar.bak-20261202-v0351` erhalten. Paper 26.3/Java 25 meldet per RCON 0.3.5-alpha.1, beide Dörfer ACTIVE, TPS 20,1/20,1/20,1. Keine neue Migration, kein `Unsupported key`, kein Legacy-Fallback und keine BlockLords-Exception. Pre-/Post-Snapshot V13, integral/Foreign-Key-frei, Config bytegleich, alle 24 Bewohnerdatensätze zeilenidentisch, keine offenen Baustellen/Queue-/Builderaufträge und Auto-Schalter #18 erhalten. Drei reguläre Buchungen (+2 Nahrung, −2 Unterhalt, +3 Stein) sind exakt mit Bericht, Produktionssummen und Lager abgeglichen. Details: `verifier/runs/2026-12-02-v27-production.log`. Die sichtbare Java-Abnahme durch Alexander in **#253** steht weiterhin aus.
