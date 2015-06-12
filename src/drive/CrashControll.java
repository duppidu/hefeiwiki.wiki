/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import rec.robotino.api2.*;

/**
 *
 * @author Bryan
 */
public class CrashControll 



{
    Bumper b;
    DistanceSensor sensor1;
    DistanceSensor sensor2;
    DistanceSensor sensor3;
    DistanceSensor sensor4;
    DistanceSensor sensor5;
    DistanceSensor sensor6;
    DistanceSensor sensor7;
    DistanceSensor sensor8;
   // DistanceSensorArray a;
    
    
    
    double infraredSafetyDistance = 0;
    boolean stop = false, stopFromBumper = false, stopFromSensors = false;
    
    
    Properties prop;
    FileInputStream fis;
    
    public CrashControll()
    {
        b = new Bumper();
        sensor1 = new DistanceSensor();
        sensor2 = new DistanceSensor();
        sensor3 = new DistanceSensor();
        sensor4 = new DistanceSensor();
        sensor5 = new DistanceSensor();
        sensor6 = new DistanceSensor();
        sensor7 = new DistanceSensor();
        sensor8 = new DistanceSensor();
       // a = new DistanceSensorArray();
        
        prop = new Properties();
        try {

            fis = new FileInputStream("./config/drive.xml");

            prop.loadFromXML(fis);

        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(CrashControll.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        infraredSafetyDistance = Double.valueOf(prop.getProperty("infraredSafetyDistance"));
        
    }
   
    
    
    public  synchronized boolean  crash()
    {
        bumperControl();
        infraredSensoring();
        if (stopFromBumper == true || stopFromSensors == true)
        {
            stop = true;
        }
        else{
            stop = false;
        }
        return stop;
    }

   
     public void bumperControl() {

        //System.out.println(b.value());
         if (b.value())
         {
         
         stopFromBumper = true;

         }else
         {
             stopFromBumper = false;
         }
         
    }
    
     public void infraredSensoring() {
        // int gugus;
       //   float distance = 0f;
       // int numInfraredSensor = 1;
         
        // if ( infrared.distances(numInfraredSensor))
       // while (numInfraredSensor <= 8) {
            stopFromSensors = false;
         sensor1.setSensorNumber(1);
      
            if (sensor1.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
            
             sensor2.setSensorNumber(2);
      
            if (sensor2.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
            
             sensor3.setSensorNumber(3);
      
            if (sensor3.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
            
             sensor4.setSensorNumber(4);
      
            if (sensor4.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
            
             sensor5.setSensorNumber(5);
      
            if (sensor5.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
           
             sensor6.setSensorNumber(6);
      
            if (sensor6.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
           
             sensor7.setSensorNumber(7);
      
            if (sensor7.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
            
             sensor8.setSensorNumber(8);
      
            if (sensor8.distance() < (float)infraredSafetyDistance) {

             stopFromSensors = true;

            }
           
          //  System.out.println(d.distance());
         //   numInfraredSensor++;
   //     }
           
            
            
            
    }
     
}
