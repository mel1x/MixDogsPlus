package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionf;

public final class SleepLetters {
    public static final FormattedCharSequence Z = FormattedCharSequence.forward("Z", Style.EMPTY.withFont(
        BreedTextures.NAP_FONT));

    public static float age(float time, int i) { return SleepMath.age(time, i); }
    public static float scale(float age) { return SleepMath.scale(age); }
    public static float tilt(float age) { return SleepMath.tilt(age); }
    public static float x(float age) { return SleepMath.x(age); }
    public static float y(float age) { return SleepMath.y(age); }
    public static int color(DogState s, float age) { return SleepMath.color(s.toPose(), age); }

    public static void render(DogState s, PoseStack pose, MultiBufferSource buffer, int light, Quaternionf camera) {
        if (s.rest != Rest.Action.NAP || s.isInvisible || s.distanceToCameraSq > 576) return;
        float size = (s.isBaby ? .55f : 1) * s.scale;
        double yaw = Math.toRadians(s.bodyRot);
        double reach = (s.breed.length * .5 + 4.6) * size / 16;
        var font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(-Math.sin(yaw) * reach, (s.isBaby ? 1.02 : .81) * size, Math.cos(yaw) * reach);
        pose.mulPose(camera);
        DogPose snapshot = s.toPose();
        for (int i = 0; i < 3; i++) {
            float age = SleepMath.age(s.restTime, i);
            int color = SleepMath.color(snapshot, age);
            if (color == 0) continue;
            float scale = SleepMath.scale(age) * size;
            pose.pushPose();
            pose.translate(size * SleepMath.x(age), size * SleepMath.y(age), 0);
            pose.mulPose(new Quaternionf().rotationZ(-SleepMath.tilt(age)));
            pose.scale(scale, -scale, scale);
            font.drawInBatch(Z, -6f, -3f, color, false, pose.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, light);
            pose.popPose();
        }
        pose.popPose();
    }
}
