/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.RobotCom;
import environmentSensing.laserScanner.LaserScanner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import main.Main;

/**
 *
 * @author Bryan
 */
public class TestClass implements Runnable
{

    static RobotCom com;
    static PositionController pc;
    static Coord c;
    static Drive drive;
    LaserScanner ls;
    int cycle = 0;
    

    public TestClass() throws InterruptedException
    {
        com = new RobotCom();
        com.setAddress(Main.cfg.robotIp);
        com.connectToServer();
        //pc = new PositionController();
        //pc.setPos(new Coord(0, 0, 90));
        c = new Coord();

        drive = new Drive();
        drive.test();
        //ls =new LaserScanner();

        Thread.sleep(1000);
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }
    private Coord next()
    {
       switch (cycle)
       {
           case 0:
               c.setPos(1, 1, 0);
               cycle++;
               break;
           case 1:
               c.setPos(0, 0, 0);
               cycle++;
               break;
           case 2:
               c.setPos(1, 0, 0);
               cycle=0;
               break;
           default:
               cycle=0;
               break;
       }
       return c;
    }

    public static void main(String[] args) throws InterruptedException
    {
        TestClass tc = new TestClass();
        //drive.setTarget(new Coord(1, 0, 0));
        //Thread.sleep(1000);
        //drive.explore();
        
        Thread.sleep(100);
        //d.laserAlign(ls.getDistances());
        //ls.getDistances();
    }

    @Override
    public void run()
    {
        /*drive.goToTarget();

        if (drive.goToTarget())
        {
            drive.setTarget(next());
        }*/
       // drive.initPos(ls.getDistances());
        drive.explore();
        //System.out.println(drive.target);

    }
}
