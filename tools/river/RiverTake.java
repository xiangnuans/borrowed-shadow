import com.xiangnuan.shadowtheatre.*;
import kotlin.Unit;
import java.util.*;

/** Sample the APK's compiled Kotlin simulation at 90 Hz for a desktop close-up. */
public class RiverTake {
    static CanalRun r;
    static int frame = -1;
    static void aim(float x,float y,float z) {
        r.begin(); r.drag(x-r.getX(), y-r.getY(), z-r.getZ());
    }
    static void waitSteps(int n){for(int i=0;i<n;i++)r.tick(1/90f);}
    static void summon(){
        aim(-.065f,0,0);waitSteps(175);r.begin();r.drag(.16f,-.11f,0);
        aim(.232f,-.118f,0);waitSteps(360);
        for(Mooring p:CanalRun.Companion.getPools()){
            aim(p.getX()>.2f?.194f:p.getX(),r.getY(),p.getZ());waitSteps(205);
        }
        waitSteps(100);aim(0,.25f,0);waitSteps(570);
        if(r.getAct()!=Act.LURE)throw new AssertionError();
    }
    static float ease(float v){v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);}
    static String row(float... values){return Arrays.toString(values);}
    public static void main(String[] args){
        var events=new ArrayList<String>();
        var poses=new ArrayList<String>();
        r=new CanalRun(c->{
            if(frame>=0)events.add("["+frame/90.0+",\""+c+"\"]");
            return Unit.INSTANCE;
        });
        summon();
        var contacts=new WaterContact[7];
        var strokes=new CarpStroke[7];
        for(int i=0;i<7;i++){
            contacts[i]=new WaterContact();
            strokes[i]=new CarpStroke(i);
        }
        for(frame=0;frame<1080;frame++){
            float s=frame/90f;
            if(r.getAct()==Act.LURE){
                float a=ease((s-.2f)/.6f), b=ease((s-2.05f)/.57f);
                aim(.12f-.16f*a,.012f-.158f*a+.275f*b,.075f);
            }
            if(r.getAct()==Act.DONE && s>7 && s<10.3f){
                float k=(s-7)*1.98f;
                aim((float)(-.04+.24*Math.sin(k)),(float)(-.021+.115*Math.sin(k*2)),.075f);
            }
            if(frame==927)r.release();
            waitSteps(1);
            if(frame%3!=0)continue;
            var fish=new ArrayList<String>();
            for(int i=0;i<7;i++){
                var f=CarpFlight.Companion.at(r,i);
                if(f==null){fish.add("null");continue;}
                var w=contacts[i];w.sample(r.getTime(),f);
                var m=strokes[i];m.sample(r.getTime(),r.getSwimPhase(),f);
                fish.add(row(f.getX(),f.getY(),f.getZ(),m.getYaw(),m.getPitch(),f.getSize(),
                    r.getTime()-w.getImpact(),w.getX(),w.getZ(),w.getEnergy(),
                    m.getRoll(),m.getHip(),m.getTail(),m.getLift(),m.getFan(),m.getSweep()));
            }
            var d=FlightPose.Companion.at(r.getFlightTime());
            float above=PondOptics.INSTANCE.retreat(r.getFlightTime());
            poses.add("["+row(r.getTime(),r.getX(),r.getY(),r.getZ(),r.getSwimPhase(),
                    r.getAct()==Act.LEAP?r.getLeapTime():-1,r.getLeapX(),r.getLeapZ(),r.getBite()?1:0)+","+
                row(d.getX()-r.getFacingPearl()*.18f-.122f*above,d.getY()+.157f*above+r.getGaze()*.055f,d.getZ()-.042f*above,
                d.getScale()*(1-.18f*above),d.getPhase(),-27-r.getFacingPearl()*72,r.getGaze()*68*.67f)+","+
                fish+","+row(r.getBoatX(),r.getBoatZ(),r.getFacing())+","+row(r.getLitAt())+"]");
        }
        if(r.getAct()!=Act.DONE)throw new AssertionError();
        System.out.println("{\"frames\":"+poses+",\"events\":"+events+"}");
    }
}
