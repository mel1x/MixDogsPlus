package mix.dogs;

import java.util.EnumMap;
import net.minecraft.client.model.geom.ModelPart;
import @WOLF_MODEL_IMPORT@;
import net.minecraft.client.renderer.entity.state.WolfRenderState;

// Retain the game's equipment UVs, dye passes and damage overlays.
public final class DogArmor extends WolfModel {
    private static final EnumMap<Breed, DogArmor> MODELS = new EnumMap<>(Breed.class);
    public static DogArmor forBreed(Breed breed) {
        return MODELS.computeIfAbsent(breed, DogArmor::new);
    }

    public final DogArmorRig rig;
    private final ModelPart rootPart;

    private DogArmor(Breed b) {
        this(b, DogArmorRig.bake(b, @DUMMY_PARTS@));
    }

    private DogArmor(Breed b, ModelPart baked) {
        super(baked);
        this.rootPart = baked;
        this.rig = new DogArmorRig(b, baked);
    }

    public ModelPart dogRoot() { return rootPart; }

    @Override public void setupAnim(WolfRenderState state) {
        DogState s = (DogState) state;
        DogModel dog = DogModel.forBreed(s.breed);
        rig.setupAnim(s.toPose(), dog.rig);
    }
}
