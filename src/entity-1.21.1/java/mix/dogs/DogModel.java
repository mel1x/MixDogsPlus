package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Wolf;

public final class DogModel extends WolfModel<Wolf> {
    public static final ResourceLocation COLLAR = BreedTextures.COLLAR;
    private static final EnumMap<Breed, DogModel> CACHE = new EnumMap<>(Breed.class);
    public static DogModel forBreed(Breed b) { return CACHE.computeIfAbsent(b, DogModel::new); }

    public final DogRig rig;
    private final ModelPart rootPart;
    private final DogPose pose = new DogPose();
    private float partialTick;
    private int tint = -1;

    private DogModel(Breed b) {
        this(b, DogRig.bake(b, true));
    }

    private DogModel(Breed b, ModelPart baked) {
        super(baked);
        this.rootPart = baked;
        this.rig = new DogRig(b, baked);
    }

    public ModelPart dogRoot() { return rootPart; }

    public DogPose lastPose() { return pose; }

    public void setupPose(DogPose p) {
        rig.setupAnim(p);
    }

    @Override public void setColor(int color) {
        this.tint = color;
        super.setColor(color);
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
        rig.setupAnim(pose);
    }

    @Override public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
        rootPart.render(poseStack, consumer, light, overlay, FastColor.ARGB32.multiply(color, tint));
    }
}
