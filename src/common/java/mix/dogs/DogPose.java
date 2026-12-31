package mix.dogs;

// Pure-Java snapshot of all inputs read by DogRig and SleepMath.
public final class DogPose {
    public Breed breed;
    public boolean isBaby, isSitting, isInWater, isAngry, isInvisible, hasCollar, airborne;
    public float ageInTicks, yRot, xRot, walkAnimationPos, walkAnimationSpeed;
    public float headRollAngle, shakeAnim, bodyRot, scale = 1f;
    public float bodyRollNeg16, bodyRoll0, bodyRollNeg20;
    public float phase, interest, sit;
    public float bite = 23, bond = 34;
    public float cycle = Float.NaN;
    public float air = Float.NaN, water = Float.NaN, anger = Float.NaN;
    public Rest.Action rest;
    public float restTime, restWeight, restSide;
    public double distanceToCameraSq;
    public int lightCoords;

    public void resetTransient() {
        isBaby = isSitting = isInWater = isAngry = isInvisible = hasCollar = airborne = false;
        ageInTicks = yRot = xRot = walkAnimationPos = walkAnimationSpeed = 0;
        headRollAngle = shakeAnim = bodyRot = 0;
        scale = 1f;
        bodyRollNeg16 = bodyRoll0 = bodyRollNeg20 = 0;
        phase = interest = sit = 0;
        bite = 23;
        bond = 34;
        cycle = air = water = anger = Float.NaN;
        rest = null;
        restTime = restWeight = restSide = 0;
        distanceToCameraSq = 0;
        lightCoords = 0;
    }
}
