package eu.praxios.blocklords.service;

import com.sk89q.worldedit.registry.state.BooleanProperty;
import com.sk89q.worldedit.registry.state.EnumProperty;
import com.sk89q.worldedit.registry.state.Property;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SchematicTestRegistries {
    private SchematicTestRegistries() {
    }

    static List<String> states() {
        try {
            return Files.readAllLines(Path.of("src/test/resources/blueprint-blockstates.txt")).stream()
                    .filter(line -> !line.isBlank()).toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Schematic-Testregistry fehlt", exception);
        }
    }

    static List<String> types() {
        Map<String, String> defaults = new java.util.TreeMap<>();
        for (String state : states()) {
            String base = state.split("\\[", 2)[0];
            defaults.putIfAbsent(base, state);
        }
        List<String> result = new ArrayList<>();
        for (String special : List.of("minecraft:unused", "minecraft:air", "minecraft:cave_air", "minecraft:void_air")) {
            String value = defaults.remove(special);
            if (value != null) result.add(value);
        }
        result.addAll(defaults.values());
        return List.copyOf(result);
    }

    static Map<String, List<Property<?>>> properties() {
        Map<String, Map<String, Set<String>>> values = new LinkedHashMap<>();
        for (String state : states()) {
            String base = state;
            String suffix = "";
            int bracket = state.indexOf('[');
            if (bracket >= 0) {
                base = state.substring(0, bracket);
                suffix = state.substring(bracket + 1, state.length() - 1);
            }
            Map<String, Set<String>> block = values.computeIfAbsent(base, ignored -> new LinkedHashMap<>());
            if (suffix.isEmpty()) continue;
            for (String entry : suffix.split(",")) {
                String[] pair = entry.split("=", 2);
                block.computeIfAbsent(pair[0], ignored -> new LinkedHashSet<>()).add(pair[1]);
            }
        }
        Map<String, List<Property<?>>> result = new LinkedHashMap<>();
        values.forEach((base, block) -> {
            List<Property<?>> properties = new ArrayList<>();
            block.forEach((name, entries) -> {
                List<String> sorted = entries.stream().sorted().toList();
                if (Set.of("false", "true").containsAll(sorted)) {
                    properties.add(new BooleanProperty(name,
                            new ArrayList<>(sorted.stream().map(Boolean::valueOf).toList())));
                } else if (sorted.stream().allMatch(value -> value.matches("-?\\d+"))) {
                    properties.add(new com.sk89q.worldedit.registry.state.IntegerProperty(name,
                            new ArrayList<>(sorted.stream().map(Integer::valueOf).toList())));
                } else {
                    properties.add(new EnumProperty(name, new ArrayList<>(sorted)));
                }
            });
            result.put(base, properties);
        });
        return result;
    }

    static org.bukkit.block.data.BlockData createBlockData(String state) {
        if (!state.split("\\[", 2)[0].endsWith("_wall")) return org.bukkit.Bukkit.createBlockData(state);
        Map<org.bukkit.block.BlockFace, org.bukkit.block.data.type.Wall.Height> heights =
                new java.util.EnumMap<>(org.bukkit.block.BlockFace.class);
        for (org.bukkit.block.BlockFace face : java.util.List.of(org.bukkit.block.BlockFace.NORTH,
                org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.WEST)) {
            heights.put(face, org.bukkit.block.data.type.Wall.Height.NONE);
        }
        boolean up = false;
        int bracket = state.indexOf('[');
        if (bracket >= 0) {
            for (String entry : state.substring(bracket + 1, state.length() - 1).split(",")) {
                String[] pair = entry.split("=", 2);
                if (pair[0].equals("up")) up = Boolean.parseBoolean(pair[1]);
                else if (Set.of("north", "east", "south", "west").contains(pair[0])) {
                    heights.put(org.bukkit.block.BlockFace.valueOf(pair[0].toUpperCase()),
                            org.bukkit.block.data.type.Wall.Height.valueOf(pair[1].toUpperCase()));
                }
            }
        }
        return wallProxy(heights, up);
    }

    private static org.bukkit.block.data.type.Wall wallProxy(
            Map<org.bukkit.block.BlockFace, org.bukkit.block.data.type.Wall.Height> heights, boolean up) {
        Map<org.bukkit.block.BlockFace, org.bukkit.block.data.type.Wall.Height> state =
                new java.util.EnumMap<>(org.bukkit.block.BlockFace.class);
        state.putAll(heights);
        boolean[] currentUp = {up};
        return (org.bukkit.block.data.type.Wall) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.data.type.Wall.class.getClassLoader(),
                new Class<?>[]{org.bukkit.block.data.type.Wall.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "clone" -> wallProxy(state, currentUp[0]);
                    case "getHeight" -> state.get((org.bukkit.block.BlockFace) args[0]);
                    case "setHeight" -> {
                        state.put((org.bukkit.block.BlockFace) args[0],
                                (org.bukkit.block.data.type.Wall.Height) args[1]);
                        yield null;
                    }
                    case "isUp" -> currentUp[0];
                    case "setUp" -> {
                        currentUp[0] = (boolean) args[0];
                        yield null;
                    }
                    case "getMaterial" -> org.bukkit.Material.COBBLESTONE_WALL;
                    case "getAsString", "toString" -> "wall" + state;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.toString());
                });
    }
}
