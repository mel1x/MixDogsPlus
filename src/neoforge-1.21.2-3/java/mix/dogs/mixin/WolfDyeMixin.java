package mix.dogs.mixin;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EquipmentLayerRenderer.class)
abstract class WolfDyeMixin {
    // NeoForge 21.2 and 21.3 turn the absent dye sentinel into opaque black.
    @Redirect(method = "renderLayers(Lnet/minecraft/world/item/equipment/EquipmentModel$LayerType;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/model/Model;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/resources/ResourceLocation;)V", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;getDefaultDyeColor(Lnet/minecraft/world/item/ItemStack;)I"))
    private int dogs$defaultWolfDye(IClientItemExtensions extensions, ItemStack stack) {
        int color = extensions.getDefaultDyeColor(stack);
        if (color == 0xff000000 && stack.is(Items.WOLF_ARMOR) && !stack.has(DataComponents.DYED_COLOR)) {
            return 0;
        }
        return color;
    }
}
