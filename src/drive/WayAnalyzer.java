 /*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import laser.Laserscanner;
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
import rec.robotino.api2.DistanceSensor;

/**
 * Der WayAnalyzer wertet die Lasersensordaten aus und berechnet so eine
 * befahrbare Schneise welche keine Hindernisse haben darf. Die Schneise ist die
 * Luftlinie zur Zielkoordinate plus ein parametrierbarer Offset zum nächsten
 * Zielpunkt. Sobald Ein Hindernis an mehr als 5 aufeinanderfolgenden Positionen
 * des Sensors detektiert werden, wird eine Ausweichsgeschwindig auf den Broker
 * gesendet. Laserangaben beziehen sich immer auf die von Sick definierten Grad
 * angaben
 *
 * @author Ken Kaufmann
 */
public class WayAnalyzer implements Runnable
{

    private int[] laserValues = new int[270];//Def Array für Laserwerte
    private int valueTillAvoid, arrayposLeftside = 136, arrayposRightside = 45, criticalCounterLeft = 0, criticalCounterRight = 0, smallestLaserValueLeft = 40000, smallestLaserValueRight = 40000, avoidLeftCounter = 0, avoidRightCounter = 0, arrayPosObstLeft = 210, arrayPosObstRight = 30;//Def der Integer
    private float maxSpeed = 0f;//Def float
    private float frontInfraredSafetyDistance;
    private float infraredSafetyDistance;
    private double wide, middlelong, middle, middlesmall, small, targetDistance, angleLeftRad, angleRightRad, spareDistance, smallestAngleLeft, smallestAngleRight, widthOfLane, fieldOffsetRight, fieldOffsetLeft, fieldOffsetTop, fieldOffsetBottom, distObstLeft, distObstRight;//Def double
    private Speed tmpSpeed;
    private boolean isAvoidingRight = false, isAvoidingLeft = false, rightsideBlocked, leftsideBlocked;

    private MqttCom mqtt;   //Def Mosquito Broker
    private Properties prop;//Def Persistierung
    private Speed speed;      //Def Speedklasse
    private Coord actCoord;      // Def Koordinaten
    private Laserscanner ls;// Instanzierung der aktuellen Laserdaten Singelton

    private DistanceSensor sensor0; //Def Sensor0
    private DistanceSensor sensor1; //Def Sensor1
    private DistanceSensor sensor2; //Def Sensor2
    private DistanceSensor sensor3; //Def Sensor3
    private DistanceSensor sensor4; //Def Sensor4
    private DistanceSensor sensor5; //Def Sensor5
    private DistanceSensor sensor6; //Def Sensor6
    private DistanceSensor sensor7; //Def Sensor7
    private DistanceSensor sensor8; //Def Sensor8

