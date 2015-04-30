/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;



/**
 *
 * @author Ken Kaufmann
 */
public class WayController implements Runnable
{

    
    Drive drive;
    Coord cd;
    private int[] laserValues = new int[270];
    private boolean robotInPosition;
    private boolean robotInWorkPosition;

    public boolean isRobotInWorkPosition() {
        return robotInWorkPosition;
    }
    

    public void wayController()
    {
        drive= new Drive();
        cd = new Coord();
        ScheduledExecutorService exSrv=Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
    }

    
    @Override
    public void run() {
        
        
        
    }
    
}
