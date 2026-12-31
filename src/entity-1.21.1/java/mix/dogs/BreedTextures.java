package mix.dogs;

import java.util.EnumMap;
import net.minecraft.resources.ResourceLocation;

public final class BreedTextures {
    private static final EnumMap<Breed, ResourceLocation> MAP = new EnumMap<>(Breed.class);
    public static final ResourceLocation COLLAR = ResourceLocation.fromNamespaceAndPath("mixdogsplus", "textures/collar.png");
    public static final ResourceLocation NAP_FONT = ResourceLocation.fromNamespaceAndPath("mixdogsplus", "nap");

    public static ResourceLocation of(Breed breed) {
        return MAP.computeIfAbsent(breed, b -> ResourceLocation.fromNamespaceAndPath("mixdogsplus", b.texturePath));
    }
}
