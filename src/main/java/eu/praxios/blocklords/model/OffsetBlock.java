package eu.praxios.blocklords.model;

import org.bukkit.block.data.BlockData;

public record OffsetBlock(int x, int y, int z, BlockData data) {
}
