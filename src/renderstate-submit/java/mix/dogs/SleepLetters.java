package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import @CAMERA_STATE_IMPORT@;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionf;

public final class SleepLetters {
    public static final FormattedCharSequence Z = FormattedCharSequence.forward("Z", Style.EMPTY.withFont(
        new FontDescription.Resource(BreedTextures.NAP_FONT)));

    public static float age(float time, int i) { return SleepMath.age(time, i); }
    public static float scale(float age) { return SleepMath.scale(age); }
    public static float tilt(float age) { return SleepMath.tilt(age); }
    public static float x(float age) { return SleepMath.x(age); }
    public static float y(float age) { return SleepMath.y(age); }
    public static int color(DogState s, float age) { return SleepMath.color(s.toPose(), age); }

    public static void submit(DogState s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (s.rest != Rest.Action.NAP || s.isInvisible || s.distanceToCameraSq > 576) return;
        float size = (s.isBaby ? .55f : 1) * s.scale;
        double yaw = Math.toRadians(s.bodyRot);
        double reach = (s.breed.length * .5 + 4.6) * size / 16;
        pose.pushPose();
        pose.translate(-Math.sin(yaw) * reach, (s.isBaby ? 1.02 : .81) * size, Math.cos(yaw) * reach);
        pose.@POSE_ROTATE@(camera.orientation);
        DogPose snapshot = s.toPose();
        for (int i = 0; i < 3; i++) {
            float age = SleepMath.age(s.restTime, i);
            int color = SleepMath.color(snapshot, age);
            if (color == 0) continue;
            float scale = SleepMath.scale(age) * size;
            pose.pushPose();
            pose.translate(size * SleepMath.x(age), size * SleepMath.y(age), 0);
            pose.@POSE_ROTATE@(new Quaternionf().rotationZ(-SleepMath.tilt(age)));
            pose.scale(scale, -scale, scale);
            nodes.submitText(pose, -6, -3, Z, false, Font.DisplayMode.NORMAL, s.lightCoords, color, 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
