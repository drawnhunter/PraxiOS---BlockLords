package eu.praxios.blocklords.model;

import org.bukkit.block.data.BlockData;

import java.util.UUID;

public record ConstructionBlock(int ordinal, BlockLink link, BlockData data, State state, Source source,
                                UUID actor, boolean contributionRecorded) {
    public enum State { OPEN, RESERVED, BUILT, BLOCKED }
    public enum Source { MANUAL, HAMMER, FAWE, BUILDER }

    public ConstructionBlock withState(State newState, Source newSource, UUID newActor) {
        return new ConstructionBlock(ordinal, link, data, newState, newSource, newActor, contributionRecorded);
    }
}
