package mix.dogs;

// Distances are in model pixels. Angles are radians. These are artistic fits to
// the ten rigs, not biometric measurements or changes to entity movement.
public record Gait(float reach, float lift, float bounce, float forward, float wag,
                   float restingTail, float movingTail, float tip, float sniffPeriod) {
    private static final Gait HUSKY =     new Gait(3.54f, 1.30f, .15f, 1.24f, .36f, -.68f, -.32f, .34f, 216);
    private static final Gait CORGI =     new Gait(2.46f,  .85f, .20f,  .54f, .74f,  .04f,  .37f, .18f, 167);
    private static final Gait BEAGLE =    new Gait(3.05f, 1.23f, .14f,  .72f, .60f,  .85f, 1.08f, .28f,  94);
    private static final Gait SHEPHERD =  new Gait(4.39f, 1.38f, .13f, 1.44f, .29f, -.98f, -.45f, .36f, 237);
    private static final Gait DALMATIAN = new Gait(3.95f, 1.55f, .21f,  .88f, .38f, -.34f,  .00f, .30f, 192);
    private static final Gait SHIBA =     new Gait(2.77f, 1.63f, .31f,  .22f, .24f, 1.30f, 1.41f, 1.63f, 158);
    private static final Gait RETRIEVER = new Gait(3.88f, 1.18f, .20f,  .79f, .83f, -.25f,  .05f, .04f, 164);
    private static final Gait COLLIE =    new Gait(3.84f,  .82f, .11f, 1.66f, .34f, -.87f, -.47f, .56f, 208);
    private static final Gait DACHSHUND = new Gait(2.10f,  .71f, .10f,  .52f, .36f, -.39f, -.16f, .19f, 109);
    private static final Gait SAMOYED =   new Gait(3.46f, 1.58f, .29f,  .48f, .44f, 1.12f, 1.37f, 1.44f, 188);

    public static Gait of(Breed breed) {
        return switch (breed) {
            case HUSKY -> HUSKY;
            case CORGI -> CORGI;
            case BEAGLE -> BEAGLE;
            case SHEPHERD -> SHEPHERD;
            case DALMATIAN -> DALMATIAN;
            case SHIBA -> SHIBA;
            case RETRIEVER -> RETRIEVER;
            case COLLIE -> COLLIE;
            case DACHSHUND -> DACHSHUND;
            case SAMOYED -> SAMOYED;
        };
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float smooth(float value) {
        float x = clamp(value, 0f, 1f);
        return x * x * (3 - 2 * x);
    }

    public static float trot(float speed) { return smooth((speed - .32f) / .35f); }
    public static float stance(float trot) { return .67f - .24f * trot; }
    public static float extension(float speed) {
        return smooth(speed / .18f) * (.65f + .35f * smooth(speed / .82f));
    }

    // Vanilla walkAnimation.speed is smoothed distance in quarter blocks per tick.
    // Advance only by this tick's displacement so changing gears never resets phase.
    public float cycles(float speed, boolean puppy) {
        float stride = 2 * reach * (.65f + .35f * smooth(speed / .82f));
        return Math.min(puppy ? .213f : .187f, 4 * speed * stance(trot(speed)) / (stride * (puppy ? .68f : 1)));
    }
}
