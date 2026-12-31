package mix.dogs;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityEvent;
import @WOLF_IMPORT@;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

// Kept on the client entity, so unloading a wolf also drops its transient effects.
public final class DogActions {
    public interface Holder {
        DogActions dogs$actions();
    }

    public static final int MEAL = 23, BOND = 34;
    private int biteAt = -100, bondAt = -100, offeredAt = -100;
    private Item offered;
    private ItemParticleOption crumb;
    private float health = -1, cycle, advance;
    private boolean tame, initialized;
    private int lastVertical = -10;
    private final Rest rest = new Rest();
    private final Blend sit = new Blend(9), interest = new Blend(7), water = new Blend(6),
        air = new Blend(4), anger = new Blend(5);

    private static final class Blend {
        private final float step;
        private float from, to;
        Blend(int ticks) { step = 1f / ticks; }
        void tick(boolean active, boolean first) {
            if (first) to = active ? 1 : 0;
            from = to;
            to = Gait.clamp(to + (active ? step : -step), 0f, 1f);
        }
        float sample(float partial) { return Gait.smooth(from + (to - from) * partial); }
    }

    public static Breed breedOf(Wolf wolf) {
        var name = wolf.getCustomName();
        return Breed.pick(wolf.getUUID(), name == null ? null : name.getString());
    }

    public void offer(Wolf wolf, ItemStack stack) {
        if (!wolf.isFood(stack)) return;
        offeredAt = wolf.tickCount;
        offered = stack.getItem();
        // Growth is predicted locally. Adults wait for a health change or love event.
        if (McCompat.canAgeUp(wolf)) eat(wolf, offered);
    }

    private Item food(Wolf wolf) {
        if (wolf.tickCount - offeredAt < 30 && offered != null) return offered;
        double nearest = 16;
        Item result = null;
        for (var p : wolf.level().players()) {
            double d = wolf.distanceToSqr(p);
            if (d >= nearest || p.isSpectator()) continue;
            var hand = p.getMainHandItem();
            if (!wolf.isFood(hand)) hand = p.getOffhandItem();
            if (wolf.isFood(hand)) {
                result = hand.getItem();
                nearest = d;
            }
        }
        return result;
    }

    private void eat(Wolf wolf, Item item) {
        if (item == null || wolf.tickCount - biteAt < 4) return;
        biteAt = wolf.tickCount;
        offered = null;
        crumb = McCompat.itemParticle(item);
    }

    public void event(Wolf wolf, byte event) {
        switch (event) {
            case EntityEvent.TAMING_SUCCEEDED -> {
                bondAt = wolf.tickCount;
                offered = null;
            }
            case EntityEvent.TAMING_FAILED -> {
                biteAt = wolf.tickCount;
                crumb = null;
            }
            case EntityEvent.IN_LOVE_HEARTS -> eat(wolf, food(wolf));
        }
    }

    public void extract(Wolf wolf, DogPose state, float partial) {
        state.sit = initialized ? sit.sample(partial) : (state.isSitting ? 1 : 0);
        state.interest = interest.sample(partial);
        state.water = initialized ? water.sample(partial) : (state.isInWater ? 1 : 0);
        state.air = air.sample(partial);
        state.anger = initialized ? anger.sample(partial) : (state.isAngry ? 1 : 0);
        rest.sample(state, partial);
        state.cycle = cycle - advance * (1 - partial);
        state.bite = wolf.tickCount - biteAt + partial;
        state.bond = wolf.tickCount - bondAt + partial;
    }

