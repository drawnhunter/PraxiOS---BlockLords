package eu.praxios.blocklords.model;

import java.util.List;

public record ChunkStage(int minLevel, int maxChunks, int emeraldCost) {
    public static ChunkStage forLevel(List<ChunkStage> stages, int level) {
        ChunkStage result = null;
        for (ChunkStage stage : stages) {
            if (stage.minLevel() <= level) result = stage;
        }
        if (result == null) throw new IllegalStateException("Keine Chunk-Stufe für dieses Dorf-Level konfiguriert.");
        return result;
    }

    public static ChunkStage forNextChunk(List<ChunkStage> stages, int currentCount) {
        return stages.stream().filter(stage -> currentCount < stage.maxChunks()).findFirst()
                .orElseThrow(() -> new IllegalStateException("Das konfigurierte Chunk-Limit ist erreicht."));
    }
}
