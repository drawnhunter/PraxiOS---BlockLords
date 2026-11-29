# Verifier v14 — Bürgerrechte und Chat-Dorf

Zielversion: **0.2.10-alpha.2**, nach abgenommener 0.2.10-alpha.1 und geschlossenem #238. v13 bleibt unverändert.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle bisherigen und neuen Tests ohne Failure, Error oder Skip.
- V9→V10 erzeugt `player_chat_preferences` und verändert Dörfer, Landherr, Mitglieder oder offene Einladungen nicht. V1–V9 bleiben unverändert.
- `LANDHERR`, `GEFOLGSMANN` und `BUERGER` dürfen im Dorf bauen und normal interagieren; `ASYL` und Fremde bleiben eingeschränkt. Wildnis bleibt frei.
- Altparzellen-Besitz hat Vorrang vor der Dorfmitgliedschaft. Der bisherige Containerschutz bleibt unverändert.
- Ein Bürger kann den normalen `PlayerInteractEntityEvent` für einen Eisengolem mit Eisen ausführen; Villager-Handel bleibt möglich. Villager-Schaden und dekorative Objekte verwenden weiterhin die getrennte Schutzprüfung.
- Explosions-, Feuer-, Kolben-, Flüssigkeits-, Hopper- und Mob-Griefing-Schutz bleiben erhalten.
- Nach einem bestätigten Rollenwechsel erhält der online befindliche Zielspieler eine eigene Nachricht mit Dorf und neuer Rolle; Landherr-Meldung und Audit bleiben erhalten.
- `BURGER`, `BUERGER` und `BÜRGER` werden als `BUERGER` erkannt. Hilfe und Tab-Vervollständigung enthalten Mitgliederbefehle, Dorf-ID-Hinweis und Rollen.
- `/bl chat` zeigt nur Dörfer mit eigener Landherr-/Mitgliedschaft und verwendet echte Java-Aktionsitems. `/bl chat <Dorf-ID>` und `/bl chat auto` verwenden denselben Service.
- Die explizite Auswahl bleibt in V10 nach Reopen/Neustart erhalten. Kein Betreten oder Verlassen eines Claims ändert die Wahl.
- Ohne Auswahl gilt: genau ein eigenes Dorf, danach eindeutige Bürger-/Gefolgsmann-Hauptmitgliedschaft, danach genau ein Asyl-Dorf. Mehrdeutigkeit bleibt ohne Prefix statt zufällig zu wählen.
- Rollen kommen aus dem aktuellen Cache. Nach Austritt/Entfernung erscheint kein veralteter Prefix; persönliche Besitzdaten bleiben erhalten.
- `AsyncChatEvent` mit `HIGHEST` ergänzt den zuvor registrierten Renderer statt ihn zu ersetzen. Kein Abbruch, keine Dopplung, keine SQLite-Abfrage pro Chat-Nachricht.
- Fehlendes `chat.prefix-enabled` bedeutet `true`; `false` lässt die bisherige Nachricht unverändert.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit V9→V10, Befehlsregistrierung, keinem Pluginfehler, keinem späten FAWE-Ergebnis und sauberem Shutdown mit Exitcode 0.
- Keine neue Abhängigkeit und keine LuckPerms-Gruppensynchronisation. MockBukkit ist keine menschliche Chat-/Golem-Sichtabnahme.

## Live-Abnahme durch Alexander

1. Als Bürger im Dorf einen Block setzen und abbauen; mit einem Eisenbarren einen beschädigten Eisengolem heilen. Als Asyl/Fremder bleibt dies gesperrt.
2. Fremde Altparzelle, geschützten Container, Villager-Schaden und dekorative Objekte kontrollieren; Bürgerrechte dürfen diese Sperren nicht aufheben.
3. Bürger zum Gefolgsmann befördern: Landherr und Zielspieler erhalten jeweils eine verständliche Nachricht.
4. Einladungen nacheinander mit `BURGER`, `BUERGER` und `BÜRGER` auslösen; Hilfe und Tab-Vervollständigung prüfen.
5. `/bl chat` und Dorfmenü → **Chat-Dorf** öffnen, Dorf wählen und `[Dorf][Rang]<Name>` im Chat prüfen. `/bl chat <Dorf-ID>` und `/bl chat auto` kontrollieren.
6. Bei mehreren Dorfmitgliedschaften bewusst wechseln; durch Betreten eines anderen Claims darf sich der Prefix nicht verändern.
7. Nach Rollenwechsel muss die nächste Nachricht die neue Rolle zeigen; nach Austritt/Entfernung darf kein veraltetes Dorf erscheinen.
8. Nach Neustart muss eine bewusste Auswahl erhalten bleiben. Ohne Auswahl werden die dokumentierten Fallbacks geprüft.

Bedrock bleibt mittelfristig zurückgestellt. Das neue Bus-Thema bleibt bis zur ausdrücklichen Bestätigung offen; die vollständige Checkliste wird zusätzlich direkt im Chat geliefert.
