# Verifier v29 — Bewohner-, Gebäude- und Menü-UX

Zielversion: **0.3.7-alpha.1**, Bus-Thema **#256**. Von Alexander mit „Top, Coding Frei!“ freigegeben. Holzfäller/Forstwirtschaft und neue Schematics folgen separat nach dieser Runde und vor Militär.

## Automatisierte Kriterien

- Hauptmenü: Produktion entfernt, Gebäude an ihrer Stelle. Produktion unter Dorfvorrat; Rücknavigation und direkter `/bl production`-Fallback bleiben.
- Seitenweise Gebäudeübersicht mit bestehendem Detailmenü; Bewohner→Arbeitsplatzgebäude→dasselbe Bewohnerdetail sowie Gebäudeliste→Gebäude→Liste.
- Bewohnermenü ohne Gebäudeeinträge und ohne doppelte Arbeiter. Jeder Bewohner einmal mit Bett, arbeitslos oder Beruf/Gebäude; Builder zusätzlich Auftrag/Status.
- Gebäude-Hover: reale Arbeitsplatzbelegung/Kapazität und Namen; reale Schlafplätze aus `BlueprintCatalog`, Bewohner über gespeicherte Bettpositionen. Keine physische Aufenthaltsbehauptung.
- Betten nur mit korrekter FOOT-/HEAD-Hälfte als vorhanden/frei; beschädigte und ungeladene Betten nicht als frei. Keine Chunk-Ladevorgänge durch Hoverdaten.
- Schlafstatus: `isSleeping` oder Pose SLEEPING vor Weg-/Timeoutprüfung. Kein Wegfehler, Materialverbrauch, Auftragsverlust oder FAWE; nach Aufwachen automatische Fortsetzung. Auto=false bleibt PAUSIERT.
- Wanderbegrenzung nur für registrierte lebende Villager im bestehenden Resident-Scan. Distanz zum nächsten tatsächlichen Claim-Chunk, konfigurierbarer Soft-/Hard-Puffer, Pathfinding beziehungsweise sichere auditierte Notfallrückholung mit Cooldown.
- Schlafende/tote/nicht geladene/transportierte Villager sowie unregistrierte Entities werden nicht bewegt. Rückziel Arbeitsplatz/Bett/Meeting-Point/Glocke nur innerhalb desselben Dorfs und in geladenen Chunks. Keine neuen Chunks durch Safe-Location-Suche.
- Alte Config ohne Wander-Keys: enabled=true, Soft=32, Hard=96, Hard-Return=true, Cooldown=100; ungültige Hard<=Soft-Konfiguration wird abgelehnt. Produktiv-Config bleibt bytegleich, Defaults kommen aus dem Code.
- Kein Builderwechsel nach manuellem Stopp, keine neue Migration, Abhängigkeit, Schematic-/Kosten-/Produktionsformeländerung. V13 ohne V14.
- Java-21-Clean-Build mit erwarteten **217 Tests ohne Failure/Error/Skip**, `git diff --check`, Fat-JAR und unveränderte Schematic-Ressourcen.
- Paper 1.21.11/Java21 und 26.3/Java25: bestehende Rezept-/Event-/Blockdatenmatrix und 99 Blöcke/125 Positionen. Keine Client-/Sichtabnahme durch den Verifier.

## Live-Abnahme durch Alexander

1. Hauptmenü: Produktion verschwunden, Gebäude vorhanden. Vorrat→Produktion→Zurück führt zum Vorrat; `/bl production` bleibt nutzbar. Gebäude→Detail→Zurück und Seitenwechsel prüfen.
2. Bewohner: keine Gebäude/Duplikate. Arbeitsloser und angestellter Villager zeigen Bett und Job/Gebäude; Builder zeigt Auftrag/Status. Bewohner→Arbeitsplatz→Zurück kehrt zum selben Bewohner zurück.
3. Gebäude-Hover: freie/belegte Arbeitsplätze und Namen; Wohnhaus/Farm zeigt reale freie/belegte Betten. Ein Bett entfernen: beschädigt statt frei. Chunk entladen: kein falscher Freiplatz.
4. Schlafender Builder: Status **Schläft – arbeitet nach dem Aufwachen weiter**, kein Wegfehler oder Materialverbrauch. Nach dem Aufwachen automatische Fortsetzung; Auto=false bleibt verbindlich.
5. Registrierten Villager über Soft-/Hard-Grenze führen: Rückweg beziehungsweise eine auditierte sichere Rückholung, kein Teleport-Loop. Unregistrierter Villager/Wandering Trader bleibt unverändert. Schlafender Villager wird nicht bewegt.
6. Regression: automatische FIFO-Auftragskette, Sneak/Hammer/manuelle Hilfe und ausdrücklicher OP-FAWE bleiben getrennt.

**Technischer Stand:** Erster gezielter Lauf mit 54 relevanten Tests hatte drei neue Assertionsfehler. MockBukkit-Pose ist nicht `isSleeping`; Schlaf wird nun über `isSleeping` oder Pose erkannt. Bett-/Rückkehrtests laden ihre Mock-Chunks ausdrücklich. Anschließend zeigte ein erster vollständiger Build mit 217 Tests zwar 0 Failures/Errors, aber **1 Skip** beim Schlaftest und zählt deshalb nicht als bestandener Gesamtnachweis. Durch Umwandeln des Mock-Abbruchs in einen AssertionError wurde `BlockMock.isPassable()` im nicht implementierten Wake-Navigationstest sichtbar. Der Builder besitzt nun eine interne testbare Schlafbedingung; nach simuliertem Aufwachen wird derselbe echte `ActiveConstructionService.builderStep` wie im NPC-Tick ausgeführt und ein realer Folgeblock geprüft, ohne Mock-Navigation. Der gezielte Schlaftest ist anschließend mit **1 Test, 0 Failures, 0 Errors, 0 Skips** bestanden. Finaler Java-21-Clean-Build in 7m 13s bestanden: **217 Tests, 0 Failures, 0 Errors, 0 Skips**, `git diff --check` grün. JAR-SHA256 `c62814424ae58ada0069d91e27571fd1324d56e42921d8ac1199b43f56545132`. Fat-JAR/Version/Permission, V13 ohne V14, `BuildingBed` und unveränderte Schematic-Ressourcen geprüft. Nachweis: `verifier/runs/2026-12-02-v29-build.log`. Beide Paper-Läufe, CI, Release und Produktivnachweis werden erst nach tatsächlichem Ergebnis ergänzt.
