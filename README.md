# BlockLords

Kooperatives Dorf-Aufbau-, Claim-, Wirtschafts-, Diplomatie- und Wettkampfsystem für **Paper 1.21.11 und Java 21**. Entwickelt für den PraxiOS-Familien-SMP auf einem OnePlus mit Termux.

Die verbindliche Spiel- und Architekturentscheidung steht in [KONZEPT.md](KONZEPT.md) **v0.7**. Änderungen und der tatsächliche Verifizierungsstand stehen in [DEVLOG.md](DEVLOG.md).

## Aktueller Stand: 0.3.8-alpha.1 (Phase 2)

Enthalten:

- reproduzierbarer Java-21-Build mit Gradle-Wrapper und GitHub-CI,
- validierte `config.yml` und versionierte SQLite-Migrationen,
- SQLite-Backups inklusive Android-/Termux-Natives,
- Dorfglocke und Rathaus-Basis-GUI,
- Gründungsquest mit Wohnraum, Nahrung und Arbeitsplatz,
- einmaliges Gründungspaket und kostenlose erste Dorfgründung,
- Dorfnamensprüfung, globale Chunk-Claims und Überlappungsschutz,
- Schutz für Blöcke, Container, Entities, Explosionen, Feuer, Kolben, Flüssigkeiten, Hoppers, Eimer und Mob-Griefing,
- Altparzellen-Registrierung und ereignisbasierte Besitzerzuordnung für neue Blöcke,
- Audit-Log, Admin-Bypass, Dorftransfer und bestätigte Dorfauflösung,
- Ruhezustand bei Inaktivität ohne Schutzverlust; `decay.enabled: false` deaktiviert Zerfall vollständig,
- Java-Chest-GUI, native Floodgate-Formulare und Befehle als Fallback,
- gestaffelte Dorfvermessung für Bewohner und Betten in geladenen Chunks,
- clientseitige Blaupausen-Vorschau, Materialbeiträge mehrerer Spieler und berechtigter FAWE-Test-/Notfallbau,
- Rathaus, Wohnhaus I/II, Bauhütte, Farm I/II, Mine I/II, Lagerhaus, Bibliothek und vorerst die Legacy-Schmiede,
- virtueller Vorrat mit physischer Ein-/Auszahlung, Kapazitätsgrenzen ohne Ressourcenverfall,
- Arbeiterzuweisung für Farm und Mine in beiden Stufen mit zeitbasierter Online-/Offline-Produktion,
- Dorf-XP, Level 1–10 sowie Bibliotheksforschung für Wohnhaus II, Farm II und Mine II,
- persönliche und gemeinsame Missionen mit echtem Fortschritt und einmaliger Dorf-XP,
- Einwanderung mit sichtbarem Wartezyklus, bewusster Aufnahme, Bett-POI und eindeutigen Bewohneridentitäten,
- Produktionsbilanz mit geplanten und tatsächlich akzeptierten Erträgen, Nahrungsverbrauch und Pausengründen,
- gemeinsame Aktionsmenüs für Lager, Baupläne, Baustellen, Arbeiter, Forschung, Missionen, Einwanderung, Produktion sowie Mitglieder und Einladungen.

**Bewusste Grenzen:** Mehr-Dorf-Claims bleiben vorerst gesperrt. Persönliche Parzellen verwenden zugewiesene Claim-Chunks; keine automatische Block-/Gebäude-Beanspruchung. Militär, Diplomatie, reguläre Kriege und der bestätigte Herrschaftskampf folgen in Phasen 3–4.

### Neuerungen in 0.3.8-alpha.2 (produktiv, Live-Abnahme #257 offen)

- **Eindeutige Builder-Namen:** Spielermeldungen verwenden Name und Bewohnernummer wie Olaf #24; interne Worker-IDs erscheinen nur noch ausdrücklich gekennzeichnet im Audit.
- **Fester Bauposten:** Ein sicherer Außenposten je Baustelle statt wechselnder Standplätze. Die horizontale Reichweite wird einmal aus dem weitesten Modellblock bestimmt, Zielhöhe ist unbegrenzt. Ein temporäres priorisiertes Paper-Movement-Goal hält den Posten und wird bei Pause/Schlaf/Abschluss entfernt. Kein Welthöhen-Scan oder automatisches Teleportieren; bewusstes Rufen bleibt möglich. Path-Timeout standardmäßig 600 Ticks.
- **NPC-Kollisionsschutz:** Standplatz-Hitbox und reale Villager-Hitbox werden gegen den nächsten Zielblock geprüft. Bei Überschneidung oder unsicherem Stand wird ohne Blockverbrauch oder Schaden pausiert; danach erfolgt ein bewusster Rückruf an denselben Posten.
- **Türfix:** Öffnen und Redstone-Power einer korrekt gebauten Tür setzen Fortschritt und Hologramme nicht mehr zurück; falsche strukturelle Blockdaten bleiben blockiert.
- **Forschung mit Bibliothek:** Der Katalog ist erst nach dem Bibliotheksbau erreichbar; Bibliothekskiste und Dorfmenü öffnen denselben Katalog. Bestehende Projekte und V14 bleiben unverändert.
- **Prüfstand:** Java-21-Clean-Build mit **234 Tests ohne Failure/Error/Skip**, JAR-SHA256 `60ebbae4bd293b321e1cd03aefaad4245f826f277e5ed560ca9e6a80a2d7db27`. **Beide Paper-Matrizen bestanden:** 26.3/Java25 mit 21,3036 und 1.21.11/Java21 mit 21,2980 Blöcken echtem NPC-Laufweg. Fester Posten über den gesamten Bau, Kollisionspause ohne Block/Tod mit manuellem Rückruf, Tür-Wiederstart, jeweils 455 BUILDER-Blöcke/1452 Positionen plus Reservekiste, exakte Kosten und Goal-Freigabe; V14 integral/Foreign-Key-frei und genau ein Abschluss je Lauf. CI `47063252177` und Prerelease `v0.3.8-alpha.2` auf `31b1c7588fd1d58c2e3a5396f57577ba4aa0e13b`; Build/Dist/Download/Produktiv hashgleich. **Produktiv bestanden:** beide Dörfer ACTIVE, V14/24 Bewohner/35 Gebäude/eine Sammelbaustelle erhalten, keine neuen Audits, Produktionsbuchungen oder Bewohneränderungen; Config bytegleich. Live-Abnahme #257 offen. Details in `verifier/v31/acceptance.md` und `verifier/runs/2026-12-03-v31-production.log`.

### Neuerungen in 0.3.8-alpha.1 (produktiv, Live-Abnahme #257 offen)

- **Zehn echte Modelle:** Rathaus, Wohnhaus I/II, Bauhütte, Farm I/II, Mine I/II, Lagerhaus und Bibliothek werden aus Alexanders Sponge-v3-Schematics mit Original-/Content-Hashes geladen. Das elfte Modell folgt als Holzfäller in 0.3.9; die Schmiede bleibt bis zu ihrem Export ausdrücklich Legacy.
- **Bestandsschutz mit V14:** Gebäude und Baustellen speichern `blueprint_version`. Alte 5×5-Bauten bleiben `legacy-v1`; neue Sites behalten ihre Version durch Queue, Builder, Hammer, manuelle Hilfe, FAWE, Abschluss, Parzellen, Kisten, Job-Sites und Betten. Bereits gespeicherte Sollkosten ändern sich nicht nachträglich.
- **Reale Bauplandaten:** Vier Rotationen inklusive Holzachsen, Zäunen/Mauern, Türen/Betten und Crafter, offene Eingänge für Rathaus/Lagerhaus sowie genau eine reservierte Einzel-/Doppelkiste. Verbindliche Standarddateien ersetzen unbekannte lokale Anpassungen nicht und fallen nicht still auf Legacy zurück.
- **Reale Schlafplätze:** Neue Modelle verwenden ihre tatsächlichen Bettpaare: Wohnhaus II vier statt drei, Farm I zwei statt einem; Bauhütte und Mine haben ebenfalls reale Betten. Bestandsbauten behalten ihre alte Geometrie.
- **Farm II/Mine II:** Eigenständige Baupläne nach Bibliotheksforschung, Level 4 und passender Stufe I. Farm II kostet 32 Holz/16 Stein/4 Smaragde und produziert 12 Weizen + 8 Nahrung je Arbeiter/Zyklus; Mine II kostet 32 Holz/48 Stein/8 Smaragde und produziert 12 Stein + 1 Kohle + 50 % Smaragdchance. Zwei Arbeiterplätze und vier reale Betten je neuem Modell.
- **Allgemeine Forschung:** Wohnhaus II, Farm II und Mine II verwenden denselben Katalog. Kosten und Start sind transaktional, Doppelstarts ohne Doppelabbuchung; Abschluss und Menüs beziehen sich auf das tatsächliche Projekt.
- **Build/CI/Release:** Java-21-Clean-Build mit **230 Tests ohne Failure/Error/Skip**, JAR-SHA256 `6b65f08947998887a8c41d83b0a9513d5786708b050b5b38e647c472e6a73fbf`, Build/Dist/Download hashgleich und frischer Import bytegleich. Beide Paper-Generationen bestehen jeweils 40/40 Vollblockvergleiche; beide echte Bauhütten-Builder bestehen mit 257 Blöcken, exakt 32 Holz/16 Stein/4 Smaragde, genau einem Abschluss und 258/258 Zielpositionen. Code-Commit `7e5dcafaf1d141d50cde371e35dd565ecfe70349`, CI `46971136696` grün; Prerelease `v0.3.8-alpha.1` und Tag zeigen auf denselben Commit. Produktiv auf Paper 26.3/Java 25 bestanden: V14 integral/Foreign-Key-frei, zehn Modelle geladen, Schmiede ausdrücklich Legacy, beide Dörfer ACTIVE, 32 Bestandsgebäude und zwei COLLECTING-Baustellen als `legacy-v1` erhalten; JAR hashgleich und Config bytegleich. Die Live-Abnahme in **#257** steht noch aus. Details in `verifier/v30/acceptance.md` und `verifier/runs/2026-12-02-v30-production.log`.

