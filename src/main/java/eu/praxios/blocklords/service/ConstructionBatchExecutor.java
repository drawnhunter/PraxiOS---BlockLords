package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.WorldBlock;

import java.util.List;
import java.util.function.Consumer;

@FunctionalInterface
public interface ConstructionBatchExecutor {
    void pasteBatch(List<WorldBlock> blocks, Consumer<Integer> success, Consumer<Throwable> failure);
}
