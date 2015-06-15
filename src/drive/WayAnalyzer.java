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
import org.eclipse.paho.client.mqttv3.MqttException;


/**
 * @author Ken.Kaufmann
 *
 * Der WayAnalyzer wertet die Sensordaten aus und berechnet so eine befahrbare
 * Schneise welche keine Hindernisse haben darf. Die Schneise ist die Luftlinie
 * plus ein parametrierbarer Offset zum nächsten Zielpunkt. Sobald Ein Hindernis
 * an mehr als zwei Positionen des Sensors detektiert werden, wird eine
 * Ausweichsgeschwindig auf den Broker gesendet.
 */
public class WayAnalyzer implements Runnable {

    private int[] laserValues = new int[270];
    private int arrayposLeftside = 134;
    private int arrayposRightside = 44;
    private float maxSpeed, wide, middlelong, middle, middlesmall, small;
    double targetDistance;
    double angleLeftRad, angleRightRad, secangleLeftRad, secangleRightRad, targetPhi, spareDistance;

    MqttCom mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
    Properties prop = new Properties();
    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    Coord actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
    Laserscanner ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten
    
    
 /**
 * 
 * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden die konfigurierbaren
 * Werte aus den Entsprechenden Files ausgelesen und in die lokalen Variabeln geschrieben
 */
    
    public WayAnalyzer() {        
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
            spareDistance = Double.valueOf(prop.getProperty("spareDistance"));
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 3000, 200, TimeUnit.MILLISECONDS);
    }

    /**
     *
     * Run-Methode
     */
    @Override
    public void run() {
        
        
       targetPhi = drive.Drive.target.getPhi();
   //    System.out.println("run");
        actCoord = Drive.target.sub(Drive.actual);
        targetDistance = Math.sqrt(Math.pow(actCoord.getX(), 2) + Math.pow(actCoord.getY(), 2));
        laserValues = ls.getDistances();
        routeBlocked();
        avoidingDetector();
    }

    public void avoidingDetector() {

        // if (laserValues[134] < ((int)targetDistance + (int)spareDistance)) {
        while (arrayposLeftside <= 225) {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));
            secangleLeftRad = Math.toRadians((arrayposLeftside - 134));

            if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= 350 && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                avoidRight();
                System.out.println("ausweichen rechts");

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
                System.out.println("ausweichen rechts");
            }
            arrayposRightside++;
        }

        arrayposRightside = 45;
       
    }

    public void avoidLeft() // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {   int arrayposRightsideAvoid = 45;

        while (arrayposRightside <= 133) {
            angleRightRad = Math.toRadians(arrayposRightside - 135);
            secangleRightRad = Math.toRadians(arrayposRightside - 134);

            if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= wide && laserValues[arrayposRightside + 1] * Math.sin(secangleRightRad) >= middlelong) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / 5), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middlelong && laserValues[arrayposRightside + 1] * Math.sin(secangleRightRad) >= middle) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / 4), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middle && laserValues[arrayposRightside + 1] * Math.sin(secangleRightRad) >= middlesmall) {
                speed.setSpeed((maxSpeed / 2), (maxSpeed / 3), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= middlesmall && laserValues[arrayposRightside + 1] * Math.sin(secangleRightRad) >= small) {
                speed.setSpeed((maxSpeed / 3), (maxSpeed / 2), Drive.omega);
            } else if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= small) {
                speed.setSpeed((maxSpeed / 4), (maxSpeed / 1), Drive.omega);
            } else {
                speed.setSpeed(Drive.xSpeed, Drive.ySpeed, Drive.omega);
            }

           arrayposRightsideAvoid = arrayposRightsideAvoid + 2;
        }
        try {
            mqtt.send("/robo/local/pos/avoidingSpeed", speed);
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    
    
        
    public void avoidRight() // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {   int arrayposLeftsideAvoid = 136;

        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));

        while (arrayposLeftside <= 225) {
            angleLeftRad = Math.toRadians(arrayposLeftside - 135);
            secangleLeftRad = Math.toRadians(arrayposLeftside - 134);

            if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= wide && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) >= middlelong) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / -5), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middlelong && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) >= middle) {
                speed.setSpeed((maxSpeed / 1), (maxSpeed / -4), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middle && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) >= middlesmall) {
                speed.setSpeed((maxSpeed / 2), (maxSpeed / -3), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= middlesmall && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) >= small) {
                speed.setSpeed((maxSpeed / 3), (maxSpeed / -2), Drive.omega);
            } else if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= small) {
                speed.setSpeed((maxSpeed / 4), (maxSpeed / -1), Drive.omega);
            } else {
                speed.setSpeed(Drive.xSpeed, Drive.ySpeed, Drive.omega);
            }
            
            arrayposLeftsideAvoid = arrayposLeftsideAvoid + 2;
        }
        try {
            mqtt.send("/robo/local/pos/avoidingSpeed", speed);
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    

 public void routeBlocked() {
        boolean routeIsBlocked = false;
//Wird Später gebraucht um koordinaten zu überprüfen, ob si zu Nahe an einem Objekt sind.
      /*  System.out.println((double)laserValues[135] / 1000);
        System.out.println(targetDistance);
        System.out.println(spareDistance);*/
        if (((double)laserValues[135] / 1000) < (targetDistance + spareDistance) && actCoord.inRangePhi(drive.Drive.target, 20)) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
        {

            routeIsBlocked = true;

        } else {
            routeIsBlocked = false;
        }
    // System.out.println(routeIsBlocked);
     
    }
}