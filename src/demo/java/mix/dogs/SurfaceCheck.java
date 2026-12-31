package mix.dogs;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.HashSet;

// Check transformed faces, including moving parts. Shared edges have no area.
public final class SurfaceCheck {
    private static final float EPS=.00001f;
    private record Face(String key, Vector3f center, Vector3f u, Vector3f v, Vector3f normal) {
        float radius(Vector3f axis) {
            return Math.abs(u.dot(axis))+Math.abs(v.dot(axis));
        }
        boolean overlaps(Face b) {
            if (normal.dot(b.normal)<.999999f) return false;
            Vector3f d=new Vector3f(center).sub(b.center);
            if(Math.abs(d.dot(normal))+b.radius(normal)>EPS) return false;
            for(Vector3f axis:new Vector3f[]{u,v,b.u,b.v})
                if(Math.abs(axis.dot(d))>=radius(axis)+b.radius(axis)-EPS*axis.length()) return false;
            return true;
        }
    }

    // In model space Y points down and +Z points towards the tail.
    // The low part of each paw cycle must travel towards the tail.
    private static void checkPaws(Breed breed,float speed,boolean swim) {
        DogState s=new DogState();
        s.breed=breed;
        s.isInWater=swim;
        s.walkAnimationSpeed=speed;
        var model=DogModel.forBreed(s.breed);
        for(String limb:new String[]{"right_front_leg","left_front_leg","right_hind_leg","left_hind_leg"}) {
            var upper=model.dogRoot().getChild(limb);
            var shin=upper.getChild("shin");
            var paw=shin.getChild("paw");
            int contacts=0;
            float area=0, lastY=0, lastZ=0;
            for(int i=0;i<=96;i++) {
                float phase=(float)(i*Math.PI/48);
                s.ageInTicks=phase/.58f;
                s.cycle=i/96f;
                model.setupAnim(s);
                var stack=new PoseStack();
                upper.translateAndRotate(stack);
                shin.translateAndRotate(stack);
                paw.translateAndRotate(stack);
                var point=stack.last().pose().getTranslation(new Vector3f());
                if(!swim && i<96) {
                    float clearance=23-point.y*16;
                    if(clearance<-.001f) throw new AssertionError("Below ground: "+breed+" "+limb);
                    if(clearance<.001f) contacts++;
                }
                if(i>0) area+=(point.y+lastY)*(point.z-lastZ);
                lastY=point.y;
                lastZ=point.z;
            }
            if(!swim && Math.abs(contacts-96*Gait.stance(Gait.trot(speed)))>2)
                throw new AssertionError("Unexpected stance: "+breed+" "+limb+" "+contacts);
            if(!(area>0)) throw new AssertionError("Reversed paw cycle: "+limb+" swim="+swim);
        }
    }

    private static void checkRest() {
        var seen=new HashSet<Rest.Action>();
        for(int id=0;id<64;id++) {
            var clock=new Rest();
            var state=new DogPose();
            Rest.Action last=null;
            int starts=0;
            for(int tick=1;tick<=4200;tick++) {
                clock.tick(true,id,Breed.values()[id%10]);
                clock.sample(state,.5f);
                if(tick<180 && state.rest!=null) throw new AssertionError("Early rest");
                if(state.rest!=null && state.restTime==0) {
                    if(state.rest==last) throw new AssertionError("Repeated action");
                    last=state.rest;
                    seen.add(last);
                    starts++;
                }
            }
            if(starts<4) throw new AssertionError("Stopped scheduling");
            for(int i=0;i<12;i++) clock.tick(false,id,null);
            clock.sample(state,1);
            if(state.rest!=null || state.restWeight!=0) throw new AssertionError("Interrupted rest");
        }
        if(seen.size()!=Rest.Action.values().length) throw new AssertionError("Missing action");
        System.out.println("Rest clocks verified for 64 identities");
    }

    public static void run() {
        checkRest();
        for(Breed b:Breed.values()) {
            checkPaws(b,.24f,false);
            checkPaws(b,.74f,false);
            checkPaws(b,0,true);
        }
        System.out.println("120 paw trajectories verified");
        var issues=new HashSet<String>();
        for(Breed breed:Breed.values()) {
            var model=DogModel.forBreed(breed);
            for(int k=0;k<240;k++) {
                var s=new DogState();
                s.breed=breed;
                s.collarColor=net.minecraft.world.item.DyeColor.RED;
                s.ageInTicks=k*6;
                s.sit=k<3?k*.5f:0;
                s.interest=k==2?1:0;
                s.isBaby=k==3;
                s.airborne=k==4;
                s.isInWater=k==5;
                s.walkAnimationSpeed=k<7?0:k<36?.8f:.34f;
                s.walkAnimationPos=k*.31f;
                if(k>=192) {
                    s.walkAnimationSpeed=s.walkAnimationPos=0;
                    Audit.pose(s,(k-192)%24,k<216?.31f:.78f);
                } else if(k>=64) {
                    s.walkAnimationSpeed=0;
                    s.sit=s.restWeight=1;
                    s.rest=Rest.Action.values()[(k-64)/16];
                    s.restTime=(k%16)*s.rest.duration/16f;
                    s.restSide=(k%2)*2-1;
                }
                model.setupAnim(s);
                var faces=new ArrayList<Face>();
                var armor=DogArmor.forBreed(breed);
                if(!s.isBaby) armor.setupAnim(s);
                for(int layer=0;layer<(s.isBaby?1:2);layer++) {
                    boolean gear=layer==1;
                    (gear?armor.dogRoot():model.dogRoot()).visit(new PoseStack(),(pose,path,index,cube)->{
                        if(gear && breed.legs<5 && path.endsWith("/shin")) return;
                        if(path.endsWith("tongue") && !model.dogRoot().getChild("head").getChild("tongue").visible) return;
                        for(var polygon:cube.polygons) {
                            var points=polygon.vertices();
                            var p=new Vector3f[4];
                            for(int i=0;i<4;i++){
                                var v=points[i];
                                p[i]=pose.pose().transformPosition(new Vector3f(v.worldX(),v.worldY(),v.worldZ()));
                            }
                            var u=new Vector3f(p[1]).sub(p[0]).mul(.5f);
                            var v=new Vector3f(p[3]).sub(p[0]).mul(.5f);
                            var f=new Face((gear?"armor":"")+path+"#"+index,p[0].add(p[2]).mul(.5f),u,v,new Vector3f(u).cross(v).normalize());
                            for(var other:faces) if(f.overlaps(other))
                                issues.add(breed+" "+other.key+" "+f.key);
                            faces.add(f);
                        }
                    });
                }
            }
        }
        System.out.println("Surface check: 2400 poses, overlapping face pairs by breed: "+issues);
        if(!issues.isEmpty()) throw new AssertionError("Overlapping faces");
    }
}
