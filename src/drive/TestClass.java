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

    public TestClass()
    {
       com = new RobotCom();
        com.setAddress("192.168.0.201");
        com.connectToServer();
        pc = new PositionController();
        pc.setPos(new Coord(0, 0, 0));

        drive = new Drive(); 
        
        ScheduledExecutorService exSrv=Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }
    
    

    public static void main(String[] args)
    {
        TestClass tc = new TestClass();
        drive.setTarget(new Coord(1,5,0));
    }

    @Override
    public void run()
    {
        /*
        if (cycle <=20)
        {
            drive.backwards();
            cycle++;
        }
                */
        
        drive.align();
    }
}
