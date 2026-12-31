package mix.dogs;

import java.util.EnumMap;
import net.minecraft.client.model.geom.ModelPart;
import @WOLF_MODEL_IMPORT@;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.@RES_CLASS@;

public final class DogModel extends WolfModel {
    public static final @RES_CLASS@ COLLAR = BreedTextures.COLLAR;
    private static final EnumMap<Breed, DogModel> CACHE = new EnumMap<>(Breed.class);
    public static DogModel forBreed(Breed b) { return CACHE.computeIfAbsent(b, DogModel::new); }

    public final DogRig rig;
    private final ModelPart rootPart;

    private DogModel(Breed b) {
        this(b, DogRig.bake(b, @DUMMY_PARTS@));
    }

    private DogModel(Breed b, ModelPart baked) {
        super(baked);
        this.rootPart = baked;
        this.rig = new DogRig(b, baked);
    }

    public ModelPart dogRoot() { return rootPart; }

    @Override public void setupAnim(WolfRenderState state) {
        DogState s = (DogState) state;
        rig.setupAnim(s.toPose());
    }
}
