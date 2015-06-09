 /*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import environmentSensing.Laserscanner;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * @author Ken.Kaufmann
 * 
 * Der WayAnalyzer wertet die Sensordaten aus und berechnet so eine befahrbare Schneise
 * welche keine Hindernisse haben darf. Die Schneise ist die Luftlinie plus ein parametrierbarer Offset
 * zum nächsten Zielpunkt. Sobald Ein Hindernis an mehr als zwei Positionen des Sensors 
 * detektiert werden, wird eine Ausweichsgeschwindig auf den Broker gesendet.
 */
public class WayAnalyzer implements Runnable, MqttCallback {



    private int[] laserValues = new int[270];
    private int arrayposLeftside = 134;
    private int arrayposRightside = 44;
    private float maxSpeed, wide, middlelong, middle, middlesmall, small, spareDistance;
    double targetDistance;
    double angleLeftRad, angleRightRad, secangleLeftRad, secangleRightRad;
    
    MqttCom mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
    Properties prop = new Properties();
    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    Coord coord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
    Laserscanner ls = new Laserscanner();// Instanzierung der aktuellen Laserdaten
    
    
 /**
 * 
 * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden die konfigurierbaren
 * Werte aus den Entsprechenden Files ausgelesen und in die lokalen Variabeln geschrieben
 */
    
    public WayAnalyzer() {
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);

        
        try {
            FileInputStream fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Auslesen der Roboter Höchstgeschwindigkeit
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");
            prop.loadFromXML(gis);
            wide = Float.valueOf(prop.getProperty("long"));             //Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren
            middlelong = Float.valueOf(prop.getProperty("middlesmall"));
            middle = Float.valueOf(prop.getProperty("middle"));
            middlesmall = Float.valueOf(prop.getProperty("middlesmall"));
            small = Float.valueOf(prop.getProperty("small"));
            spareDistance = Float.valueOf(prop.getProperty("spareDistance"));
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    /**
 * 
 * Run-Methode
 */
    
    @Override
    public void run() {
        avoidingDetector();
        routeBlocked();

        coord = Drive.target.sub(Drive.actual);
        targetDistance = Math.sqrt(Math.pow(coord.getX(), 2) + Math.pow(coord.getY(), 2));
        ls.singleScan();
        laserValues = ls.getDistances();
    }

    public void avoidingDetector() {
        
        // if (laserValues[134] < ((int)targetDistance + (int)spareDistance)) {
        while (arrayposLeftside <= 225) {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));
            secangleLeftRad = Math.toRadians((arrayposLeftside - 134));
            
            if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= 350 && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                avoidRight();

            }
            arrayposLeftside++;
        }

        arrayposLeftside = 136;

        while (arrayposRightside <= 133) {
            angleRightRad = Math.toRadians(arrayposRightside - 135);
            angleRightRad = Math.toRadians(arrayposRightside - 134);
            
            if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= 350 && laserValues[arrayposRightside + 1] * Math.sin(secangleRightRad) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {

                avoidLeft();
            }
            arrayposRightside++;
        }

        arrayposRightside = 45;
       // } else {

        //}
    }

    public void avoidLeft() // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {

        while (arrayposRightside <= 133) {
            angleRightRad = Math.toRadians(arrayposRightside - 135);
            secangleRightRad = Math.toRadians(arrayposRightside - 134);
            
            
            if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= wide && laserValues[arrayposRightside +1] * Math.sin(secangleRightRad) >= middlelong) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / 5), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middlelong && laserValues[arrayposRightside +1] * Math.sin(secangleRightRad) >= middle) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / 4), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middle && laserValues[arrayposRightside +1] * Math.sin(secangleRightRad) >= middlesmall) {
                speed.setSpeed((maxSpeed / 2), (maxSpeed / 3), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middlesmall && laserValues[arrayposRightside +1] * Math.sin(secangleRightRad) >= small) {
                speed.setSpeed((maxSpeed / 3), (maxSpeed / 2), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= small) {
                speed.setSpeed((maxSpeed / 4), (maxSpeed / 1), Drive.omega);
            } else {
                speed.setSpeed(Drive.xSpeed, Drive.ySpeed, Drive.omega);
            }

            arrayposRightside++;
        }
        try {
            mqtt.send("/robo/local/pos/avoidingSpeed", speed);
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    ;
    
        
     public void avoidRight() // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {

        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));

        while (arrayposLeftside <= 225) {
            angleLeftRad = Math.toRadians(arrayposLeftside - 135);
            secangleLeftRad = Math.toRadians(arrayposLeftside - 134);
            
            if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= wide && laserValues[arrayposLeftside +1] * Math.sin(secangleLeftRad) >= middlelong) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / -5), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middlelong && laserValues[arrayposLeftside +1] * Math.sin(secangleLeftRad) >= middle) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / -4), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middle && laserValues[arrayposLeftside +1] * Math.sin(secangleLeftRad) >= middlesmall) {
                speed.setSpeed((maxSpeed / 2), (maxSpeed / -3), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middlesmall && laserValues[arrayposLeftside +1] * Math.sin(secangleLeftRad) >= small) {
                speed.setSpeed((maxSpeed / 3), (maxSpeed / -2), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= small) {
                speed.setSpeed((maxSpeed / 4), (maxSpeed / -1), Drive.omega);
            } else {
                speed.setSpeed(Drive.xSpeed, Drive.ySpeed, Drive.omega);
            }

        }
        try {
            mqtt.send("/robo/local/pos/avoidingSpeed", speed);
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    ;

 public void routeBlocked() {
        boolean routeIsBlocked = false;
//Wird Später gebraucht um koordinaten zu überprüfen, ob si zu Nahe an einem Objekt sind.
        if (laserValues[135] < (targetDistance + spareDistance)) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
        {

            routeIsBlocked = true;

        } else {
            routeIsBlocked = false;
        }

    }

    @Override
    public void connectionLost(Throwable thrwbl) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String string, MqttMessage mm) throws Exception {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

}
