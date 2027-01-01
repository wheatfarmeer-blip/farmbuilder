package pl.farmbuilder.farm;

public enum Level {
    SIMPLE("Proste"), MEDIUM("Średnie"), ADVANCED("Zaawansowane");

    public final String label;
    Level(String label) { this.label = label; }
}