### Neuerungen in 0.3.7-alpha.1 (produktiv, scoped abgenommen, #256 geschlossen)

- **Aufgeräumte Menüs:** Produktion wandert aus dem Hauptmenü in den Dorfvorrat; `/bl production` bleibt. Neuer Hauptbereich **Gebäude** mit seitenweiser Übersicht und echter Rücknavigation. Bewohnermenü ohne Gebäude oder doppelte Arbeiter, ebenfalls seitenweise.
- **Echte Hover-Daten:** Bewohner zeigen Bett, arbeitslos oder Beruf/Gebäude sowie Builder-Auftrag/Status. Gebäude zeigen Arbeitsplatzkapazität und zugewiesene Namen sowie reale Schlafplätze aus Bauplan und physischen Betten. Keine Behauptung aktueller physischer Anwesenheit.
- **Sichere Bettanzeige:** Nur korrekte FOOT-/HEAD-Hälften gelten als vorhanden; beschädigte oder ungeladene Betten werden nicht als frei ausgewiesen. Hoverdaten laden keine Chunks.
- **Bewohner→Arbeitsplatz:** Direkter Gebäude-Button mit Rückkehr zum selben Bewohner; bestehende Rechte und Gebäudemenüs bleiben maßgeblich.
- **Schlafstatus-Hotfix:** `isSleeping` oder Pose SLEEPING verhindert Weg-Timeouts und Materialverbrauch. Auftrag/Auto-Schalter bleiben erhalten, nach dem Aufwachen setzt derselbe Builder fort; Auto=false bleibt pausiert.
- **Wanderbegrenzung:** Nur registrierte lebende Villager, Distanz zu realen Claim-Chunks, konfigurierbare Soft-/Hard-Grenze, sichere Rückziele und auditierte Notfallrückholung mit Cooldown. Kein Chunk-Laden, keine Bewegung schlafender/unregistrierter Entities.
- **Unverändert:** V13 ohne V14, keine neue Abhängigkeit, Schematic-, Kosten- oder Produktionsformeländerung. Kein Builderwechsel nach manuellem Stopp. Holzfäller/Forstwirtschaft folgt separat nach 0.3.7 und vor Militär.
- **Prüfstand und Produktiv:** Finaler Java-21-Clean-Build mit **217 Tests ohne Failure/Error/Skip**; JAR-SHA256 `c62814424ae58ada0069d91e27571fd1324d56e42921d8ac1199b43f56545132`, Build/Dist/Download/Produktiv hashgleich. Beide Paper-Generationen und CI `46888628384` auf Commit `5888b574d79491063a88f8528fe68c1ac35980d7` bestanden. Produktiv 0.3.7-alpha.1, beide Dörfer ACTIVE, TPS 20,2/20,2/20,2, V13 ohne neue Migration, Config/alte Fach-/Auditdaten erhalten, Auto=true #18 unverändert. Keine neuen Produktions-/Audit-/Bewohneränderungen. Live bestätigt: Menüs/Hover, Bewohner→Arbeitsplatz, Schlafpause, Versammlung und automatischer Bau #36→WOHNHAUS #32 mit 102 BUILDER-Blöcken und exakt 32 Holz/16 Stein. Die Wanderbegrenzung wurde nur eingeschränkt manuell geprüft; kein `RESIDENT_WANDER_RETURN` und keine vollständige Soft-/Hard-Grenzabnahme. **#256 scoped geschlossen.** Details in `verifier/v29/acceptance.md`, `verifier/runs/2026-12-02-v29-production.log` und `verifier/runs/2026-12-02-v29-acceptance.log`.

### Neuerungen in 0.3.6-alpha.1 (produktiv, scoped abgenommen, #254 geschlossen)

- **Automatische Vergabe:** Geführter Start, `/bl build auto` ohne Zuweisung und das Aktivieren einer Bauhütte suchen freie Builder desselben Dorfs mit Auto=true. Auswahl und Insert sind eine SQLite-Transaktion; manuelle Zuweisungen werden nicht überschrieben.
- **Feste FIFO-Auftragskette:** Älteste wartende aktive Site zuerst, dann niedrigste freie Arbeiter-ID. Pro Dorf läuft eine serielle Vergabe, die nach jedem Callback neu priorisiert. Nach gespeichertem NPC-Abschluss übernimmt ein freier Auto-Builder die nächste Site; kein Wechsel während `completing`.
- **Offline-sicherer Abschluss:** `feedback=null` und verantwortliche UUID/Auditnamen unterstützen die Folgevergabe auch ohne online auslösenden Spieler. Kein Offline-/Nachholbau und kein neues Neustartverhalten.
- **Schalter und Rechte bleiben getrennt:** Auto=false gilt je Hütte; manuelle Zuweisung und Builder-only-Sneak bleiben möglich. Kein normaler FAWE-Fallback; `/bl build fawe` löst keine NPC-Doppelzuweisung aus. `BUILDER_AUTO_ASSIGNED` protokolliert Site, Worker und Hütte.
- **Verständliche Hinweise:** Kein freier Auto-Builder lässt Anleitung/Kiste/Fortschritt erhalten. Die Auto=false-Meldung nennt konkret die Hütte des zugewiesenen Builders; leere andere Hütten werden nicht als verfügbar dargestellt.
- **Unverändert:** Queue, Kiste, Materialformel, Kosten, NPC-Einzelblöcke, Hammer/manuelle Hilfe, Rezept, Schutz, V13 und beide Schematic-Piloten. Keine neue Migration, Abhängigkeit oder Schematic-Integration.
- **Prüfstand und Produktiv:** 29 gezielte Tests und finaler Java-21-Clean-Build mit **210 Tests ohne Failure/Error/Skip** bestanden; JAR-SHA256 `675f453319ced4b2adbbcf22b57823dff60385cdc82f3c79085508d17f1e88b7`, Build/Dist/Download/Produktiv hashgleich. Eine reale FIFO-Race überlappender Anfragen wurde durch serielle Vergabe pro Dorf behoben. Beide Paper-Generationen bestehen die volle Matrix. CI `46856091032` und Prerelease auf Commit `1e5b5ac2bb5179b3f5bfacea45d55d40464b6010` erfolgreich. Produktiv beide Dörfer ACTIVE, TPS 20,1/20,1/20,1, V13 ohne neue Migration, Config und alle 24 Bewohnerdatensätze erhalten, Auto=false #18 unverändert. +2 Nahrung/−2 Unterhalt/+3 Stein/+1 Kohle exakt abgeglichen. Java-Abnahme live bestätigt: #33→#12, #34→#13 und nach WOHNHAUS #29 automatisch #35→#12. Alle drei BUILDER+HAMMER-Bilanzen und Materialkosten exakt; #254 scoped geschlossen. Details in `verifier/v28/acceptance.md` und `verifier/runs/2026-12-02-v28-acceptance.log`.

### Neuerungen in 0.3.5-alpha.1 (produktiv, scoped abgenommen, #253 geschlossen)

- **Builder-only-Sneak:** Sneak+Rechtsklick mit dem universellen Hammer wählt zuerst die eindeutig fokussierte Baustelle. Ohne zugewiesenen Builder gibt es nur einen Hinweis; kein FAWE-Batch und keine Welt-/Materialänderung. Mit Builder pausiert beziehungsweise setzt erneutes Sneak ausschließlich diesen NPC-Auftrag fort.
- **Kein Auto-Bypass:** Parameterloses `/bl build auto` besitzt keinen FAWE-Fallback mehr; ab 0.3.6 kann es freie Auto-Builder zuweisen. `/bl build auto <Bauhütten-ID> true|false` bleibt unverändert; `false` kann weder per Befehl noch per Sneak umgangen werden.
- **FAWE nur ausdrücklich privilegiert:** `/bl build fawe` verlangt `blocklords.fawe` (`default: op`), prüft die Permission auch im Service und protokolliert `ADMIN_FAWE_AUTOBUILD`. Der normale Menüpunkt „Automatisch bauen“ ist entfernt; `fawe` erscheint nur mit Permission in der Tab-Vervollständigung.
- **Unverändert:** Rezept neben Steinspitzhacke, bestätigter Nahbereichsfokus, Überlappungssperre, Alt-Hämmer, Werker-/Tür-Normalisierung, Queue, Kiste, Materialformel, NPC-Einzelblöcke, Schutz, V13 und beide vorhandenen Schematic-Piloten. Keine neue Migration, Abhängigkeit oder Schematic-Integration.
- **Prüfstand, Produktiv und Abnahme:** Finaler Java-21-Clean-Build mit **205 Tests ohne Failure/Error/Skip**; JAR-SHA256 `852d85da7998bfb01d2d12d40ac7b03238ee3b0b0c0ab8cc162f072893d03d8a`. Beide Paper-Generationen, CI `46838586032`, Prerelease und Produktivhash bestanden. Alexander bestätigte Punkte 2/3/5 und Auto-Stopp ohne FAWE-Bypass; Punkt 1 wurde bewusst ausgelassen. MINE #28 wurde mit 15 NPC- plus 87 FAWE-Blöcken und exakt 16 Holz/32 Stein/4 Smaragd abgeschlossen. **#253 ist scoped geschlossen.** Details in `verifier/runs/2026-12-02-v27-acceptance.log`.

