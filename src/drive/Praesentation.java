/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.RobotCom;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import main.Main;

/**
 *
 * @author Bryan
 */
public class Praesentation implements Runnable
{

    static RobotCom com;
    static PositionController pc;
    static Coord c;
    static Drive drive;
    int cycle = 0;
    

    public Praesentation() throws InterruptedException
    {
        com = new RobotCom();
        com.setAddress(Main.cfg.robotIp);//Auf Robotino 2 verbinden
        com.connectToServer();
        pc = new PositionController();
        pc.setPos(new Coord(0, 0, 90));//Aktuelle Position setzen
        c = new Coord();

        drive = new Drive();
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }
    private Coord next()
    {
       switch (cycle)
       {
           case 0:
               c.setPosition(1.5, 1, 0);//Zweiter Punkt geben
               cycle++;
               break;
           case 1:
               c.setPosition(0, 0, 0);//Dritter Punkt geben
               cycle++;
               break;
           case 2:
               System.out.println("Fertig");;
               break;
           default:
               cycle=0;
               break;
       }
       return c;
    }

    public static void main(String[] args) throws InterruptedException
    {
        Praesentation p = new Praesentation();
        drive.setTarget(new Coord(1.5,0,0));//Erster Punkt geben
    }

    @Override
    public void run()
    {
        drive.goToTarget();

        if (drive.goToTarget())
        {
            drive.setTarget(next());
        }

    }
}
