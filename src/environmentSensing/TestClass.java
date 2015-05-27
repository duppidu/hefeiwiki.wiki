/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package environmentSensing;

import environmentSensing.laserScanner.ILaserscanner;
import environmentSensing.laserScanner.ILaserscannerListener;
import environmentSensing.laserScanner.ILaserscannerMeasurementData;
import environmentSensing.laserScanner.ILaserscannerOperator;
import environmentSensing.laserScanner.LaserscannerStateException;
import environmentSensing.laserScanner.tim55x.TiM55x;
import environmentSensing.laserScanner.tim55x.communication.CommunicationNotRunningException;
import environmentSensing.scandatahandling.coordinates.CoordinatesCalculater;
import environmentSensing.scandatahandling.coordinates.CoordinatesScandata;
import environmentSensing.scandatahandling.lineExtraction.LineExtracter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Michael Johner
 */
public class TestClass implements ILaserscannerListener, ILaserscannerOperator
{
    private ILaserscanner tim;
    private int cnt;
    
    public TestClass()
    {
        cnt = 0;
        
        try
        {
            tim = new TiM55x(this, this, "192.168.137.2", 2112);
            System.out.println("Laser found and connected");
            
            //tim.startContinuousMeas();
            tim.runSingleMeas();
        } 
        catch (CommunicationNotRunningException ex)
        {
            System.out.println("Lasercommunication not running");
        } 
        catch (LaserscannerStateException ex)
        {
            System.out.println("Laser in invalid state");
        } 
        catch (IOException ex)
        {
            System.out.println("Can not reach laser. Exception: " + ex.getMessage());
        }
    }

    @Override
    public void newMeasurementData(ILaserscannerMeasurementData data)
    {
        cnt++;
        
        System.out.println("Measurement data arrived!");
        System.out.println("Scanfrequency: " + data.getScanFrequency());
        System.out.println("Scan startangle: " + data.getScanStartAngle());
        System.out.println("Scan nr distance datas: " + data.getNrDistanceDatas());
        System.out.println("Distance datas scale factor: " + data.getScalingFactorDistanceDatas());
        System.out.println("Scan nr rssi datas: " + data.getNrRSSIValues());
        
        for(int cnt = 0; cnt < data.getNrDistanceDatas() && cnt < data.getNrRSSIValues(); cnt++)
        {
            System.out.println(cnt + ". Distance:  " + data.getDistanceValue(cnt) + "      RSSI:  " + data.getRSSIValue(cnt));
            List<CoordinatesScandata> datas = new ArrayList<>();
        //datas.add(new CoordinatesScandata(new CoordinatesCalculater(data.)));
        new LineExtracter(10).extractLines(datas);
        }
        
        if(cnt > 50)
        {
            this.tim.stopLaser();
        }
    }

    @Override
    public void errorOccured()
    {
        System.out.println("Laser ERROR");
    }
    
    public static void main(String[] args)
    {
        TestClass testClass = new TestClass();
    }

    @Override
    public void newStateActice(ILaserscannerOperator.State state)
    {
        System.out.println("New laser state active: " + state);
    }
}
    

