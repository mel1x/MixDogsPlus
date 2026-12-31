package mix.dogs.demo;
import mix.dogs.Sequence;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class Capture {
    @Inject(method="render",at=@At("TAIL"))
    private void save(CallbackInfo ci) {
        int n=Sequence.ready, total=Integer.getInteger("dogs.frames",10);
        var mc=Minecraft.getInstance();
        if(n>=0 && n<total)
            Screenshot.grab(mc.gameDirectory,String.format("dog%04d.png",n),mc.gameRenderer.mainRenderTarget(),1,msg->{});
        if(n>total+35) mc.stop();
    }
}
