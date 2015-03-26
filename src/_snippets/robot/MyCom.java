package _snippets.robot;

import java.util.Timer;
import java.util.TimerTask;
import rec.robotino.api2.Com;

/**
 * The class MyCom derives from rec.robotino.api2.Com and implements some of the
 * virtual event handling methods. This is the standard approach for handling
 * these Events.
 */
class MyCom extends Com {

    Timer timer;

    public MyCom() {
        timer = new Timer();
        timer.scheduleAtFixedRate(new OnTimeOut(), 0, 20);
    }

    class OnTimeOut extends TimerTask {
        @Override
        public void run() {
            processEvents();
        }
    }

    @Override
    public void connectedEvent() {
        System.out.println("Connected");
    }

    @Override
    public void errorEvent(String errorStr) {
        System.err.println("Error: " + errorStr);
    }

    @Override
    public void connectionClosedEvent() {
        System.out.println("Disconnected");
    }
}