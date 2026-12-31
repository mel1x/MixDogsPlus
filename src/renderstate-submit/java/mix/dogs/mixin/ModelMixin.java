package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import @CAMERA_STATE_IMPORT@;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class ModelMixin {
    @Shadow protected EntityModel<?> model;

    // AgeableMobRenderer selects a fresh vanilla model before every submission.
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;@CAMERA_STATE_DESC@)V", at = @At("HEAD"))
    private void dogs$model(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
        if (state instanceof DogState dog && dog.breed != null) {
            model = DogModel.forBreed(dog.breed);
            SleepLetters.submit(dog, pose, nodes, camera);
        }
    }
}
