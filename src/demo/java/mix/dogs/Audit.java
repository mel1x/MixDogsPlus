package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.TreeMap;
import org.joml.Vector3f;

public final class Audit {
    public static final String[] scenes={"Listen","Yawn","Shift","Shake","Nap","Scent","Watch","Greet",
        "Walk","Trot","Swim","Jump","Sit","Beg","Eat","Tame","Angry","Look","Wet","Idle","Wake","Run","Swim transition","Meal seated"};
    public static void pose(DogState s,int scene,float q) {
        s.ageInTicks=q*92;
        s.yRot=0;
        s.cycle=q*2;
        float ease=Gait.smooth(q);
        if(scene<8) {
            s.rest=Rest.Action.values()[scene];
            s.sit=s.restWeight=1;
            s.restSide=1;
            s.restTime=q*s.rest.duration;
            return;
        }
        switch(scene) {
            case 8 -> s.walkAnimationSpeed=.23f;
            case 9 -> s.walkAnimationSpeed=.81f;
            case 10 -> s.isInWater=true;
            case 11 -> {s.air=(float)Math.sin(Math.PI*q);s.walkAnimationSpeed=.63f;}
            case 12 -> s.sit=ease;
            case 13 -> {s.sit=1;s.interest=ease;}
            case 14,23 -> {s.bite=q*DogActions.MEAL;s.sit=scene==23?1:0;s.xRot=20;}
            case 15 -> {s.bond=q*DogActions.BOND;s.sit=ease;}
            case 16 -> {s.anger=ease;s.walkAnimationSpeed=.6f;}
            case 17 -> {s.xRot=90*q-35;s.yRot=110*q-55;}
            case 18 -> s.shakeAnim=q*2;
            case 19 -> s.ageInTicks=q*Gait.of(s.breed).sniffPeriod();
            case 20 -> {s.rest=Rest.Action.NAP;s.restSide=-1;s.restTime=103;s.restWeight=1-ease;s.sit=1;s.interest=ease;}
            case 21 -> s.walkAnimationSpeed=q;
            case 22 -> {s.water=ease;s.walkAnimationSpeed=.48f;}
        }
    }

    private static void checkGreeting(Breed breed,boolean puppy) {
        var s=new DogState();
        s.breed=breed;
        s.isBaby=puppy;
        s.collarColor=net.minecraft.world.item.DyeColor.RED;
        var model=DogModel.forBreed(breed);
        var neck=model.dogRoot().getChild("neck");
        var band=neck.getChild("band");
        var previous=new Vector3f();
        var min=new Vector3f(Float.MAX_VALUE);
        var max=new Vector3f(-Float.MAX_VALUE);
        float maxStep=0, roll=0;
        int frames=3*Rest.Action.GREET.duration;
        for(int i=0;i<=frames;i++) {
            pose(s,7,(float)i/frames);
            s.ageInTicks=s.restTime;
            model.setupAnim(s);
            var stack=new PoseStack();
            model.dogRoot().translateAndRotate(stack);
            neck.translateAndRotate(stack);
            band.translateAndRotate(stack);
            var center=stack.last().pose().getTranslation(new Vector3f()).mul(16);
            if(i>0) maxStep=Math.max(maxStep,center.distance(previous));
            previous.set(center);
            min.min(center);
            max.max(center);
            roll=Math.max(roll,Math.abs(neck.zRot));
        }
        if(!(max.x-min.x>.12f && max.y-min.y>.08f && roll>.025f && maxStep<.25f))
            throw new AssertionError("Collar motion "+breed+" "+min+" "+max+" "+roll+" "+maxStep);
        if(!puppy) System.out.printf(java.util.Locale.ROOT,"NECK %s collar range %.3f %.3f roll %.3f step %.3f%n",
            breed,max.x-min.x,max.y-min.y,roll,maxStep);
    }

    public static void run() {
        for(var breed:Breed.values()) {
            checkGreeting(breed,false);
            checkGreeting(breed,true);
        }
        var worst=new TreeMap<String,Float>();
        var where=new TreeMap<String,String>();
        var contacts=new TreeMap<String,String>();
        var point=new Vector3f();
        for(Breed breed:Breed.values()) for(int n=0;n<scenes.length;n++) for(int i=0;i<66;i++) {
            var s=new DogState();
            s.isBaby=i>=33;
            s.breed=breed;
            s.collarColor=net.minecraft.world.item.DyeColor.RED;
            pose(s,n,(i%33)/32f);
            var model=DogModel.forBreed(breed);
            model.setupAnim(s);
            String label=scenes[n], id=breed+" "+i;
            var boxes=new java.util.ArrayList<Contact>();
            var joints=new java.util.ArrayList<Contact>();
            var armor=DogArmor.forBreed(breed);
            if(!s.isBaby) armor.setupAnim(s);
            for(int layer=0;layer<(s.isBaby?1:2);layer++) {
                boolean gear=layer==1;
                (gear?armor.dogRoot():model.dogRoot()).visit(new PoseStack(),(pose,path,index,cube)->{
                    if(gear && breed.legs<5 && path.endsWith("/shin")) return;
                    if(path.endsWith("tongue") && !model.dogRoot().getChild("head").getChild("tongue").visible) return;
                    if(!gear && (path.equals("/neck") || path.equals("/body") ||
                            path.equals("/body/chest") || path.equals("/head") && index<2))
                        joints.add(Contact.box(path,pose.pose(),cube));
                    if(!gear && (path.endsWith("/paw") || path.equals("/head") || path.equals("/head/jaw"))) {
                        var part=Contact.box(path,pose.pose(),cube);
                        for(var other:boxes) {
                            if(!path.endsWith("/paw") && !other.path().endsWith("/paw")) continue;
                            if(part.intersects(other))
                                contacts.putIfAbsent(label+" "+path+" "+other.path(),id+" box="+index);
                        }
                        boxes.add(part);
                    }
                    for(var face:cube.polygons) for(var v:face.vertices()) {
                        pose.pose().transformPosition(point.set(v.worldX(),v.worldY(),v.worldZ()));
                        if(!point.isFinite()) throw new AssertionError(label+" "+path);
                        float depth=point.y*16-24;
                        if(depth<.055f) continue;
                        String key=label+(gear?" armor ":" ")+path.replace("right_","").replace("left_","");
                        if(depth>worst.getOrDefault(key,0f)){
                            worst.put(key,depth);
                            where.put(key,id+" box="+index);
                        }
                    }
                });
            }
            var neck=joints.stream().filter(c->c.path().equals("/neck")).findFirst().orElseThrow();
            boolean touchesHead=false,touchesBody=false;
            for(var part:joints) if(neck.intersects(part)) {
                if(part.path().equals("/head")) touchesHead=true;
                else touchesBody=true;
            }
            if(!touchesHead || !touchesBody)
                contacts.putIfAbsent(label+" neck gap "+(touchesHead?"body":"head")+" "+breed,id);
        }
        contacts.forEach((key,value)->System.out.println("CONTACT "+key+" "+value));
        worst.forEach((key,value)->System.out.printf(java.util.Locale.ROOT,"FLOOR %s %.2f %s%n",key,value,where.get(key)));
        if(!contacts.isEmpty() || !worst.isEmpty()) throw new AssertionError("Dog contact regression");
        System.out.println("Checked 15840 poses for neck attachment, ground and paw clearance");
    }
}