### Neuerungen in 0.3.4-alpha.3 (produktiv, Live-Abnahme in #252 bestätigt)

- **Fokus bei verfehltem Clientziel:** Direkte Baustellen-Treffer und der bestehende Hologramm-PDC-Pfad bleiben vorrangig. Wenn der Client kein Planziel liefert oder nicht zum Plan gehörenden Untergrund trifft, wird die eindeutig nächstgelegene aktive Baustelle bis **8 Blöcke zur vollständigen 3D-Planfläche** verwendet.
- **Keine zufällige Zielwahl:** Bei gleich nahen Baustellen oder außerhalb der Reichweite werden Auswahl, Welt und Material nicht verändert. Die Actionbar zeigt `Baustelle #ID · Verbaut: x/y`.
- **Unverändert:** Korrigiertes Rezept, Steinspitzhacke, Überlappungssperre, Sneak-Pause/Fortsetzen, Alt-Hämmer, Werker-/Tür-Normalisierung, Queue, Kosten, NPC-/FAWE-Bau und V13. Keine neue Migration oder Abhängigkeit.
- **Prüfstand und Produktiv:** 33 gezielte Tests und finaler Clean Build mit **202 Tests ohne Failure/Error/Skip**; beide Paper-Generationen bestehen Rezept-/Event-/Blockdatenprüfung und komplette Bauhütte. CI `46753564758` und Prerelease auf Commit `1ae8eccd955cb65df2082932117a2663b86768fe` erfolgreich. Build/Dist/Download/Produktiv hashgleich (`a6669646…18ba`). Beide BUILDING-Baustellen/204 Queue-Zeilen, Auto-Schalter und Config blieben beim Deployment erhalten; keine neuen Produktionsbuchungen. Fünf Bewohner mit POI-/Status-/last_seen-Änderungen sind ausgewiesen, Identitäten/Betten/Todesflags erhalten. Alexander bestätigte den Hammerumfang anschließend in **#252**, das scoped geschlossen ist. Der nicht abgenommene Sneak-FAWE-Pfad schloss dabei real Wohnhaus #26/#27 ab und wird in 0.3.5 ersetzt. Details in `verifier/v26/acceptance.md` und `verifier/runs/2026-12-02-v26-acceptance.log`.

### Neuerungen in 0.3.4-alpha.2 (produktiv, Live-Abnahme in #252)

- **Rezeptkonflikt behoben:** Neues Muster `Holzbretter – Bruchstein – Holzbretter` oben und mittig darunter zwei Stöcke. Die Steinspitzhacke bleibt erhalten; Recipe-Book-Key und vorhandene universelle Hämmer bleiben gültig.
- **Direktfokus:** Ein Klick auf einen Block der aktiven Baustelle wählt diese und setzt denselben nächsten Block. Ein Klick auf ein vorhandenes Hologramm wird über dessen `construction_guide`-PDC ebenfalls eindeutig aufgelöst. Fremde Blöcke/Entities verändern nichts. Sneak+Rechtsklick pausiert oder setzt fort und respektiert den Bauhütten-Auto-Schalter.
- **Keine Baustellenüberlappung:** Vorschau, Verschieben, Rotieren und Bestätigung prüfen alle rotierten Planpositionen vorhandener Baustellen. Auch offene Hologrammpositionen reservieren ihre Fläche; die Ablehnung nennt ID und Koordinate.
- **Unverändert:** Queue, Kiste, Materialformel, Schutz, NPC-/FAWE-Bau, V13 und die bereits bestätigte Werker-/Tür-Normalisierung. Keine neue Migration, Abhängigkeit oder Schematic-Datei.
- **Prüfstand und Produktiv:** 31 gezielte Hotfix-Tests und finaler Clean Build mit **200 Tests ohne Failure/Error/Skip**; beide Paper-Generationen bestehen Rezept-/Event-/Blockdatenprüfung und komplette Bauhütte. CI `46739982630` und Prerelease auf Commit `b74f344129a7df99e370ecd024b4882bb1e3c8d1` erfolgreich. Build/Dist/Download/Produktiv hashgleich (`e9579fb9…02a22`). V13 ohne neue Migration, Fachdaten/Auto-Schalter und Config erhalten; keine neuen Produktionsbuchungen. Die erneute Java-Abnahme in **#252** steht noch aus. Details in `verifier/v25/acceptance.md` und `verifier/runs/2026-12-01-v25-production.log`.

### Neuerungen in 0.3.4-alpha.1 (produktiv, Live-Abnahme in #252)

- **Universeller Bauhammer:** Billiger, glänzender Stock mit PDC statt Lohenrute; Rezept aus 3 Bruchstein und 2 Stöcken. Derselbe Hammer folgt der aktuell im Baustellenmenü ausgewählten aktiven Baustelle. Alte baustellenbezogene Hämmer bleiben kompatibel.
- **Rezept statt Gratisitem:** `/bl build hammer`, der Baustellenmenüpunkt und der neue allgemeine Baumenüeintrag öffnen eine Rezept-Erklärung. Java zeigt das 3×3-Layout; Bedrock eine kompakte Textform. Das Rezept wird im Recipe Book freigeschaltet.
- **Nur das Spezialitem geschützt:** Markierte Hämmer werden nicht als fremde Crafting-Zutat oder Ofenbrennstoff verbraucht; normale Stöcke und Lohenruten bleiben unverändert.
- **Manuelle Werker und Türen:** Werker erhalten unabhängig von der Platzierungsrichtung die Bauplan-Orientation. Eine reale Tür normalisiert Ausrichtung/Türseite und bucht beide Hälften gemeinsam, ohne Materialschuld oder zusätzliche Kistenbelastung.
- **Unverändert:** Queue, Kiste, Materialformel, NPC-/FAWE-Bau, Schutz und Schema V13. Keine neue Migration, Abhängigkeit oder Schematic-Datei. Automatische Builder-Vergabe und Villager-Wanderbegrenzung bleiben separate Schritte.
- **Prüfstand und Produktiv:** Finaler Clean Build mit **196 Tests ohne Failure/Error/Skip**, beide Paper-Generationen mit Rezept-/Event-/Blockdatenprüfung und kompletter Bauhütte. CI `46713097588` und Prerelease auf Commit `5f19cae480cb6e3bcde8be53b74ee1e267afbac0` erfolgreich. Build/Dist/Download/Produktiv hashgleich (`3dc8d01e…49cc`). V13 ohne neue Migration, Fachdaten/Auto-Schalter und Config erhalten; Produktions-/Upkeep-Buchungen exakt abgeglichen. Die sichtbare Java-Abnahme in **#252** steht noch aus. Details in `verifier/v24/acceptance.md` und `verifier/runs/2026-12-01-v24-production.log`.

### Neuerungen in 0.3.3-alpha.1 (Bauhütte und Builder-NPC)

- **Bauhütte mit Werker:** Neuer provisorischer Programmbauplan mit `CRAFTER`, korrekter Orientation und V13. Keine neue Schematic-Datei oder Änderung an Alexanders Modellen.
- **Bestehende Gebäudeinfo-Kisten erweitert:** Farm, Mine, Bauhütte und künftige Arbeiterhütten zeigen `Arbeiter #n` mit Villagername. Der Klick öffnet den vorhandenen Bewohnerdialog inklusive Kündigung und führt korrekt zurück.
- **Build auto je Bauhütte:** Persistenter Kistenschalter plus `/bl build auto <Bauhütten-ID> true|false`. `false` stoppt nur die Aufträge dieser Bauhütte und wird nicht durch FAWE umgangen.
- **Zeitlich begrenzter NPC-Bau:** Ein Builder pro Auftrag, standardmäßig ein Block pro Sekunde, echte Blockdaten, Villager-Navigation und verständliche Status. Queue, Kiste und Kostenformel bleiben gemeinsam; Abschluss funktioniert auch bei offline auslösendem Spieler.
- **Bewusste Grenzen:** Kein Offline-/Nachholbau, keine neuen NPC-Bibliotheken, keine neue Farm-/Minenlogik und keine Änderung am parameterlosen FAWE-Fallback ohne Builder.
- **Prüfstand und Abnahme:** **189 Tests**, beide Paper-Generationen, CI `46666817535`, Prerelease und produktiver V13-Snapshotvergleich bestanden. Alexander hat den sichtbaren NPC-Bau, Hammer-Zusammenarbeit, Auto-Stopp ohne FAWE-Umgehung, Fortsetzung und zwei Wohnhausabschlüsse live bestätigt. Die beiden Baustellen #21/#22 verbrauchten jeweils exakt 32 Holz/16 Stein; #22 kombinierte 98 Builder- mit 4 Hammer-Blöcken. **#251 ist scoped geschlossen.** Nicht separat live getestete Menütexte, Restmaterial-/XP-Anzeige, Abbruch, Bewohnerverlust, Mehrspieler-Race und Neustart mit aktivem Auftrag sind ausdrücklich abgegrenzt. Details in `verifier/v23/acceptance.md` und `verifier/runs/2026-12-01-v23-acceptance.log`.

### Neuerungen in 0.3.2-alpha.2 (geführter Baustart)

