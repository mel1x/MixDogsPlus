package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Wolf;

public final class DogArmor extends WolfModel<Wolf> {
    private static final EnumMap<Breed, DogArmor> MODELS = new EnumMap<>(Breed.class);
    public static DogArmor forBreed(Breed breed) {
        return MODELS.computeIfAbsent(breed, DogArmor::new);
    }

    public final DogArmorRig rig;
    private final ModelPart rootPart;
    private final DogPose pose = new DogPose();
    private float partialTick;

    private DogArmor(Breed b) {
        this(b, DogArmorRig.bake(b, true));
    }

    private DogArmor(Breed b, ModelPart baked) {
        super(baked);
        this.rootPart = baked;
        this.rig = new DogArmorRig(b, baked);
    }

    public ModelPart dogRoot() { return rootPart; }

    public void setupPose(DogPose p, DogRig dog) {
        rig.setupAnim(p, dog);
    }

    @Override public void prepareMobModel(Wolf wolf, float limbSwing, float limbSwingAmount, float partial) {
        this.partialTick = partial;
    }

    @Override public void setupAnim(Wolf wolf, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        pose.resetTransient();
        pose.breed = rig.breed;
        pose.isBaby = wolf.isBaby();
        pose.isSitting = wolf.isInSittingPose();
        pose.isInWater = wolf.isInWater();
        pose.isAngry = wolf.isAngry();
        pose.isInvisible = wolf.isInvisible();
        pose.hasCollar = wolf.isTame();
        pose.ageInTicks = ageInTicks;
        pose.yRot = netHeadYaw;
        pose.xRot = headPitch;
        pose.walkAnimationPos = limbSwing;
        pose.walkAnimationSpeed = limbSwingAmount;
        pose.headRollAngle = wolf.getHeadRollAngle(partialTick);
        pose.bodyRot = Mth.rotLerp(partialTick, wolf.yBodyRotO, wolf.yBodyRot);
        pose.scale = wolf.getScale();
        pose.bodyRollNeg16 = wolf.getBodyRollAngle(partialTick, -.16f);
        pose.bodyRoll0 = wolf.getBodyRollAngle(partialTick, 0);
        pose.bodyRollNeg20 = wolf.getBodyRollAngle(partialTick, -.2f);
        pose.phase = (wolf.getUUID().hashCode() & 255) * .37f;
        ((DogActions.Holder) wolf).dogs$actions().extract(wolf, pose, partialTick);
        rig.setupAnim(pose, DogModel.forBreed(rig.breed).rig);
    }

    @Override public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
        rootPart.render(poseStack, consumer, light, overlay, color);
    }
}
