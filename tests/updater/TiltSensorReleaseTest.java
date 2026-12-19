public class TiltSensorReleaseTest {
    static class SensorEventListener {}
    static class SensorManager {int unregistered;void unregisterListener(SensorEventListener listener){unregistered++;}}
    static class AnimLog {static void report(String operation,Throwable error){throw new AssertionError(operation,error);}}
    SensorEventListener tiltListener=new SensorEventListener();
    SensorManager tiltSensorManager=new SensorManager();
    boolean tiltRegistered=true;float tiltX=1,tiltY=0;
    // PRODUCTION_RELEASE
    public static void main(String[] args){
        TiltSensorReleaseTest sensor=new TiltSensorReleaseTest();SensorManager manager=sensor.tiltSensorManager;
        sensor.release();sensor.release();
        if(manager.unregistered!=1||sensor.tiltRegistered||sensor.tiltListener!=null||sensor.tiltSensorManager!=null||sensor.tiltX!=0||sensor.tiltY!=1)throw new AssertionError("Released sensor retained its registration state");
        System.out.println("Tilt sensor release: all checks passed");
    }
}
