package pl.farmbuilder.farm;

public enum Category {
    FOOD("Jedzenie"), WOOD("Drewno"), STONE("Kamień i lawa"), CRAFT("Rzemiosło i mikstury"),
    ANIMALS("Zwierzęta"), XP("XP i moby");

    public final String label;
    Category(String label) { this.label = label; }
}
