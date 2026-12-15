import com.xiangnuan.shadowtheatre.*;
import java.util.*;
import kotlin.Unit;

/** Rehearse two hand paths against the game's Kotlin state machine (90 Hz).
 * Emit the actual poses, events and stage coordinates at 30 Hz. */
public class Take {
    static int step;
    static List<String> sound=new ArrayList<>();
    static boolean feint;
    static CanalRun r;
    static float finite(float v){return Float.isFinite(v)?v:1000f;}
    static void hand(double t, double[][] path){
        for(int i=1;i<path.length;i++){
            var a=path[i-1]; var b=path[i];
            if(t<a[0] || t>b[0])continue;
            double u=(t-a[0])/(b[0]-a[0]); u=u*u*(3-2*u);
            r.begin();
            r.drag((float)(a[1]+(b[1]-a[1])*u)-r.getX(),(float)(a[2]+(b[2]-a[2])*u)-r.getY(),
                (float)(a[3]+(b[3]-a[3])*u)-r.getZ());return;
        }
    }
    static String pose(){
        var b=r.getBeat();
        var stance=OpeningStance.Companion.at(r);
        List<String> wings=new ArrayList<>();
        for(int i=0;i<11;i++){
            var p=WingPose.Companion.at(r,i);
            wings.add(p==null?"null":Arrays.toString(new float[]{p.getX(),p.getY(),p.getZ(),p.getRoll(),p.getScale()}));
        }
        TeaTide v=new TeaTide(r.getAct()==Act.CROSS?r.getAge():r.getAct()==Act.BOAT?4f:0f);
        String tide=Arrays.toString(new float[]{v.getMoon(),v.getSpill(),v.getFlood(),v.getReveal(),v.getSink(),v.getSprout(),
            v.getSail(),v.getLilies(),v.getX(),v.getY(),v.getZ(),v.getHeading(),v.getSize(),v.getPearlScale(),v.getWashY()});
        return "[\""+r.getAct()+"\",\""+r.getHint()+"\","+Arrays.toString(new float[]{
            r.getTime(),r.getAge(),r.getX(),r.getY(),r.getZ(),r.getTension(),b.pose(r),b.getPitch(),b.getYaw(),
            finite(b.getBloom()),finite(b.getSinceMiss()),b.getFromX(),b.getFromY(),b.getFollowX(),b.getFollowY(),b.getFollowZ(),
            stance.getX(),stance.getY(),stance.getZ(),stance.getPitch(),stance.getYaw(),stance.getScale(),
            stance.getContact(),stance.getShadeX(),stance.getShadeZ(),OpeningStance.Companion.getToeX(),OpeningStance.Companion.getToeZ()
        })+","+wings+","+tide+"]";
    }
    public static void main(String[] args){
        feint=args[0].equals("dodge");
        r=new CanalRun(c->{sound.add("["+step/90.0+",\""+c+"\"]");return Unit.INSTANCE;});
        double[][] tease={{0,.10,0,0},{.35,.10,0,0},{.99,.195,.145,.029},{1.56,.138,.082,.035},
            {2.20,-.064,.033,.005}};
        double[][] dodge={{2.2,-.064,.033,.005},{2.91,-.064,.033,.005},{3.184,.147,.154,.05},
            {4.8,.147,.154,.05},{5.58,.043,.127,.062},{6.35,.25,.169,.047},{6.9,.272,.052,.03},
            {7.56,.232,-.118,.001}};
        double[][] serve={{5.18,-.05,0,0},{5.97,.079,.14,.024},{6.71,.207,.047,.011},{7.35,.232,-.118,0}};
        List<String> frames=new ArrayList<>();
        String old="";
        for(step=0;step<90*12;step++){
            double t=step/90.;
            if(t<=2.2)hand(t,tease);
            else if(feint)hand(t,dodge);
            else if(r.getAct()==Act.STOLEN && t>4.04){
                r.begin();r.drag(.00166f,-.00115f,.00018f);
            }else if(r.getAct()==Act.TEA)hand(t,serve);
            r.tick(1f/90);
            if(!old.equals(r.getAct().toString())){
                old=r.getAct().toString();
                System.err.printf("%.2f %s%n",t,old);
            }
            if(step%3==0)frames.add(pose());
        }
        if(r.getAct()!=Act.BOAT || (feint&&r.getMisses()!=1))throw new IllegalStateException("Missed the route");
        System.out.print("{\"frames\":"+frames+",\"events\":"+sound+"}");
    }
}
