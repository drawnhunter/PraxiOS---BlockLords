package eu.praxios.blocklords.model;

import org.bukkit.block.data.BlockData;

public record WorldBlock(BlockLink location, BlockData data) {
}
