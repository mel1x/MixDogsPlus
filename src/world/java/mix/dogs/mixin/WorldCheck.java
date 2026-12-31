package mix.dogs.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class WorldCheck {
    @Unique private BackupConfirmScreen dogs$accepted;
    @Unique private int dogs$ticks;
    @Unique private int dogs$timeout;
    @Inject(method="tick",at=@At("TAIL"))
    private void dogs$test(CallbackInfo ci) {
        var mc=Minecraft.getInstance();
        if (++dogs$timeout>1600) { mc.stop(); return; }
        var screen=mc.gui.screen();
        if(screen instanceof BackupConfirmScreen backup && backup!=dogs$accepted){
            dogs$accepted=backup;
            for(var child:screen.children())
                if(child instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents key &&
                    "selectWorld.backupJoinSkipButton".equals(key.getKey())) { b.onPress(null); return; }
        }
        var server=mc.getSingleplayerServer();
        if(server==null || mc.player==null || mc.level==null || screen!=null) return;
        if(!server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize().endsWith("DogsTest")) return;
        if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        int n=++dogs$ticks;
        if(n==1) server.execute(()->{
            var source=server.createCommandSourceStack().withSuppressedOutput();
            for(String command:new String[]{
                "kill @e[type=wolf,x=-3,y=179,z=-6,dx=7,dy=3,dz=4]", "time set 1000","weather clear","gamemode creative @a",
                "fill -11 179 -14 11 179 4 grass_block","tp @a 0.5 180 0.1 180 15",
                "fill -10 180 -11 10 181 -11 oak_leaves[persistent=true]",
                "fill -10 180 -9 10 180 -9 spruce_fence",
                "fill -6 180 -7 6 180 -7 short_grass",
                "setblock -3 180 -6 poppy","setblock 3 180 -6 oxeye_daisy",
                "summon wolf -1.35 180 -3.7 {CustomName:'Corgi',NoAI:1b,Rotation:[-20f,0f]}",
                "summon wolf 0.5 180 -4.1 {CustomName:'Husky',NoAI:1b,Rotation:[25f,0f]}",
                "summon wolf 2.25 180 -3.6 {CustomName:'Beagle',NoAI:1b,Rotation:[32f,0f]}"}){
                server.getCommands().performPrefixedCommand(source,command);
            }
        });
        if(n==100) Screenshot.grab(mc.gameDirectory,"field.png",mc.gameRenderer.mainRenderTarget(),1,msg->{});
        if(n>=116) mix.dogs.BondCheck.tick(mc,n-115);
    }
}
