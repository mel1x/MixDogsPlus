package mix.dogs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;

final class McCompat {
    static boolean canAgeUp(Wolf wolf) { return wolf.canAgeUp(); }
    static double entityScale(Wolf wolf) { return wolf.getScale(); }
    static ItemParticleOption itemParticle(Item item) { return new ItemParticleOption(ParticleTypes.ITEM, item); }
    static int particleLevel(Minecraft client) {
        var s = client.options.particles().get();
        return s == ParticleStatus.MINIMAL ? 0 : s == ParticleStatus.DECREASED ? 1 : 2;
    }
    static float initialY(ModelPart part) { return part.getInitialPose().y(); }
    static float initialZ(ModelPart part) { return part.getInitialPose().z(); }
}
