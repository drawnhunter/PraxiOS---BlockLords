package eu.praxios.blocklords.model;

public enum Role {
    LANDHERR("Landherr"),
    GEFOLGSMANN("Gefolgsmann"),
    BUERGER("Bürger"),
    ASYL("Asyl");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
