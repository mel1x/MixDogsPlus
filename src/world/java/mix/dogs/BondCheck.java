package mix.dogs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import java.util.UUID;

public final class BondCheck {
    private static UUID id;
    private static Breed breed;
    private static int tamed,finished,napFrame;
    private static boolean ate, slept;

    private static void commands(Minecraft mc,String... commands) {
        var server=mc.getSingleplayerServer();
        server.execute(()->{
            var source=server.createCommandSourceStack().withSuppressedOutput();
            for(String command:commands) server.getCommands().performPrefixedCommand(source,command);
        });
    }

    public static void tick(Minecraft mc,int n) {
        if(n==1) commands(mc,
            "kill @e[type=wolf,x=-3,y=179,z=-6,dx=7,dy=3,dz=5]",
            "tp @a 0.5 180 0.1 180 17",
            "item replace entity @a weapon.mainhand with air");
        if(n==66) commands(mc,"summon wolf 0.5 180 -2.05 {UUID:[I;1,2,3,10],NoAI:1b,Rotation:[-23f,0f]}");
        if(n==98) commands(mc,"item replace entity @a weapon.mainhand with bone 64");
        if(n>1150) {System.out.println("BOND_TIMEOUT");mc.stop();return;}
        if(n<66) return;
        for(var entity:mc.level.entitiesForRendering()) {
            if(!(entity instanceof Wolf w) || !w.isAlive() || mc.player.distanceToSqr(w)>9) continue;
            var state=(DogState)mc.getEntityRenderDispatcher().getRenderer(w).createRenderState(w,0);
            if(id==null) {
                id=w.getUUID();
                breed=state.breed;
                System.out.println("BOND_SPAWN "+id+" "+breed+" collar="+state.collarColor);
            }
            if(!id.equals(w.getUUID()) || breed==null || state.breed!=breed ||
                (state.collarColor!=null)!=w.isTame() || !BreedTextures.of(breed).equals(state.texture))
                throw new AssertionError("Wolf identity changed");
            if(w.isTame() && tamed==0) {
                tamed=n;
                System.out.println("BOND_TAMED "+id+" "+breed+" collar="+state.collarColor+" n="+n+" event="+state.bond);
            }
            int elapsed=n-tamed;
            if(n>=111 && !w.isTame() && n%18==3 && mc.player.isHolding(Items.BONE))
                mc.gameMode.interact(mc.player,w,new EntityHitResult(w),InteractionHand.MAIN_HAND);
            if(tamed!=0) {
                if(elapsed==45) commands(mc,
                    "data merge entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] {Health:8.0f}",
                    "item replace entity @a weapon.mainhand with cooked_beef 64");
                if(elapsed==66 || elapsed==103) {
                    System.out.println("BOND_OFFER "+mc.player.getMainHandItem()+" health="+w.getHealth());
                    mc.gameMode.interact(mc.player,w,new EntityHitResult(w),InteractionHand.MAIN_HAND);
                }
                if(elapsed>=66 && state.bite<3) {
                    ate=true;
                    System.out.println("BOND_CHEW "+state.bite+" health="+w.getHealth());
                }
                if(elapsed==132) commands(mc,"item replace entity @a weapon.mainhand with air");
                if(elapsed==144) commands(mc,"item replace entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] armor.body with wolf_armor");
                if(elapsed==166) {
                    Screenshot.grab(mc.gameDirectory,"gear.png",mc.gameRenderer.mainRenderTarget(),1,msg->{});
                    System.out.println("BOND_ARMOR "+state.bodyArmorItem+" "+state.breed);
                    commands(mc,"item replace entity @e[type=wolf,sort=nearest,limit=1,x=0,y=180,z=-2] armor.body with air");
                }
                if(elapsed==189) {
                    commands(mc,"tp @a 0.5 180 0.87 180 18");
                    var server=mc.getSingleplayerServer();
                    server.execute(()->{
                        if(server.overworld().getEntity(id) instanceof Wolf dog) dog.setInSittingPose(true);
                    });
                }
                if((state.rest==Rest.Action.NAP || napFrame>0) && (finished==0 || n<finished+10))
                    Screenshot.grab(mc.gameDirectory,String.format("sleep%04d.png",napFrame++),mc.gameRenderer.mainRenderTarget(),1,msg->{});
                if(elapsed>=190 && elapsed%50==0)
                    System.out.println("REST_CHECK "+elapsed+" "+state.rest+" "+state.restTime+" sit="+state.sit+" ground="+w.onGround()+" interest="+state.interest+" speed="+w.walkAnimation.speed());
                if(elapsed>=250 && state.rest==Rest.Action.NAP && state.restTime>86 && !slept) {
                    slept=true;
                    System.out.println("REST_NAP "+state.restTime+" sit="+state.sit);
                    Screenshot.grab(mc.gameDirectory,"nap.png",mc.gameRenderer.mainRenderTarget(),1,msg->{});
                    commands(mc,"item replace entity @a weapon.mainhand with cooked_beef 64");
                }
                if(slept && state.rest==null && state.interest>.98f) {
                    System.out.println("REST_WAKE interest="+state.interest);
                    Screenshot.grab(mc.gameDirectory,"wake.png",mc.gameRenderer.mainRenderTarget(),1,msg->{});
                    commands(mc,"item replace entity @a weapon.mainhand with air");
                    slept=false;
                    finished=n;
                }
                if(elapsed>530 && finished==0) throw new AssertionError("Rest timed out: "+state.rest+" sit="+state.sit);
                if(finished>0 && n>=finished+12) {
                    System.out.println("BOND_DONE ate="+ate+" ticks="+n);
                    mc.stop();
                }
            }
            if(n>=72 && (tamed==0 || elapsed<183))
                Screenshot.grab(mc.gameDirectory,String.format("bond%04d.png",n-72),mc.gameRenderer.mainRenderTarget(),1,msg->{});
            break;
        }
    }
}
