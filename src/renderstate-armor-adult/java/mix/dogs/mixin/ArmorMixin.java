package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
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

    @Redirect(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/WolfRenderState;FF)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;adultModel:Lnet/minecraft/client/model/animal/wolf/WolfModel;"))
    private WolfModel dogs$fit(WolfArmorLayer layer, PoseStack pose, SubmitNodeCollector nodes,
                               int light, WolfRenderState state, float yaw, float pitch) {
        return state instanceof DogState dog && dog.breed != null ? DogArmor.forBreed(dog.breed) : adultModel;
    }
}