- **Sofort sichtbare Anleitung:** `/bl build start` initialisiert V12 und zeigt die aktive Baulage als Hologramme, ohne automatisch einen FAWE-Batch oder Materialverbrauch auszulösen. Hammer und manuelle Hilfe können unmittelbar getestet werden.
- **Autobau nur ausdrücklich:** `/bl build auto` und der separate Menüpunkt **Automatisch bauen** starten oder setzen den bisherigen vollautomatischen Ablauf fort. `/bl build start` kehrt dagegen immer nur zur Anleitung zurück.
- **Pause an Batch-Grenzen:** Ein laufender Batch endet kontrolliert; danach erscheint die nächste Anleitung. `/bl build pause` verhindert neue automatische Batches, Hammer und manuelle Hilfe bleiben möglich.
- **Unverändert:** V12, Kostenformel, Materialbuchung, XP, Abschluss, Claims und Parzellen. Keine neue Migration, keine neuen Schematics und keine Builder-NPCs.
- **Anlass:** Der Live-Test von alpha.1 bestätigte, dass Baustelle #18 nach `/bl build start` in etwa zwei Sekunden über fünf FAWE-Batches abgeschlossen wurde und dadurch die geführten Funktionen nicht praktisch getestet werden konnten.
- **Prüfstand und Abnahme:** **182 Tests**, beide Paper-Generationen, CI `46635154990`, Prerelease und produktiver V12-Snapshotvergleich bestanden. Alexander hat Hologramme/Layer, Hammer, falsche Blöcke, Tür, expliziten Autobau und gemischten 102-Block-Abschluss live als **„voller Erfolg“** bestätigt. **#246 ist scoped geschlossen.** Pause/Entfernen/Abbruch/Neustart/Mehrspieler-Races wurden nicht separat manuell getestet und bleiben automatisiert abgedeckt; der Neustarttest ist ausdrücklich verschoben. Details in `verifier/v22/acceptance.md` und `verifier/runs/2026-12-01-v22-acceptance.log`.

### Neuerungen in 0.3.2-alpha.1 (aktive Baustelle und Bauhammer)

- **Lagenweiser Bau:** Neue Baustellen erhalten eine persistente Block-Warteschlange aus `build_site_blocks` mit `OPEN`, `RESERVED`, `BUILT` und `BLOCKED`. Fundament, Wände und Dach entstehen in FAWE-Batches mit echten Zielpositionen und Blockdaten.
- **Getrennte Fortschrittswerte:** `geliefert/benötigt` und `verbaut/gesamt` werden unabhängig angezeigt. Die Baustellenkiste bleibt während `BUILDING` für direkte Inventarzugriffe gesperrt.
- **Manuelle Bauanleitung:** Die aktive Lage erscheint als nicht kollidierende `BlockDisplay`-Hologramme mit korrekten Blockdaten. Korrekt gesetzte Blöcke entfernen ihre Anleitung; falsche Blöcke werden verständlich abgelehnt.
- **Bauhammer:** `/bl build hammer` liefert ein PDC-Werkzeug, das den nächsten offenen Block der aktiven Lage mit Cooldown setzt. Hammer und FAWE teilen denselben automatischen Fortschritt.
- **Sichere Materialabstimmung:** `baseline - floor(required * autoBuilt / totalBlocks)` wird idempotent mit der echten Kiste abgeglichen. Vollautomatischer Bau verbraucht exakt die bisherigen Kosten; manuelle Hilfe verursacht keine zusätzliche Kistenbelastung.
- **Pause, Abbruch und Neustart:** `/bl build pause` stoppt neue automatische Batches, manuelle Hilfe und Hammer bleiben möglich. Abbruch an Batch-Grenzen gibt nur Restmaterial zurück und lässt reale Baublöcke stehen. V12 stellt Fortschritt und Kostenbasis nach Neustart ohne Duplikate wieder her.
- **Unverändert:** Keine neue Bibliothek, keine Builder-NPCs und keine Integration neuer Schematics. Kosten, Freischaltungen, Claims, Parzellen und Abschluss-Features bleiben erhalten.
- **Prüfstand:** Java-21-Clean-Build mit **179 Tests ohne Failure/Error/Skip** und beide Paper-Kontrollen bestanden. CI `46602246977` und Prerelease `v0.3.2-alpha.1` waren erfolgreich; auch der produktive V12-Snapshotvergleich bestand. Der Live-Test zeigte jedoch den sofortigen Komplettbau nach `/bl build start`, wodurch die geführten Funktionen nicht praktisch abnehmbar waren. alpha.1 wurde durch **0.3.2-alpha.2** ersetzt; **#246** blieb offen. Details in `verifier/v21/acceptance.md` und `verifier/v22/acceptance.md`.

### Neuerungen in 0.3.1-alpha.3 (Platzierungs- und Tab-UX)

- **Zentrierte Drehung:** Der Vorschau-Ursprung wird beim Rotieren so verschoben, dass ein aus den tatsächlichen Blockgrenzen berechneter zentraler Block an derselben Weltposition bleibt. Die finale `BuildLocation` versorgt Baustellenkiste, FAWE und Job-Sites weiterhin gemeinsam.
- **Stabilere Geistervorschau:** Paper-`sendMultiBlockChange` bündelt die validierten Zielpositionen. Bei aktiver Vorschau und Spielerbewegung wird höchstens alle zehn Ticks erneut gesendet, ohne permanenten Scheduler, Datenbankzugriff oder Weltänderung.
- **Tiefere Befehlsvervollständigung:** `/bl build`, `storage`, `workers`, `research` und berechtigte Admin-Unterbefehle schlagen ihre tatsächlich akzeptierten Aktionen, Bauplantypen und Ressourcen vor.
- **Unverändert:** Schematic-Dateien, Kosten, Schutz, Claims, Parzellen und Schema V11. Keine neue Bibliothek oder Altversionsmigration. Die Integration weiterer eigener Gebäudemodelle bleibt ausdrücklich zurückgestellt.
- **Prüfstand:** 165 Tests und Java-21-Clean-Build bestanden. Paper 1.21.11 und 26.3 bestehen jeweils beide Kontrollbauten mit 250 geprüften Positionen und unveränderten Fachdaten. CI `46500776597` und Prerelease `v0.3.1-alpha.3` sind erfolgreich; alpha.3 ist produktiv deployed und der Snapshot-Vergleich bestanden. Die sichtbare Java-Abnahme ist erteilt; **#245 ist geschlossen**. Details in `verifier/v20/acceptance.md`.

### Neuerungen in 0.3.1-alpha.2 (Paper-26.3-Hotfix)

- **Betten ohne `Unsupported key`:** Der Loader prüft die tatsächlich vorhandenen Tile-Entity-Einträge über `LinearClipboard.getTileEntities()` und erzeugt für die Validierung keine Standarddaten über `getFullBlock()` mehr.
- **Weiterhin sichere Fallbacks:** Gespeicherte Blockentity-Einträge und Entities sind verboten. Die vier leeren Standard-Bett-Tags aus dem Export wurden ohne Änderung der Betten entfernt. Die bereits ausgelieferte alpha.1-Datei wird nur mit exakt bekanntem Hash und unveränderter `blueprint.yml` mit Backup aktualisiert; Nutzeränderungen bleiben erhalten. Blöcke, Kosten, Katalog und Spielregeln bleiben unverändert.
- **Korrekte JAR-Version:** Die Projektversion ist ausdrücklicher Input von `processResources`; `plugin.yml` kann bei einem Versionswechsel nicht mehr veraltet bleiben.
- **Nachweise und Abnahme:** `verifier/v19/acceptance.md` trennt die 26.3-Reproduktion, Unit-Tests und echten Paper-Läufe von Alexanders sichtbarer Abnahme. alpha.2 ist produktiv deployed und live abgenommen; **#244 ist geschlossen**.

### Neuerungen in 0.3.1-alpha.1 (Schematic-Pilot)

- **Rathaus und Wohnhaus als echte Schematics:** `main.schem`, `blueprint.yml` und `source.yml` ersetzen nur für diese beiden Piloten den direkten Programmplan. Alle **99 beziehungsweise 102 Blöcke** einschließlich Türen, Betten und Lesepult entsprechen dem bisherigen Stand.
- **Validierung und Herkunft:** Metadaten, Kosten, Blockzahl, Blockzustände sowie Herkunfts- und Inhaltsprüfsumme werden geprüft. Entities und Tile-Entity-/Inventardaten sind nicht erlaubt; Fehler führen nur beim betroffenen Piloten zu einem verständlich protokollierten Legacy-Fallback.
- **Ein gemeinsamer Katalog:** Bau, Vorschau, Baustellenkiste, Job-Sites und Parzellengeometrie verwenden `BlueprintCatalog`. Andere Gebäude bleiben bei `BlueprintBlocks`.
- **Unverändert:** Kosten, Schutz, Vorrat, Claims, Parzellen und Schema V11. Keine neue Laufzeitbibliothek, keine Bauhütte, kein Builder-NPC, kein Bauhammer und keine aktive Bau-Queue. Der initiale Paper-26.3-Fehler und die finale Live-Abnahme von alpha.2 sind in v19 dokumentiert.

### Neuerungen in 0.3.0-alpha.3 (Opt-in-Vollwand und Dorfinfo)

- **Standardmäßig aus:** `default-visible: false`; `/bl border` oder der Dorfinfo-Button aktiviert die Anzeige erst ausdrücklich, erneutes Ausführen deaktiviert sie.
- **Volle Höhe und Dichte:** Zwei horizontale Punkte pro Block und ein Punkt pro Block über die gesamte Welthöhe. Weiterhin zwölf Blöcke Sichtweite, keine internen Gitter und keine Weltänderung.
- **Opt-in-Lastbremse:** 20 Ticks Aktualisierung und höchstens 16000 Partikel pro Spieler/Aktualisierung mit Vorrang für nahe Segmente; keine DB-, Block-, Höhen- oder Chunk-Ladevorgänge.
- **Karte entfernt:** `/bl map`, Kistenkarte und Root-Eintrag sind entfernt; `/bl claim` bleibt erhalten.
- **Dorfinfo:** **Dorf vermessen** nur noch dort, plus dynamischer Button **Dorfgrenze anzeigen/ausblenden** mit demselben Servicezustand wie `/bl border`.
- **Unverändert:** Weißer Chat-Fallback, Parzellen, Schutz und Schema V11. Keine neue Abhängigkeit oder Bedrock-Sichtabnahme; Webkarte später separat.

