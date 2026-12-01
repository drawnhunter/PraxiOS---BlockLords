# Verifier v26 — 0.3.4-alpha.3 Nahbereichs-Fokus-Hotfix

Zielversion: **0.3.4-alpha.3**. Behebt ausschließlich den in alpha.2 live reproduzierten Ausfall des Bauhammers bei nicht geliefertem beziehungsweise nicht zum Bauplan gehörendem Klickziel. Rezept, Überlappungssperre, Werker-/Tür-Normalisierung, Queue, Kostenformel, NPC-/FAWE-Bau und V13 bleiben unverändert. #252 bleibt offen; v24/v25 bleiben historisch erhalten.

## Automatisierte Kriterien

- Ein direkt angeklickter Block einer aktiven Baustelle hat immer Vorrang und wählt diese Baustelle. Der bisherige Hologramm-`BlockDisplay`-Pfad über `construction_guide`-PDC bleibt erhalten.
- Liefert der Client kein verwertbares Planziel oder trifft er nicht zum Plan gehörenden Untergrund, wird die eindeutig nächstgelegene aktive Baustelle in derselben Welt bis zu einer echten Abstand von höchstens 8 Blöcken zur Planfläche verwendet.
- Der Abstand wird zur vollständigen 3D-Block-Bounding-Box berechnet, nicht nur zum Anker. Stehen mehrere Baustellen innerhalb der Messgrenze exakt gleich nahe, wird ohne Welt-, Auswahl- oder Materialänderung abgelehnt. Außerhalb der Reichweite geschieht ebenfalls nichts.
- Es gibt keine Rückkehr zur unbeschränkten globalen/letzten Menüwahl. Der verwendete Baustellenfokus erscheint zusätzlich als `Baustelle #ID · Verbaut: x/y` in der Actionbar.
- Alte ID-Hämmer bleiben kompatibel. Schutzrechte, Cooldown, Materialverbrauch, Sneak-Pause/Fortsetzen und Bauhütten-Auto-Schalter bleiben unverändert.
- Java-21-Clean-Build mit **202 Tests ohne Failure/Error/Skip**, `git diff --check`, Fat-JAR, V13, fehlende V14 und unveränderte Schematic-Ressourcen.
- Paper 1.21.11/Java 21 und 26.3/Java 25 bestehen weiterhin Rezept, Crafting-/Brennstoffschutz, Werker-/Tür-Blockdaten und komplette Bauhütte mit 99 Blöcken/125 Positionen. Keine Behauptung einer Client- oder Sichtabnahme durch den externen Verifier.

## Live-Abnahme durch Alexander

1. An einer neuen geführten Baustelle direkt davor, aber außerhalb ihrer gespeicherten Blockpositionen stehen. Mit dem universellen Hammer ins Leere, auf ein Hologramm und auf den Untergrund klicken. Die eindeutig nahe Baustelle muss fokussiert werden und bauen; die Actionbar muss ihre ID zeigen.
2. Dieselbe Baustelle aus mehreren Richtungen im Nahbereich prüfen. Ein direkter Treffer auf ein bereits gesetztes Baustellenblock bleibt vorrangig. Kein Klick aus großer Entfernung darf bauen.
3. Mit zwei benachbarten Baustellen von jeweils eindeutig näherer Seite arbeiten. Bei gleich nahen Baustellen darf nicht zufällig eines gewählt werden; Fehlermeldung statt Welt-/Materialänderung.
4. Sneak+Rechtsklick im Nahbereich pausiert und setzt fort; mit Builder und deaktiviertem Bauhütten-Auto weiterhin kein FAWE-Bypass.
5. Keine erneute große Rezept-/Werker-/Tür-Runde nötig, sofern keine Änderung beobachtet wird. Diese Funktionen wurden in den vorherigen Runden beziehungsweise durch den externen Paper-Verifier bestätigt.

**Technischer Stand:** Der neue Fokuscode und Tests für Nahbereich, zu große Entfernung und Gleichstand sind implementiert. Ein verworfener Versuch fehlte zunächst nur der Java-Import `Location`; danach bestehen **33 gezielte Tests** den vollständigen Hotfix-Bereich. Der vollständige Build bestand mit **202 Tests ohne Failure/Error/Skip** in 10m 54s. JAR-SHA256 `a666964667dd49378bd14d6f13f6103bd289330a98cd074ec92222c773aa18ba`; Build/Dist hashgleich. Details in `verifier/runs/2026-12-01-v26-build.log`.

**Paper bestanden:** 1.21.11/Java 21 mit `PASTE-782aaf50`, 99 Blöcke in 4421 ms, 125 Positionen und TPS 19,0/19,0/19,0; 26.3/Java 25 mit `PASTE-6644bc1b`, 99 Blöcken in 2517 ms, 125 Positionen und TPS 18,6/18,6/18,6. Beide bestehen Rezept, Crafting-/Brennstoffschutz und Werker-/Tür-Blockdaten; sauberer Shutdown, V13 integral/Foreign-Key-frei und keine Fachdatenänderung außerhalb erlaubter Produktionslaufzeit. Nachweise in `verifier/runs/2026-12-01-v26-paper121-server.log` und `2026-12-01-v26-paper263-server.log`. CI, Release und Produktivnachweis werden erst nach ihren tatsächlichen Ergebnissen ergänzt.
