package mix.dogs.mixin;

import mix.dogs.DogModel;
import net.minecraft.client.renderer.entity.layers.WolfCollarLayer;
import net.minecraft.resources.@RES_CLASS@;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(WolfCollarLayer.class)
abstract class CollarMixin {
    @ModifyArg(method = "@COLLAR_METHOD@",
        at = @At(value = "INVOKE", target = "@COLLAR_TARGET@"), index = 0)
    private @RES_CLASS@ dogs$collar(@RES_CLASS@ vanilla) {
        return ((WolfCollarLayer) (Object) this).getParentModel() instanceof DogModel
            ? DogModel.COLLAR : vanilla;
    }
}