### Neuerungen in 0.3.0-alpha.2 (sichtbare Grenzen und Chat-Farbfix)

- **Rote Außengrenzen:** Nahe Dorf-Chunk-Ränder erscheinen abschnittsweise als lokale `DUST`-Partikelwand. Keine echten Blöcke, keine internen Gitterlinien und keine doppelten Grenzen zwischen Dörfern.
- **Begrenzt und cachebasiert:** Standardmäßig zwölf Blöcke Sichtweite, zehn Ticks Aktualisierung und 600 Partikel pro Spieler/Aktualisierung. Keine DB-, Block-, Höhen- oder Chunk-Ladevorgänge; nächstgelegene Segmente haben Vorrang.
- **`/bl border`:** Persönliches Aus-/Einblenden bis zum erneuten Umschalten oder Serverneustart. Globale Aktivierung, Sichtweite, Intervall und Partikelbudget sind konfigurierbar; alte Configs erhalten Defaults und Schema V11 bleibt unverändert.
- **Lesbarer Chat:** Ungefärbte Nachrichten erhalten Weiß statt der dunkelgrauen Prefix-Farbe; explizite Renderer-Farben bleiben erhalten.
- **Keine Kartenänderung:** Kistenraster und Parzellen bleiben unverändert. Eine Web-/Regionskarte für alle Dörfer ist ein späteres separates Plugin-/Webprojekt; keine Bedrock-Sichtabnahme.

### Neuerungen in 0.3.0-alpha.1 (Chunk-Claims und Parzellen)

- **V11 und 7×7-Start:** 49 Chunks mit voller Höhe werden atomar mit Dorf und Landherr geschrieben. Bestehende Zylinder werden ohne Verkleinerung auf berührte Chunks migriert; Konflikte brechen ohne Überschreibung ab.
- **Manuelle Expansion:** `/bl claim`, `/bl map` und eine Java-7×7-Karte mit Bestätigung. Nur Landherr und orthogonale Verbindung; Level-Limits bis 256 Chunks sowie steigende Smaragdkosten aus dem Dorfvorrat sind konfigurierbar und atomar verbucht.
- **Persönliche Chunk-Parzellen:** `/bl plot` und der Menüpunkt **Parzellen** erlauben Zuweisung, private Besitzerrechte, sieben Tage Abholzugriff ohne Baurecht, Rejoin und bestätigte Freigabe ohne Löschung von Inhalten.
- **Schutz und Bau:** Altparzellen, fremder Blockbesitz, Glocke, Gebäude und Baustellen bleiben geschützt. Private Grenzen gelten auch für Kolben, Flüssigkeiten und Hopper; FAWE schneidet keine fremde Parzelle. Transfer und Auflösung verändern persönlichen Besitz nicht ungeprüft.
- **Bewusste Trennung:** Keine neue Abhängigkeit oder Bedrock-Sichtabnahme. Erkundungsquests, nahe Gründungen und Türme bleiben als spätere Chunk-Punktquellen im Konzept vorgesehen.

### Neuerungen in 0.2.10-alpha.2 (Bürgerrechte und Chat-Dorf)

- **Bauen als Mitglied:** Bürger und Gefolgsleute können im Dorf bauen und normal interagieren; Eisengolem-Heilung und Villager-Handel sind erlaubt. Asyl, fremde Altparzellen, geschützte Container sowie Villager-/Dekorationsschutz bleiben getrennt geregelt.
- **Mitglieder-Rückmeldung:** Auch der Zielspieler wird nach einem Rollenwechsel benachrichtigt. `BURGER`, `BUERGER` und `BÜRGER` werden akzeptiert; Hilfe und Tab-Vervollständigung sind ergänzt.
- **Festes Chat-Dorf:** `/bl chat`, `/bl chat <Dorf-ID>`, `/bl chat auto` und der Menüpunkt **Chat-Dorf** wählen persistent ein eigenes/mitgliedschaftlich verfügbares Dorf. Kein automatischer Wechsel durch Bewegung.
- **Chat-Prefix:** `[Dorf][Rang]` ergänzt den bisherigen Paper-Chat-Renderer, nutzt aktuelle Rollen und ignoriert ungültige Auswahlen nach Mitgliedschaftsverlust. Eindeutige automatische Fallbacks und `chat.prefix-enabled` sind enthalten.
- **Migration V10:** Speichert nur die Chat-Dorfwahl. Keine neue Abhängigkeit, keine LuckPerms-Gruppensynchronisation und keine Behauptung einer Bedrock-Sichtabnahme.

### Neuerungen in 0.2.10-alpha.1 (Mitgliederverwaltung)

- **Einladungen mit Opt-in:** Landherr lädt Online-Spieler als Bürger oder Asyl ein; der Zielspieler entscheidet über `/bl invitations` oder Befehle. Einladungen bleiben offline und nach Neustart erhalten und verfallen nicht automatisch.
- **Rollen und Rechte:** Mitgliederliste mit Rolle und Online-Status; kontrollierte Übergänge zwischen Asyl, Bürger und Gefolgsmann. Nur der Landherr verwaltet andere Mitglieder.
- **Sichere Mitgliedschaft:** Die bestehende Hauptmitgliedschafts-Einschränkung wird bei Annahme und Rollenwechsel atomar geprüft. Entfernung und Austritt löschen keine Altparzellen, Besitzdaten, Lagerbestände oder Inventare.
- **V9 und Bedienung:** Persistente Einladungen, Audit, Cache-Aktualisierung, Login-Sammelhinweis, Bestätigungen und seitenweise Listen. `/bl members`, `/bl invitations`, `/bl invite`, `/bl accept`, `/bl decline`, `/bl role`, `/bl remove`, `/bl leave`.
- **Grenzen:** Persönliche Parzellen folgen separat; Bedrock ist mittelfristig zurückgestellt und MockBukkit ersetzt keine echte Zweitspieler-Abnahme.

### Neuerungen in 0.2.9-alpha.4 (Zyklusinfo und Ressourcen-Detailmenüs)

- **Zyklusinfo auf Java sichtbar:** Das Buch „Arbeitszyklen verstehen“ zeigt Dauer, Offline-Ertrag und Vier-Stunden-Grenze als echtes Menü-Item statt nur als Formular-Content.
- **Detailmenü pro Ressource:** Ein Klick öffnet Erklärungen zu vor Lagerlimit erzeugt, eingelagert, Verbrauch, nicht eingelagert und Bestand/Limit. Zurück führt zur Produktionsübersicht.
- **Herkunft und Einfluss verständlich:** Bauern-/Minenarbeiter-Regeln, Kohle- und Smaragd-Chancen sowie der Plugin-Ertrag ohne echtes NPC-Backen werden erklärt. Smaragd ist keine garantierte Dauerquelle.
- **Unveränderte Spielregeln:** Keine neue Migration, Wirtschaftsänderung oder Bedrock-Abnahme; die Bedrock-Abnahme ist mittelfristig zurückgestellt.

### Neuerungen in 0.2.9-alpha.3 (Scan-sicherer Retry und Netto überall)

- **Vermessung ohne Timer-Rücksetzung:** Eine fehlende oder abgelaufene Dorfvermessung startet einen Scan, erhält aber den bisherigen Wanderer-Zeitpunkt. Der 60-Sekunden-Retry wird dadurch nicht mehr versehentlich auf 300 Sekunden verlängert.
- **Netto bei jeder Ressource:** Titel wie `Nahrung · +116 netto (+308/-192)` zeigen Ertrag und Verbrauch; Weizen, Stein und andere Ressourcen verwenden dieselbe Darstellung mit Verbrauch 0. Der separate Nahrungsbilanz-Eintrag entfällt.
- **Arbeitszyklus erklärt:** Die Produktionsansicht nennt Dauer und Offline-Ertrag ausdrücklich; Login-Bericht und Konsole verwenden dieselbe Netto-Aufschlüsselung.
- **Weiterhin V8:** Keine neue Migration, keine neue Abhängigkeit und keine Änderung an Produktionsmengen oder Schutzregeln.

### Neuerungen in 0.2.9-alpha.2 (Retry- und Produktions-UX)

- **Atomare Folgezustände:** Aufnahme, Ablehnung und Tod schreiben Kandidatenstatus und nächsten Wandererzyklus in derselben SQLite-Transaktion. Ein paralleler regulärer Prüflauf kann den 60-Sekunden-Retry nicht mehr auf 300 Sekunden verlängern.
- **Lesbare Produktionsbilanz:** Geplante, eingelagerte und nicht eingelagerte Mengen sowie echter Lagerbestand werden getrennt erklärt. Nahrung zeigt zusätzlich die Netto-Veränderung aus Einlagerung und Verbrauch.
- **Alte Berichte bleiben kompatibel:** Bestehende V8-Berichte werden ohne Migration mit eindeutigen Kapazitätsgründen dargestellt.
- **Login-Bericht nachvollziehbar:** Derselbe Dorfbericht erscheint beim Spieler und als erkennbarer Plugin-Eintrag in der Konsole.

### Neuerungen in 0.2.9-alpha.1 (Einwanderung und Produktionsbilanz)