    public void tick(Wolf wolf) {
        float speed = wolf.walkAnimation.speed();
        var player = Minecraft.getInstance().player;
        boolean food = !wolf.isAngry() && player != null && wolf.distanceToSqr(player) < 36 &&
            (player.isHolding(Items.BONE) || wolf.isFood(player.getMainHandItem()) || wolf.isFood(player.getOffhandItem()));
        boolean sitting = wolf.isInSittingPose();
        sit.tick(sitting, !initialized);
        interest.tick(food, !initialized);
        water.tick(wolf.isInWater(), !initialized);
        // A stationary client entity can have no onGround update. Keep the
        // airborne pose through the apex, but require recent vertical motion.
        if (Math.abs(wolf.getY() - wolf.yOld) > .005) lastVertical = wolf.tickCount;
        boolean airborne = !wolf.onGround() && !wolf.isInWater() && !wolf.isPassenger()
            && wolf.tickCount - lastVertical <= 2;
        air.tick(airborne, !initialized);
        anger.tick(wolf.isAngry(), !initialized);
        initialized = true;
        boolean quiet = sitting && !airborne && !wolf.isPassenger() && !wolf.isInWater() &&
            !wolf.isAngry() && !food && speed < .04f && wolf.hurtTime == 0 && wolf.isAlive() &&
            wolf.tickCount - biteAt > MEAL && wolf.tickCount - bondAt > BOND;
        rest.tick(quiet, wolf.getUUID().hashCode(), quiet && rest.choosing() ? breedOf(wolf) : null);
        advance = speed > .001f ? Gait.of(breedOf(wolf)).cycles(speed, wolf.isBaby()) : 0;
        cycle = (cycle + advance) % 1;
        if (tame && wolf.isTame() && wolf.getHealth() > health && wolf.tickCount - bondAt > 2)
            eat(wolf, food(wolf));
        health = wolf.getHealth();
        tame = wolf.isTame();
        if (wolf.isInvisible() || !wolf.isAlive()) return;
        int chew = wolf.tickCount - biteAt;
        if (crumb != null && (chew == 4 || chew == 10 || chew == 16)) crumbs(wolf);
        int age = wolf.tickCount - bondAt;
        if (age >= 0 && age < BOND) celebrate(wolf, age);
    }

    private void crumbs(Wolf wolf) {
        var client = Minecraft.getInstance();
        var camera = client.getCameraEntity();
        int setting = McCompat.particleLevel(client);
        if (setting == 0 || camera == null || camera.distanceToSqr(wolf) > 1024) return;
        Breed b = breedOf(wolf);
        double scale = McCompat.entityScale(wolf) * (wolf.isBaby() ? .55 : 1);
        double height = b.legs + b.depth() * .5 + 2.8;
        double reach = b.snout() + 4.9;
        Vec3 jaw = wolf.position().add(0, height * scale / 16, 0)
            .add(Vec3.directionFromRotation(0, wolf.yBodyRot).scale((b.length * .5 + 1.92) * scale / 16))
            .add(Vec3.directionFromRotation(wolf.getXRot() * .55f + 10, wolf.getYHeadRot())
                .scale(reach * scale * (wolf.isBaby() ? 1.23 : 1) / 16));
        var random = wolf.getRandom();
        int count = setting == 1 ? 2 : 5;
        for (int i = 0; i < count; i++) {
            var piece = client.particleEngine.createParticle(crumb, jaw.x, jaw.y, jaw.z,
                (random.nextDouble() - .5) * .17, .05 + random.nextDouble() * .085, (random.nextDouble() - .5) * .17);
            if (piece != null) {
                piece.scale((.34f + random.nextFloat() * .24f) * (wolf.isBaby() ? .72f : 1));
                piece.setLifetime(Math.min(piece.getLifetime(), 12));
            }
        }
    }

    private void celebrate(Wolf wolf, int age) {
        double size = McCompat.entityScale(wolf) * (wolf.isBaby() ? .65 : 1);
        if (age == 22 || age == 26 || age == 30) {
            double angle = (age - 22) * Math.PI / 6;
            wolf.level().addParticle(ParticleTypes.HEART, wolf.getX() + .32 * size * Math.cos(angle),
                wolf.getY() + 1.38 * size, wolf.getZ() + .32 * size * Math.sin(angle), 0, .04, 0);
        }
    }
}
