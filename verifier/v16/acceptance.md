# Verifier v16 — sichtbare Chunk-Außengrenzen und Chat-Farbfix

Zielversion: **0.3.0-alpha.2**, auf dem produktiv nachgewiesenen Stand 0.3.0-alpha.1 und offenem Bus-Thema #240. v15 bleibt historisch unverändert.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle Tests ohne Failure/Error/Skip.
- `ChunkBorderGeometry` verwendet gespeicherte Claim-Chunks und korrekte Blockgrenzen auch bei negativen Koordinaten.
- Nur Außenkanten zu Wildnis oder einem anderen Dorf werden erzeugt. Kanten zwischen Chunks desselben Dorfes fehlen; eine gemeinsame Kante zweier Dörfer erscheint nur einmal.
- Segmente außerhalb der konfigurierten horizontalen Sichtweite fehlen. Die Ergebnisse sind nach Entfernung sortiert, damit das Partikelbudget zuerst die nächstgelegenen Grenzen verwendet.
- `ChunkBorderService` liest ausschließlich den Main-Thread-Cache. Keine Datenbankabfrage, kein Höhen-/Blockscan, kein Chunk-Load und keine Weltänderung durch die Anzeige.
- Rote `Particle.DUST`-Punkte werden nur dem jeweiligen Spielerclient gesendet. Drei niedrige Lagen relativ zur Spielerhöhe bilden eine lokale Partikelwand; ein konfiguriertes Maximum pro Spieler und Aktualisierung wird erzwungen.
- Standard: aktiviert, 12 Blöcke Sichtweite, Aktualisierung alle 10 Ticks, höchstens 600 Partikel pro Spieler und Aktualisierung. Alte Configs erhalten diese Defaults; ungültige Zahlen werden verständlich abgelehnt.
- `/bl border` benötigt einen Spieler und schaltet die persönliche Anzeige bis zum erneuten Umschalten oder Serverneustart aus/ein. Global deaktivierte Anzeige verändert keine Spieler- oder Claimdaten.
- Reload ersetzt den Timer kontrolliert; Shutdown stoppt ihn. Neue Claims werden über den vorhandenen aktualisierten Cache ohne eigene Datenbankabfrage sichtbar.
- Ungfärbte Chatnachrichten erhalten Weiß als Fallback statt der dunkelgrauen Prefix-Farbe. Explizite Farben des bisherigen Renderers bleiben erhalten; ohne Dorf-/Prefixauswahl bleibt die Originalkomponente unverändert.
- Keine Änderung an Claim-Kosten, Schutzrechten, Parzellen, Kistenkarte oder Schema V11. Keine neue Abhängigkeit und keine Behauptung einer Bedrock-Sichtabnahme.
- Echter Paper-1.21.11-/FAWE-Lauf: alpha.2 aktiviert, `/bl border` und bisherige Befehle registriert, kein Pluginfehler, FAWE-Selftest ohne spätes Ergebnis nach mindestens 32 Sekunden und sauberer Shutdown mit Exitcode 0.
- MockBukkit-/Geometrietests und ein Konsolenlauf sind keine menschliche Partikel- oder Chatsichtabnahme.
- Eine spätere Webseiten-/Regionskarte ist ein separates Projekt und kein Bestandteil dieser Version.

## Live-Abnahme durch Alexander

1. An mehreren Seiten eines Dorfes an die äußere Grenze gehen: Ab etwa zwölf Blöcken erscheint eine rote, abschnittsweise Partikelwand. Es entstehen keine echten Blöcke oder Weltänderungen.
2. Weiter als zwölf Blöcke entfernen: Die Linie verschwindet nach der kurzen Aktualisierung. Wieder annähern: Sie erscheint erneut und folgt dem sichtbaren Randabschnitt.
3. Innerhalb eines zusammenhängenden Dorfes dürfen keine internen 16×16-Gitterlinien erscheinen. An einer Grenze zweier Dörfer darf sich die Linie nicht doppelt überlagern.
4. `/bl border` ausführen: Die eigene Anzeige verschwindet; erneutes Ausführen stellt sie wieder her. Andere Spieler werden durch diesen persönlichen Schalter nicht verändert. Nach einem Serverneustart ist der Standard wieder aktiv.
5. Einen bestätigten neuen Chunk claimen: Die Außenlinie folgt nach Cache-Aktualisierung dem neuen Rand. Die Anzeige selbst claimt nichts und bucht keine Smaragde.
6. Eine normale ungefärbte Chatnachricht senden: Nachrichtentext bleibt weiß; Dorf- und Rangfarben bleiben sichtbar. Bestehende bewusst eingefärbte Chatbestandteile dürfen nicht überschrieben werden.
7. TPS und Konsole während Annäherung, Bewegung und Schaltertests beobachten: keine BlockLords-Exceptions oder auffällige Lastspitzen.

Das bestehende Bus-Thema #240 bleibt bis zu Alexanders Bestätigung offen. Die Sichtabnahme wird zusätzlich direkt im Chat geliefert. Bedrock bleibt zurückgestellt.