- **Einwanderung ab Level 2:** Freies Bett, 16 Nahrung und freier Arbeitsplatz ermöglichen nach sichtbarem Zyklus einen erwachsenen Wanderer an der Glocke. Aufnahme durch Landherr/Gefolgsmann über `/bl immigration` oder gemeinsame Menüs.
- **Sichere Aufnahme:** Erst bei Annahme werden 16 Nahrung abgebucht und Bett, Vorrat, Arbeitsplatz und Entity erneut geprüft. Aufnahme, Kosten, Kandidatenstatus, Bett-POI und XP sind atomar; Doppelklick und Retry erzeugen keine Duplikate.
- **Persistente Wanderer:** Ablehnung ohne Töten, nachweislicher Tod ohne Kosten, keine Duplikate nach Neustart oder ungeladenen Chunks. Erste Einwanderung +30 XP, weitere +5 XP; neue Bewohner erhalten eindeutigen Namen, #Nummer und Meeting-Point.
- **Echte Produktionsbilanz:** `/bl production` zeigt geplante und akzeptierte Erträge je Ressource, Nahrungsverbrauch, Arbeiterzahlen sowie Gründe für Pausen und volle Lager. Alter Textbericht bleibt als Fallback.
- **Zeitgrenzen nach Konzept:** Offline-Produktion endet nach vier Stunden mit 50 %; `RESTING`/`REVIEW` stoppt Produktion und Einwanderung ohne Ruhe-Nachberechnung. Nahrungsverbrauch wird vor der Kapazitätsprüfung für neue Nahrung berücksichtigt.
- **Migration V8:** Persistente Einwanderungszustände und Kandidaten sowie strukturierte Produktionsberichte. Keine Alt-Kandidaten, Alt-XP oder erfundenen historischen Bilanzen.

### Neuerungen in 0.2.8-alpha.2 (Missions- und Lager-UX)

- **Aktiv-Markierung:** Angenommene Missionen erhalten Glint auf Papier/Glocke und den eindeutigen Text „Aktiv“, sodass der Zustand auf Java und Bedrock erkennbar ist.
- **Eigenes Inventar normal bearbeiten:** Rechtsklick/Stack teilen und untere Drags funktionieren im Lager wieder normal, ohne ungewollte Einlagerung.
- **Gezielt einlagern:** Shift+Links auf ein eigenes Item lagert dessen Stack ein, Shift+Rechts genau ein Item. Obere Vorrat-Items bleiben Links 64 einlagern und Rechts 64 entnehmen.
- **Schutz bleibt aktiv:** Doppelklicks und Drags in das obere Menü bleiben blockiert; Geisteritems und Duplikate werden verhindert.

### Neuerungen in 0.2.8-alpha.1 (Missionen und nächste Schritte)

- **Drei klare Angebote:** Zwei persönliche Missionen und eine gemeinsame Dorfmission, erreichbar über das Dorfmenü, `/bl missions`, Java-Chest-GUI und Bedrock-Formulare.
- **Echte Beiträge:** Holz-/Stein-Einlagerung, Baustellenhilfe und gemeinsame Nahrungsversorgung zählen nur tatsächlich angenommene Ressourcen nach Missionsannahme; Refunds, Entnahmen und Produktion erzeugen keinen Fortschritt.
- **Einmalige Dorf-XP:** Persönliche Erstabschlüsse geben 20 XP, die erste Dorfmission 40 XP. Wiederholungen geben keine XP und melden das auch korrekt; keine zusätzliche Smaragd-/Itemquelle.
- **Ohne Termindruck:** Kostenlos ersetzen mit Bestätigung bei Fortschritt, keine ablaufenden aktiven Missionen, persönlich anpinnbar und kurzer Hinweis beim nächsten Login.
- **Migration V7:** Persistente Angebote, Fortschritte, eindeutige Ereignisse und Erst-XP-Zuordnungen. Bestehende Dörfer erhalten keine rückwirkenden Abschlüsse oder Belohnungen.

### Neuerungen in 0.2.7-alpha.5 (Kapazität pro Ressource)

- **Limit pro Ressource:** Holz, Stein, Nahrung und jede andere Ressource haben ihr eigenes Lagerlimit statt eines gemeinsamen Gesamtlimits.
- **Keine Blockade durch Masse:** Eine volle Ressource verhindert nicht mehr die Einlagerung anderer Ressourcen; Produktion und Partial-Refunds bleiben erhalten.
- **Klare Anzeige:** Der Vorrat zeigt Gesamtbestand und erklärt das Limit ausdrücklich als „Limit pro Ressource“.

### Neuerungen in 0.2.7-alpha.4 (Lager und Dorfinfos)

- **Korrekte Lagermeldungen:** Voller Vorrat und leere Entnahme melden Fehler mit Lösung statt Erfolg `0`; alle Items werden erstattet.
- **Direkte Lagerbedienung:** Links 64 einlagern, rechts 64 entnehmen; eigene Items per Linksklick als Stack oder Rechtsklick einzeln einlagern.
- **Sichtbarer Bestand:** Ressourcenname, Bestand und beide Klickaktionen im Itemtext; Ansicht aktualisiert sich nach der Transaktion.
- **Bettscan:** Fehlende Vermessung zeigt „Vermessung läuft …“ und aktualisiert die Dorfinfos automatisch mit der echten Zahl.
- **Arbeiterverwaltung:** Arbeiter-Items öffnen wieder das Bewohnerdetail statt sofort die Zuweisung zu lösen; Baustellenkiste „Schließen“ schließt nur das Fenster.

### Neuerungen in 0.2.7-alpha.3 (Schutz, Dorfinfos und Arbeiterlimit)

- **Unzerstörbare Baustellenkisten:** Abbau, Explosionen, Feuer und Kolben werden verhindert; bewusster Abbruch über `/bl build cancel <ID>` oder das Menü mit kompletter Itemrückgabe.
- **Bessere Platzierung:** Kiste innen bei `(2, 1, 3)`, Komposter seitlich bei `(3, 1, 2)`; Job-Site und Anzeige verwenden dieselbe Rotation.
- **Arbeiterlimit:** Standardmäßig zwei Arbeiter pro Gebäude mit `x/2` Belegung und freien Plätzen. Alte Configs erhalten den Default automatisch, bestehende Zuweisungen bleiben erhalten.
- **Dorf Infos:** Mehrzeiliges Menü für Name, Landherr, Level, Bewohner, Arbeiter, Betten/Obdachlose, Vorrat und XP-Quellen.
- **Sichtbare Belohnung:** Bauabschluss meldet XP-Zuwachs, Gesamt-XP und Level; Level-up zeigt Titel und spielt einen Sound.

### Neuerungen in 0.2.7-alpha.2 (Live-Hotfix)

- **Fertigstellung repariert:** `contribute` und `fund` lesen die echte Kiste nur noch im Hauptthread; kein `Block entity is null, asynchronous access?` mehr beim Materialtransfer.
- **Kiste vor dem Eingang:** Die Position einen Block vor der rotierten Eingangstür wird validiert und weiterhin über V6 persistent gespeichert.
- **Menüführung:** Kistenmenü schließt beim Hotbar-Start; letzter Bauplanslot ist echte Zurück-Aktion statt Glasfüller.
- **Bewohneraktionen:** Sichere Versammlung und Einzelteleport zur Glocke; Entfernen aus dem Register ohne Villager-Tod; alte `#0`- und Duplikatdaten werden beim Laden repariert.
- **Diagnose und Klarheit:** Clientfehler erscheinen auch im Serverlog; `Farm` erklärt Bauernhaus + Feld eindeutig.

### Neuerungen in 0.2.7-alpha.1 (Live-Feedback P0/P1)

- **Bewohnernummern repariert:** Batch-Scans und spätere Registrierungen vergeben fortlaufende, eindeutige Nummern ohne erneutes `#1`.
- **Verlorene Bewohner:** Todespersistenz, eigener Menübereich mit eigenem Item-Typ, automatische Entfernung aus Arbeitszuweisungen und gemeinsames Aufräumen nur der Verluste.
- **Direkter Menüzugang:** `/bl` öffnet das Dorfmenü; ein Kompass-Eintrag stellt das Menü-Item ins Inventar.
- **Baustellenkiste am Spieler:** Die bestätigte Fußposition wird validiert und in `build_sites` sowie `buildings` gespeichert; alte Datensätze behalten ihren Legacy-Fallback.
- **Hotbar ohne Zweithand-Verlassen:** Zurück/Verlassen bleibt in der Hotbar, die Zweithand enthält kein Werkzeug mehr.
- **Mehr Orientierung:** Level-Item mit fehlenden XP und nächster Freischaltung sowie kurze Erklärung der Arbeiterzuweisung.
- **Migration V6:** Verlustmarkierung und persistente Kistenkoordinaten; V1–V5 bleiben unverändert und der V5→V6-Upgrade ist getestet.

### Neuerungen in 0.2.6-alpha.1 (Reparaturrunde)

- **Hotbar-Menü ab der Glocke:** Bauen, Baustellen, Bewohner und Vorschau. Baupläne erscheinen in der Hotbar; mehr als acht Objekte werden mit Weiter-Pfeil paginiert.
- **Zurück/Verlassen:** Offhand-Aktion geht stufenweise zurück bis zum Root und beendet dort den Modus.
- **Gesperrte Baupläne:** bleiben sichtbar und erklären Levelbedarf und Freischaltung direkt im Itemtext.
- **Vorschau und Hotbar:** Auswahl startet die Vorschau 2 Blöcke vor dem Spieler und wechselt direkt in den Edit-Modus, nicht mehr über der Glocke.
- **Bewohnernamen:** große Namensliste plus fortlaufende `#Nummer`; Anzeige als `Name #Nummer` statt UUID-Fragment.
- **Bauplanreparatur:** Feld neben dem Bauernhaus, vollständige Betten aus Kopf-/Fußteil, Türen mit oberer/unterer Hälfte.
- **Verifier:** `verifier/` enthält Abnahmekriterien und Laufprotokolle; 28 Unit-Tests plus echter Paper-/Blockstate-Lauf.

