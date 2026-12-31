package mix.dogs;

public final class Sequence {
    public static final boolean AUDIT=Boolean.getBoolean("dogs.audit");
    public static final boolean REST=Boolean.getBoolean("dogs.rest");
    public static final boolean GAITS=Boolean.getBoolean("dogs.gaits");
    public static final int[] DOGS={0,1,2,3,4,5,6,7,8,9,3,9};
    public static final int[] MOVES={0,0,5,6,2,3,7,6,5,7,1,4};
    public static int count=-100, ready=-1;
    public static int next() {
        if(count==-100) {
            SurfaceCheck.run();
            if(AUDIT) Audit.run();
        }
        ready=count++;
        return Math.max(0,Math.min(REST?5437:GAITS?1799:969,ready));
    }
}
