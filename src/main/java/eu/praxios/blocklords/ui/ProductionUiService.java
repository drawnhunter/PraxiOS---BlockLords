package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.model.ProductionReport;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.ProductionService;
import eu.praxios.blocklords.service.StorageService;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ProductionUiService {
    private final ProductionService production;
    private final StorageService storage;
    private final UiService ui;

    public ProductionUiService(ProductionService production, StorageService storage, UiService ui) {
        this.production = production;
        this.storage = storage;
        this.ui = ui;
    }

    public void open(Player player, Village village) {
        open(player, village, () -> ui.openVillage(player, village));
    }

    public void open(Player player, Village village, Runnable back) {
        production.report(village.id(), view -> {
            if (!player.isOnline()) return;
            List<UiAction> actions = new ArrayList<>();
            ProductionReport report = view.current();
            String content;
            if (report != null) {
                content = (report.active() ? "Aktive Produktion" : "Offline-Produktion") + " · "
                        + String.format(java.util.Locale.GERMAN, "%.1f", report.effectiveCycles()) + " Arbeitszyklen"
                        + "\n" + production.cycleInfo()
                        + "\nBauern " + report.farmers() + " · Minenarbeiter " + report.miners()
                        + "\nBerichtszeit " + Instant.ofEpochMilli(report.recordedAt());
                for (ProductionReport.Entry entry : report.resources()) {
                    int rejected = Math.max(0, entry.planned() - entry.accepted());
                    int consumed = entry.resource() == eu.praxios.blocklords.model.ResourceType.NAHRUNG
                            ? report.foodConsumed() : 0;
                    int net = entry.accepted() - consumed;
                    List<String> lore = new ArrayList<>();
                    lore.add("Vor Lagerlimit erzeugt: " + entry.planned());
                    lore.add("Eingelagert: +" + entry.accepted());
                    lore.add("Verbrauch: -" + consumed);
                    lore.add("Nicht eingelagert: " + rejected);
                    lore.add("Bestand: " + storage.balances(village.id()).getOrDefault(entry.resource(), 0)
                            + "/" + storage.capacity(village.id()) + " pro Ressource");
                    if (rejected == 0) lore.add("Vollständig eingelagert.");
                    else if (entry.accepted() == 0) lore.add("Nichts eingelagert – Lager voll.");
                    else lore.add("Teilweise eingelagert – Lager voll.");
                    actions.add(UiAction.of(entry.resource().canonicalItem(), entry.resource().displayName()
                            + " · " + signed(net) + " netto (" + signed(entry.accepted()) + "/-" + consumed + ")",
                            () -> openResource(player, village, report, entry, back), lore.toArray(new String[0])));
                }
                List<String> pauses = production.pauseLines(report);
                if (!pauses.isEmpty()) {
                    actions.add(UiAction.of(Material.BARRIER, "Pausen und Gründe", () -> { },
                            pauses.toArray(new String[0])));
                }
            } else {
                content = view.legacyText() == null ? "Noch keine strukturierte Produktionsperiode gespeichert."
                        : "Bisheriger Dorfbericht: " + view.legacyText();
                actions.add(UiAction.of(Material.MAP, "Noch kein Bericht", () -> { },
                        "Der nächste abgeschlossene Arbeitszyklus wird hier aufgeschlüsselt."));
            }
            actions.add(UiAction.of(Material.BOOK, "Arbeitszyklen verstehen", () -> { }, production.cycleInfo(),
                    production.offlineLimitInfo(), "Klick auf eine Ressource öffnet ihre Detailwerte."));
            actions.add(UiAction.of(Material.CHEST, "Zum Dorfvorrat", () -> ui.openStorage(player, village)));
            actions.add(UiAction.of(Material.ARROW, "Zurück", back::run));
            ui.openActions(player, "Produktion · " + village.name(), content, actions);
        });
    }

    private void openResource(Player player, Village village, ProductionReport report, ProductionReport.Entry entry,
                              Runnable back) {
        int rejected = Math.max(0, entry.planned() - entry.accepted());
        int consumed = entry.resource() == eu.praxios.blocklords.model.ResourceType.NAHRUNG ? report.foodConsumed() : 0;
        int balance = storage.balances(village.id()).getOrDefault(entry.resource(), 0);
        List<UiAction> actions = new ArrayList<>();
        actions.add(UiAction.of(Material.CLOCK, "Vor Lagerlimit erzeugt: " + entry.planned(), () -> { },
                "Ertrag der abgelaufenen Arbeitszyklen vor dem Lagerlimit.",
                "Mehr Arbeiter oder mehr Zyklen erhöhen diesen Wert."));
        actions.add(UiAction.of(Material.CHEST, "Eingelagert: +" + entry.accepted(), () -> { },
                "Diese Menge wurde tatsächlich in den Dorfvorrat aufgenommen."));
        actions.add(UiAction.of(Material.BREAD, "Verbrauch: -" + consumed, () -> { },
                entry.resource() == eu.praxios.blocklords.model.ResourceType.NAHRUNG
                        ? "Versorgung der Arbeiter: effektive Zyklen × Arbeiter, aufgerundet."
                        : "Diese Ressource hat in diesem Bericht keinen Arbeiterverbrauch."));
        actions.add(UiAction.of(Material.BARRIER, "Nicht eingelagert: " + rejected, () -> { },
                "Ein volles Lager hat die Aufnahme dieser Menge verhindert.",
                "Entnehme Ressourcen oder erweitere das Lager, um Platz zu schaffen."));
        actions.add(UiAction.of(Material.MAP, "Bestand/Limit: " + balance + "/" + storage.capacity(village.id()),
                () -> { }, "Aktueller Vorrat und Kapazität, keine Produktionsmenge."));
        actions.add(UiAction.of(Material.BOOK, "So entsteht der Ertrag", () -> { },
                productionExplanation(entry.resource()).toArray(new String[0])));
        actions.add(UiAction.of(Material.ARROW, "Zurück zur Produktion", () -> open(player, village, back)));
        ui.openActions(player, "Produktion · " + entry.resource().displayName(), "Detailwerte für diesen Bericht.", actions);
    }

    private List<String> productionExplanation(eu.praxios.blocklords.model.ResourceType resource) {
        List<String> lines = new ArrayList<>();
        switch (resource) {
            case NAHRUNG -> {
                lines.add("4 Nahrung und 6 Weizen pro Bauer und vollem Zyklus.");
                lines.add("Plugin-Ertrag; kein echtes Backen durch den NPC erforderlich.");
            }
            case WEIZEN -> lines.add("6 Weizen pro Bauer und vollem Zyklus.");
            case STEIN -> lines.add("6 Stein pro Minenarbeiter und vollem Zyklus.");
            case KOHLE -> lines.add("50 % Chance auf 1 Kohle je Minenarbeiter und vollem Zyklus; 0 ist normal.");
            case SMARAGD -> lines.add("25 % Chance auf 1 Smaragd je Minenarbeiter und vollem Zyklus; 0 ist normal.");
            default -> lines.add("Derzeit keine regelmäßige Produktionslinie für diese Ressource.");
        }
        lines.add("Mehr Arbeiter erhöhen den Ertrag; Offline-Ertrag und Chancen sind halbiert.");
        return lines;
    }

    private String signed(int amount) {
        return amount > 0 ? "+" + amount : Integer.toString(amount);
    }
}