    /**
     *
     * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden
     * die konfigurierbaren Werte aus den Entsprechenden Files ausgelesen und in
     * die lokalen Variabeln geschrieben. Ausgelesen wird:
     */
    public WayAnalyzer()
    {
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
        prop = new Properties();//Laden von File via Input Stream
        speed = new Speed(0f, 0f, 0f);      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
        actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
        tmpSpeed = new Speed(0f, 0f, 0f);//Insatnzierung der Vegleichsgeschwindigkeitsklasse
        ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten Singelton
        try
        {
            FileInputStream fis = new FileInputStream("./config/drive.xml");//Instanzeirung des InputStreams auf Pfad "./config/drive.xml"
            prop.loadFromXML(fis);//Auslen des XML Files
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Schreiben der Roboter Höchstgeschwindigkeit
            infraredSafetyDistance = Float.valueOf(prop.getProperty("infraredSafetyDistance"));
            frontInfraredSafetyDistance = Float.valueOf(prop.getProperty("frontInfraredSafetyDistance"));
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");//Instanzeirung des InputStreams auf Pfad "./config/staticDistanceParams.xml"
            prop.loadFromXML(gis);//Auslesen des XML Files
            /*
             Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren.
             Es werden diverse Parameter ausgelsen um per Distanz die Geschwindigkeit des Roboters zu lesen
             */
            wide = Double.valueOf(prop.getProperty("wide"));             //
            middlelong = Double.valueOf(prop.getProperty("middlesmall"));
            middle = Double.valueOf(prop.getProperty("middle"));
            middlesmall = Double.valueOf(prop.getProperty("middlesmall"));
            small = Double.valueOf(prop.getProperty("small"));
            spareDistance = Double.valueOf(prop.getProperty("spareDistance"));//Reserve Distanz um Kollision an Hindernis zu vermeiden
            valueTillAvoid = Integer.valueOf(prop.getProperty("valueTillAvoid"));// Anzahl der Aufeinanderfolgen Lasermessung bevor ausgewichen wird
            widthOfLane = Double.valueOf(prop.getProperty("withOfLane"));//Schneisenbreite in welcher der Roboter verfährt
            fieldOffsetLeft = Double.valueOf(prop.getProperty("fieldOffsetLeft"));//Offset zu linker Bande auslesen
            fieldOffsetRight = Double.valueOf(prop.getProperty("fieldOffsetRight"));//Offset zu rechter Bande auslesen
            fieldOffsetTop = Double.valueOf(prop.getProperty("fieldOffsetTop"));//Offset zu oberer Bande auslesen
            fieldOffsetBottom = Double.valueOf(prop.getProperty("fieldOffsetBottom"));//Offset zu unterer Bande auslesen
            distObstLeft = Double.valueOf(prop.getProperty("distObstLeft"));//Offset zu linker Seite während links ausweichen
            distObstRight = Double.valueOf(prop.getProperty("distObstRight"));//Offset zu rechter Seite während rechts ausweichen

        } catch (FileNotFoundException ex)
        {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex)
        {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

        sensor0 = new DistanceSensor(); //Instanz Infrarotsensor 0
        sensor1 = new DistanceSensor(); //Instanz Infrarotsensor 1
        sensor2 = new DistanceSensor(); //Instanz Infrarotsensor 2
        sensor3 = new DistanceSensor(); //Instanz Infrarotsensor 3
        sensor4 = new DistanceSensor(); //Instanz Infrarotsensor 4
        sensor5 = new DistanceSensor(); //Instanz Infrarotsensor 5
        sensor6 = new DistanceSensor(); //Instanz Infrarotsensor 6
        sensor7 = new DistanceSensor(); //Instanz Infrarotsensor 7
        sensor8 = new DistanceSensor(); //Instanz Infrarotsensor 8

        /*
         Sensornummern werden zugewiesen
         */
        sensor0.setSensorNumber(0);
        sensor1.setSensorNumber(1);
        sensor2.setSensorNumber(2);
        sensor3.setSensorNumber(3);
        sensor4.setSensorNumber(4);
        sensor5.setSensorNumber(5);
        sensor6.setSensorNumber(6);
        sensor7.setSensorNumber(7);
        sensor8.setSensorNumber(8);

        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);//Aufruf eines eigenen unabhängigen Schedulers
        exSrv.scheduleAtFixedRate(this, 3000, 50, TimeUnit.MILLISECONDS);//Parameter des Scheduler executor Services
    }

    /**
     * Run-Methode welche getaktet alle Methoden ausführt und Werte
     * aktualisiert.
     */
    @Override
    public void run()
    {

        actCoord = Drive.actual;//Auslesen der aktuellen Roboter Koordinaten 
        targetDistance = Math.sqrt(Math.pow(Drive.target.sub(Drive.actual).getX(), 2) + Math.pow(Drive.target.sub(Drive.actual).getY(), 2));//Errechnen der Distanz bis zum Ziel
        laserValues = ls.getDistances();//Zuweisen der Laserwerte
        // routeBlocked();//Aufruf der Methode der welche die direkte Bahn Analysiert
        smallestLaserValueLeft = 65000;//Hochsetzen des linken Laservergleichswertes, damit ie kleinste Messung korrekt wird
        smallestLaserValueRight = 65000;//Hochsetzen des rechten Laservergleichswertes, damit ie kleinste Messung korrekt wird
        leftsideBlocked = false;//Rücksetzen der Booleans damit nicht nach rechts ausgewichen wird
        rightsideBlocked = false;//Rücksetzen der Booleans damit nicht nach rechts ausgewichen wird
        avoidingDetector();//Aufruf des Detectors für die Ausweichrichtung
    }

