# Verifier v25 — 0.3.4-alpha.2 Hotfix für Rezept, Hammerfokus und Überlappung

Zielversion: **0.3.4-alpha.2**. Behebt ausschließlich die erste Live-Runde aus #252. Keine neue Migration, Schematic-Datei, Abhängigkeit oder Änderung an Materialformel und NPC-Produktion. v24 bleibt historisch erhalten; #251/#246 bleiben geschlossen.

## Automatisierte Kriterien

- Neues Hammer-Rezept `WCW /  S  /  S `: zwei `OAK_PLANKS`, ein `COBBLESTONE`, zwei `STICK`. Es kollidiert nicht mehr mit der Steinspitzhacke. Recipe-Book-Key und vorhandene universelle Items bleiben unverändert.
- Ein universeller Hammer verwendet den direkt angeklickten Block einer aktiven Baustelle und nicht mehr nur die letzte Menüauswahl. Der Direktklick wählt die Baustelle und setzt im selben Aufruf den nächsten freien Block. Ein nicht zugehöriger oder fehlender Klick verändert weder Auswahl noch Welt/Material. Ein Klick auf ein vorhandenes Hologramm-`BlockDisplay` wird über dessen gültiges `construction_guide`-PDC auf dieselbe Baustelle aufgelöst; fremde Entities sind nicht zulässig.
- Alte Lohenruten mit numerischer ID behalten ihre ursprüngliche Bindung und benötigen keinen Direktfokus.
- Sneak+Rechtsklick auf eine aktive Baustelle pausiert beziehungsweise setzt fort. Der Aufruf verwendet den vorhandenen `ConstructionService.startAutomatic`-Pfad: FAWE-Batchgrenzen, zugewiesener Builder und dessen Bauhütten-Auto-Schalter bleiben maßgeblich. Kein neuer paralleler Bauprozess.
- Vorschau, Verschieben, Rotieren und Bestätigung prüfen alle rotierten Blockpositionen vorhandener Baustellen. Auch noch nicht reale Hologramm-/Open-Positionen reservieren ihre Fläche. Claims, persönliche Parzellen und echte Weltkollisionen bleiben zusätzlich bestehen.
- Eine Überlappung wird mit vorhandener Baustellen-ID und Koordinate verständlich abgelehnt. Eine nicht überlappende Baustelle bleibt zulässig; die Bestätigung validiert erneut. Bestehende Altüberlappungen dürfen durch `putIfAbsent` keine Exception erzeugen.
- Bestehende alpha.1-Funktionen bleiben erhalten: Werker-/Tür-Normalisierung, beide Türhälften als MANUAL, Rezept-/Brennstoffschutz nur für markierte Items, Queue/Kosten und Abschluss.
- Java-21-Clean-Build mit **200 Tests ohne Failure/Error/Skip**, `git diff --check`, Fat-JAR, V13, fehlende V14 und unveränderte Schematic-Ressourcen.
- Paper 1.21.11/Java 21 und 26.3/Java 25 mit aktualisiertem externem Verifier: neue Rezeptpositionen, PDC/Glanz/Serialisierung, Crafting-/Brennstoffschutz, Werker-/Tür-Blockdaten und komplette Bauhütte mit 99 Blöcken/125 Positionen. Keine Behauptung einer Client-Crafting-, Fokus- oder Menü-Sichtabnahme durch den Verifier.

## Live-Abnahme durch Alexander

1. Mit **3 Bruchstein + 2 Stöcken** in der alten Anordnung weiterhin eine **Steinspitzhacke** herstellen. Mit `Holzbretter – Bruchstein – Holzbretter`, danach mittig je ein Stock, genau einen universellen Hammer erhalten. Bereits vorhandene universelle Hämmer bleiben gültig.
2. Zwei aktive Baustellen mit demselben Hammer direkt anklicken. Der Klick wählt die jeweils angeklickte Baustelle und baut dort; ein Klick auf einen fremden/entfernten Block darf nicht an der zuletzt benutzten Baustelle bauen.
3. Sneak+Rechtsklick pausiert und setzt denselben Auftrag fort. Mit zugewiesenem Builder und deaktiviertem Bauhütten-Auto darf kein FAWE-Fallback starten.
4. Eine neue Baustelle exakt sowie teilweise über eine vorhandene, noch nicht gebaute Baustelle positionieren. Vorschau beziehungsweise Bestätigung muss mit ID/Koordinate ablehnen. Eine ausreichend entfernte Baustelle bleibt möglich.
5. Kurzregression: Werker mit beliebiger Richtung und eine Tür mit abweichender Ausrichtung/Türseite setzen. Werker normalisiert, beide Türhälften zählen gemeinsam, keine Materialschuld.
6. Optional mit Builder kombinieren und abschließen; keine Änderung an Tempo, Materialformel oder Abschluss ist zu erwarten. Neustart weiterhin nur mit erneutem Direktfokus, keine automatische Builder-Fortsetzung behaupten.

**Technischer Stand:** 31 gezielte Tests für Hotfix-Bereiche einschließlich Hologramm-Direktfokus bestanden. Verworfene neue Testaufbauten waren eine checked Repository-Exception in einer Lambda und eine doppelt vorhandene alte Shape-Assertion; beide wurden im Testcode korrigiert. Der erste vollständige Build vor der Hologramm-Erweiterung bestand mit 199 Tests in 7m 9s. Der finale Build mit **200 Tests ohne Failure/Error/Skip** bestand in 6m 36s. JAR-SHA256 `e9579fb985fe08c87db87e9d3f1b0485ae09bffcfbe5b2cfbbffb6ea26302a22`; Build/Dist hashgleich.

**Paper bestanden:** 1.21.11/Java 21 mit `PASTE-642fd6ba`, 99 Blöcke in 4030 ms, 125 Positionen und TPS 19,2/19,2/19,2; 26.3/Java 25 mit `PASTE-8988a8e2`, 99 Blöcken in 2688 ms, 125 Positionen und TPS 19,6/19,6/19,6. Beide bestehen das neue Rezept, PDC/Glanz/Serialisierung, Crafting-/Brennstoffschutz und Werker-/Tür-Blockdaten; sauberer Shutdown, V13 integral/Foreign-Key-frei und keine Fachdatenänderung außerhalb erlaubter Produktionslaufzeit. Nachweise in `verifier/runs/2026-12-01-v25-paper121-server.log` und `2026-12-01-v25-paper263-server.log`. CI, Release und Produktivnachweis werden erst nach ihren tatsächlichen Ergebnissen ergänzt.
