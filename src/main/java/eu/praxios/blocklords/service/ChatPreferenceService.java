package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.ChatPreferenceRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatPreferenceService {
    private final JavaPlugin plugin;
    private final ChatPreferenceRepository repository;
    private final VillageService villages;
    private final TaskRunner tasks;
    private final Map<UUID, Long> selections = new ConcurrentHashMap<>();

    public ChatPreferenceService(JavaPlugin plugin, ChatPreferenceRepository repository,
                                 VillageService villages, TaskRunner tasks) {
        this.plugin = plugin;
        this.repository = repository;
        this.villages = villages;
        this.tasks = tasks;
    }

    public void loadInitial() throws Exception {
        selections.clear();
        repository.findAll().forEach(preference -> selections.put(preference.playerId(), preference.villageId()));
    }

    public List<Village> eligible(UUID playerId) {
        return villages.all().stream().filter(village -> villages.role(village.id(), playerId) != null)
                .sorted(Comparator.comparing(Village::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public Role role(UUID playerId, long villageId) {
        return villages.role(villageId, playerId);
    }

    public boolean hasExplicitSelection(UUID playerId) {
        return selections.containsKey(playerId);
    }

    public Optional<ChatContext> context(UUID playerId) {
        Long selected = selections.get(playerId);
        if (selected != null) {
            Optional<ChatContext> explicit = contextFor(villages.byId(selected).orElse(null), playerId);
            if (explicit.isPresent()) return explicit;
        }
        List<Village> owned = villages.owned(playerId);
        if (owned.size() == 1) return contextFor(owned.getFirst(), playerId);
        if (owned.size() > 1) return Optional.empty();
        List<Village> main = villages.all().stream().filter(village -> {
            Role role = villages.role(village.id(), playerId);
            return role == Role.BUERGER || role == Role.GEFOLGSMANN;
        }).toList();
        if (main.size() == 1) return contextFor(main.getFirst(), playerId);
        List<Village> guests = villages.all().stream()
                .filter(village -> villages.role(village.id(), playerId) == Role.ASYL).toList();
        if (guests.size() == 1) return contextFor(guests.getFirst(), playerId);
        return Optional.empty();
    }

    public void select(Player player, long villageId, Runnable completed) {
        Village village = villages.byId(villageId).orElse(null);
        if (village == null || villages.role(villageId, player.getUniqueId()) == null) {
            Msg.error(player, "Du bist in diesem Dorf kein Mitglied.");
            return;
        }
        tasks.database(() -> repository.save(player.getUniqueId(), villageId, System.currentTimeMillis()), saved -> {
            Role role = villages.role(village.id(), player.getUniqueId());
            if (role == null) {
                Msg.error(player, "Die Mitgliedschaft wurde während der Auswahl beendet. Der alte Chat bleibt aktiv.");
                return;
            }
            selections.put(player.getUniqueId(), saved.villageId());
            Msg.success(player, "Chat-Dorf ist nun '" + village.name() + "' · Rolle " + role.displayName() + ".");
            completed.run();
        }, error -> fail(player, error));
    }

    public void reset(Player player, Runnable completed) {
        tasks.database(() -> {
            repository.delete(player.getUniqueId());
            return null;
        }, ignored -> {
            selections.remove(player.getUniqueId());
            Msg.success(player, "Die Chat-Dorf-Auswahl wurde auf die automatische Regel zurückgesetzt.");
            completed.run();
        }, error -> fail(player, error));
    }

    private Optional<ChatContext> contextFor(Village village, UUID playerId) {
        if (village == null) return Optional.empty();
        Role role = villages.role(village.id(), playerId);
        return role == null ? Optional.empty() : Optional.of(new ChatContext(village, role));
    }

    private void fail(Player player, Throwable error) {
        Msg.error(player, "Chat-Dorf konnte nicht gespeichert werden: " + error.getMessage());
        plugin.getLogger().warning("Chat-Dorf konnte nicht gespeichert werden: " + error.getMessage());
    }

    public record ChatContext(Village village, Role role) {
    }
}