    /**
     * Der "avoidingDetector" berechnet mittes parameter eine Schneise welche
     * bis zum Ziel plus Die reserveDistanz reicht. Diese wird mit den aktuellen
     * Laserdaten verglichen. Sollte nun ein Hindernis auf der linken Seite
     * detektiert werden wird die "avoidRight" Methode aufgerufen. Wird ein
     * Hindernis auf der rechten Seite detektiert wird die "avoidLeft" Methode
     * aufgerufen. Sollte das Hindernis beide Seiten betreffen wird vergichen
     * auf welcher Seite das Hindernis mehr Laserpunkte abdeckt. Wenn das
     * Hindernis auf beiden Seiten gleich viele Laserpunkte abdeckt wird links
     * ausgewichen. Um ausweichen zu können müssen um die parametrierte Anzahl
     * von Laserpunkten nacheinander ein Hindernis detektieren ansonsten wird
     * nicht ausgewichen.
     *
     */
    public void avoidingDetector()
    {

        while (arrayposLeftside <= 225)//Vorgang wird wiederhohlt bis die Laserpositionen 136 bis 225 durchgearbeitet sind das entspricht 91 bis 180 Grad
        {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));//Umrechnen von Grad zu Radiant, -135 um aktuelle Arrayposition in korrekte Anzahl Grad umzurechnen
            int tmpLaserValueLeft = laserValues[arrayposLeftside];//Nur einmal aus dem Array auslesen

            /*Algorithmus um kleinsten Laserwert und entsprechenden
             Winkel zu speichern solange Laserwert nicht "0 entspricht"*/
            if (smallestLaserValueLeft > tmpLaserValueLeft && tmpLaserValueLeft > 0)
            {
                smallestLaserValueLeft = tmpLaserValueLeft;
                smallestAngleLeft = Math.toRadians(arrayposLeftside - 135);
            }

