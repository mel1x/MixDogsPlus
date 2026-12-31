package mix.dogs;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import static mix.dogs.Breed.*;

public final class DogRig {
    public final Breed breed;
    private final Gait gait;
    private final ModelPart[] parts;
    public final ModelPart root, head, body, tail;
    public final ModelPart rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg;
    private final ModelPart jaw, tongue, tip, chest, neck, band;
    private final ModelPart[] ears = new ModelPart[2], eyes = new ModelPart[2], fronts, backs;

    public DogRig(Breed b, ModelPart root) {
        this.breed = b;
        this.gait = Gait.of(b);
        this.root = root;
        this.parts = root.getAllParts().toArray(ModelPart[]::new);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.jaw = head.getChild("jaw");
        this.tongue = head.getChild("tongue");
        this.neck = root.getChild("neck");
        this.band = neck.getChild("band");
        this.tip = tail.getChild("tip");
        this.chest = body.getChild("chest");
        this.fronts = new ModelPart[]{rightFrontLeg, leftFrontLeg};
        this.backs = new ModelPart[]{rightHindLeg, leftHindLeg};
        for (int i = 0; i < 2; i++) {
            ears[i] = head.getChild("ear" + i);
            eyes[i] = head.getChild("eye" + i);
        }
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    public static ModelPart bake(Breed b, boolean legacyDummyParts) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        int w = b.width, l = b.length, h = b.legs, fluff = b.brush;
        int depth = b.depth();
        float hip = 24 - h - depth * .5f;
        float back = l * .5f - 2;
        var body = root.addOrReplaceChild("body", box(0, 16, -w * .5f, -depth * .5f, 2 - l, w, depth, l), PartPose.offset(0, hip, back));
        int ruff = b == COLLIE || b == SAMOYED || b == HUSKY ? 2 : 1;
        // Taper the shoulders below the topline. The collar has its own UV island.
        float shoulder = w + (ruff == 2 ? .86f : .38f);
        var bib = box(52, 16, -shoulder / 2, -depth * .5f + .19f, -2.55f, shoulder, depth + .16f, 4.4f);
        // The breast stays with the shoulders when the head drops to sniff.
        float throat = Math.min(6.55f, w * .7f + 1.05f);
        float breast = throat + .34f;
        bib.texOffs(48, 58).addBox(-breast / 2, -1.62f, -4.7f, breast, depth * .5f + 1.07f, 3.26f);
        bib.texOffs(74, 67).addBox(-breast * .44f, -1.18f, -5.18f, breast * .88f, depth * .5f - .08f, 1.15f);
        body.addOrReplaceChild("chest", bib, PartPose.offset(0, 0, 4 - l));
        var neck = root.addOrReplaceChild("neck", box(88, 15, -throat / 2, -3.86f, -1.94f, throat, 4.65f, 3.88f),
            PartPose.offset(0, hip - .28f, -l * .5f - 1.31f));
        var strap = box(88, 28, -throat / 2 - .22f, -.53f, -2.14f, throat + .44f, 1.06f, 4.28f);
        strap.texOffs(122, 28).addBox(-.49f, .29f, -2.49f, .98f, 1.12f, .48f);
        neck.addOrReplaceChild("band", strap, PartPose.offset(0, -1.7f, 0));
        int snout = b.snout();
        var skull = box(0, 0, -4, -4, -5, 8, 6.36f, 6);
        skull.texOffs(2, 8).addBox(-3.72f, 2.18f, -4.92f, 7.44f, .76f, 3.35f);
        skull.texOffs(32, 0).addBox(-2, 0, -5 - snout, 4, 1.78f, snout + .18f);
        skull.texOffs(68, 0).addBox(-1, -.35f, -5.5f - snout, 2, 1.25f, 1);
        var head = root.addOrReplaceChild("head", skull, PartPose.offset(0, hip - 5.03f, -l * .5f - 1.92f));
        var chin = box(32, 8, -1.71f, .13f, -snout, 3.42f, .78f, snout + .25f);
        chin.texOffs(72, 58).addBox(-1.56f, -.04f, -snout + .08f, 3.12f, .22f, snout);
        head.addOrReplaceChild("jaw", chin, PartPose.offset(0, 1.88f, -4.86f));
        head.addOrReplaceChild("tongue", box(80, 0, -.84f, -.1f, -snout - .32f, 1.68f, .29f, snout - .34f),
            PartPose.offset(0, 1.94f, -4.96f));
        for (int i = 0; i < 2; i++) {
            int side = 2 * i - 1;
            String key = i == 0 ? "right_" : "left_";
            for (boolean front : new boolean[]{true, false}) {
                float offset = (w - 2.55f) * .5f + (front ? 0 : .18f);
                float reach = reach(b, front);
                float radius = front ? .53f : .69f;
                float size = front ? 2.15f : Math.min(3.02f, 2 * offset - .19f);
                float foot = 2.38f + (w - 7) * .15f;
                float half = reach * .5f;
                var upper = root.addOrReplaceChild(key + (front ? "front_leg" : "hind_leg"),
                    box(front ? 0 : 48, 44, -size / 2, -radius, -size * .54f, size, half + radius + .32f, size * 1.08f),
                    PartPose.offset(side * offset, 24 - h - (front ? 1.18f : 1.85f), front ? -back : back));
                var shin = upper.addOrReplaceChild("shin",
                    box(16, 44, -.86f, -.48f, -.89f, 1.72f, half + .78f, 1.78f),
                    PartPose.offset(0, half, 0));
                var pads = box(32, 44, -foot / 2, -.64f, -1.38f, foot, 1.64f, 2.47f);
                float toe = foot / 3;
                for (int j = -1; j <= 1; j++) {
                    float length = j == 0 ? 1.14f : .93f;
                    pads.texOffs(82, 44).addBox(j * toe - toe * .46f, -.23f, -1.03f - length,
                        toe * .92f, 1.15f, length);
                }
                pads.texOffs(94, 44).addBox(-.69f, .83f, -.69f, 1.38f, .16f, 1.28f);
                shin.addOrReplaceChild("paw", pads, PartPose.offset(0, half, 0));
            }
            var eye = box(90, 0, -.72f, -.92f, -.22f, 1.44f, 1.84f, 1);
            eye.texOffs(98, 0).addBox(-.58f, -.85f, -.27f, .55f, .55f, 1);
            if (b != HUSKY) eye.texOffs(106, 0).addBox(-.61f, .35f, -.25f, 1.22f, .52f, 1);
            head.addOrReplaceChild("eye" + i, eye, PartPose.offset(side * 2.45f, -.66f, -4.87f));
            var ear = b.fold == 1 ? box(50, 0, -1, -1, -2, 2, b.ear + 1, 4)
                : box(50, 0, -1.5f, 1 - b.ear, -1, 3, b.ear, 2)
                    .texOffs(62, 0).addBox(-1, -b.ear, -.8f, 2, 1, 1.6f);
            var e = head.addOrReplaceChild("ear" + i, ear, PartPose.offset(side * (b.fold == 1 ? 4.1f : 2.6f), b.fold == 1 ? -2.6f : -3.6f, -2));
            if (b.fold == 2) e.addOrReplaceChild("fold", box(50, 0, -1.41f, 0, -1, 2.82f, 2, 1), PartPose.offsetAndRotation(0, -3, -1, -.55f, 0, 0));
            if (ruff == 2 || b == SHIBA || b == CORGI)
                head.addOrReplaceChild("tuft" + i, box(64, 44, -1, -1, -1.5f, 2, 2.84f, 3),
                    PartPose.offsetAndRotation(side * 3.55f, 1, -2.5f, 0, 0, -side * .28f));
        }
        int n = b == CORGI ? 2 : 5;
        var tail = root.addOrReplaceChild("tail", box(0, 60, -fluff * .5f, -fluff * .5f, 0, fluff, fluff, n),
            PartPose.offset(0, hip - 1, l * .5f - .5f));
        int end = Math.max(1, fluff - 1);
        tail.addOrReplaceChild("tip", box(24, 60, -end * .5f, -end * .5f, -1, end, end, n + 1), PartPose.offset(0, 0, n));
        if (legacyDummyParts) {
            // Vanilla WolfModel constructors on <=1.21.11 look up these empty children.
            head.addOrReplaceChild("real_head", CubeListBuilder.create(), PartPose.ZERO);
            tail.addOrReplaceChild("real_tail", CubeListBuilder.create(), PartPose.ZERO);
            root.addOrReplaceChild("upper_body", CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 80).bakeRoot();
    }

    private static float window(float age, float duration) {
        return Rest.envelope(age, 0, 3, duration - 5, duration);
    }

    private static float sin(float v) { return (float) Math.sin(v); }
    private static float pulse(float time, float cycle, float width) {
        float x = Math.abs(time % cycle - cycle * .5f) / width;
        return x >= 1 ? 0 : .5f + .5f * (float) Math.cos(x * Math.PI);
    }

    private static float reach(Breed b, boolean front) {
        return (b.legs + (front ? .18f : .85f)) * (front ? 1.009f : 1.05f);
    }

    // Two equal links. Solve for the ankle, then level the paw through stance.
    private void poseLeg(ModelPart upper, boolean front, int side, DogPose s,
                         float stride, float speed, float bob, float drop, float t,
                         float nap, float shift, float liftPaw, float air, float water) {
        ModelPart shin = upper.getChild("shin"), paw = shin.getChild("paw");
        float h = breed.legs, sit = s.sit;
        float trot = Gait.trot(s.walkAnimationSpeed);
        // Walk: hind, same-side fore, opposite hind, opposite fore.
        // Trot: the two diagonal pairs alternate half a cycle apart.
        float phase = stride + (side > 0 ? 0 : .5f) + (front ? 0 : .25f + .25f * trot);
        phase -= (float) Math.floor(phase);
        float stance = Gait.stance(trot);
        float swing = Math.max(0, (phase - stance) / (1 - stance));
        float lift = sin(swing * 3.141593f);
        lift *= lift;
        float amplitude = gait.reach();
        float path = phase / stance * 2 - 1;
        if (phase > stance) {
            // Match ground velocity at both ends of the return arc.
            path = 1 - 2 * Gait.smooth(swing) + 2 * (1 - stance) / stance * swing * (1 - swing) * (1 - 2 * swing);
        }
        float z = speed * amplitude * path;
        float y = speed * gait.lift() * lift * (.82f + .18f * trot) * (front ? 1 : .91f);
        float pitch = speed * lift * (front ? .73f : .55f) * sin(4.3f * swing + .51f);
        // Leave clearance between the two feet under the belly.
        float bias = Math.max(0, amplitude * 1.1f - (breed.length - 7.68f) * .5f);
        z += (front ? -1 : 1) * speed * bias;
        {
            float inward = breed == HUSKY ? .54f : breed == SHEPHERD ? .29f : breed == DACHSHUND ? 0 : .12f;
            upper.x -= side * inward * trot * speed * (1 - air) * (1 - water);
            float slide = z * (front ? .24f : .18f) * (1 - air) * (1 - water);
            upper.z += slide;
            z -= slide;
        }
        upper.y += bob + (front ? 0 : drop);
        if (front) {
            upper.z += sit * .94f;
            float beg = side == 1 ? sit * s.interest : 0;
            z -= h * (.11f * sit + .54f * beg);
            y += h * beg * (.48f + .04f * sin(t * .44f));
            pitch += beg * .62f;
            upper.y += (h - 2.78f) * nap;
            upper.z -= (2.84f + (7 - h) * .81f) * nap;
            upper.x += side * (.34f * nap + .35f * shift);
            z -= (h * .86f - .52f) * nap + h * .26f * shift;
            y += h * .25f * liftPaw;
            pitch += .39f * liftPaw;
        } else {
            z -= sit * h * .48f;
            upper.x += side * .38f * sit;
        }
        if (air > 0) {
            z += air * ((front ? -.64f : .59f) * h - z);
            y += air * (h * (front ? .46f : .34f) - y);
            pitch += air * ((front ? .56f : -.56f) - pitch);
        }
        if (water > 0) {
            float paddle = t * .58f + (front ? 0 : 2.7f);
            // Local -Z is forward. Reach forward on recovery and push back underwater.
            z += water * (h * .17f - side * Math.min(h * .48f, (breed.length - 7.65f) * .5f) * sin(paddle) - z);
            y += water * (h * (.35f + side * .17f * sin(paddle + 1.57f)) - y);
            pitch += water * (.32f + side * .42f * sin(paddle) - pitch);
        }
        // Measure the rotated sole and longest toe before solving the ankle.
        float cosine = (float) Math.cos(pitch), sine = sin(pitch);
        float sole = cosine + Math.max(1.38f * sine, -1.09f * sine);
        float toe = .92f * cosine + 2.17f * sine;
        y = Math.max(y, Math.max(sole, toe) - 1);
        // Slide the shoulder inside the torso at full extension so the foot
        // stays on the ground instead of tracing the end of a pendulum.
        float length = reach(breed, front);
        float limit = (float) Math.sqrt(Math.max(0, length * length * .996f - z * z));
        float down = Math.min(23 - upper.y - y, limit);
        upper.y = 23 - y - down;
        float distance = (float) Math.sqrt(down * down + z * z);
        float bend = (float) Math.acos(Math.min(.9999f, distance / length)) * (front ? 1 : -1);
        upper.xRot = (float) Math.atan2(z, down) + bend;
        shin.xRot = -2 * bend;
        paw.xRot = pitch - upper.xRot - shin.xRot;
    }

    // The body pivots at the hips. Follow the centre of the shoulders in
    // model space, then aim the upper neck towards the finished head pose.
    private void poseNeck(float sit, float nap, float settle, float low, float yawn) {
        float span = breed.length - 3;
        float back = span * (float) Math.cos(body.xRot);
        float rise = span * sin(body.xRot);
        float sideways = -back * sin(body.yRot);
        float shoulderX = body.x + sideways * (float) Math.cos(body.zRot) - rise * sin(body.zRot);
        float shoulderY = body.y + rise * (float) Math.cos(body.zRot) + sideways * sin(body.zRot);
        float baseY = neck.y + (breed.legs - 1) * nap;
        float baseZ = neck.z + 1.2f * sit;
        float headLift = head.y - McCompat.initialY(head) - .18f * sit - (breed.legs - 1) * nap;
        float reach = head.z - McCompat.initialZ(head) - 1.2f * sit;

        neck.x = .80f * shoulderX + .20f * head.x;
        neck.y = baseY + .66f * (shoulderY - .28f - baseY)
            + .32f * Gait.clamp(headLift, -1.4f, 1.6f) * (1 - low) * (1 - settle) - .72f * settle;
        neck.z = baseZ + .30f * reach * (1 - low) * (1 - settle);
        float up = Math.max(1.5f, neck.y - head.y);
        float pitch = (float) Math.atan2(neck.z - head.z, up);
        neck.xRot = pitch - .04f + .24f * head.xRot - .06f * yawn;
        neck.xRot += (1.20f - neck.xRot) * low;
        neck.xRot += (.80f - neck.xRot) * settle;
        neck.yRot = .28f * head.yRot + .32f * body.yRot;
        neck.zRot = .85f * (float) Math.atan2(head.x - neck.x, up) + .32f * head.zRot + .15f * body.zRot;
        neck.zRot = Gait.clamp(neck.zRot, -.62f, .62f);
    }

    public void setupAnim(DogPose s) {
        for (ModelPart part : parts) part.resetPose();
        Breed b = breed;
        if (b == DACHSHUND || b == SHEPHERD || b == DALMATIAN) head.xScale = .88f;
        if (b == CORGI || b == SAMOYED) head.xScale = 1.07f;
        float t = s.ageInTicks + s.phase, sit = s.sit, want = s.interest;
        float meal = window(s.bite, DogActions.MEAL);
        float joy = window(s.bond, DogActions.BOND);
        float crunch = .5f + .5f * sin((s.bite - .5f) * 1.047198f);
        float swallow = meal * Gait.smooth((s.bite - 16) / 4);
        float delight = joy * sin(s.bond * .48f);
        want *= 1 - meal;
        float speed = Gait.extension(s.walkAnimationSpeed) * (1 - sit);
        float trot = Gait.trot(s.walkAnimationSpeed);
        float air = Float.isNaN(s.air) ? (s.airborne ? 1 : 0) : s.air;
        float water = Float.isNaN(s.water) ? (s.isInWater ? 1 : 0) : s.water;
        float anger = Float.isNaN(s.anger) ? (s.isAngry ? 1 : 0) : s.anger;
        float calm = (1 - air) * (1 - water) * (1 - anger);
        float ground = (1 - air) * (1 - water) * speed;
        float cycle = Float.isNaN(s.cycle) ? s.walkAnimationPos * .11459156f : s.cycle;
        float stride = cycle * 6.2831853f;
        float beat = 2 * stride - 6.2831853f * Gait.stance(trot);
        float u = s.restTime, sign = s.restSide;
        float weight = s.restWeight * sit * calm * (1 - want) * (1 - meal) * (1 - joy);
        float glance = 0, yawn = 0, open = 0, shift = 0, shake = 0, nap = 0, sleep = 0, settle = 0;
        float nose = 0, watch = 0, greet = 0;
        if (s.rest != null && weight > 0) {
            float end = s.rest.duration;
            switch (s.rest) {
                case SNIFF -> nose = weight * Rest.envelope(u, 0, b == DACHSHUND ? 26 : 19, 63, end);
                case WATCH -> watch = weight * Rest.envelope(u, 0, 16, 82, end);
                case GREET -> greet = weight * Rest.envelope(u, 0, 13, 51, end);
                case LISTEN -> glance = weight * Rest.envelope(u, 0, b == CORGI || b == SHIBA ? 9 : 16, 61, end);
                case YAWN -> {
                    yawn = weight * Rest.envelope(u, 0, 22, 36, end);
                    open = weight * Rest.envelope(u, 8, 28, 34, 49);
                }
                case SHIFT -> shift = weight * Rest.envelope(u, 0, 18, 54, end);
                case SHAKE -> shake = weight * Rest.envelope(u, 0, 11, 29, end);
                case NAP -> {
                    nap = weight * Rest.envelope(u, 0, 35, end - 34, end);
                    settle = weight * Rest.envelope(u, 12, 53, end - 52, end - 14);
                    sleep = weight * Rest.envelope(u, 33, 58, end - 58, end - 39);
                }
            }
        }
        float turn = sign * glance * (b == SHIBA ? .63f : .81f) * (1 - 1.24f * Gait.smooth((u - 33) / 17));
        float track = sign * watch * (b == COLLIE ? (.44f - .94f * Gait.smooth((u - 26) / 47))
            : (.82f - 1.47f * Gait.smooth((u - 34) / 22)));
        float dip = nose * (b == DACHSHUND ? .93f + .07f * sin(u * .58f)
            : b == BEAGLE ? .94f + .06f * sin(u * .89f) : .89f + .06f * sin(u * .65f));
        float happy = greet * sin(u * (b == RETRIEVER ? .36f : .48f));
        float shakePhase = u * (b == SHIBA ? .99f : .88f);
        float roll = shake * sign * sin(shakePhase);
        float perk = glance * Rest.envelope(u, 29, 37, 48, 59);
        float stretch = b == DALMATIAN ? shift * Rest.envelope(u, 9, 20, 38, 53) : 0;
        float wagBody = b == RETRIEVER ? happy * .44f : 0;
        float breath = sin(t * .145f) * (1 - nap) + nap * sin(t * .096f);
        float idle = (1 - meal) * (1 - joy) * (1 - speed) * (1 - want) * calm * (1 - nap) * (1 - yawn) * (1 - glance) * (1 - shake) * (1 - nose) * (1 - watch) * (1 - greet);
        boolean scent = b == BEAGLE || b == DACHSHUND;
        float search = scent
            ? ground * (1 - anger) * (1 - trot) * (1 - want) * (1 - meal) * (1 - joy) : 0;
        float sniff = pulse(t, gait.sniffPeriod(), scent ? 35 : 23) * Math.max(idle, search)
            * (1 - sit) * Math.max(0, 1 - Math.abs(s.xRot) / 40);
        float listen = pulse(t + 21, 103, 14) * idle;
        float focus = b == COLLIE ? ground * (1 - want) * (1 - meal) : 0;
        float leanIn = gait.forward() * ground * (1 - .7f * sniff) * (1 - want);
        float pant = (.5f + .5f * sin(t * .08f)) * (1 - sniff);
        float bob = .055f * breath + gait.bounce() * ground * (.42f + .58f * trot) * sin(beat + 1.57f);
        float sway = ground * (1 - .55f * trot) * sin(stride);
        float drop = (b.legs - 1) * sit;
        float lean = -(float) Math.asin(drop / (b.length - 3));
        body.y += drop + bob;
        body.xRot = lean * (1 - nap);
        body.x += sign * .49f * shift + wagBody;
        body.y += nap * (.16f + .065f * breath);
        body.zRot = s.bodyRollNeg16 + sway * (b == BEAGLE ? .009f : .029f);
        body.yRot = .022f * ground * sin(stride + .63f) - .045f * turn;
        body.zRot += .05f * roll - .05f * shift * sign;
        body.xRot += .051f * focus;
        chest.yScale = 1 + .025f * breath;
        head.y += bob + .12f * breath + sniff * (b.legs * .72f + (b == DACHSHUND ? .55f : 1)) + .18f * sit;
        head.z += sit * 1.2f - 3.45f * sniff;
        head.z -= leanIn;
        head.y += leanIn * .48f + .74f * focus - .25f * listen + .16f * ground * sin(beat - .6f);
        band.visible = s.hasCollar;
        head.yRot = s.yRot * .0174533f + idle * .11f * sin(t * .09f);
        head.xRot = s.xRot * .0174533f + .045f * breath - .21f * want + sniff * ((b == DACHSHUND ? .43f : .68f) + .085f * sin(t * 1.4f));
        head.zRot = s.headRollAngle + s.bodyRoll0 + want * .27f + idle * .22f * pulse(t, 119, 20);
        head.yRot += sniff * (scent ? .26f : .10f) * sin(t * .27f) + listen * .19f * sin(t * .054f);
        head.xRot += .048f * ground * sin(beat - .86f) + .08f * focus - .09f * listen;
        head.zRot -= sway * .03f;
        // Lower the chest before the chin. On waking the head rises first.
        float follow = (1 - watch) * (1 - nose) * (1 - nap) * (1 - .81f * glance) * (1 - yawn);
        head.x += sign * .72f * shift - .48f * turn;
        head.y += nap * (b.legs - 1) - .55f * yawn + .41f * shift;
        head.y += (18.96f + .055f * breath - head.y) * settle;
        head.z -= .93f * nap + .44f * settle + .46f * shift;
        head.xRot = head.xRot * follow - .47f * yawn + .15f * shift - .11f * glance + .036f * settle;
        head.yRot = head.yRot * follow + turn + .32f * roll + .12f * sign * settle;
        head.zRot = head.zRot * (1 - settle) + .27f * turn + .38f * roll - .12f * sign * shift + .045f * sign * settle;
        // Scent hounds sweep the ground. A collie tracks low while a shepherd scans upright.
        head.y += dip * (b.legs * .72f + .32f) + watch * (b == COLLIE ? 1.57f : -.28f) - .39f * greet - .18f * happy;
        head.z -= dip * 3.54f + watch * (b == COLLIE ? 1.69f : .38f) + .52f * greet;
        head.yRot += track + sign * nose * (b == DACHSHUND ? .23f * sin(u * .15f) : .36f * sin(u * .21f));
        head.xRot += dip * (b == DACHSHUND ? .48f : .71f) + watch * (b == COLLIE ? .14f : -.06f)
            - .18f * greet - (b == HUSKY ? .24f : 0) * glance;
        head.zRot += .095f * happy + (b == CORGI ? .24f : 0) * turn;
        switch (b) {
            case HUSKY -> head.xRot -= .12f * perk * (.5f + .5f * sin(u * .61f));
            case CORGI -> head.zRot -= .25f * sign * perk;
            case BEAGLE -> head.yRot += nose * .09f * sin(.41f * u);
            case SHEPHERD -> head.xRot -= .10f * watch * Rest.envelope(u, 25, 37, 47, 65);
            case DALMATIAN -> { head.y += .51f * stretch; head.z -= .65f * stretch; }
            case SHIBA -> head.yRot -= .19f * sign * perk;
            case RETRIEVER -> head.x -= .48f * wagBody;
            case COLLIE -> head.zRot -= .17f * track;
            case DACHSHUND -> head.z -= .65f * dip;
            case SAMOYED -> head.zRot += .11f * sign * greet;
        }
        body.yRot -= .067f * track + .031f * happy;
        body.zRot += .042f * happy;
        jaw.xRot = (.065f + .42f * pant + .045f * sin(t * .79f)) * (1 - sniff);
        head.xRot += meal * (.18f + .12f * crunch - .45f * s.xRot * .0174533f) - .45f * swallow - .13f * joy;
        head.y += meal * (.35f + .52f * crunch) - .52f * delight;
        head.zRot += .17f * delight;
        poseNeck(sit, nap, settle, Math.max(sniff, dip), yawn);
        jaw.xRot += (.035f + .55f * crunch - jaw.xRot) * meal * (1 - swallow);
        jaw.xRot *= 1 - Math.max(nose, watch * .92f);
        jaw.xRot += joy * .15f + greet * (b == SAMOYED ? .26f : .14f);
        jaw.xRot += (.42f - jaw.xRot) * anger;
        jaw.xRot = jaw.xRot * (1 - nap) * (1 - yawn) * (1 - .86f * shake) + 1.21f * open;
        jaw.y += .19f * open;
        // Keep the tongue in the opening, above the inner lip even for short muzzles.
        tongue.visible = jaw.xRot > .15f;
        tongue.yScale = Gait.smooth((jaw.xRot - .15f) * 7) * (1 - anger) * (1 - meal);
        tongue.visible &= tongue.yScale > .005f;
        tongue.xRot = jaw.xRot * (.56f + .22f * open);
        tongue.zScale = Math.min(1.04f, .48f + jaw.xRot * 1.16f) * (1 - .22f * open);
        float blink = (1 - .95f * pulse(t, 78, 2.5f)) * (1 - .62f * swallow - .48f * joy);
        for (int i = 0; i < 2; i++) {
            int side = 2 * i - 1;
            float lids = blink * (1 - .93f * sleep) * (1 - .9f * open) * (1 - .72f * shake);
            eyes[i].yScale = lids + anger * (.58f - lids);
            eyes[i].zRot = -side * .3f * anger;
            float twitch = pulse(t + 17 * i, 91, 4) + .48f * delight + .2f * meal * crunch;
            ears[i].zRot = side * (b.fold == 1 ? -.12f : .16f) + side * (twitch * .37f - want * .12f);
            ears[i].xRot = (b.fold == 1 ? .18f : -.08f) + .085f * speed * sin(stride * 2) + .18f * twitch - .7f * anger;
            if (b.fold == 1) {
                float flap = ground * sin(beat - .77f + i * .14f);
                ears[i].xRot += ground * (.23f + .12f * trot) + flap * .22f;
                ears[i].zRot -= side * (.16f * flap + .13f * ground);
            } else {
                ears[i].yRot += side * (.24f * listen - .17f * want);
                ears[i].xRot -= .13f * ground * trot;
            }
            ears[i].xRot += .31f * yawn + .24f * sleep + .29f * shake * sin(shakePhase - 1.2f) - .16f * glance;
            ears[i].zRot += side * (.23f * sleep + .19f * yawn) + .39f * shake * sin(shakePhase - 1.48f);
            ears[i].yRot += turn * (side == sign ? .46f : .19f) + track * .43f;
            ears[i].xRot += .23f * dip - .19f * watch + .17f * happy;
            ears[i].zRot += side * (.17f * greet + (b == CORGI ? .21f : 0) * glance * sin(u * .36f + i));
            if (b == SHIBA) ears[i].xRot += shake * .27f * sin(shakePhase - 1.4f + i * .28f);
            if (b == COLLIE || b == SHEPHERD) ears[i].yRot += side * .31f * watch * Rest.envelope(u, 11 + i * 22, 20 + i * 22, 35 + i * 22, 49 + i * 22);
            if (b == BEAGLE) ears[i].zRot += nose * .15f * sin(u * .21f - .65f);
            float step = side == sign ? 0 : 10;
            float place = shift * Rest.envelope(u, 4 + step, 14 + step, 49 - step, 60 - step);
            if (side == sign) place += stretch * .68f;
            float raise = shift * (Rest.envelope(u, 2 + step, 8 + step, 9 + step, 16 + step)
                    + Rest.envelope(u, 47 - step, 53 - step, 54 - step, 62 - step));
            poseLeg(fronts[i], true, side, s, cycle, speed, bob, drop, t, nap, place, raise, air, water);
            poseLeg(backs[i], false, side, s, cycle, speed, bob, drop, t, nap, 0, 0, air, water);
        }
        tail.y += drop + bob;
        tail.x += sign * .49f * shift + wagBody;
        float alert = Math.max(Math.max(want, joy), Math.max(listen, Math.max(glance, greet)));
        float carry = gait.restingTail() + (gait.movingTail() - gait.restingTail()) * ground;
        float curl = gait.tip();
        if (b == HUSKY) {
            carry += (1.03f - carry) * alert;
            curl += .64f * alert;
        } else if (b == SAMOYED) {
            float relax = idle * pulse(t, 258, 52);
            carry = carry * (1 - relax) - .64f * relax;
            curl *= 1 - .84f * relax;
            tail.zRot = .32f * (1 - relax);
        } else if (!b.curled()) {
            carry += alert * (b == RETRIEVER || b == DACHSHUND ? .10f : .24f);
        }
        float wag = (1 - anger) * (1 - .84f * nap) * gait.wag() * (.09f + .18f * ground + .75f * want + .43f * meal + .83f * joy +
            idle * .32f * pulse(t, 117, 19) + .3f * glance + .42f * shift + 1.12f * greet + .23f * nose);
        float sweep = sin(t * (b == CORGI || b == SHIBA ? .5f : .37f)) + .31f * joy * sin(s.bond * .89f);
        tail.yRot = wag * sweep + sit * (b.curled() ? .24f : .83f) - sway * .18f;
        tail.xRot = Math.max(carry, -.91f + .66f * sit) + .035f * breath + .045f * ground * sin(beat - .9f);
        tail.zRot += s.bodyRollNeg20;
        tail.xRot += (-.13f - tail.xRot) * nap;
        if (b == SAMOYED) tail.zRot += happy * .19f;
        tail.yRot += (1.16f - tail.yRot) * nap;
        curl += (.24f - curl) * nap;
        tip.xRot = curl + .055f * sin(t * .19f) + .045f * ground * sin(beat - 1.5f);
        tip.yRot = wag * .68f * sin(t * (b == CORGI || b == SHIBA ? .5f : .37f) - .82f);
        if (s.isBaby) {
            root.xScale = root.yScale = root.zScale = .55f;
            root.y = 24 * .45f;
            head.xScale *= 1.23f;
            head.yScale = head.zScale = 1.23f;
            head.y -= 1.29f;
        }
    }
}
