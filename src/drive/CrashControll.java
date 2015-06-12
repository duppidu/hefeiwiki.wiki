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
    
    
    int numInfraredSensor = 1;
    double infraredSafetyDistance = 0;
    
    Properties prop;
    FileInputStream fis;
    
    public CrashControll()
    {
        b = new Bumper();
        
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
        return b.value();
    }

   
     public void bumperControl() {

        //System.out.println(b.value());
     /*    if (b.value())
         {
         drive.stop();
         System.out.println(b.value());

         }
         else
         {
         System.out.println("Bumper not triggered");
         }*/
    }
    
     public void infraredSensoring() {

        // if ( infrared.distances(numInfraredSensor))
        while (numInfraredSensor <= 8) {
       //     infrared.setSensorNumber(numInfraredSensor);
          //  if (infrared.distance() < infraredSafetyDistance) {

             //   drive.stop();

          //  }
            numInfraredSensor++;
        }
    }
     
}