            /*
             Wenn Gegenkatete des Laser kleiner ist als der Parameter und der Roboter auf 20 Grad genau ausgerichtet ist und die Laserdistanz kleiner ist
             als die Distanz zum Ziel addiert mit der Reservedistanz, wird der Zähler welcher die Kritischen Werte zählt um 1 erhöht.
             Sollte ein Wert nicht kritisch sein wird der Zähler wieder auf 0 gesetzt.
             Anschliessend wird überprüft ob der Zähler der kritischen Werte den Parameterwert überschreitet.
             Ist dies der Fall, wird die Ausweichspriorität rechts um 1 erhöht
             */
            if (tmpLaserValueLeft * Math.sin(angleLeftRad) <= widthOfLane && Drive.actual.inRangePhi(Drive.tmpCoord, 20) && ((double) tmpLaserValueLeft / 1000) < (targetDistance + spareDistance) && tmpLaserValueLeft > 0) //Wenn Gegenkateten einen ungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterLeft++;
            } else
            {
                criticalCounterLeft = 0;
            }
            if (criticalCounterLeft >= valueTillAvoid)
            {
                avoidLeftCounter++;
            }
            arrayposLeftside++;
        }
        /*
         Nach Abschluss der Schlaufe wird der Kritische Werte-Counter und die linke Arrayposition auf ihre ursprünglichen Werte zurückgesetzt
         */
        criticalCounterLeft = 0;
        arrayposLeftside = 136;

        while (arrayposRightside <= 134)//Vorgang wird wiederhohlt bis die Laserpositionen 45 bis 134 durchgearbeitet sind das entspricht 0 bis 89 Grad
        {
            angleRightRad = Math.toRadians(arrayposRightside - 45);//Umrechnen von Grad zu Radiant, -135 um aktuelle Arrayposition in korrekte Anzahl Grad umzurechnen
            int tmpLaserValueRight = laserValues[arrayposRightside];//Nur einmal aus dem Array auslesen

            /*Algorithmus um kleinsten Laserwert und entsprechenden
             Winkel zu speichern solange Laserwert nicht "0 entspricht"*/
            if (smallestLaserValueRight > tmpLaserValueRight && tmpLaserValueRight > 0)
            {
                smallestLaserValueRight = tmpLaserValueRight;
                smallestAngleRight = Math.toRadians(arrayposRightside - 45);
            }

            /*
             Wenn Gegenkatete des Laser kleiner ist als der Parameter und der Roboter auf 20 Grad genau ausgerichtet ist und die Laserdistanz kleiner ist
             als die Distanz zum Ziel addiert mit der Reservedistanz, wird der Zähler welcher die Kritischen Werte zählt um 1 erhöht.
             Sollte ein Wert nicht kritisch sein wird der Zähler wieder auf 0 gesetzt.
             Anschliessend wird überprüft ob der Zähler der kritischen Werte den Parameterwert überschreitet.
             Ist dies der Fall, wird die Ausweichspriorität nach links um 1 erhöht
             */
            if (tmpLaserValueRight * Math.cos(angleRightRad) <= widthOfLane && Drive.actual.inRangePhi(Drive.tmpCoord, 20) && ((double) tmpLaserValueRight / 1000) < (targetDistance + spareDistance) && tmpLaserValueRight > 0) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterRight++;
            } else
            {
                criticalCounterRight = 0;
            }
            if (criticalCounterRight >= valueTillAvoid)
            {
                avoidRightCounter++;
            }
            arrayposRightside++;
        }
        /*
         Nach Abschluss der Schlaufe wird der Kritische Werte-Counter und die linke Arrayposition auf ihre ursprünglichen Werte zurückgesetzt
         */
        criticalCounterRight = 0;
        arrayposRightside = 45;

        /*
         Wenn die Ausweichsprioritätenzähler für links und rechts nicht erhöht wurden und der Roboter ausserhalb der Winkeltoleranz steht bleibt die Vorwärtsgeschwindigkeit gleich.
        
         */
        if (avoidLeftCounter == 0 && avoidRightCounter == 0 && !actCoord.inRangePhi(Drive.target, 20))
        {
            speed.setSpeed(10f, 0f, 10f);// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
            isAvoidingLeft = false;
            isAvoidingRight = false;
        } else
        {
            /*
             Wenn die Ausweichspriorität der rechten Seite höher oder gleich gross ist als die Ausweichspriorität links,
             wird um links auszuweichen die Methode "avoidLeft" aufgerufen und der kleinste Laserwert mit entsprechendem Winkel mitgegeben.
             */
            if (avoidRightCounter >= avoidLeftCounter)
            {
                /*
                 Roboter darf während dem Ausweichen nicht aus dem Feld fahren. Wenn der Roboter links ausweichen sollte und er dabei aus
                 dem Feld fahren würde oder die Schneise zu schmal wäre, wird er auf die rechte Seite ausweichen.
                 */
                if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && (actCoord.getX() < fieldOffsetLeft || actCoord.getY() > fieldOffsetTop)
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && (actCoord.getY() < fieldOffsetBottom || actCoord.getX() < fieldOffsetLeft)
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && (actCoord.getX() > fieldOffsetRight || actCoord.getY() < fieldOffsetBottom)
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && (actCoord.getY() > fieldOffsetTop || actCoord.getX() > fieldOffsetRight)
                        || checkLeftSide2())
                {
                    // System.out.println("erzwungen ausweichen rechts");
                    avoidRight(smallestLaserValueRight, smallestAngleRight);
                } else if (isAvoidingRight == false)
                {
                    // System.out.println("ausweichen links");
                    avoidLeft(smallestLaserValueRight, smallestAngleRight);
                }

            }
            if (isAvoidingLeft == true && isAvoidingRight == false)
            {
                //System.out.println("überschreiben ausweichen links");
                avoidLeft(smallestLaserValueRight, smallestAngleRight);
            }

            /*
             if (rightsideBlocked == true)
             {
             avoidLeft(smallestLaserValueRight, smallestAngleRight);
             }*/
            /*
             Wenn die Ausweichspriorität der rechten Seite kleiner ist als die Ausweichspriorität links,
             wird um rechts auszuweichen die Methode "avoidRight" aufgerufen und der kleinste Laserwert mit entsprechendem Winkel mitgegeben.
             */
            if (avoidRightCounter < avoidLeftCounter)
            {
                /*
                 Roboter darf während dem Ausweichen nicht aus dem Feld fahren. Wenn der Roboter rechts ausweichen sollte und er dabei aus
                 dem Feld fahren würde oder die Schneise zu schmal wäre, wird er auf die linke Seite ausweichen.
                 */
                if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && (actCoord.getY() < fieldOffsetBottom || actCoord.getX() > fieldOffsetRight)
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && (actCoord.getX() > fieldOffsetRight || actCoord.getY() > fieldOffsetTop)
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && (actCoord.getY() > fieldOffsetTop || actCoord.getX() < fieldOffsetLeft)
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && (actCoord.getX() < fieldOffsetLeft || actCoord.getY() < fieldOffsetBottom)
                        || checkRightSide2())
                {/*
                     System.out.println("0° - 90° Bottom und Right");
                     System.out.println(actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && (actCoord.getY() < fieldOffsetBottom || actCoord.getX() > fieldOffsetRight));
                     System.out.println("90° - 180° Top und Right");
                     System.out.println(actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && (actCoord.getX() > fieldOffsetRight || actCoord.getY() > fieldOffsetTop));
                     System.out.println("180° - 270° Top und Left");
                     System.out.println(actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && (actCoord.getY() > fieldOffsetTop || actCoord.getX() < fieldOffsetLeft));
                     System.out.println("270° - 360° Bottom und Left");
                     System.out.println(actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && (actCoord.getX() < fieldOffsetLeft || actCoord.getY() < fieldOffsetBottom));
                     */

                    //System.out.println("erzwungen ausweichen links");

                    avoidLeft(smallestLaserValueLeft, smallestAngleLeft);
                } else if (isAvoidingLeft == false)
                {
                    // System.out.println("ausweichen rechts");
                    avoidRight(smallestLaserValueLeft, smallestAngleLeft);
                }

            }
            if (isAvoidingRight == true && isAvoidingLeft == false)
            {
                //
                avoidRight(smallestLaserValueLeft, smallestAngleLeft);
            }
            /*
             if (leftsideBlocked == true)
             {
             avoidRight(smallestLaserValueLeft, smallestAngleLeft);
             }*/

        }

        if (sensor0.distance() < frontInfraredSafetyDistance
                || sensor1.distance() < infraredSafetyDistance
                || sensor8.distance() < infraredSafetyDistance)
        {
            speed.setSpeed(maxSpeed / -6, 0f, 10f);
        }

        if (sensor2.distance() < infraredSafetyDistance
                || sensor3.distance() < infraredSafetyDistance)
        {
            speed.setSpeed(0f, maxSpeed / -6, 10f);
        }

        if (sensor4.distance() < infraredSafetyDistance
                || sensor5.distance() < infraredSafetyDistance)
        {
            speed.setSpeed(maxSpeed / 6, 0f, 10f);
        }

        if (sensor6.distance() < infraredSafetyDistance
                || sensor7.distance() < infraredSafetyDistance)
        {
            speed.setSpeed(0f, maxSpeed / 6, 10f);
        }
        /*
         Sobald sich dann entsprechend nach den Methoden die Robotergeschwindigkeit 
         oder Winkel geändert hat wird per Broker auf das Topic avoidingSpeed die 
         Ausweichsgeschwindigkeit geschrieben. Damit der Broker nicht unnötig belastet wird.
         */
        if (tmpSpeed.getVx() != speed.getVx() || tmpSpeed.getVy() != speed.getVy() || tmpSpeed.getOmega() != speed.getOmega())
        {
            try
            {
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
     * Die übergebenen Laserdatenwerden auf die Ankathete umgerechnet, damit mit
     * der effiktiven Distanz zum Hindernis gearbeitet werden kann.
     * Anschliessend wird überprüft in welches Distanzschema das Hindernis
     * gehört. Je näher das Hindernis, desto schneller wird nach links
     * ausgewichen und die Vorwärtsgeschwindigkeit verlangsamt.
     *
     * @param disObstacle Distanz zum Hindernis als int (1 Integer = 1mm)
     * @param angle Winkel von in Radiant zu welchem die Distanz (disObstacle).
     * Der Winkel muss von 0 Grad aus gemessen werden.
     */
    public void avoidLeft(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {
//        checkLeftSide();
//        double calcDisObstacle = disObstacle; // * Math.sin(angle);//Berechnung effektive Hindernisdistanz
        //System.out.println("Winkel links    "+Math.toDegrees(angle));
        //System.out.println("Distanz   "+ disObstacle);
        //Je nach Distanz zum Hindernis werden di Geschwindigkeiten angepasst
        isAvoidingLeft = true;/*
         if (disObstacle <= wide && calcDisObstacle >= middlelong)
         {
         speed.setSpeed(maxSpeed / 4, (maxSpeed / 6), 0f);
         } else if (disObstacle <= middlelong && calcDisObstacle >= middle)
         {
         speed.setSpeed(maxSpeed / 5, (maxSpeed / 5), 0f);
         } else if (disObstacle <= middle && calcDisObstacle >= middlesmall)
         {
         speed.setSpeed(maxSpeed / 6, (maxSpeed / 4), 0f);
         } else if (disObstacle <= middlesmall && calcDisObstacle >= small)
         {
         speed.setSpeed(0f, (maxSpeed / 3), 0f);
         } else if (disObstacle <= small)
         {
         speed.setSpeed(maxSpeed / -6, (maxSpeed / 2), 0f);
         }*/

        if (disObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            speed.setSpeed(10f, 0f, 10f);
            isAvoidingLeft = false;
        } else
        {
            float avoidSpeed = (float) (disObstacle / wide);
            avoidSpeed = 1 - avoidSpeed;
            speed.setSpeed((float) ((disObstacle / wide - 0.5) * maxSpeed), (float) (avoidSpeed * Math.sin(angle) * maxSpeed * 0.5), 10f);
        }
    }

    /**
     * Die übergebenen Laserdatenwerden auf die Gegenkahetekathete umgerechnet,
     * damit mit der effiktiven Distanz zum Hindernis gearbeitet werden kann.
     * Anschliessend wird überprüft in welches Distanzschema das Hindernis
     * gehört. Je näher das Hindernis, desto schneller wird nach rechts
     * ausgewichen und die Vorwärtsgeschwindigkeit verlangsamt.
     *
     * @param disObstacle Distanz zum Hindernis als int (1 Integer = 1mm)
     * @param angle Winkel von in Radiant zu welchem die Distanz (disObstacle).
     * Der Winkel muss von 90 Grad aus gemessen werden.
     */
    public void avoidRight(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {

//        checkRightSide();
//        double calcDisObstacle = disObstacle;// * Math.cos(angle);
        //System.out.println("Winkel rechts    "+Math.toDegrees(angle));
        //System.out.println("Distanz   "+ disObstacle);
        //Je nach Distanz zum Hindernis werden di Geschwindigkeiten angepasst
        isAvoidingRight = true;/*
         if (disObstacle <= wide && calcDisObstacle >= middlelong)
         {
         speed.setSpeed((maxSpeed / 4), (maxSpeed / -6), 0f);

         } else if (disObstacle <= middlelong && calcDisObstacle >= middle)
         {
         speed.setSpeed((maxSpeed / 5), (maxSpeed / -5), 0f);

         } else if (disObstacle <= middle && calcDisObstacle >= middlesmall)
         {
         speed.setSpeed((maxSpeed / 6), (maxSpeed / -4), 0f);

         } else if (disObstacle <= middlesmall && calcDisObstacle >= small)
         {
         speed.setSpeed((0f), (maxSpeed / -3), 0f);

         } else if (disObstacle <= small)
         {
         speed.setSpeed((maxSpeed / -6), (maxSpeed / -2), 0f);
         }*/


        if (disObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            speed.setSpeed(10f, 0f, 10f);
            isAvoidingRight = false;
        } else
        {
            float avoidSpeed = (float) (disObstacle / wide);
            avoidSpeed = 1 - avoidSpeed;
            speed.setSpeed((float) ((disObstacle / wide - 0.5) * maxSpeed), (float) (avoidSpeed * Math.cos(angle) * -maxSpeed * 0.5), 10f);
        }
    }

    /**
     * Methode zu der Überprüfung ob sich während dem Ausweichen nach links ein
     * Hindernis befindet oder nähert
     */
    public void checkLeftSide()
    {
        while (arrayPosObstLeft <= 240)
        {
            if (laserValues[arrayPosObstLeft] < distObstLeft)
            {
                leftsideBlocked = true;
            } else
            {
                leftsideBlocked = false;
            }
        }
        arrayPosObstLeft = 210;
    }

    /**
     * Methode zu der Überprüfung ob sich während dem Ausweichen nach rechts ein
     * Hindernis befindet oder nähert
     */
    public void checkRightSide()
    {
        while (arrayPosObstRight <= 60)
        {
            if (laserValues[arrayPosObstRight] < distObstLeft)
            {
                rightsideBlocked = true;
            } else
            {
                rightsideBlocked = false;
            }
        }
        arrayPosObstRight = 30;
    }

    /**
     * Methode zu der Überprüfung ob sich während dem Ausweichen nach links ein
     * Hindernis befindet oder nähert
     */
    public boolean checkLeftSide2()
    {
        boolean ok = false;
        int cnt = 0;
        while (arrayPosObstLeft <= 240)
        {
            if (laserValues[arrayPosObstLeft] < distObstLeft)
            {
                cnt++;
            }
            arrayPosObstLeft++;
        }
        if (cnt > valueTillAvoid)
        {
            ok = true;
        }
        arrayPosObstLeft = 210;
        return ok;
    }

    /**
     * Methode zu der Überprüfung ob sich während dem Ausweichen nach rechts ein
     * Hindernis befindet oder nähert
     */
    public boolean checkRightSide2()
    {
        boolean ok = false;
        int cnt = 0;
        while (arrayPosObstRight <= 60)
        {
            if (laserValues[arrayPosObstRight] < distObstLeft)
            {
                cnt++;
            }
            arrayPosObstRight++;
        }
        if (cnt > valueTillAvoid)
        {
            ok = true;
        }
        arrayPosObstRight = 30;
        return ok;
    }

    /**
     * Methode "routeBlocked" prüft mit dem Laser ob direkt ein Hindernis zu
     * erkennen ist. Damit die der Zielpunkt nicht zu knapp Bemessen ist, wird
     * die Reservedistanz hinzu gerechnet.
     *
     * @param laserArrayPosition Int, Laserposition von 0 bis 271 (Angeben
     * welche Laserwert das zur überprüfung verwendet wird)
     * @return Gibt "true" zurück wenn Route blockiert, wenn frei wird "false"
     * zurückgegeben.
     */
    public boolean routeBlocked(int laserArrayPosition)
    {
        int localLaserArrayPosition;
        localLaserArrayPosition = laserArrayPosition;

        boolean routeIsBlocked;

        /*
         Wenn die gemessene Distanz kleiner ist als die Zieldistanz plus Reservedistanz 
         und der Roboter in der Winkeltoleranz steht, wird "true" zurückgegeben.
         Ansonsten false
         */
        if (((double) laserValues[localLaserArrayPosition] / 1000) < (targetDistance + spareDistance) && actCoord.inRangePhi(drive.Drive.target, 20))
        {

            routeIsBlocked = true;

        } else
        {
            routeIsBlocked = false;
        }
        return routeIsBlocked;

    }

}
