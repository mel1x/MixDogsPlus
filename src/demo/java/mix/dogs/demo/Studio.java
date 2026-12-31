package mix.dogs.demo;

import mix.dogs.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class Studio {
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void show(GuiGraphicsExtractor g, CallbackInfo ci) {
        ci.cancel();
        int w=g.guiWidth(), h=g.guiHeight();
        int frame=Sequence.next();
        int index=frame<10?frame:(frame-10)/96;
        int k=frame<10?0:(frame-10)%96;
        var s=new DogState();
        s.breed=Breed.values()[index%10];
        s.entityType=EntityTypes.WOLF;
        s.texture=BreedTextures.of(s.breed);
        s.lightCoords=15728880;
        s.ageInTicks=k*20f/24;
        s.bodyRot=130+24*(float)Math.sin(k*.061);
        s.yRot=18;
        s.collarColor=DyeColor.RED;
        String caption=s.breed.name();
        if(!Sequence.AUDIT && !Sequence.REST && !Sequence.GAITS && frame>=10) {
            s.collarColor=DyeColor.values()[(index+3)%16];
            float ease=(float)(.5-.5*Math.cos(k*Math.PI/48));
            switch(index) {
                case 0 -> {caption="Внимание к еде"; s.interest=ease;}
                case 1 -> {caption="Сидеть и дать лапу";s.interest=ease;s.sit=Math.min(1,ease*1.8f);}
                case 2 -> {caption="Обнюхивание";s.phase=Gait.of(s.breed).sniffPeriod()*1.5f-40;}
                case 3 -> {caption=k<48?"Шаг":"Бег";s.walkAnimationPos=k*.30f+Math.max(0,k-48)*.28f;s.walkAnimationSpeed=k<48?.33f:.8f;s.bodyRot=95;s.yRot=0;}
                case 4 -> {
                    s.isInWater=k>=48;
                    caption=s.isInWater?"Плавание":"Бег";
                    s.bodyRot=105;
                    s.yRot=0;
                    if(!s.isInWater) {
                        s.walkAnimationPos=k*.53f;
                        s.walkAnimationSpeed=.8f;
                    }
                }
                case 5 -> {caption="Щенок";s.isBaby=true;s.interest=ease;}
                case 6 -> {caption="Стряхивание воды";s.shakeAnim=k*.032f;s.wetShade=.75f+.25f*ease;}
                case 7 -> {caption=k<52?"Наклон головы":"Злость";s.isAngry=k>=52;s.headRollAngle=ease*.38f;s.yRot=ease*22;}
                case 8 -> {caption="Прыжок";s.airborne=k>24 && k<72;s.walkAnimationPos=k*.4f;s.walkAnimationSpeed=.55f;}
                default -> {caption="Обзор";s.bodyRot=150+360*k/96f;}
            }
        }
        if(Sequence.GAITS) {
            index=frame/180;
            k=frame%180;
            s.yRot=0;
            s.breed=Breed.values()[index];
            s.texture=BreedTextures.of(s.breed);
            s.entityType=EntityTypes.WOLF;
            s.lightCoords=15728880;
            s.ageInTicks=k*20f/30;
            s.bodyRot=103;
            s.collarColor=DyeColor.RED;
            var gait=Gait.of(s.breed);
            float cycles=0;
            for(int j=0;j<=k;j++) {
                float walk=Gait.clamp((j-41)/11f,0f,1f);
                float trot=Gait.clamp((j-99)/14f,0f,1f);
                s.walkAnimationSpeed=.18f*walk+.50f*trot;
                cycles+=gait.cycles(s.walkAnimationSpeed,false)*20f/30;
            }
            s.cycle=cycles%1;
            if(index==2 || index==8) s.phase=gait.sniffPeriod()/2-16;
            else if(index==9) s.phase=116;
            else s.phase=16;
            if(index==0 || index==6 || index==5) s.interest=Math.max(0,(float)Math.sin(Math.PI*k/42));
            caption=k<42?"В покое":k<106?"Шаг":"Рысь";
        }
        if(Sequence.REST) {
            var actions=Rest.Action.values();
            boolean sheet=frame<80;
            float time=(frame-80)/3f;
            int scene=0;
            while(scene<Sequence.MOVES.length-1 && time>=actions[Sequence.MOVES[scene]].duration+20)
                time-=actions[Sequence.MOVES[scene++]].duration+20;
            int action=sheet?frame/10:Sequence.MOVES[scene];
            index=sheet?frame%10:Sequence.DOGS[scene];
            s.breed=Breed.values()[index];
            s.texture=BreedTextures.of(s.breed);
            s.rest=actions[action];
            s.restTime=sheet?new float[]{23,31,24,16,81,38,23,27}[action]:time-10;
            s.restWeight=s.sit=1;
            s.restSide=1;
            s.yRot=0;
            s.ageInTicks=sheet?72:time;
            s.bodyRot=sheet?128:action==4?128+18*(float)Math.sin(time*.019):action==1?119:action==5?118:action==7?116:139;
            caption=switch(s.rest) {
                case SNIFF -> "Принюхивается";
                case WATCH -> "Наблюдает";
                case GREET -> "Радуется";
                case LISTEN -> "Прислушивается";
                case YAWN -> "Зевает";
                case SHIFT -> "Усаживается поудобнее";
                case SHAKE -> "Встряхивает ушами";
                case NAP -> "Дремлет";
            };
        }
        if(Sequence.REST && frame>=4238) {
            int sample=frame-4238;
            index=sample/120;
            s.breed=Breed.values()[index];
            s.texture=BreedTextures.of(s.breed);
            s.rest=Rest.Action.GREET;
            s.ageInTicks=(sample%120)*2f/3;
            s.restTime=s.ageInTicks-3;
            s.bodyRot=146;
            caption="Радуется";
        }
        if(Sequence.AUDIT) {
            index=frame%10;
            int scene=frame/10%Audit.scenes.length;
            s.breed=Breed.values()[index];
            s.texture=BreedTextures.of(s.breed);
            int angle=frame/240;
            s.bodyRot=angle==0?97:angle==1?165:angle==2?35:128;
            s.isBaby=angle==3;
            Audit.pose(s,scene,scene==13?.93f:scene==18?.33f:scene==4?.31f:scene==17?1:.47f);
            caption=Audit.scenes[scene];
        }
        var font=Minecraft.getInstance().font;
        g.fill(0,0,w,h,0xff192b32);
        g.fill(0,h*3/4,w,h,0xff233a40);
        g.fill(20,20,23,30,0xfff6ba65);
        g.text(font,"MixDogsPlus   /   26.4.1",30,21,0xfff7f1dd,false);
        g.text(font,Sequence.REST?(frame>=4238?"Neck / 30":"Idle / 60"):String.format("%02d  /  10",index+1),w-72,21,0xffaad0cb,false);
        g.centeredText(font,s.breed.label,w/2,h-35,0xfff7f1dd);
        g.centeredText(font,caption,w/2,h-20,0xfff6ba65);
        float lift=s.airborne?.27f*(float)Math.sin((k-24)*Math.PI/48):0;
        int radius=s.isBaby?48:88;
        if(!s.isInWater) for(int row=-6;row<=6;row++) {
            int dx=(int)(radius*Math.sqrt(1-row*row/42f));
            g.fill(w/2-dx,h*3/4+row,w/2+dx,h*3/4+row+1,0xff16292e);
        }
        if(Sequence.GAITS) {
            float distance=0;
            for(int j=0;j<=k;j++)
                distance+=.18f*Gait.clamp((j-41)/11f,0f,1f)+.50f*Gait.clamp((j-99)/14f,0f,1f);
            int offset=(int)(distance*h*.46f/6)%72;
            for(int x=-offset;x<w;x+=72) g.fill(x,h*3/4+13,x+19,h*3/4+15,0xff547174);
        }
        g.entity(s,h*.46f,new Vector3f(0,.55f-lift,0),new Quaternionf().rotationZ((float)Math.PI).rotateX(-.13f),null,0,0,w,h);
        // The GUI entity pass omits world text submissions.
        if(s.rest==Rest.Action.NAP) {
            float px=h*.46f*(s.isBaby?.55f:1);
            float x=w*.5f+px*(s.breed.length*.5f+4.6f)/16*(float)Math.sin(Math.toRadians(s.bodyRot));
            for(int i=0;i<3;i++) {
                float age=SleepLetters.age(s.restTime,i);
                int color=SleepLetters.color(s,age);
                if(color==0) continue;
                g.pose().pushMatrix();
                g.pose().translate(x+px*SleepLetters.x(age),h*.75f-px*((s.isBaby?1.02f:.81f)+SleepLetters.y(age)));
                g.pose().rotate(SleepLetters.tilt(age));
                g.pose().scale(px*SleepLetters.scale(age));
                g.text(font,SleepLetters.Z,-6,-3,color,false);
                g.pose().popMatrix();
            }
        }
    }
}
