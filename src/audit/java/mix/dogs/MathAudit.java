package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.TreeMap;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MathAudit {
    public static final String[] scenes = {"Listen","Yawn","Shift","Shake","Nap","Scent","Watch","Greet",
        "Walk","Trot","Swim","Jump","Sit","Beg","Eat","Tame","Angry","Look","Wet","Idle","Wake","Run","Swim transition","Meal seated"};

    private static final boolean HAS_ARMOR;
    private static final Class<?> ARMOR_CLASS;
    private static final Method ARMOR_FOR_BREED;
    private static final Method ARMOR_ROOT;
    private static final Method MODEL_ROOT;
    private static final boolean LEGACY_ENTITY_MODEL;
    private static final Method ARMOR_SETUP_POSE;
    private static final Method ARMOR_RIG_SETUP;
    private static final Field ARMOR_RIG_FIELD;
    private static final Field CUBE_POLYGONS;
    private static final Field POLY_VERTICES_FIELD;
    private static final Method POLY_VERTICES_METHOD;
    private static final Method VERTEX_WORLD_X, VERTEX_WORLD_Y, VERTEX_WORLD_Z;
    private static final Field VERTEX_POS;

    static {
        try {
            MODEL_ROOT = DogModel.class.getMethod("dogRoot");
            boolean legacy = false;
            try {
                DogModel.class.getMethod("setupPose", DogPose.class);
                legacy = true;
            } catch (NoSuchMethodException ignored) {}
            LEGACY_ENTITY_MODEL = legacy;

            Class<?> ac = null;
            Method afb = null, ar = null, asp = null, ars = null;
            Field arf = null;
            boolean hasArmor = false;
            try {
                ac = Class.forName("mix.dogs.DogArmor");
                afb = ac.getMethod("forBreed", Breed.class);
                ar = ac.getMethod("dogRoot");
                if (legacy) {
                    asp = ac.getMethod("setupPose", DogPose.class, DogRig.class);
                } else {
                    arf = ac.getField("rig");
                    ars = arf.getType().getMethod("setupAnim", DogPose.class, DogRig.class);
                }
                hasArmor = true;
            } catch (ClassNotFoundException ignored) {}
            HAS_ARMOR = hasArmor;
            ARMOR_CLASS = ac;
            ARMOR_FOR_BREED = afb;
            ARMOR_ROOT = ar;
            ARMOR_SETUP_POSE = asp;
            ARMOR_RIG_FIELD = arf;
            ARMOR_RIG_SETUP = ars;

            CUBE_POLYGONS = ModelPart.Cube.class.getDeclaredField("polygons");
            CUBE_POLYGONS.setAccessible(true);
            Class<?> polyClass = CUBE_POLYGONS.getType().getComponentType();
            Method pvm = null;
            Field pvf = null;
            try {
                pvm = polyClass.getMethod("vertices");
                pvm.setAccessible(true);
            } catch (NoSuchMethodException e) {
                pvf = polyClass.getDeclaredField("vertices");
                pvf.setAccessible(true);
            }
            POLY_VERTICES_METHOD = pvm;
            POLY_VERTICES_FIELD = pvf;

            Class<?> vertexClass = (pvm != null ? pvm.getReturnType() : pvf.getType()).getComponentType();
            Method wx = null, wy = null, wz = null;
            Field posF = null;
            try {
                wx = vertexClass.getMethod("worldX");
                wy = vertexClass.getMethod("worldY");
                wz = vertexClass.getMethod("worldZ");
                wx.setAccessible(true);
                wy.setAccessible(true);
                wz.setAccessible(true);
            } catch (NoSuchMethodException e) {
                posF = vertexClass.getDeclaredField("pos");
                posF.setAccessible(true);
            }
            VERTEX_WORLD_X = wx;
            VERTEX_WORLD_Y = wy;
            VERTEX_WORLD_Z = wz;
            VERTEX_POS = posF;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static Object[] getPolygons(ModelPart.Cube c) {
        try { return (Object[]) CUBE_POLYGONS.get(c); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static Object[] getVertices(Object poly) {
        try {
            return (Object[]) (POLY_VERTICES_METHOD != null ? POLY_VERTICES_METHOD.invoke(poly) : POLY_VERTICES_FIELD.get(poly));
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static void readVertex(Object v, Vector3f out) {
        try {
            if (VERTEX_WORLD_X != null) {
                out.set((float) VERTEX_WORLD_X.invoke(v), (float) VERTEX_WORLD_Y.invoke(v), (float) VERTEX_WORLD_Z.invoke(v));
            } else {
                Vector3f p = (Vector3f) VERTEX_POS.get(v);
                out.set(p.x() / 16f, p.y() / 16f, p.z() / 16f);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static ModelPart modelRoot(DogModel m) {
        try { return (ModelPart) MODEL_ROOT.invoke(m); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static void setup(DogModel m, Object armor, DogPose s) {
        m.rig.setupAnim(s);
        if (armor != null) {
            try {
                if (LEGACY_ENTITY_MODEL) {
                    ARMOR_SETUP_POSE.invoke(armor, s, m.rig);
                } else {
                    ARMOR_RIG_SETUP.invoke(ARMOR_RIG_FIELD.get(armor), s, m.rig);
                }
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        }
    }

    private static Object getArmor(Breed b) {
        if (!HAS_ARMOR) return null;
        try { return ARMOR_FOR_BREED.invoke(null, b); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static ModelPart armorRoot(Object armor) {
        try { return (ModelPart) ARMOR_ROOT.invoke(armor); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static float roll(float shake, float offset) {
        double a = Math.PI * Math.max(0, Math.min(1, (shake + offset) / 1.8f));
        return (float) (Math.sin(a) * Math.sin(11 * a) * .15 * Math.PI);
    }

    private static void pose(DogPose s, int scene, float q) {
        s.ageInTicks = q * 92;
        s.yRot = 0;
        s.cycle = q * 2;
        float ease = Gait.smooth(q);
        if (scene < 8) {
            s.rest = Rest.Action.values()[scene];
            s.sit = s.restWeight = 1;
            s.restSide = 1;
            s.restTime = q * s.rest.duration;
            return;
        }
        switch (scene) {
            case 8 -> s.walkAnimationSpeed = .23f;
            case 9 -> s.walkAnimationSpeed = .81f;
            case 10 -> s.isInWater = true;
            case 11 -> { s.air = (float) Math.sin(Math.PI * q); s.walkAnimationSpeed = .63f; }
            case 12 -> s.sit = ease;
            case 13 -> { s.sit = 1; s.interest = ease; }
            case 14, 23 -> { s.bite = q * DogActions.MEAL; s.sit = scene == 23 ? 1 : 0; s.xRot = 20; }
            case 15 -> { s.bond = q * DogActions.BOND; s.sit = ease; }
            case 16 -> { s.anger = ease; s.walkAnimationSpeed = .6f; }
            case 17 -> { s.xRot = 90 * q - 35; s.yRot = 110 * q - 55; }
            case 18 -> {
                s.shakeAnim = q * 2;
                s.bodyRollNeg16 = roll(s.shakeAnim, -.16f);
                s.bodyRoll0 = roll(s.shakeAnim, 0);
                s.bodyRollNeg20 = roll(s.shakeAnim, -.2f);
            }
            case 19 -> s.ageInTicks = q * Gait.of(s.breed).sniffPeriod();
            case 20 -> { s.rest = Rest.Action.NAP; s.restSide = -1; s.restTime = 103; s.restWeight = 1 - ease; s.sit = 1; s.interest = ease; }
            case 21 -> s.walkAnimationSpeed = q;
            case 22 -> { s.water = ease; s.walkAnimationSpeed = .48f; }
        }
    }

    private record Face(String key, Vector3f center, Vector3f u, Vector3f v, Vector3f normal) {
        float radius(Vector3f axis) { return Math.abs(u.dot(axis)) + Math.abs(v.dot(axis)); }
        boolean overlaps(Face b) {
            if (normal.dot(b.normal) < .999999f) return false;
            Vector3f d = new Vector3f(center).sub(b.center);
            if (Math.abs(d.dot(normal)) + b.radius(normal) > .00001f) return false;
            for (Vector3f axis : new Vector3f[]{u, v, b.u, b.v})
                if (Math.abs(axis.dot(d)) >= radius(axis) + b.radius(axis) - .00001f * axis.length()) return false;
            return true;
        }
    }

    private record BoxContact(String path, Vector3f center, Vector3f[] axes) {
        static BoxContact box(String path, Matrix4f pose, ModelPart.Cube c) {
            Vector3f p = new Vector3f(c.minX + c.maxX, c.minY + c.maxY, c.minZ + c.maxZ).div(32);
            pose.transformPosition(p).mul(16);
            return new BoxContact(path, p, new Vector3f[]{
                pose.transformDirection(new Vector3f((c.maxX - c.minX) / 2, 0, 0)),
                pose.transformDirection(new Vector3f(0, (c.maxY - c.minY) / 2, 0)),
                pose.transformDirection(new Vector3f(0, 0, (c.maxZ - c.minZ) / 2))});
        }
        float radius(Vector3f axis) { return Math.abs(axes[0].dot(axis)) + Math.abs(axes[1].dot(axis)) + Math.abs(axes[2].dot(axis)); }
        boolean intersects(BoxContact other) {
            if (path.equals(other.path) || center.distanceSquared(other.center) > 144) return false;
            var delta = new Vector3f(center).sub(other.center);
            var axis = new Vector3f();
            for (int i = 0; i < 15; i++) {
                if (i < 3) axis.set(axes[i]);
                else if (i < 6) axis.set(other.axes[i - 3]);
                else axes[(i - 6) / 3].cross(other.axes[i % 3], axis);
                if (axis.lengthSquared() < 1e-10f) continue;
                axis.normalize();
                if (Math.abs(delta.dot(axis)) >= radius(axis) + other.radius(axis) - .025f) return false;
            }
            return true;
        }
    }

    private static void checkRest() {
        var seen = new HashSet<Rest.Action>();
        for (int id = 0; id < 64; id++) {
            var clock = new Rest();
            var state = new DogPose();
            Rest.Action last = null;
            int starts = 0;
            for (int tick = 1; tick <= 4200; tick++) {
                clock.tick(true, id, Breed.values()[id % 10]);
                clock.sample(state, .5f);
                if (tick < 180 && state.rest != null) throw new AssertionError("Early rest");
                if (state.rest != null && state.restTime == 0) {
                    if (state.rest == last) throw new AssertionError("Repeated action");
                    last = state.rest;
                    seen.add(last);
                    starts++;
                }
            }
            if (starts < 4) throw new AssertionError("Stopped scheduling");
            for (int i = 0; i < 12; i++) clock.tick(false, id, null);
            clock.sample(state, 1);
            if (state.rest != null || state.restWeight != 0) throw new AssertionError("Interrupted rest");
        }
        if (seen.size() != Rest.Action.values().length) throw new AssertionError("Missing action");
        System.out.println("Rest clocks verified for 64 identities");
    }

    private static void checkPaws(Breed breed, float speed, boolean swim) {
        DogPose s = new DogPose();
        s.breed = breed;
        s.isInWater = swim;
        s.walkAnimationSpeed = speed;
        var model = DogModel.forBreed(breed);
        var root = modelRoot(model);
        for (String limb : new String[]{"right_front_leg","left_front_leg","right_hind_leg","left_hind_leg"}) {
            var upper = root.getChild(limb);
            var shin = upper.getChild("shin");
            var paw = shin.getChild("paw");
            int contacts = 0;
            float area = 0, lastY = 0, lastZ = 0;
            for (int i = 0; i <= 96; i++) {
                float phase = (float) (i * Math.PI / 48);
                s.ageInTicks = phase / .58f;
                s.cycle = i / 96f;
                setup(model, null, s);
                var stack = new PoseStack();
                upper.translateAndRotate(stack);
                shin.translateAndRotate(stack);
                paw.translateAndRotate(stack);
                var point = stack.last().pose().getTranslation(new Vector3f());
                if (!swim && i < 96) {
                    float clearance = 23 - point.y * 16;
                    if (clearance < -.001f) throw new AssertionError("Below ground: " + breed + " " + limb);
                    if (clearance < .001f) contacts++;
                }
                if (i > 0) area += (point.y + lastY) * (point.z - lastZ);
                lastY = point.y;
                lastZ = point.z;
            }
            if (!swim && Math.abs(contacts - 96 * Gait.stance(Gait.trot(speed))) > 2)
                throw new AssertionError("Unexpected stance: " + breed + " " + limb + " " + contacts);
            if (!(area > 0)) throw new AssertionError("Reversed paw cycle: " + limb + " swim=" + swim);
        }
    }

    private static void checkGreeting(Breed breed, boolean puppy) {
        var s = new DogPose();
        s.breed = breed;
        s.isBaby = puppy;
        s.hasCollar = true;
        var model = DogModel.forBreed(breed);
        var root = modelRoot(model);
        var neck = root.getChild("neck");
        var band = neck.getChild("band");
        var previous = new Vector3f();
        var min = new Vector3f(Float.MAX_VALUE);
        var max = new Vector3f(-Float.MAX_VALUE);
        float maxStep = 0, roll = 0;
        int frames = 3 * Rest.Action.GREET.duration;
        for (int i = 0; i <= frames; i++) {
            pose(s, 7, (float) i / frames);
            s.ageInTicks = s.restTime;
            setup(model, null, s);
            var stack = new PoseStack();
            root.translateAndRotate(stack);
            neck.translateAndRotate(stack);
            band.translateAndRotate(stack);
            var center = stack.last().pose().getTranslation(new Vector3f()).mul(16);
            if (i > 0) maxStep = Math.max(maxStep, center.distance(previous));
            previous.set(center);
            min.min(center);
            max.max(center);
            roll = Math.max(roll, Math.abs(neck.zRot));
        }
        if (!(max.x - min.x > .12f && max.y - min.y > .08f && roll > .025f && maxStep < .25f))
            throw new AssertionError("Collar motion " + breed + " " + min + " " + max + " " + roll + " " + maxStep);
        if (!puppy) System.out.printf(Locale.ROOT, "NECK %s collar range %.3f %.3f roll %.3f step %.3f%n",
            breed, max.x - min.x, max.y - min.y, roll, maxStep);
    }

    private static void checkIdentityAndReuse() {
        Breed[] buckets = {Breed.HUSKY, Breed.CORGI, Breed.BEAGLE, Breed.SHEPHERD, Breed.DALMATIAN,
            Breed.SHIBA, Breed.RETRIEVER, Breed.COLLIE, Breed.DACHSHUND, Breed.SAMOYED};
        for (int i = 0; i < buckets.length; i++) {
            Breed b = buckets[i];
            var id = new java.util.UUID(0, i);
            var other = new java.util.UUID(0, i + 1);
            var negative = new java.util.UUID(0, Integer.toUnsignedLong(i - 10));
            if (Breed.pick(id, null) != b || Breed.pick(id, "Snow") != b || Breed.pick(negative, null) != b
                    || Breed.pick(other, b.label + " Бим") != b
                    || Breed.pick(other, b.name().toLowerCase(Locale.ROOT) + " Snow") != b) {
                throw new AssertionError("Breed mapping " + b);
            }
            DogModel m = DogModel.forBreed(b);
            var armor = getArmor(b);
            for (int frame = 0; frame < 4; frame++) {
                DogPose s = new DogPose();
                s.breed = b;
                s.isBaby = (frame & 1) == 0;
                s.hasCollar = frame == 1 || frame == 2;
                setup(m, armor, s);
                var root = modelRoot(m);
                var head = root.getChild("head");
                float scale = s.isBaby ? .55f : 1;
                if (root.xScale != scale || root.yScale != scale || root.zScale != scale
                        || root.getChild("neck").getChild("band").visible != s.hasCollar
                        || head.yScale != (s.isBaby ? 1.23f : 1)) {
                    throw new AssertionError("Leaked pose " + b + " frame " + frame);
                }
                if (armor == null) continue;
                var gear = armorRoot(armor);
                var helm = gear.getChild("head");
                if (gear.y != root.y || gear.xScale != scale || gear.yScale != scale || gear.zScale != scale
                        || helm.xScale != head.xScale || helm.yScale != head.yScale || helm.zScale != head.zScale) {
                    throw new AssertionError("Armor pose " + b + " frame " + frame);
                }
            }
        }
        System.out.println("10 breed mappings and 40 alternating puppy/adult states verified");
    }

    public static void main(String[] args) {
        checkIdentityAndReuse();
        System.out.println("MATH_AUDIT_START armor=" + HAS_ARMOR + " legacy=" + LEGACY_ENTITY_MODEL);
        checkRest();
        for (Breed b : Breed.values()) {
            checkPaws(b, .24f, false);
            checkPaws(b, .74f, false);
            checkPaws(b, 0, true);
        }
        System.out.println("120 paw trajectories verified");

        var issues = new HashSet<String>();
        for (Breed breed : Breed.values()) {
            var model = DogModel.forBreed(breed);
            var mRoot = modelRoot(model);
            var armor = getArmor(breed);
            for (int k = 0; k < 240; k++) {
                var s = new DogPose();
                s.breed = breed;
                s.hasCollar = true;
                s.ageInTicks = k * 6;
                s.sit = k < 3 ? k * .5f : 0;
                s.interest = k == 2 ? 1 : 0;
                s.isBaby = k == 3;
                s.airborne = k == 4;
                s.isInWater = k == 5;
                s.walkAnimationSpeed = k < 7 ? 0 : k < 36 ? .8f : .34f;
                s.walkAnimationPos = k * .31f;
                if (k >= 192) {
                    s.walkAnimationSpeed = s.walkAnimationPos = 0;
                    pose(s, (k - 192) % 24, k < 216 ? .31f : .78f);
                } else if (k >= 64) {
                    s.walkAnimationSpeed = 0;
                    s.sit = s.restWeight = 1;
                    s.rest = Rest.Action.values()[(k - 64) / 16];
                    s.restTime = (k % 16) * s.rest.duration / 16f;
                    s.restSide = (k % 2) * 2 - 1;
                }
                setup(model, HAS_ARMOR ? armor : null, s);
                var faces = new ArrayList<Face>();
                int layers = HAS_ARMOR ? 2 : 1;
                for (int layer = 0; layer < layers; layer++) {
                    boolean gear = layer == 1;
                    (gear ? armorRoot(armor) : mRoot).visit(new PoseStack(), (pose, path, index, cube) -> {
                        if (gear && breed.legs < 5 && path.endsWith("/shin")) return;
                        if (path.endsWith("tongue") && !mRoot.getChild("head").getChild("tongue").visible) return;
                        for (var polygon : getPolygons(cube)) {
                            var points = getVertices(polygon);
                            var p = new Vector3f[4];
                            for (int i = 0; i < 4; i++) {
                                p[i] = new Vector3f();
                                readVertex(points[i], p[i]);
                                pose.pose().transformPosition(p[i]);
                            }
                            var u = new Vector3f(p[1]).sub(p[0]).mul(.5f);
                            var v = new Vector3f(p[3]).sub(p[0]).mul(.5f);
                            var f = new Face((gear ? "armor" : "") + path + "#" + index,
                                p[0].add(p[2]).mul(.5f), u, v, new Vector3f(u).cross(v).normalize());
                            for (var other : faces) if (f.overlaps(other))
                                issues.add(breed + " " + other.key + " " + f.key);
                            faces.add(f);
                        }
                    });
                }
            }
        }
        System.out.println("Surface check: 2400 poses, overlapping face pairs by breed: " + issues);
        if (!issues.isEmpty()) throw new AssertionError("Overlapping faces");

        for (var breed : Breed.values()) {
            checkGreeting(breed, false);
            checkGreeting(breed, true);
        }

        var worst = new TreeMap<String, Float>();
        var where = new TreeMap<String, String>();
        var contacts = new TreeMap<String, String>();
        var point = new Vector3f();
        for (Breed breed : Breed.values()) for (int n = 0; n < scenes.length; n++) for (int i = 0; i < 66; i++) {
            var s = new DogPose();
            s.isBaby = i >= 33;
            s.breed = breed;
            s.hasCollar = true;
            pose(s, n, (i % 33) / 32f);
            var model = DogModel.forBreed(breed);
            var mRoot = modelRoot(model);
            var armor = HAS_ARMOR ? getArmor(breed) : null;
            setup(model, armor, s);
            String label = scenes[n], id = breed + " " + i;
            var boxes = new ArrayList<BoxContact>();
            var joints = new ArrayList<BoxContact>();
            int layers = armor != null ? 2 : 1;
            for (int layer = 0; layer < layers; layer++) {
                boolean gear = layer == 1;
                (gear ? armorRoot(armor) : mRoot).visit(new PoseStack(), (pose, path, index, cube) -> {
                    if (gear && breed.legs < 5 && path.endsWith("/shin")) return;
                    if (path.endsWith("tongue") && !mRoot.getChild("head").getChild("tongue").visible) return;
                    if (!gear && (path.equals("/neck") || path.equals("/body") ||
                        path.equals("/body/chest") || path.equals("/head") && index < 2))
                        joints.add(BoxContact.box(path, pose.pose(), cube));
                    if (!gear && (path.endsWith("/paw") || path.equals("/head") || path.equals("/head/jaw"))) {
                        var part = BoxContact.box(path, pose.pose(), cube);
                        for (var other : boxes) {
                            if (!path.endsWith("/paw") && !other.path().endsWith("/paw")) continue;
                            if (part.intersects(other))
                                contacts.putIfAbsent(label + " " + path + " " + other.path(), id + " box=" + index);
                        }
                        boxes.add(part);
                    }
                    for (var face : getPolygons(cube)) for (var v : getVertices(face)) {
                        readVertex(v, point);
                        pose.pose().transformPosition(point);
                        if (!point.isFinite()) throw new AssertionError(label + " " + path);
                        float depth = point.y * 16 - 24;
                        if (depth < .055f) continue;
                        String key = label + (gear ? " armor " : " ") + path.replace("right_", "").replace("left_", "");
                        if (depth > worst.getOrDefault(key, 0f)) {
                            worst.put(key, depth);
                            where.put(key, id + " box=" + index);
                        }
                    }
                });
            }
            var neck = joints.stream().filter(c -> c.path().equals("/neck")).findFirst().orElseThrow();
            boolean touchesHead = false, touchesBody = false;
            for (var part : joints) if (neck.intersects(part)) {
                if (part.path().equals("/head")) touchesHead = true;
                else touchesBody = true;
            }
            if (!touchesHead || !touchesBody)
                contacts.putIfAbsent(label + " neck gap " + (touchesHead ? "body" : "head") + " " + breed, id);
        }
        contacts.forEach((key, value) -> System.out.println("CONTACT " + key + " " + value));
        worst.forEach((key, value) -> System.out.printf(Locale.ROOT, "FLOOR %s %.2f %s%n", key, value, where.get(key)));
        if (!contacts.isEmpty() || !worst.isEmpty()) throw new AssertionError("Dog contact regression");
        System.out.println("Checked 15840 poses for neck attachment, ground and paw clearance");
    }
}
