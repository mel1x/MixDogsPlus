package mix.dogs;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

// Retain the game's equipment UVs, dye passes and damage overlays.
public final class DogArmorRig {
    private static final String[] LIMBS = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};
    public final Breed breed;
    private final ModelPart[] parts;
    public final ModelPart root, head, body;

    public DogArmorRig(Breed b, ModelPart root) {
        this.breed = b;
        this.root = root;
        this.parts = root.getAllParts().toArray(ModelPart[]::new);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
    }

    public static ModelPart bake(Breed b, boolean legacyDummyParts) {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        float height = b.depth();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
            .addBox(-3, -3.82f, -4, 6, 6, 4, new CubeDeformation(1.23f, .49f, .88f)), PartPose.ZERO);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        float angle = (float) Math.PI / 2;
        body.addOrReplaceChild("backplate", CubeListBuilder.create().texOffs(18, 14)
            .addBox(-3, -4.5f, -3, 6, 9, 6, new CubeDeformation((b.width - 6) * .5f + .29f,
                (b.length - 14) * .5f + .14f, (height - 6) * .5f + .24f)),
            PartPose.offsetAndRotation(0, -.15f, 4.5f - b.length * .5f, angle, 0, 0));
        body.addOrReplaceChild("shoulders", CubeListBuilder.create().texOffs(21, 0)
            .addBox(-4, -3, -3.5f, 8, 6, 7, new CubeDeformation((b.width - 8) * .5f + .74f, .08f,
                (height - 7) * .5f + .62f)), PartPose.offsetAndRotation(0, .1f, 4.28f - b.length, angle, 0, 0));
        var tail = root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.ZERO);
        for (String limb : LIMBS) {
            var leg = root.addOrReplaceChild(limb, CubeListBuilder.create(), PartPose.ZERO);
            leg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-1, -4.2f, -1, 2, 8, 2, new CubeDeformation(.08f, 0, .08f)), PartPose.ZERO);
        }
        if (legacyDummyParts) {
            head.addOrReplaceChild("real_head", CubeListBuilder.create(), PartPose.ZERO);
            tail.addOrReplaceChild("real_tail", CubeListBuilder.create(), PartPose.ZERO);
            root.addOrReplaceChild("upper_body", CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    public void setupAnim(DogPose s, DogRig dog) {
        for (ModelPart part : parts) part.resetPose();
        dog.setupAnim(s);
        var source = dog.root;
        root.loadPose(source.storePose());
        root.xScale = source.xScale;
        root.yScale = source.yScale;
        root.zScale = source.zScale;
        head.loadPose(dog.head.storePose());
        head.xScale = dog.head.xScale;
        head.yScale = dog.head.yScale;
        head.zScale = dog.head.zScale;
        body.loadPose(source.getChild("body").storePose());
        for (String name : LIMBS) {
            var segment = root.getChild(name);
            var leg = source.getChild(name);
            segment.visible = s.breed.legs >= 5;
            segment.loadPose(leg.storePose());
            var guard = segment.getChild("shin");
            guard.loadPose(leg.getChild("shin").storePose());
            // Keep the greave between the knee and the ankle at full flexion.
            guard.yScale = guard.y / 8.7f;
            guard.y += guard.y * .48f * (float) Math.cos(guard.xRot) - .15f * (float) Math.cos(segment.xRot);
            guard.z += leg.getChild("shin").y * .48f * (float) Math.sin(guard.xRot) + .15f * (float) Math.sin(segment.xRot);
        }
    }
}
