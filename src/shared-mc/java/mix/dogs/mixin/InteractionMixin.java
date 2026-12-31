package mix.dogs.mixin;

import mix.dogs.DogActions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityEvent;
import @WOLF_IMPORT@;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Wolf.class)
abstract class InteractionMixin implements DogActions.Holder {
    @Unique private DogActions dogs$effects;

    @Override public DogActions dogs$actions() {
        if (dogs$effects == null) dogs$effects = new DogActions();
        return dogs$effects;
    }

    @Inject(method = "mobInteract", at = @At("HEAD"))
    private void dogs$offer(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        Wolf wolf = (Wolf) (Object) this;
        if (wolf.level().isClientSide()) dogs$actions().offer(wolf, player.getItemInHand(hand));
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true)
    private void dogs$event(byte event, CallbackInfo ci) {
        Wolf wolf = (Wolf) (Object) this;
        if (!wolf.level().isClientSide()) return;
        dogs$actions().event(wolf, event);
        if (event == EntityEvent.TAMING_FAILED) ci.cancel();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void dogs$tick(CallbackInfo ci) {
        Wolf wolf = (Wolf) (Object) this;
        if (wolf.level().isClientSide()) dogs$actions().tick(wolf);
    }
}
