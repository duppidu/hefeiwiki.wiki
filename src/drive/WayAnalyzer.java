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
 * Schneise welche keine Hindernisse haben darf. Die Schneise ist die Luftlinie zur Zielkoordinate
 * plus ein parametrierbarer Offset zum nächsten Zielpunkt. Sobald Ein Hindernis
 * an mehr als 5 aufeinanderfolgenden Positionen des Sensors detektiert werden, wird eine
 * Ausweichsgeschwindig auf den Broker gesendet.
 * 
 */
public class WayAnalyzer implements Runnable
{

    private int[] laserValues = new int[270];
    private int valueTillAvoid, arrayposLeftside = 136, arrayposRightside = 45, counterLeft = 0, counterRight = 0, smallestLaserValueLeft = 40000, smallestLaserValueRight = 40000, avoidLeftCounter = 0, avoidRightCounter = 0;
    private float maxSpeed = 0f;
    private double wide, middlelong, middle, middlesmall, small, targetDistance, angleLeftRad, angleRightRad, spareDistance, smallestAngleLeft, smallestAngleRight, widthOfLane;
    private Speed tmpSpeed = new Speed(0f, 0f, 0f);

    MqttCom mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
    Properties prop = new Properties();
    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    Coord actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
    Laserscanner ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten Singelton

    /**
     *
     * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden
     * die konfigurierbaren Werte aus den Entsprechenden Files ausgelesen und in
     * die lokalen Variabeln geschrieben.
     * Ausgelesen wird:
     * 
     */
    public WayAnalyzer()
    {
        try
        {
            FileInputStream fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Auslesen der Roboter Höchstgeschwindigkeit
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");//
            prop.loadFromXML(gis);
            wide = Double.valueOf(prop.getProperty("long"));             //Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren
            middlelong = Double.valueOf(prop.getProperty("middlesmall"));
            middle = Double.valueOf(prop.getProperty("middle"));
            middlesmall = Double.valueOf(prop.getProperty("middlesmall"));
            small = Double.valueOf(prop.getProperty("small"));
            spareDistance = Double.valueOf(prop.getProperty("spareDistance"));
            valueTillAvoid = Integer.valueOf(prop.getProperty("valueTillAvoid"));
            widthOfLane = Double.valueOf(prop.getProperty("withOfLane"));
        } catch (FileNotFoundException ex)
        {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex)
        {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 3000, 50, TimeUnit.MILLISECONDS);
    }

    /**
     * Run-Methode welche getaktet alle Methoden ausführt und Werte aktualisiert.
     * 
     * 
     */
    @Override
    public void run()
    {

        actCoord = Drive.actual;
        targetDistance = Math.sqrt(Math.pow(Drive.target.sub(Drive.actual).getX(), 2) + Math.pow(Drive.target.sub(Drive.actual).getY(), 2));
        laserValues = ls.getDistances();
        maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
        //routeBlocked();
        smallestLaserValueLeft = 40000;
        smallestLaserValueRight = 40000;
        avoidingDetector();
    }


    /**
     * 
     */
    public void avoidingDetector() {



        while (arrayposLeftside <= 225)
        {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));
            int tmpLaserValueLeft = laserValues[arrayposLeftside];//Nur einmal aus dem Array auslesen

            if (smallestLaserValueLeft > tmpLaserValueLeft && tmpLaserValueLeft > 0)
            {
                smallestLaserValueLeft = tmpLaserValueLeft;
                smallestAngleLeft = Math.toRadians(arrayposLeftside - 135);
            }

            if (tmpLaserValueLeft * Math.sin(angleLeftRad) <= widthOfLane && Drive.target.targetAlignInRange(new Coord(0, 0, Drive.target.calcAngle(actCoord)), 20,1) && ((double) tmpLaserValueLeft / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einen ungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                counterLeft++;
            } else
            {
                counterLeft = 0;
            }
            if (counterLeft >= valueTillAvoid)
            {
                avoidLeftCounter++;
            }
            arrayposLeftside++;
        }

        counterLeft = 0;
        arrayposLeftside = 136;

