
package org.ourworld.animalai.personality;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public final class Personality {

    private int fear;
    private int curiosity;
    private int courage;
    private int sociability;

    public Personality(
            int fear,
            int curiosity,
            int courage,
            int sociability
    ) {
        this.fear = clamp(fear);
        this.curiosity = clamp(curiosity);
        this.courage = clamp(courage);
        this.sociability = clamp(sociability);
    }

    public static Personality random(
            int min,
            int max
    ) {
        int safeMin = Math.max(0, Math.min(100, min));
        int safeMax = Math.max(0, Math.min(100, max));

        if (safeMin > safeMax) {
            int temp = safeMin;
            safeMin = safeMax;
            safeMax = temp;
        }

        ThreadLocalRandom random =
                ThreadLocalRandom.current();

        return new Personality(
                random.nextInt(safeMin, safeMax + 1),
                random.nextInt(safeMin, safeMax + 1),
                random.nextInt(safeMin, safeMax + 1),
                random.nextInt(safeMin, safeMax + 1)
        );
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public int getFear() {
        return fear;
    }

    public void setFear(int fear) {
        this.fear = clamp(fear);
    }

    public int getCuriosity() {
        return curiosity;
    }

    public void setCuriosity(int curiosity) {
        this.curiosity = clamp(curiosity);
    }

    public int getCourage() {
        return courage;
    }

    public void setCourage(int courage) {
        this.courage = clamp(courage);
    }

    public int getSociability() {
        return sociability;
    }

    public void setSociability(int sociability) {
        this.sociability = clamp(sociability);
    }

    public int getTrait(String trait) {
        return switch (trait.toLowerCase()) {
            case "fear" -> fear;
            case "curiosity" -> curiosity;
            case "courage" -> courage;
            case "sociability" -> sociability;
            default -> throw new IllegalArgumentException(
                    "Неизвестная характеристика: " + trait
            );
        };
    }

    public void setTrait(String trait, int value) {
        switch (trait.toLowerCase()) {
            case "fear" -> setFear(value);
            case "curiosity" -> setCuriosity(value);
            case "courage" -> setCourage(value);
            case "sociability" -> setSociability(value);
            default -> throw new IllegalArgumentException(
                    "Неизвестная характеристика: " + trait
            );
        }
    }

    public Personality copy() {
        return new Personality(
                fear,
                curiosity,
                courage,
                sociability
        );
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Personality other)) return false;

        return fear == other.fear
                && curiosity == other.curiosity
                && courage == other.courage
                && sociability == other.sociability;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                fear,
                curiosity,
                courage,
                sociability
        );
    }

    @Override
    public String toString() {
        return "Personality{" +
                "fear=" + fear +
                ", curiosity=" + curiosity +
                ", courage=" + courage +
                ", sociability=" + sociability +
                '}';
    }
}
