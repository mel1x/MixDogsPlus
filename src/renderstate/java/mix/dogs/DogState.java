package mix.dogs;

import net.minecraft.client.renderer.entity.state.WolfRenderState;

public final class DogState extends WolfRenderState {
    public Breed breed;
    public float phase, interest, sit;
    public float bite = DogActions.MEAL, bond = DogActions.BOND;
    public float cycle = Float.NaN;
    public boolean airborne;
    public float air = Float.NaN, water = Float.NaN, anger = Float.NaN;
    public Rest.Action rest;
    public float restTime, restWeight, restSide;
    private final DogPose pose = new DogPose();

    public DogPose toPose() {
        pose.breed = breed;
        pose.isBaby = isBaby;
        pose.isSitting = isSitting;
        pose.isInWater = isInWater;
        pose.isAngry = isAngry;
        pose.isInvisible = isInvisible;
        pose.hasCollar = collarColor != null;
        pose.airborne = airborne;
        pose.ageInTicks = ageInTicks;
        pose.yRot = yRot;
        pose.xRot = xRot;
        pose.walkAnimationPos = walkAnimationPos;
        pose.walkAnimationSpeed = walkAnimationSpeed;
        pose.headRollAngle = headRollAngle;
        pose.shakeAnim = shakeAnim;
        pose.bodyRot = bodyRot;
        pose.scale = scale;
        pose.bodyRollNeg16 = getBodyRollAngle(-.16f);
        pose.bodyRoll0 = getBodyRollAngle(0);
        pose.bodyRollNeg20 = getBodyRollAngle(-.2f);
        pose.phase = phase;
        pose.interest = interest;
        pose.sit = sit;
        pose.bite = bite;
        pose.bond = bond;
        pose.cycle = cycle;
        pose.air = air;
        pose.water = water;
        pose.anger = anger;
        pose.rest = rest;
        pose.restTime = restTime;
        pose.restWeight = restWeight;
        pose.restSide = restSide;
        pose.distanceToCameraSq = distanceToCameraSq;
        pose.lightCoords = @LIGHT_COORDS_EXPR@;
        return pose;
    }
}
