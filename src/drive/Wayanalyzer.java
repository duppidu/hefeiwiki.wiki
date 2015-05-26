/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;


/**
 *
 * @author Ken.Kaufmann
 */
public class Wayanalyzer implements MqttCallback {

    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    private int[] laserValues = new int[270];
    private int arrayposLeftside = 135;
    private int arrayposRightside = 44;
    private float maxSpeed, wide, middlelong, middle, middlesmall, small;
    Coord coord;
   double gugus;
    
    
    public Wayanalyzer(){
    
   MqttCom mqtt = new MqttCom("tcp://147.87.112.238:1883", "hallo");
   
        try {
            mqtt.setCallback(this, "/robo/local/pos/target");
        } catch (MqttException ex) {
            Logger.getLogger(Wayanalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        gugus = coord.getX();
}


   
   
   
   
    Properties prop = new Properties();

    public void avoidingDetector() {
        Wayanalyzer wa = new Wayanalyzer();
        if (laserValues[134] < 1000) {
            while (arrayposLeftside <= 225) {
                if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= 350 && laserValues[arrayposLeftside + 1] * Math.sin(arrayposLeftside - 134) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                {
                    wa.avoidRight();

                }
                arrayposLeftside++;
            }

            arrayposLeftside = 135;

            while (arrayposRightside <= 133) {
                if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= 350 && laserValues[arrayposRightside + 1] * Math.sin(arrayposRightside - 134) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                {

                    wa.avoidLeft();
                }
                arrayposRightside++;
            }

            arrayposRightside = 43;
        }
    }

    public Speed avoidLeft() // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {

        Speed speed = new Speed();
        try {
            FileInputStream fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");
            prop.loadFromXML(gis);
            wide = Float.valueOf(prop.getProperty("long"));
            middlelong = Float.valueOf(prop.getProperty("middlesmall"));
            middle = Float.valueOf(prop.getProperty("middle"));
            middlesmall = Float.valueOf(prop.getProperty("middlesmall"));
            small = Float.valueOf(prop.getProperty("small"));
        } catch (FileNotFoundException ex) {
            Logger.getLogger(Wayanalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(Wayanalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));

        while (arrayposRightside <= 133) {
            if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= wide && laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) >= middlelong) {
                speed.setSpeed(0f, (maxSpeed / 5), 0f);
            } else if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= middlelong && laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) >= middle) {
                speed.setSpeed(0f, (maxSpeed / 4), 0f);
            } else if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= middle && laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) >= middlesmall) {
                speed.setSpeed(0f, (maxSpeed / 3), 0f);
            } else if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= middlesmall && laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) >= small ) {
                speed.setSpeed(0f, (maxSpeed / 2), 0f);
            } else if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= small) {
                speed.setSpeed(0f, (maxSpeed / 1), 0f);
            }

            arrayposRightside++;
        }
        return speed;
    }

    ;
    
        
     public Speed avoidRight() // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {

        Speed speed = new Speed();
        try {
            FileInputStream fis = new FileInputStream("./config/drive.xml");
        } catch (FileNotFoundException ex) {
            Logger.getLogger(Wayanalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));

        while (arrayposLeftside <= 225) {
            if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= wide && laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) >= middlelong) {
                speed.setSpeed(0f, (maxSpeed / -5), 0f);
            } else if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= middlelong && laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) >= middle) {
                speed.setSpeed(0f, (maxSpeed / -4), 0f);
            } else if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= middle && laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) >= middlesmall) {
                speed.setSpeed(0f, (maxSpeed / -3), 0f);
            } else if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= middlesmall && laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) >= small) {
                speed.setSpeed(0f, (maxSpeed / -2), 0f);
            } else if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= small) {
                speed.setSpeed(0f, (maxSpeed / -1), 0f);
            }

        }
        return speed;
    }

    ;  
     
      
     
     public boolean routeBlocked() {
        boolean routeIsBlocked = false;

        while (arrayposLeftside < 225 || arrayposRightside < 133) {
            if (laserValues[135] > 2000) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
            {
                while (arrayposLeftside <= 225) {
                    if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                    {

                        routeIsBlocked = true;
                    }
                    arrayposLeftside++;
                }

                arrayposLeftside = 134;

                while (arrayposLeftside <= 133) {
                    if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                    {

                        routeIsBlocked = true;
                    }
                    arrayposRightside++;
                }

                arrayposLeftside = 43;

            } else {
                routeIsBlocked = false;
            }
        }

        return routeIsBlocked;
    }
;

    @Override
    public void connectionLost(Throwable thrwbl) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String string, MqttMessage mm) throws Exception {
        
        
        
        
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }


}
