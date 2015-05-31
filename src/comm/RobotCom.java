package comm;

import java.util.Timer;
import java.util.concurrent.*;
import rec.robotino.api2.Com;

/**
 * Die Class SolidCom wird verwendet um eine Verbindung mit dem Robotino
 * herstellen zu können. Die in der API2 mitgelieferte Com.class wurde mit einem
 * Timer ergänzt der alle 20 Millisekunden die Funktion processEvents() aufruft.
 * Diese ermöglicht das Abrufen aller Dateien die von einer Events Methode
 * abhängig sind. z.B. Aktuelle Position des Robotinos in der
 * SolidOdometry.class die durch die Methode readingsEvent abgefragt wird.
 *
 * @author Bryan
 */
public class RobotCom extends Com implements Runnable
{

    Timer timer;

    public RobotCom()
    {
        //timer = new Timer();
        //timer.scheduleAtFixedRate(new OnTimeOut(), 0, 20);
        ScheduledExecutorService exSrv=Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }
 
    @Override
    public void run()
    {
      processEvents();
        
    }

    @Override
    public void connectedEvent()
    {
        System.out.println("Connected");
    }

    @Override
    public void errorEvent(String errorStr)
    {
        System.err.println("Error: " + errorStr);
    }

    @Override
    public void connectionClosedEvent()
    {
        System.out.println("Disconnected");
    }
}