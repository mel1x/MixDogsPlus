package mix.dogs;

// One clock per client wolf. The renderer only samples it, including armor passes.
public final class Rest {
    public enum Action {
        LISTEN(80), YAWN(68), SHIFT(76), SHAKE(44), NAP(280), SNIFF(85), WATCH(101), GREET(73);
        public final int duration;
        Action(int duration) { this.duration = duration; }
    }
    private static final Action[] ACTIONS = Action.values();
    // Relative animation preferences, tuned for variety rather than measured rates.
    // Columns follow Action order. Never repeat the previous action immediately.
    private static final int[][] WEIGHTS = {
        {20, 12, 10,  8, 18, 10, 10, 12}, // Husky
        {23,  9, 18,  6, 13,  6,  7, 18}, // Corgi
        {11,  8,  8, 10, 11, 37,  6,  9}, // Beagle
        {23,  7,  8,  6, 13,  9, 29,  5}, // Shepherd
        {12,  8, 22, 14, 10,  8, 10, 16}, // Dalmatian
        {26, 11,  8,  9, 16,  8, 17,  5}, // Shiba
        {10,  9, 12,  8, 15, 10,  5, 31}, // Retriever
        {21,  6,  9,  6, 10,  6, 37,  5}, // Collie
        {13, 11, 10,  6, 15, 33,  7,  5}, // Dachshund
        {11, 12,  9, 10, 17,  6,  6, 29}  // Samoyed
    };
    private int delay, age, seed, index = -1, side;
    private boolean waiting, cancelling;
    private Action current;
    private float fade, previous;

    public boolean choosing() { return waiting && current == null && delay == 1; }

    public void tick(boolean quiet, int identity, Breed breed) {
        previous = fade;
        if (!quiet) {
            waiting = false;
            cancelling = true;
        }
        if (current != null) {
            age++;
            if (cancelling) fade = Math.max(0, fade - .1f);
            if (age > current.duration || fade == 0) {
                current = null;
                fade = previous = 0;
                delay = 160 + next(301);
            }
            return;
        }
        if (!quiet) return;
        if (!waiting) {
            if (index < 0) seed = identity;
            delay = 180 + next(161);
            waiting = true;
        }
        if (--delay > 0) return;
        int[] weights = WEIGHTS[breed.ordinal()];
        int total = 0;
        for (int i = 0; i < weights.length; i++) if (i != index) total += weights[i];
        int pick = next(total);
        for (int i = 0; i < weights.length; i++) {
            if (i != index && (pick -= weights[i]) < 0) {
                index = i;
                break;
            }
        }
        current = ACTIONS[index];
        side = next(2) == 0 ? -1 : 1;
        fade = previous = 1;
        cancelling = false;
        age = 0;
    }

    private int next(int bound) {
        seed = seed * 1664525 + 1013904223;
        return (seed >>> 1) % bound;
    }

    public void sample(DogPose s, float partial) {
        s.rest = current;
        s.restSide = side;
        s.restTime = Math.max(0, age - 1 + partial);
        s.restWeight = Gait.smooth(previous + (fade - previous) * partial);
    }

    public static float envelope(float t, float start, float in, float out, float end) {
        return Gait.smooth((t - start) / (in - start)) * Gait.smooth((end - t) / (end - out));
    }
}
