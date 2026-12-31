package mix.dogs;

public final class SleepMath {
    public static float age(float time, int i) { return (time - 50) % 78 - i * 13; }
    public static float scale(float age) {
        return (.0073f + .000155f * age) * (.54f + .46f * Gait.smooth(age / 9));
    }
    public static float tilt(float age) { return -.19f + .14f * (float) Math.sin(.14f * age); }
    public static float x(float age) { return .04f + .0091f * age + .025f * (float) Math.sin(.155f * age); }
    public static float y(float age) { return .0126f * age; }
    public static int color(DogPose s, float age) {
        float sleep = Rest.envelope(s.restTime, 50, 61, 211, 226) * s.restWeight * s.sit * (1 - s.interest);
        float opacity = Rest.envelope(age, 0, 8, 38, 51) * sleep;
        return opacity < .04f ? 0 : ((int) (opacity * 255) << 24) | 0xffffff;
    }
}
