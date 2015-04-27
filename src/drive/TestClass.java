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
import java.util.logging.Level;
import java.util.logging.Logger;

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
    int cycle = 0;

    public TestClass() throws InterruptedException
    {
        com = new RobotCom();
        com.setAddress("192.168.0.201");
        com.connectToServer();
        pc = new PositionController();
        pc.setPos(new Coord(-2, 0, 90));

        drive = new Drive();

        Thread.sleep(10000);
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }

    public static void main(String[] args) throws InterruptedException
    {
        TestClass tc = new TestClass();
        drive.setTarget(new Coord(2, 1.5, 0));
    }

    @Override
    public void run()
    {
        drive.goToTarget();
        if (drive.goToTarget())
        {
            cycle++;
            try
            {
                Thread.sleep(1000);
            } catch (InterruptedException ex)
            {
                Logger.getLogger(TestClass.class.getName()).log(Level.SEVERE, null, ex);
            }
            if( (cycle % 2) == 0)
            {
                drive.setTarget(new Coord(-1.5,1,0));
            }
            else
            {
                drive.setTarget(new Coord(0,0,0));
            }        
        }

    }
}
