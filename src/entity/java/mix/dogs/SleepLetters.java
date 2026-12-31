package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Wolf;
import org.joml.Quaternionf;

public final class SleepLetters {
    public static final FormattedCharSequence Z = FormattedCharSequence.forward("Z", Style.EMPTY.withFont(
        BreedTextures.NAP_FONT));

    public static void render(Wolf wolf, DogPose s, Breed breed, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        if (wolf.isInvisible()) return;
        var client = Minecraft.getInstance();
        var cameraEntity = client.getCameraEntity();
        if (cameraEntity == null || cameraEntity.distanceToSqr(wolf) > 576) return;
        s.resetTransient();
        s.breed = breed;
        s.isBaby = wolf.isBaby();
        s.isSitting = wolf.isInSittingPose();
        s.isInWater = wolf.isInWater();
        s.isAngry = wolf.isAngry();
        ((DogActions.Holder) wolf).dogs$actions().extract(wolf, s, partial);
        if (s.rest != Rest.Action.NAP) return;
        float size = (s.isBaby ? .55f : 1) * (float) McCompat.entityScale(wolf);
        double yaw = Math.toRadians(Mth.rotLerp(partial, wolf.yBodyRotO, wolf.yBodyRot));
        double reach = (s.breed.length * .5 + 4.6) * size / 16;
        var font = client.font;
        var cam = client.getEntityRenderDispatcher().cameraOrientation();
        pose.pushPose();
        pose.translate(-Math.sin(yaw) * reach, (s.isBaby ? 1.02 : .81) * size, Math.cos(yaw) * reach);
        pose.mulPose(cam);
        for (int i = 0; i < 3; i++) {
            float age = SleepMath.age(s.restTime, i);
            int color = SleepMath.color(s, age);
            if (color == 0) continue;
            float scale = SleepMath.scale(age) * size;
            pose.pushPose();
            pose.translate(@SLEEP_X_SIGN@size * SleepMath.x(age), size * SleepMath.y(age), 0);
            pose.mulPose(new Quaternionf().rotationZ(@SLEEP_TILT_SIGN@SleepMath.tilt(age)));
            pose.scale(@SLEEP_SCALE_X_SIGN@scale, -scale, scale);
            font.drawInBatch(Z, -6f, -3f, color, false, pose.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, light);
            pose.popPose();
        }
        pose.popPose();
    }
}
