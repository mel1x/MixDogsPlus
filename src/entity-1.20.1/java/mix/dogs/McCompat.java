package mix.dogs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class McCompat {
    static boolean canAgeUp(Wolf wolf) { return wolf.isBaby(); }
    // 1.20.1 LivingEntity.getScale() already returns 0.5f for babies; DogActions multiplies by 0.55/.65 itself.
    static double entityScale(Wolf wolf) { return 1.0; }
    static ItemParticleOption itemParticle(Item item) { return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(item)); }
    static int particleLevel(Minecraft client) {
        var s = client.options.particles().get();
        return s == ParticleStatus.MINIMAL ? 0 : s == ParticleStatus.DECREASED ? 1 : 2;
    }
    static float initialY(ModelPart part) { return part.getInitialPose().y; }
    static float initialZ(ModelPart part) { return part.getInitialPose().z; }
}
