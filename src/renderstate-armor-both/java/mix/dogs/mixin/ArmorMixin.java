package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import @WOLF_MODEL_IMPORT@;
import @ARMOR_BUFFER_IMPORT@;
import net.minecraft.client.renderer.entity.layers.WolfArmorLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WolfArmorLayer.class)
abstract class ArmorMixin {
    @Shadow @Final private WolfModel adultModel;
    @Shadow @Final private WolfModel babyModel;

    @Redirect(method = "@ARMOR_METHOD@(Lcom/mojang/blaze3d/vertex/PoseStack;@ARMOR_BUFFER_DESC@ILnet/minecraft/client/renderer/entity/state/WolfRenderState;FF)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;adultModel:@WOLF_MODEL_DESC@"))
    private WolfModel dogs$fitAdult(WolfArmorLayer layer, PoseStack pose, @ARMOR_BUFFER_CLASS@ buffer,
                                    int light, WolfRenderState state, float yaw, float pitch) {
        return state instanceof DogState dog && dog.breed != null ? DogArmor.forBreed(dog.breed) : adultModel;
    }

    @Redirect(method = "@ARMOR_METHOD@(Lcom/mojang/blaze3d/vertex/PoseStack;@ARMOR_BUFFER_DESC@ILnet/minecraft/client/renderer/entity/state/WolfRenderState;FF)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;babyModel:@WOLF_MODEL_DESC@"))
    private WolfModel dogs$fitBaby(WolfArmorLayer layer, PoseStack pose, @ARMOR_BUFFER_CLASS@ buffer,
                                   int light, WolfRenderState state, float yaw, float pitch) {
        return state instanceof DogState dog && dog.breed != null ? DogArmor.forBreed(dog.breed) : babyModel;
    }
}
