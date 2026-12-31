package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class ModelMixin {
    @Shadow protected EntityModel<?> model;

    @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void dogs$model(LivingEntityRenderState state, PoseStack pose, MultiBufferSource buffer, int light, CallbackInfo ci) {
        if (state instanceof DogState dog && dog.breed != null) {
            model = DogModel.forBreed(dog.breed);
            SleepLetters.render(dog, pose, buffer, light, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        }
    }
}
