# Verifier v12 — Sichtbare Zyklusinfo und Ressourcen-Detailmenüs

Zielversion: **0.2.9-alpha.4**. v11 bleibt unverändert erhalten.

## Automatisierte Kriterien

- Java-21-Clean-Build und `git diff --check` bestehen; alle bisherigen und neuen Tests ohne Failure, Error oder Skip.
- Die Arbeitszyklus-Erklärung ist nicht nur `content` für Bedrock, sondern ein echtes `BOOK`-Aktionsitem in der Java-Chest-GUI. Es zeigt 300 Sekunden, 50 % Offline-Ertrag und das Ende der Offline-Gutschrift nach vier Stunden.
- Ein Klick auf eine Produktionsressource öffnet nicht sofort den Vorrat, sondern deren Detailmenü. Zurück führt erneut zur Produktionsübersicht.
- Vor Lagerlimit erzeugt, eingelagert, Verbrauch, nicht eingelagert und Bestand/Limit haben jeweils eigene erklärende Items.
- Nahrung erklärt 4 Nahrung/6 Weizen je Bauer und vollem Zyklus, Arbeiterverbrauch sowie ausdrücklich, dass kein echtes NPC-Backen erforderlich ist.
- Smaragd erklärt 25 % Chance je Minenarbeiter/vollem Zyklus, dass 0 normal ist und dass Offline-Ertrag und Chancen halbiert sind. Keine garantierte regelmäßige Einnahmequelle behaupten.
- Andere Ressourcen ohne Produktionslinie erhalten einen ehrlichen Hinweis statt erfundener Regeln.
- Bestehende Netto-Titel, Pausengründe, alte V8-Berichte, Spieler-/Logger-Gleichheit und atomare Wanderer-/Scan-Tests bleiben bestehen.
- Echter Paper-1.21.11-/FAWE-2.16.3-Lauf mit alpha.4, V8, Befehlen, Selftest, keinem späten Fehler und sauberem Shutdown.

## Abnahme durch Alexander

1. `/bl production`: Buch „Arbeitszyklen verstehen“ ist auf Java sichtbar und verständlich.
2. Ressourcen anklicken: Detailwerte und Herkunft/Einflussmöglichkeiten sind verständlich; Zurück funktioniert. Insbesondere Nahrung und Smaragd prüfen.
3. Keine Änderung an Lagerbestand, Produktion oder Wanderern durch reine Menünavigation.
4. Bedrock ist von Lex mittelfristig zurückgestellt und wird nicht als aktuell visuell abgenommen behauptet. #235 wird erst nach der Java-Bestätigung geschlossen; die nächste Runde geht danach wieder zum Konzept über.