        while (arrayposRightside <= 134)
        {
            angleRightRad = Math.toRadians(arrayposRightside - 45);
            int tmpLaserValueRight = laserValues[arrayposRightside];//Nur einmal aus dem Array auslesen

            if (smallestLaserValueRight > tmpLaserValueRight && tmpLaserValueRight > 0)
            {
                smallestLaserValueRight = tmpLaserValueRight;
                smallestAngleRight = Math.toRadians(arrayposRightside - 45);
            }
            if (tmpLaserValueRight * Math.cos(angleRightRad) <= widthOfLane && Drive.target.targetAlignInRange(new Coord(0, 0, Drive.target.calcAngle(actCoord)), 20,1) && ((double) tmpLaserValueRight / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                counterRight++;
            } else
            {
                counterRight = 0;
            }
            if (counterRight >= valueTillAvoid)
            {
                avoidRightCounter++;
            }
            arrayposRightside++;
        }
        counterRight = 0;
        arrayposRightside = 45;

        if (avoidLeftCounter == 0 && avoidRightCounter == 0 && !actCoord.inRangePhi(Drive.target, 20))
        {
            speed.setSpeed(Drive.xSpeed, 0f, 0f);

        } else
        {
            if (avoidRightCounter >= avoidLeftCounter)
            {
                avoidLeft(smallestLaserValueRight, smallestAngleRight);
            } else if (avoidRightCounter < avoidLeftCounter)
            {
                avoidRight(smallestLaserValueLeft, smallestAngleLeft);
            }
        }
        if (tmpSpeed.getVx() != speed.getVx() || tmpSpeed.getVy() != speed.getVy() || tmpSpeed.getOmega()!= speed.getOmega()) //Damit der Broker nicht unnötig belastet wird.
        {
            try
            {
                System.out.println("send");
                mqtt.send("/robo/local/pos/avoidingSpeed", speed);
            } catch (MqttException ex)
            {
                Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
            }
            tmpSpeed.setSpeed(speed.getVx(), speed.getVy(), speed.getOmega());
        }
        avoidRightCounter = 0;
        avoidLeftCounter = 0;

    }

    /**
     * 
     * @param disObstacle
     * @param angle 
     */
    public void avoidLeft(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {
        double calcDisObstacle = disObstacle * Math.sin(angle);

        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong)
        {
            speed.setSpeed(maxSpeed / 3, (maxSpeed / 5), 0f);

        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle)
        {
            speed.setSpeed(maxSpeed / 4, (maxSpeed / 4), 0f);

        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall)
        {
            speed.setSpeed(maxSpeed / 5, (maxSpeed / 3), 0f);

        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small)
        {
            speed.setSpeed(maxSpeed / 6, (maxSpeed / 2), 0f);

        } else if (calcDisObstacle <= small)
        {
            speed.setSpeed(0.01f, (maxSpeed), 0f);

        }
        if (calcDisObstacle > wide)
        {
            speed.setSpeed(maxSpeed, 0f, 0f);
        }
    }

    
    /**
     * 
     * @param disObstacle
     * @param angle 
     */
    public void avoidRight(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {

        double calcDisObstacle = disObstacle * Math.cos(angle);

        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong)
        {
            speed.setSpeed((maxSpeed / 3), (maxSpeed / -5), 0f);

        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle)
        {
            speed.setSpeed((maxSpeed / 4), (maxSpeed / -4), 0f);

        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall)
        {
            speed.setSpeed((maxSpeed / 5), (maxSpeed / -3), 0f);

        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small)
        {
            speed.setSpeed((maxSpeed / 6), (maxSpeed / -2), 0f);

        } else if (calcDisObstacle <= small)
        {
            speed.setSpeed((0.01f), (maxSpeed / -1), 0f);

        }
        if (calcDisObstacle > wide)
        {
            speed.setSpeed(maxSpeed, 0f, 0f);
        }
    }


    /**
     * 
     */
    public void routeBlocked() {



        boolean routeIsBlocked = false;
//Wird Später gebraucht um koordinaten zu überprüfen, ob si zu Nahe an einem Objekt sind.

        if (((double) laserValues[135] / 1000) < (targetDistance + spareDistance) && actCoord.inRangePhi(drive.Drive.target, 20)) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
        {

            routeIsBlocked = true;

        } else
        {
            routeIsBlocked = false;
        }

    }
}
