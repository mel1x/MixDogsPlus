package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WolfRenderer.class)
abstract class WolfMixin extends MobRenderer<Wolf, WolfModel<Wolf>> {
    @org.spongepowered.asm.mixin.Unique
    private final DogPose dogs$sleepPose = new DogPose();

    protected WolfMixin(EntityRendererProvider.Context ctx, WolfModel<Wolf> model, float shadow) {
        super(ctx, model, shadow);
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/animal/Wolf;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void dogs$renderHead(Wolf wolf, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, CallbackInfo ci) {
        Breed breed = DogActions.breedOf(wolf);
        this.model = DogModel.forBreed(breed);
        SleepLetters.render(wolf, dogs$sleepPose, breed, partialTicks, pose, buffer, light);
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Wolf;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void dogs$texture(Wolf wolf, CallbackInfoReturnable<ResourceLocation> ci) {
        ci.setReturnValue(BreedTextures.of(DogActions.breedOf(wolf)));
    }
}
