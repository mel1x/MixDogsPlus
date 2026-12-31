package mix.dogs.mixin;

import mix.dogs.*;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import @WOLF_IMPORT@;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WolfRenderer.class)
abstract class WolfMixin {
    @Inject(method = "createRenderState()Lnet/minecraft/client/renderer/entity/state/WolfRenderState;", at = @At("HEAD"), cancellable = true)
    private void dogs$create(CallbackInfoReturnable<WolfRenderState> ci) {
        ci.setReturnValue(new DogState());
    }

    @Inject(method = "extractRenderState(@WOLF_DESC@Lnet/minecraft/client/renderer/entity/state/WolfRenderState;F)V", at = @At("TAIL"))
    private void dogs$extract(Wolf wolf, WolfRenderState state, float partial, CallbackInfo ci) {
        if (!(state instanceof DogState s)) return;
        s.breed = DogActions.breedOf(wolf);
        s.collarColor = wolf.isTame() ? wolf.getCollarColor() : null;
        DogPose pose = s.toPose();
        ((DogActions.Holder) wolf).dogs$actions().extract(wolf, pose, partial);
        s.sit = pose.sit;
        s.interest = pose.interest;
        s.water = pose.water;
        s.air = pose.air;
        s.anger = pose.anger;
        s.rest = pose.rest;
        s.restSide = pose.restSide;
        s.restTime = pose.restTime;
        s.restWeight = pose.restWeight;
        s.cycle = pose.cycle;
        s.bite = pose.bite;
        s.bond = pose.bond;
        s.texture = BreedTextures.of(s.breed);
        s.phase = (wolf.getUUID().hashCode() & 255) * .37f;
    }
}
