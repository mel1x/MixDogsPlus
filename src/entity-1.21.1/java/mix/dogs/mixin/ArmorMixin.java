package mix.dogs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mix.dogs.*;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.WolfArmorLayer;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WolfArmorLayer.class)
abstract class ArmorMixin {
    @Shadow @Final private WolfModel<Wolf> model;
    @Unique private WolfModel<Wolf> dogs$active;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Wolf;FFFFFF)V", at = @At("HEAD"))
    private void dogs$begin(PoseStack pose, MultiBufferSource buffer, int light, Wolf wolf,
                            float limbSwing, float limbSwingAmount, float partial, float ageInTicks,
                            float netHeadYaw, float headPitch, CallbackInfo ci) {
        dogs$active = DogArmor.forBreed(DogActions.breedOf(wolf));
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Wolf;FFFFFF)V", at = @At("RETURN"))
    private void dogs$end(PoseStack pose, MultiBufferSource buffer, int light, Wolf wolf,
                          float limbSwing, float limbSwingAmount, float partial, float ageInTicks,
                          float netHeadYaw, float headPitch, CallbackInfo ci) {
        dogs$active = null;
    }

    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Wolf;FFFFFF)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;model:Lnet/minecraft/client/model/WolfModel;"))
    private WolfModel<Wolf> dogs$fitRender(WolfArmorLayer layer) {
        return dogs$active != null ? dogs$active : model;
    }

    @Redirect(method = "maybeRenderColoredLayer(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/AnimalArmorItem;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;model:Lnet/minecraft/client/model/WolfModel;"))
    private WolfModel<Wolf> dogs$fitColor(WolfArmorLayer layer) {
        return dogs$active != null ? dogs$active : model;
    }

    @Redirect(method = "maybeRenderCracks(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ItemStack;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;model:Lnet/minecraft/client/model/WolfModel;"))
    private WolfModel<Wolf> dogs$fitCracks(WolfArmorLayer layer) {
        return dogs$active != null ? dogs$active : model;
    }
}
