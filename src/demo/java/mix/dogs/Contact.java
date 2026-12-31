package mix.dogs;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.model.geom.ModelPart;

// Separating axis test for rigid boxes on different paws and on the muzzle.
// These boxes have no deformation. Transform their half edges into model pixels.
record Contact(String path,Vector3f center,Vector3f[] axes) {
    static Contact box(String path,Matrix4f pose,ModelPart.Cube c) {
        Vector3f p=new Vector3f(c.minX+c.maxX,c.minY+c.maxY,c.minZ+c.maxZ).div(32);
        pose.transformPosition(p).mul(16);
        return new Contact(path,p,new Vector3f[]{
            pose.transformDirection(new Vector3f((c.maxX-c.minX)/2,0,0)),
            pose.transformDirection(new Vector3f(0,(c.maxY-c.minY)/2,0)),
            pose.transformDirection(new Vector3f(0,0,(c.maxZ-c.minZ)/2))});
    }

    private float radius(Vector3f axis) {
        return Math.abs(axes[0].dot(axis))+Math.abs(axes[1].dot(axis))+Math.abs(axes[2].dot(axis));
    }

    boolean intersects(Contact other) {
        if(path.equals(other.path) || center.distanceSquared(other.center)>144) return false;
        var delta=new Vector3f(center).sub(other.center);
        var axis=new Vector3f();
        for(int i=0;i<15;i++) {
            if(i<3) axis.set(axes[i]);
            else if(i<6) axis.set(other.axes[i-3]);
            else axes[(i-6)/3].cross(other.axes[i%3],axis);
            if(axis.lengthSquared()<1e-10f) continue;
            axis.normalize();
            if(Math.abs(delta.dot(axis))>=radius(axis)+other.radius(axis)-.025f) return false;
        }
        return true;
    }
}
