package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.model.VillageStats;

import java.util.Optional;
import java.util.function.Consumer;

public interface VillageScanGateway {
    Optional<VillageStats> fresh(Village village);
    void request(Village village, Consumer<VillageStats> callback);
}
