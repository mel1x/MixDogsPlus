package mix.dogs;

import java.util.Locale;
import java.util.UUID;

public enum Breed {
    HUSKY("Хаски", 7, 7, 13, 4, 0, 4),
    CORGI("Корги", 4, 7, 14, 5, 0, 2),
    BEAGLE("Бигль", 6, 6, 12, 5, 1, 2),
    SHEPHERD("Овчарка", 8, 7, 15, 5, 0, 3),
    DALMATIAN("Далматин", 8, 6, 14, 4, 1, 2),
    SHIBA("Сиба", 6, 7, 12, 3, 0, 3),
    RETRIEVER("Ретривер", 7, 8, 14, 4, 1, 4),
    COLLIE("Колли", 7, 7, 14, 4, 2, 4),
    DACHSHUND("Такса", 3, 5, 16, 5, 1, 2),
    SAMOYED("Самоед", 7, 9, 13, 3, 0, 5);

    public final String label;
    public final int legs, width, length, ear, fold, brush;
    public final String texturePath;
    // Freeze the original UUID buckets even if enum declarations are reordered.
    private static final Breed[] ALL = {HUSKY, CORGI, BEAGLE, SHEPHERD, DALMATIAN,
        SHIBA, RETRIEVER, COLLIE, DACHSHUND, SAMOYED};

    Breed(String label, int legs, int width, int length, int ear, int fold, int brush) {
        this.label = label;
        this.legs = legs;
        this.width = width;
        this.length = length;
        this.ear = ear;
        this.fold = fold;
        this.brush = brush;
        this.texturePath = "textures/" + name().toLowerCase(Locale.ROOT) + ".png";
    }

    public int depth() { return this == DACHSHUND ? 5 : this == SAMOYED ? 8 : 7; }

    public int snout() {
        return this == DACHSHUND || this == SHEPHERD ? 4 : this == CORGI || this == SHIBA ? 2 : 3;
    }

    public boolean curled() { return this == SHIBA || this == SAMOYED; }

    public static Breed pick(UUID id, String name) {
        if (name != null) {
            String key = name.strip().split(" ", 2)[0];
            for (Breed b : ALL)
                if (key.equalsIgnoreCase(b.name()) || key.equalsIgnoreCase(b.label)) return b;
        }
        return ALL[Math.floorMod(id.hashCode(), ALL.length)];
    }
}