### Neuerungen in 0.2.5-alpha.1 (P2/P3)

- **Echte Job-Sites:** Komposter und Schmiedetisch werden zugewiesen und mit `MemoryKey.JOB_SITE` verknüpft; die Mine enthält jetzt eine echte Schmiedetafel.
- **Bewohnerdetail:** alle registrierten Bewohner mit/ohne Bett, Anforderungen, Bettzuweisung und Auswahl des Arbeitsgebäudes.
- **Bettbelegung über Y-Ebenen korrigiert:** Mehrere Betten an derselben X/Z-Position werden jetzt korrekt unterschieden.
- **P3-Kurztexte:** einheitliches Muster Aktion → kurze Bestätigung → nächster Schritt statt langer Chat-Anweisungen.
- Recherche und Zahlenprüfung in `docs/VILLAGER_MECHANICS_RESEARCH.md` dokumentiert.

### Neuerungen in 0.2.4-alpha.1 (Build-Flow)

- Kisten-GUI mit klaren Menüpunkten und einheitlichen Glas-Füllern; Bauoptionen werden **8 pro Seite** mit Weiter/Zurück-Pfeilen paginiert.
- Platzierung standardmäßig **2 Blöcke vor dem Spieler**; Türen und andere directional Blockdaten rotieren korrekt mit der Spielerorientierung.
- Vollständige Edit-Hotbar mit `x±`, `z±`, links/rechts, hoch/runter und Bestätigen/Abbrechen; Sneak steuert Anker und Abbruch.
- Bewohnerdetail mit Anforderungen, Bettzuweisung und Auswahl des Arbeitsgebäudes.
- Eisen-Golems und andere Kampfentitäten werden nicht mehr pauschal durch den Dorfschutz blockiert; geschützt bleiben Villager und dekorative Objekte.
- Gras, hohes Gras, Farn und großer Farn werden beim Platzieren ignoriert/überschrieben.
- Selftest akzeptiert optional `/bl admin selftest <Typ> <x> <y> <z> <Rotation>`.

### Neuerungen in 0.2.3-alpha.1 (Hotbar-Baumodus)

- **Verankerte Preview:** Der Bauplan bleibt beim Umhergehen an seiner Position; Verschieben und Rotieren verwenden dieselbe Session und Kollisionsprüfung.
- **Hotbar-Werkzeugmodus:** Nach Preview-Auswahl über `/bl build tools` oder das Baummenü. Werkzeuge für Position, links/rechts, Anker, Bestätigen und Abbrechen.
- **Sichere Inventar-Session:** SQLite-Snapshot von Inventar, Rüstung, Offhand/Extras und Slot vor der ersten Ersetzung; PDC-Werkzeuge und Sperren gegen Drop, Drag, Klick, Offhand-Swap und fremde Container.
- **Wiederherstellung:** idempotent nach Bestätigen, Abbrechen, Logout, Tod, Weltwechsel, Reload und Serverstopp; Logout während Snapshot-Speicherung wird abgefangen.
- **Formular-Fallback:** Alle Bewegungs-/Rotationsaktionen bleiben über das Platzierungsmenü verfügbar; Hotbar ist optional.
- `/bl admin itemtest` prüft den ItemStack-NBT-Roundtrip auf dem laufenden Server.

### Neuerungen in 0.2.2-alpha.1

- **Baustellenkiste:** echte Kiste am Gebäudeanker mit Materialbestand, Lieferstand, Auftragsstatus und Restmaterial/Info nach Abschluss.
- **Rechtsklick auf die Kiste:** Auftragsmenü; Sneak + Rechtsklick öffnet das physische Inventar.
- Materialbeiträge kommen direkt aus Spielerinventar oder Rathausvorrat und werden aus dem realen Kistenbestand abgeleitet.
- FAWE überspringt die Kiste; Materialcommit bei Baustart, Rückgabe bei normalem Fehler, Reservierung bei Timeout.
- **Automatisches Bewohnerregister:** Meeting-Point an der Dorfglocke bestätigt, Bett im Claim registriert unbestätigt; Wanderer bleiben außen vor.
- **Versammlungsritual:** Sneak + Rechtsklick auf die Dorfglocke oder Aktion im Arbeiter-Menü; live Zählung von Anwesenden, neu Bestätigten und Bettlosen.
- Arbeiterzuweisung nutzt das dorffweite Register ohne 12-Block-Limit.
- **Dorfmenü-Kompass:** `/bl menu` oder automatisch bei Gründung; Rechtsklick öffnet Dorf-/Baumenüs.
- `/bl admin tp <Dorf-ID>` teleportiert mit Prüfung auf sicheren Stand.
- `/bl admin selftest <Typ>` funktioniert auch ohne Koordinaten am anvisierten Block.
- Timeout nach bereits erfolgreichem FAWE-Bau wird unterdrückt; kein `LATE_FAILURE_IGNORED` mehr nach `SUCCESS`.

### Änderungen in 0.2.1-alpha.1

- Preview wird vor dem Bestätigen geschlossen; eigene Ghost-Positionen blockieren die Validierung nicht mehr.
- FAWE-Aktionen besitzen Aktions-ID, Chunk-Prüfung, Fortschrittslogs, Timeout und genau einen Ergebnis-Callback.
- `/bl admin auditselftest` schreibt und liest eine eindeutige Audit-Probe.
- `logging.level: INFO|DEBUG` und `logging.action-timeout-seconds` sind konfigurierbar.
- Der Aktivierungslog zeigt die tatsächliche JVM-Version.
- Questtexte nennen konkrete Klickziele; Arbeitergebäude verweisen nach Fertigstellung auf `/bl workers`.
- Das Bau-Revamp mit Baustellenkiste ist in [docs/BAU_REVAMP_RESEARCH.md](docs/BAU_REVAMP_RESEARCH.md) beschrieben.

## Voraussetzungen

- Paper 1.21.11
- Java 21 auf Build- und Zielsystem
- **Erforderlich:** FAWE 2.16.3 für den echten Gebäudebau
- Optional: Floodgate für native Bedrock-Formulare
- Optional später: LuckPerms für externe Rang-Spiegelung

SQLite wird als Fat-JAR mitgeliefert. Neben den üblichen Desktop-/Linux-Bibliotheken enthält das JAR ausdrücklich die seit SQLite-JDBC 3.53 separaten **Android-Natives**.

## Build

```bash
# Linux/macOS, JAVA_HOME auf JDK 21 setzen
./gradlew build

# Windows
gradlew.bat build
```

Ergebnisse in `build/libs/`:

- `BlockLords-0.3.0-alpha.3.jar` — **deploybares Fat-JAR**, diese Datei verwenden
- `BlockLords-0.3.0-alpha.3-thin.jar` — nur für Analyse/Entwicklung, enthält keinen SQLite-Treiber

Tests ausführen:

```bash
./gradlew test
```

## Installation auf dem Testserver

1. Release-JAR nach `plugins/BlockLords-0.3.0-alpha.3.jar` kopieren.
2. Server vollständig stoppen und wieder starten.
3. Log prüfen: `BlockLords 0.3.0-alpha.3 aktiviert: Phase 2 ...`; Schema V11 bleibt ohne neue Migration erhalten.
4. Daten und Migrationen liegen unter `plugins/BlockLords/`.
5. Vor manuellen Eingriffen `/bl admin backup` ausführen. Backups liegen unter `plugins/BlockLords/backups/`.

Entwicklung, Veröffentlichung, Deployment und Konsolenauswertung erfolgen über den aktiven Coding-/Deploy-Agenten. Alexander übernimmt zusätzlich die spielerische Abnahme und priorisiert das Feedback.

## Erster manueller Abnahmetest

