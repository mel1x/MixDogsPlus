package mix.dogs;

import java.util.EnumMap;
import net.minecraft.resources.@RES_CLASS@;

public final class BreedTextures {
    private static final EnumMap<Breed, @RES_CLASS@> MAP = new EnumMap<>(Breed.class);
    public static final @RES_CLASS@ COLLAR = @MAKE_RES@("mixdogsplus", "textures/collar.png");
    public static final @RES_CLASS@ NAP_FONT = @MAKE_RES@("mixdogsplus", "nap");

    public static @RES_CLASS@ of(Breed breed) {
        return MAP.computeIfAbsent(breed, b -> @MAKE_RES@("mixdogsplus", b.texturePath));
    }
}
