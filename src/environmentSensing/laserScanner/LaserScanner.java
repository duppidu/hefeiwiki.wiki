/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package environmentSensing.laserScanner;

import environmentSensing.laserScanner.tim55x.TiM55x;
import environmentSensing.laserScanner.tim55x.communication.CommunicationNotRunningException;
import java.io.IOException;
import java.util.Arrays;

/**
 *
 * @author thomas.duppenthaler
 */
public class LaserScanner implements ILaserscannerListener, ILaserscannerOperator
{

    private ILaserscanner tim;
    private int cnt;
    private ILaserscannerMeasurementData data;
    private int[] distances;
    public LaserScanner()
    {
        cnt = 0;

        try
        {
            tim = new TiM55x(this, this, "192.168.137.2", 2112);
            System.out.println("Laser found and connected");
          //tim.runSingleMeas();
            tim.startContinuousMeas();

        } catch (CommunicationNotRunningException ex)
        {
            System.out.println("Lasercommunication not running");
        } catch (LaserscannerStateException ex)
        {
            System.out.println("Laser in invalid state");
        } catch (IOException ex)
        {
            System.out.println("Can not reach laser. Exception: " + ex.getMessage());
        }
    }

    @Override
    public void newMeasurementData(ILaserscannerMeasurementData data)
    {
        this.data = data;
        
      
         distances=  data.getAllDistanceValues();
       
          for (int i : distances)
        {
            System.out.print(i + " ");
        }
        //System.out.println(data.getRSSIValue(135));
    }
  
  /*  public void getDistanceArray()
    {
        
        distances = data.getAllDistanceValues();
         for (int i : distances)
        {
            System.out.print(i + " ");
        }
        System.out.println("");
    }*/

    @Override
    public void newStateActice(State state)
    {
        System.out.println("New laser state active: " + state);
    }

    @Override
    public void errorOccured()
    {
        System.out.println("Laser ERROR");
    }
    
    public int[] getDistances()
    {
        return distances;
    }

    /*public static void main(String[] args)
    {
        LaserScanner LSc = new LaserScanner();
        

    }*/

}
