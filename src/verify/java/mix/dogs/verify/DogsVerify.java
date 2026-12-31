package mix.dogs.verify;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import @WOLF_IMPORT@;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.EntityHitResult;
@EXTRA_IMPORTS@

public final class DogsVerify {
    private static boolean startedWorld;
    private static boolean arenaBuilt;
    private static boolean multiChecked;
    private static int ticks;
    private static int timeout;
    private static int bondTick;
    private static UUID id;
    private static String breedName;
    private static int tamed;
    private static int finished;
    private static int napFrame;
    private static int bondFrame;
    private static int eraTick;
    private static int greetFrame;
    private static int gaitFrame;
    private static boolean eraDone;
    private static boolean ate;
    private static boolean slept;
    private static final boolean ERA_VIDEO = Boolean.getBoolean("dogs.eraVideo");
    private static final boolean RECORD = Boolean.getBoolean("dogs.record") || ERA_VIDEO;
    private static final boolean HAS_ARMOR = @HAS_ARMOR@;
    private static final boolean NEW_SNBT = @NEW_SNBT@;
    private static final boolean IS_1201 = @IS_1201@;

    private static void cmd(Minecraft mc, String... commands) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var source = server.createCommandSourceStack().withSuppressedOutput();
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(source, command);
            }
        });
    }

    private static void shot(Minecraft mc, String file) {
        @SHOT_CALL@
    }

    private static String snbtName(String raw) {
        return NEW_SNBT ? ("CustomName:'" + raw + "'") : ("CustomName:'\"" + raw + "\"'");
    }

    private static String customName(Wolf w) {
        var c = w.getCustomName();
        return c == null ? null : c.getString();
    }

    private static String pickBreed(UUID uuid, String name) {
        try {
            Class<?> breedCls = Class.forName("mix.dogs.Breed");
            Method pick = breedCls.getMethod("pick", UUID.class, String.class);
            return String.valueOf(pick.invoke(null, uuid, name));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("mixdogsplus Breed.pick missing", e);
        }
    }

    private static Object actionsOf(Wolf w) {
        try {
            Method m = w.getClass().getMethod("dogs$actions");
            return m.invoke(w);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("mixdogsplus InteractionMixin missing on Wolf", e);
        }
    }

    private static int intField(Object obj, String name) {
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(obj);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static float blendTo(Object actions, String fieldName) {
        try {
            Field bf = actions.getClass().getDeclaredField(fieldName);
            bf.setAccessible(true);
            Object blend = bf.get(actions);
            Field tf = blend.getClass().getDeclaredField("to");
            tf.setAccessible(true);
            return tf.getFloat(blend);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static String restAction(Object actions) {
        try {
            Field rf = actions.getClass().getDeclaredField("rest");
            rf.setAccessible(true);
            Object rest = rf.get(actions);
            Field cf = rest.getClass().getDeclaredField("current");
            cf.setAccessible(true);
            Object cur = cf.get(rest);
            return cur == null ? null : String.valueOf(cur);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static int restAge(Object actions) {
        try {
            Field rf = actions.getClass().getDeclaredField("rest");
            rf.setAccessible(true);
            Object rest = rf.get(actions);
            Field af = rest.getClass().getDeclaredField("age");
            af.setAccessible(true);
            return af.getInt(rest);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static void launchWorld(Minecraft mc) {
        @LAUNCH_WORLD@
    }

    public static void tick(Minecraft mc) {
        if (!Boolean.getBoolean("dogs.verify")) return;
        if (++timeout > (ERA_VIDEO ? 3000 : 2400)) {
            System.out.println("BOND_TIMEOUT");
            mc.stop();
            return;
        }
        var screen = @SCREEN_EXPR@;
        if (!startedWorld && screen instanceof TitleScreen) {
            startedWorld = true;
            System.out.println("VERIFY_LAUNCH_WORLD");
            launchWorld(mc);
            return;
        }
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null || mc.level == null || screen != null) return;
        if (!startedWorld || !server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize().endsWith("DogsVerify")) return;
        @HIDE_HUD@
        int n = ++ticks;
        if (!arenaBuilt && n == 5) {
            arenaBuilt = true;
            String grass = IS_1201 ? "grass" : "short_grass";
            cmd(mc,
                "gamerule doMobSpawning false",
                "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false",
                "time set 1000",
                "weather clear",
                "gamemode creative @a",
                "tp @e[type=wolf] 10 180 3",
                "fill -11 179 -14 11 179 4 grass_block",
                "tp @a 0.5 180 0.1 180 15",
                "fill -10 180 -11 10 181 -11 oak_leaves[persistent=true]",
                "fill -10 180 -9 10 180 -9 spruce_fence",
                "fill -6 180 -7 6 180 -7 " + grass,
                "setblock -3 180 -6 poppy",
                "setblock 3 180 -6 oxeye_daisy",
                "summon wolf -1.35 180 -3.7 {" + snbtName("Корги Рыжик") + ",NoAI:1b,Rotation:[-20f,0f]}",
                "summon wolf 0.5 180 -4.1 {" + snbtName("Husky Snow") + ",NoAI:1b,Rotation:[25f,0f]}",
                "summon wolf 2.25 180 -3.6 {" + snbtName("Бигль Бим") + ",NoAI:1b,Rotation:[32f,0f]}"
            );
            return;
        }
        if (arenaBuilt && !multiChecked && n == 65) {
            multiChecked = true;
            boolean sawCorgi = false, sawHusky = false, sawBeagle = false;
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof Wolf w) || !w.isAlive() || mc.player.distanceToSqr(w) > 64) continue;
                String b = pickBreed(w.getUUID(), customName(w));
                if (w.isTame()) throw new AssertionError("Wild multi-dog was unexpectedly tame: " + b);
                if ("CORGI".equals(b)) sawCorgi = true;
                if ("HUSKY".equals(b)) sawHusky = true;
                if ("BEAGLE".equals(b)) sawBeagle = true;
            }
            if (!(sawCorgi && sawHusky && sawBeagle)) {
                throw new AssertionError("MULTI_DOGS_FAIL corgi=" + sawCorgi + " husky=" + sawHusky + " beagle=" + sawBeagle);
            }
            System.out.println("MULTI_DOGS_OK corgi=CORGI husky=HUSKY beagle=BEAGLE");
            shot(mc, "field.png");
            return;
        }
        if (n >= 80 && ERA_VIDEO && !eraDone) {
            tickEraVideo(mc, ++eraTick);
            return;
        }
        if (n >= 80) {
            tickBond(mc, ++bondTick);
        }
    }

    private static void forceRest(Object actions, String actionName, int age) {
        try {
            Field rf = actions.getClass().getDeclaredField("rest");
            rf.setAccessible(true);
            Object rest = rf.get(actions);
            Class<?> actEnum = Class.forName("mix.dogs.Rest$Action");
            Object val = Enum.valueOf((Class<Enum>) actEnum, actionName);
            for (String fn : new String[]{"current", "age", "fade", "previous", "side", "cancelling"}) {
                Field f = rest.getClass().getDeclaredField(fn);
                f.setAccessible(true);
                switch (fn) {
                    case "current" -> f.set(rest, val);
                    case "age" -> f.setInt(rest, age);
                    case "fade", "previous" -> f.setFloat(rest, 1f);
                    case "side" -> f.setInt(rest, 1);
                    case "cancelling" -> f.setBoolean(rest, false);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static void tickEraVideo(Minecraft mc, int e) {
        // 1..95: Sitting Retriever executing Rest.Action.GREET for neck/collar comparison
        if (e == 1) {
            cmd(mc,
                "tp @e[type=wolf] 10 180 3",
                "tp @a 0.5 180 0.0 180 18",
                "item replace entity @a weapon.mainhand with air",
                "summon wolf 0.5 180 -2.1 {" + snbtName("Ретривер") + ",NoAI:1b,Rotation:[-40f,0f],Sitting:1b}"
            );
        }
        if (e >= 12 && e <= 84) {
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof Wolf w) || !w.isAlive() || mc.player.distanceToSqr(w) > 16) continue;
                if (!w.isTame()) w.tame(mc.player);
                w.setInSittingPose(true);
                forceRest(actionsOf(w), "GREET", e - 12);
                shot(mc, String.format("greet%04d.png", greetFrame++));
                break;
            }
        }
        // 95..195: Dalmatian walking & trotting across the grass platform
        if (e == 95) {
            cmd(mc,
                "tp @e[type=wolf] 10 180 3",
                "tp @a 0.5 180 0.8 180 14",
                "summon wolf -2.8 180 -3.2 {" + snbtName("Далматин") + ",NoAI:1b,Rotation:[-90f,0f]}"
            );
        }
        if (e >= 105 && e <= 194) {
            int k = e - 105;
            // Keep both paws and tail inside the fixed 16:9 camera.
            double speed = k < 45 ? 0.04 : 0.085;
            double x = -2.8 + Math.min(k, 45) * 0.04 + Math.max(0, k - 45) * 0.085;
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof Wolf w) || !w.isAlive() || mc.player.distanceToSqr(w) > 64) continue;
                w.setPos(x, 180.0, -3.2);
                w.xo = x - speed;
                w.yo = 180.0;
                w.zo = -3.2;
                w.yBodyRot = w.yBodyRotO = -90f;
                w.setYHeadRot(-90f);
                @WALK_UPDATE@
                shot(mc, String.format("gait%04d.png", gaitFrame++));
                break;
            }
        }
        if (e >= 198) {
            System.out.println("ERA_VIDEO_DONE greet=" + greetFrame + " gait=" + gaitFrame);
            eraDone = true;
        }
    }

    private static void interact(Minecraft mc, Wolf w) {
        @INTERACT_CALL@
    }

    private static void tickBond(Minecraft mc, int n) {
        if (n == 1) {
            cmd(mc,
                "tp @e[type=wolf] 10 180 3",
                "tp @a 0.5 180 0.1 180 17",
                "item replace entity @a weapon.mainhand with air"
            );
        }
        if (n == 35) {
            cmd(mc, "summon wolf 0.5 180 -2.05 {UUID:[I;1,2,3,10],NoAI:1b,Rotation:[-23f,0f]}");
        }
        if (n == 60) {
            cmd(mc, "item replace entity @a weapon.mainhand with bone 64");
        }
        if (n > 1400) {
            System.out.println("BOND_TIMEOUT");
            mc.stop();
            return;
        }
        if (n < 40) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Wolf w) || !w.isAlive() || mc.player.distanceToSqr(w) > 16) continue;
            String curBreed = pickBreed(w.getUUID(), customName(w));
            Object actions = actionsOf(w);
            int biteAge = w.tickCount - intField(actions, "biteAt");
            int bondAge = w.tickCount - intField(actions, "bondAt");
            String rest = restAction(actions);
            int restAge = restAge(actions);
            float interest = blendTo(actions, "interest");
            float sit = blendTo(actions, "sit");

            if (id == null) {
                id = w.getUUID();
                breedName = curBreed;
                System.out.println("BOND_SPAWN " + id + " " + curBreed + " collar=" + (w.isTame() ? w.getCollarColor() : null));
            }
            if (!id.equals(w.getUUID()) || !curBreed.equals(breedName)) {
                throw new AssertionError("Wolf identity/breed changed: " + curBreed + " vs " + breedName);
            }
            if (w.isTame() && tamed == 0) {
                tamed = n;
                System.out.println("BOND_TAMED " + id + " " + curBreed + " collar=" + w.getCollarColor() + " n=" + n + " event=" + bondAge);
            }
            if (n >= 70 && !w.isTame() && n % 16 == 6 && mc.player.isHolding(Items.BONE)) {
                interact(mc, w);
            }
            if (tamed != 0) {
                int elapsed = n - tamed;
                if (elapsed == 42) {
                    cmd(mc,
                        "data merge entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] {Health:8.0f}",
                        "item replace entity @a weapon.mainhand with cooked_beef 64"
                    );
                }
                if (elapsed == 62 || elapsed == 96) {
                    System.out.println("BOND_OFFER " + mc.player.getMainHandItem() + " health=" + w.getHealth());
                    interact(mc, w);
                }
                if (elapsed >= 62 && biteAge < 4) {
                    ate = true;
                    System.out.println("BOND_CHEW " + biteAge + " health=" + w.getHealth());
                }
                if (elapsed == 124) {
                    cmd(mc, "item replace entity @a weapon.mainhand with air");
                }
                if (HAS_ARMOR) {
                    if (elapsed == 136) {
                        cmd(mc, "item replace entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] armor.body with wolf_armor");
                    }
                    if (elapsed == 156) {
                        @ASSERT_ARMOR@
                        shot(mc, "gear.png");
                        System.out.println("BOND_ARMOR wolf_armor " + curBreed);
                        cmd(mc, "item replace entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] armor.body with air");
                    }
                } else if (elapsed == 136) {
                    System.out.println("BOND_ARMOR_SKIPPED 1.20.1");
                }
                if (elapsed == 176) {
                    @ASSERT_CLEAR@
                    cmd(mc, "tp @a 0.5 180 0.87 180 18");
                    var server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        if (server.overworld().getEntity(id) instanceof Wolf dog) dog.setInSittingPose(true);
                    });
                }
                if (RECORD && ("NAP".equals(rest) || napFrame > 0) && (finished == 0 || n < finished + 10)) {
                    shot(mc, String.format("sleep%04d.png", napFrame++));
                }
                if (elapsed >= 180 && elapsed % 60 == 0) {
                    System.out.println("REST_CHECK " + elapsed + " " + rest + " " + restAge + " sit=" + sit + " ground=" + w.onGround() + " interest=" + interest);
                }
                if (elapsed >= 240 && "NAP".equals(rest) && restAge > 86 && !slept) {
                    slept = true;
                    System.out.println("REST_NAP " + restAge + " sit=" + sit);
                    shot(mc, "nap.png");
                    cmd(mc, "item replace entity @a weapon.mainhand with cooked_beef 64");
                }
                if (slept && rest == null && interest > .98f) {
                    System.out.println("REST_WAKE interest=" + interest);
                    shot(mc, "wake.png");
                    cmd(mc, "item replace entity @a weapon.mainhand with air");
                    slept = false;
                    finished = n;
                }
                if (elapsed > 680 && finished == 0) {
                    throw new AssertionError("Rest timed out: " + rest + " sit=" + sit);
                }
                if (finished > 0 && n >= finished + 10) {
                    System.out.println("BOND_DONE ate=" + ate + " ticks=" + n);
                    mc.stop();
                }
            }
            if (RECORD && n >= 42 && (tamed == 0 || n - tamed < 170)) {
                shot(mc, String.format("bond%04d.png", bondFrame++));
            }
            break;
        }
    }
}
