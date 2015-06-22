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
    private int valueTillAvoid, arrayposLeftside = 136, arrayposRightside = 45, counterLeft = 0, counterRight = 0, smallestLaserValueLeft = 40000, smallestLaserValueRight = 40000, avoidLeftCounter=0, avoidRightCounter=0;
    private float maxSpeed = 0f;
    private double wide, middlelong, middle, middlesmall, small, targetDistance, angleLeftRad, angleRightRad, spareDistance, smallestAngleLeft, smallestAngleRight;

    MqttCom mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
    Properties prop = new Properties();
    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    Coord actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
    Laserscanner ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten

    /**
     *
     * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden
     * die konfigurierbaren Werte aus den Entsprechenden Files ausgelesen und in
     * die lokalen Variabeln geschrieben
     */
    public WayAnalyzer() {
        try {
            FileInputStream fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Auslesen der Roboter Höchstgeschwindigkeit
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");
            prop.loadFromXML(gis);
            wide = Double.valueOf(prop.getProperty("long"));             //Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren
            middlelong = Double.valueOf(prop.getProperty("middlesmall"));
            middle = Double.valueOf(prop.getProperty("middle"));
            middlesmall = Double.valueOf(prop.getProperty("middlesmall"));
            small = Double.valueOf(prop.getProperty("small"));
            spareDistance = Double.valueOf(prop.getProperty("spareDistance"));
            valueTillAvoid = Integer.valueOf(prop.getProperty("valueTillAvoid"));
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 3000, 50, TimeUnit.MILLISECONDS);
    }

    /**
     *
     * Run-Methode
     */
    @Override
    public void run() {

        //    System.out.println("run");
        actCoord = Drive.target.sub(Drive.actual);
        targetDistance = Math.sqrt(Math.pow(actCoord.getX(), 2) + Math.pow(actCoord.getY(), 2));
        laserValues = ls.getDistances();
        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
       //routeBlocked();
        smallestLaserValueLeft = 40000;
        smallestLaserValueRight = 40000;
        avoidingDetector();
    }

    public void avoidingDetector() {

        while (arrayposLeftside <= 225) {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));
            int tmp =laserValues[arrayposLeftside];//Nur einmal aus dem Array auslesen
            
            if (smallestLaserValueLeft > tmp && tmp >0) {
                smallestLaserValueLeft = tmp;
                smallestAngleLeft = arrayposLeftside - 135;
            }
            //System.out.println(tmp);
            //System.out.println(tmp * Math.sin(angleLeftRad) <= 400);
            //System.out.println(((double) tmp / 1000) < (targetDistance + spareDistance));
            //System.out.println("____________________________________________________________________________________________________");
            if (tmp * Math.sin(angleLeftRad) <= 400 && actCoord.inRangePhi(drive.Drive.target, 20) && ((double) tmp / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einen ungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                counterLeft++;
            } else {
                counterLeft = 0;
            }
            if (counterLeft >= valueTillAvoid) {
                avoidLeftCounter++;
            }
            arrayposLeftside++;
        }

        counterLeft = 0;
        arrayposLeftside = 136;

        while (arrayposRightside <= 134) {
            angleRightRad = Math.toRadians(arrayposRightside - 45);

            if (smallestLaserValueRight > laserValues[arrayposRightside]  && laserValues[arrayposRightside] >0) {
                smallestLaserValueRight = laserValues[arrayposRightside];
                smallestAngleRight = arrayposRightside - 45;
            }
            if (laserValues[arrayposRightside] * Math.sin(angleRightRad) <= 400 && actCoord.inRangePhi(drive.Drive.target, 20) && ((double) laserValues[arrayposRightside] / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                counterRight++;
            } else {
                counterRight = 0;
            }
            if (counterRight >= valueTillAvoid) {
                avoidRightCounter++;
            }
            arrayposRightside++;
        }
        counterRight = 0;
        arrayposRightside = 45;
        
        if (avoidLeftCounter == 0 && avoidRightCounter == 0 && !actCoord.inRangePhi(drive.Drive.target, 20)) {
                speed.setSpeed(Drive.xSpeed, 0f, Drive.omega);
                //System.out.println("nichts+++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
        } else {
            if (avoidRightCounter >= avoidLeftCounter) {
                //System.out.println("left--------------------------------------------------------------------------------------------------------------------------------------------");
                avoidLeft(smallestLaserValueRight, smallestAngleRight);
            } else if (avoidRightCounter < avoidLeftCounter) {
                //System.out.println("right*********************************************************************************************************************************************");
                avoidRight(smallestLaserValueLeft, smallestAngleLeft);
            }
        }
        try {
                mqtt.send("/robo/local/pos/avoidingSpeed", speed);
            } catch (MqttException ex) {
                Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
            }
        avoidRightCounter = 0;
        avoidLeftCounter = 0;

    }

    /* public void avoidingDetectorALT() {

     // if (laserValues[134] < ((int)targetDistance + (int)spareDistance)) {
     while (arrayposLeftside <= 225) {
     angleLeftRad = Math.toRadians((arrayposLeftside - 135));
     secangleLeftRad = Math.toRadians((arrayposLeftside - 134));

     if (laserValues[arrayposLeftside] * Math.sin(angleLeftRad) <= 350 && laserValues[arrayposLeftside + 1] * Math.sin(secangleLeftRad) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
     {
     //  avoidRight();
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

     //  avoidLeft();
     System.out.println("ausweichen rechts");
     }
     arrayposRightside++;
     }

     arrayposRightside = 45;
       
        
        
        
        
     }*/
    public void avoidLeft(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {
        double calcDisObstacle = disObstacle ;//* Math.cos(angle);

         System.out.println("LaserDistanz"+disObstacle);
        // System.out.println("Winkel"+angle);
       //  System.out.println("cosWinkel"+Math.cos(angle));
       //  System.out.println("calcDistanz"+calcDisObstacle);
        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong) {
            speed.setSpeed(Drive.xSpeed / 2, (maxSpeed / 5), Drive.omega);
               System.out.println("1");
        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle) {
            speed.setSpeed(Drive.xSpeed / 3, (maxSpeed / 4), Drive.omega);
              System.out.println("2");
        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall) {
            speed.setSpeed(Drive.xSpeed / 4, (maxSpeed / 3), Drive.omega);
              System.out.println("3");
        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small) {
            speed.setSpeed(Drive.xSpeed / 5, (maxSpeed / 2), Drive.omega);
               System.out.println("4");
        } else if (calcDisObstacle <= small) {
            speed.setSpeed(0f, (maxSpeed), Drive.omega);
             System.out.println("5");
        }
        if(calcDisObstacle > wide)
        {
              speed.setSpeed(maxSpeed, 0f, Drive.omega);            

        }
        System.out.println(speed);
        System.out.println("Left----------------------------------------------------------------------------------------");
    }

    public void avoidRight(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {
         System.out.println("LaserDistanz"+disObstacle);
         System.out.println("Winkel"+angle);
         System.out.println("cosWinkel"+Math.cos(angle));

        double calcDisObstacle = disObstacle;// * Math.cos(angle);
        //  System.out.println(calcDisObstacle);
        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong) {
            speed.setSpeed((Drive.xSpeed / 2), (maxSpeed / -5), Drive.omega);
        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle) {
            speed.setSpeed((Drive.xSpeed / 3), (maxSpeed / -4), Drive.omega);
              System.out.println("2");
        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall) {
            speed.setSpeed((Drive.xSpeed / 4), (maxSpeed / -3), Drive.omega);
               System.out.println("3");
        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small) {
            speed.setSpeed((Drive.xSpeed / 5), (maxSpeed / -2), Drive.omega);
               System.out.println("4");
        } else if (calcDisObstacle <= small) {
            speed.setSpeed((0f), (maxSpeed / -1), Drive.omega);
                System.out.println("5");
        }
        System.out.println(speed);
         System.out.println("Right++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
    }

    public void routeBlocked() {
        boolean routeIsBlocked = false;
//Wird Später gebraucht um koordinaten zu überprüfen, ob si zu Nahe an einem Objekt sind.

        if (((double) laserValues[135] / 1000) < (targetDistance + spareDistance) && actCoord.inRangePhi(drive.Drive.target, 20)) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
        {

            routeIsBlocked = true;

        } else {
            routeIsBlocked = false;
        }

    }
}
