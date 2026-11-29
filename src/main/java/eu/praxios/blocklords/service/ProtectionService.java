package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.LegacyPlot;
import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class ProtectionService {
    private final VillageService villages;
    private final AuditService audit;
    private final Supplier<BlockLordsConfig> config;
    private final Set<UUID> bypass = new HashSet<>();

    public ProtectionService(VillageService villages, AuditService audit) {
        this(villages, audit, null);
    }

    public ProtectionService(VillageService villages, AuditService audit, Supplier<BlockLordsConfig> config) {
        this.villages = villages;
        this.audit = audit;
        this.config = config;
    }

    public boolean canBuild(Player player, Location location) {
        return allowed(player, location, Access.BUILD);
    }

    public boolean canInteract(Player player, Location location) {
        return allowed(player, location, Access.INTERACT);
    }

    public boolean canOpenContainer(Player player, Location location) {
        return allowed(player, location, Access.CONTAINER);
    }

    public boolean canManageVillageObjects(Player player, Location location) {
        return allowed(player, location, Access.OBJECT);
    }

    private boolean allowed(Player player, Location location, Access access) {
        if (hasBypass(player)) return true;
        Optional<LegacyPlot> legacy = villages.legacyAt(location);
        if (legacy.isPresent()) {
            return legacy.get().owner() != null && legacy.get().owner().equals(player.getUniqueId());
        }
        Optional<PersonalPlot> personal = villages.personalAt(location);
        if (personal.isPresent()) return personalAllowed(player, personal.get(), access);
        Optional<Village> village = villages.at(location);
        if (village.isEmpty()) return true;
        Role role = villages.role(village.get().id(), player.getUniqueId());
        if (access == Access.CONTAINER || access == Access.OBJECT) return role == Role.LANDHERR;
        return role == Role.LANDHERR || role == Role.GEFOLGSMANN || role == Role.BUERGER;
    }

    private boolean personalAllowed(Player player, PersonalPlot plot, Access access) {
        if (!plot.owner().equals(player.getUniqueId())) return false;
        if (plot.status() == PersonalPlot.Status.ASSIGNED) {
            return villages.role(plot.villageId(), player.getUniqueId()) != null;
        }
        return plot.canCollect(System.currentTimeMillis(), formerAccessMillis())
                && (access == Access.INTERACT || access == Access.CONTAINER);
    }

    private long formerAccessMillis() {
        return config == null ? PersonalPlot.DEFAULT_FORMER_ACCESS_MILLIS : config.get().formerAccessMillis();
    }

    public boolean isProtected(Location location) {
        return villages.at(location).isPresent() || villages.legacyAt(location).isPresent()
                || villages.personalAt(location).isPresent();
    }

    public boolean sameZone(Location first, Location second) {
        return zone(first).equals(zone(second));
    }

    private Zone zone(Location location) {
        Optional<LegacyPlot> legacy = villages.legacyAt(location);
        if (legacy.isPresent()) return new Zone("LEGACY", legacy.get().id());
        Optional<PersonalPlot> personal = villages.personalAt(location);
        if (personal.isPresent()) return new Zone("PERSONAL", personal.get().id());
        Optional<Village> village = villages.at(location);
        if (village.isPresent()) return new Zone("VILLAGE", village.get().id());
        if (location.getWorld() == null) return new Zone("NONE", -1L);
        return new Zone("WILDERNESS", location.getWorld().getUID().getLeastSignificantBits());
    }

    private enum Access { BUILD, INTERACT, CONTAINER, OBJECT }

    public void deny(Player player, String reason) {
        player.sendActionBar(Component.text(reason, NamedTextColor.RED));
    }

    public boolean toggleBypass(Player player) {
        if (!player.hasPermission("blocklords.admin.bypass")) return false;
        boolean enabled;
        if (bypass.contains(player.getUniqueId())) {
            bypass.remove(player.getUniqueId());
            enabled = false;
        } else {
            bypass.add(player.getUniqueId());
            enabled = true;
        }
        audit.log(player, "ADMIN_BYPASS", enabled ? "aktiviert" : "deaktiviert");
        return enabled;
    }

    public boolean hasBypass(Player player) {
        return player.hasPermission("blocklords.admin.bypass") && bypass.contains(player.getUniqueId());
    }

    private record Zone(String type, long id) {
    }
}