1. **Start:** `/bl admin list` zeigt noch keine Dörfer; `/bl admin backup` erzeugt eine Datenbankdatei.
2. **Dorf vorbereiten:** Eine Glocke, ein Bett, Ackerland/Getreide/Komposter und einen Arbeitsblock wie ein Lesepult platzieren.
3. **Quest starten:** Mit einem Nicht-OP-Spieler die Glocke rechtsklicken und „Gründungsquest starten“ wählen.
4. **Quest abschließen:** Bett, Nahrungsquelle und Arbeitsblock anklicken. Das Gründungspaket darf nur einmal ausgegeben werden.
5. **Gründen:** Über Menü/Formular einen Namen wählen oder mit Blick auf die Glocke `/bl found Eichhain` ausführen.
6. **Persistenz prüfen:** `/bl admin list` zeigt das Dorf. Nach einem Neustart müssen Claim und Landherr erhalten bleiben.
7. **Schutz prüfen:** Ein zweiter Spieler darf weder Blöcke abbauen noch Container/Dorfbewohner benutzen. Der Landherr darf es. `/bl admin bypass` muss ausdrücklich aktiviert werden und wird auditiert.
8. **Bedrock prüfen:** Gründung und Dorfinfo vollständig über native Formulare ausführen. Ohne Floodgate müssen Chest-GUI und Befehle weiterhin funktionieren.
9. **Altbesitz prüfen:** Mit `/bl admin alt pos1` und `pos2` einen Bereich markieren, registrieren und anschließend einen kollidierenden Claim versuchen. Dieser muss mit konkreter Fehlerursache abgelehnt werden.
10. **Zerfall prüfen:** `/bl admin decay` darf Statuswerte ändern, niemals jedoch den Schutz öffnen. Mit `decay.enabled: false` bleibt Zerfall vollständig deaktiviert.
11. **FAWE-Diagnose:** In einer freien, vollständig geladenen Testfläche `/bl admin selftest RATHAUS <x> <y> <z>` ausführen. Der direkte Baupfad muss ohne Fehler 99 Blöcke erzeugen. Ungeladene Chunks müssen sofort eine verständliche Fehlermeldung mit Aktions-ID erzeugen; `/bl admin auditselftest` muss anschließend sichtbar sein.
12. **Bauplan testen:** Im Dorf `/bl build preview RATHAUS`, Vorschau mit `/bl build confirm` bestätigen, Material mit `/bl build contribute` oder `/bl build fund` vollständig bestücken und danach `/bl build start` ausführen. Die Hologramme bleiben für Hammer/manuelle Hilfe sichtbar; `/bl build auto` startet ausdrücklich den vollautomatischen Bau.
13. **Lager testen:** `/bl storage deposit` und anschließend `/bl storage` verwenden. Volle Lager dürfen keine Ressourcen vernichten; Entnahmen und Baustellenfinanzierung müssen im Audit erscheinen.
14. **Arbeiter testen:** Farm und Mine bauen, Bewohner in der Nähe platzieren und über `/bl workers` zuweisen. Nahrung einlagern und Produktionsbericht prüfen.
15. **Forschung testen:** Bibliothek bauen, `/bl research start` ausführen und anschließend Wohnhaus II als Bauplan bestätigen.
16. **Persistenz:** Nach Bau, Produktion und Forschung den Server neu starten. Gebäude, Lager, Arbeiterzuordnung, XP und Forschungsstatus müssen erhalten bleiben.
17. **Baustellenkiste:** Nach Preview-Confirm muss eine echte Kiste an der bestätigten Spielerposition stehen. Rechtsklick öffnet das Auftragsmenü; Inventar- und Vorratstransfers müssen im realen Kistenbestand erscheinen. FAWE darf die Kiste nicht ersetzen und ihre Position muss nach Neustart sowie Gebäudeabschluss erhalten bleiben.
18. **Bewohnerregister:** Bewohner mit Dorfglocken-Meeting-Point werden als bestätigt, Bettbewohner als unbestätigt erfasst. Sneak + Rechtsklick auf die Glocke muss Anwesende, neue Bestätigungen und bettlose Bewohner melden.
19. **Bedienung:** `/bl menu` liefert den Kompass; Rechtsklick öffnet Menüs. `/bl admin selftest RATHAUS` funktioniert ohne Koordinaten. `/bl admin tp <ID>` findet einen sicheren Zielpunkt oder meldet einen Fehler.
20. **Timeout-Race:** Nach erfolgreichem FAWE-Selftest mindestens 25 Sekunden warten. Es darf kein `LATE_FAILURE_IGNORED` nach `SUCCESS` erscheinen.
21. **Hotbar-Session:** Preview wählen, `/bl build tools`, rotieren/verschieben/Anker lösen und bestätigen. Originalinventar muss exakt zurückkehren. Tests zusätzlich mit Abbrechen, Logout/Join, Tod, Weltwechsel und Serverstopp wiederholen; keine Items dürfen dupliziert werden. `/bl admin itemtest` muss erfolgreich sein.
22. **Formular-Fallback:** Dieselben Platzierungsaktionen auf Bedrock über das Platzierungsmenü ausführen; keine Hotbar-Übernahme ist erforderlich.
23. **Build-Flow:** Bauoptionen mit Pfeilen paginieren, Bauplan zwei Blöcke vor Spieler platzieren und Edit-Hotbar für X/Z, Rotation und Höhe nutzen. Sneak steuert Anker und Abbrechen.
24. **Front und Gras:** Türseite muss zum Spieler zeigen. Gras/hohes Gras/Farn wird beim Platzieren überschrieben, andere Blöcke bleiben Kollisionen.
25. **Bewohnerdetail:** Alle registrierten Bewohner mit/ohne Bett öffnen, Anforderungen lesen, freies Bett zuweisen und Arbeitsgebäude auswählen.
26. **Golems:** Eigene Eisen-Golems müssen Zombies im Dorf angreifen können; Villager und dekorative Objekte bleiben geschützt.
27. **Job-Sites:** Bauer erhält Komposter, Minenarbeiter erhält Schmiedetisch. `/bl admin selftest MINE <x> <y> <z> <Rotation>` muss die echte Schmiedetafel erzeugen.
28. **Bewohnerdetail:** Alle registrierten Bewohner mit/ohne Bett öffnen, Anforderungen lesen, freies Bett zuweisen und Arbeitsgebäude auswählen.
29. **P3-Texte:** Kurze Hinweise lesen und befolgen; Detailinformationen bleiben per Klick verfügbar, nicht als lange Chat-Anweisung.
30. **Missionen:** `/bl missions` öffnet zwei persönliche Angebote und eine Dorfmission. Holzmission annehmen und in Teilbeträgen 32 Holz einlagern; Fortschritt und einmalige XP prüfen. Wiederholung gibt 0 XP. Baustellenhilfe und gemeinsame Nahrungsmission testen, Mission kostenlos ersetzen und persönliche Mission anpinnen. Neustart/Login darf weder Fortschritt noch Belohnung duplizieren; Bedrock nutzt dieselben Aktionen als Formular.
31. **Einwanderung und Produktion:** `/bl immigration` zeigt Voraussetzungen und Wanderer. Nach dem Wartezyklus einen Wanderer annehmen: 16 Nahrung, eindeutiger Bewohner mit Bett, +30 XP beim ersten Mal und +5 bei weiteren Aufnahmen. Doppelklick, Ablehnung, Tod und Neustart erzeugen keine Duplikate oder Zusatzkosten. `/bl production` prüft geplanten/akzeptierten Ertrag, Verbrauch und Pausengründe. Offline- und Ruhegrenzen beachten.

## Befehle

| Befehl | Funktion |
|---|---|
| `/bl` | Dorfmenü am aktuellen Standort oder zur anvisierten Glocke öffnen |
| `/bl menu` | Dorfmenü-Kompass erhalten; Rechtsklick öffnet Dorf-/Baumenüs |
| `/bl info` | Dorfinfo zur anvisierten Glocke oder am aktuellen Standort |
| `/bl quest` | Aktuellen Gründungsfortschritt anzeigen |
| `/bl found <Name>` | Dorf an der anvisierten Glocke gründen |
| `/bl claim [confirm]` | Aktuellen angrenzenden Chunk nach Vorschau bestätigt beanspruchen |
| `/bl border` | Nahe rote Vollwand-Grenzen persönlich ein-/ausblenden; standardmäßig aus |
| `/bl plot` | Eigene beziehungsweise verwaltbare persönliche Parzellen öffnen |
| `/bl plot list` | Als Landherr die Parzellenverwaltung öffnen |
| `/bl plot assign <Spieler> [confirm]` | Aktuellen freien Claim-Chunk nach Bestätigung zuweisen |
| `/bl plot release <ID> confirm` | Abholfrist beziehungsweise bestätigte Freigabe auslösen |
| `/bl storage` | Vorrat öffnen; `/bl storage deposit` lagert passende Inventar-Items ein |
| `/bl build` | Baupläne öffnen; `preview`, `tools`, `move`, `left`, `right`, `confirm`, `cancel`, `contribute`, `fund`, `start`, `sites`, `select` |
| `/bl workers` | Arbeiterübersicht; `assign <Gebäude-ID>`, `unassign <Arbeiter-ID>` |
| `/bl research` | Forschung öffnen beziehungsweise mit `start` beginnen |
| `/bl missions` | Zwei persönliche Angebote und eine Dorfmission öffnen; `accept <ID>`, `replace <ID> [confirm]`, `pin <ID>` |
| `/bl immigration` | Wartezyklus und Wanderer öffnen; `accept <ID>` und `reject <ID>` für Landherr/Gefolgsmann |
| `/bl production` | Geplanter und akzeptierter Ertrag, Verbrauch, Lager und Pausengründe |
| `/bl level` | Dorf-Level, XP und Status anzeigen |
| `/bl admin selftest <Typ> <x> <y> <z>` | Direkten FAWE-Baupfad ohne Dorfveränderung diagnostizieren |
| `/bl admin list` | Dorf-IDs, Level und Status anzeigen |
| `/bl admin reload` | Konfiguration validieren und sicher neu laden |
| `/bl admin backup` | SQLite-Backup erzeugen und alte Backups rotieren |
| `/bl admin decay` | Zerfallsprüfung ohne Schutzänderung ausführen |
| `/bl admin audit [n]` | Letzte Audit-Einträge anzeigen |
| `/bl admin auditselftest` | Audit-Schreib-/Leseprobe mit eindeutiger ID ausführen |
| `/bl admin itemtest` | ItemStack-NBT-Serialisierung und Rücklesung prüfen |
| `/bl admin bypass` | Eigenen Admin-Bypass umschalten und auditieren |
| `/bl admin tp <Dorf-ID>` | Sicher zur Dorfglocken-Umgebung teleportieren |
| `/bl admin disband <ID> confirm` | Claim bestätigt auflösen; Gebäude bleiben stehen |
| `/bl admin transfer <ID> <Spieler>` | Dorf auf einen Online-Spieler übertragen |
| `/bl admin alt pos1` / `pos2` | Altparzellen-Eckpunkte setzen |
| `/bl admin alt register <Spieler\|unbekannt> <Name>` | Altparzelle registrieren |
| `/bl admin alt remove <ID>` / `list` | Altparzelle entfernen oder auflisten |
