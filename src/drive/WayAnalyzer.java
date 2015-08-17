package drive;

import comm.MqttCom;
import java.io.ByteArrayInputStream;
import laser.Laserscanner;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import rec.robotino.api2.DistanceSensor;

/**
 * Der WayAnalyzer ist für die Ausweichmanöver des Robotinos zuständig. Der
 * WayAnalyzer wertet die Lasersensordaten aus und berechnet so eine befahrbare
 * Schneise. Die Schneise ist die Luftlinie zur Zielkoordinate zum nächsten
 * Zielpunkt. Sobald Ein Hindernis an mehr als 5 aufeinanderfolgenden Positionen
 * des Sensors detektiert werden, wird eine Ausweichsgeschwindig auf den Broker
 * gesendet. Laserangaben beziehen sich immer auf die im Wiki ersichtlichen
 * Gradangaben
 *
 * @author Ken Kaufmann
 */
public class WayAnalyzer implements Runnable, MqttCallback
{

    //Def Arrays
    private int[] laserValues = new int[270];       //Def Array für Laserwerte

    //Def Integer
    private int valueTillAvoid;                     //Def Paramter Anzahl aufeinander folgende ungültige Laserwerte
    private int arrayposLeftside = 135;             //Def Arraypositionsmerker links
    private int arrayposRightside = 45;             //Def Arraypositionsmerker rechts
    private int criticalCounterLeft = 0;            //Def Zähler von ungültigen Laserwerten links
    private int criticalCounterRight = 0;           //Def Zähler von ungültigen Laserwerten links
    private int smallestLaserValueLeft = 65000;     //Def Merker kleinseter Laserwert links
    private int smallestLaserValueRight = 65000;    //Def Merker kleinster Laserwert rechts
    private int avoidLeftCounter = 0;               //Def Ausweichsprioritätszähler links
    private int avoidRightCounter = 0;              //Def Ausweichsprioritätszähler links
    private int arrayPosObstLeft = 210;             //Def Arraypositionsmerker links während Ausweichen
    private int arrayPosObstRight = 30;             //Def Arraypositionsmerker rechts während Ausweichen

    //Def Doubles
    private double wide;                            //Def grosse Distanz
    private double targetDistance;                  //Def Zieldistanz
    private double angleLeftRad;                    //Def linker Winkel
    private double angleRightRad;                   //Def rechter Winkel
    private double smallestAngleLeft;               //Def kleinster linker Winkel
    private double smallestAngleRight;              //Def kleinster rechter Winkel
    private double widthOfLane;                     //Def halbe Schneisenbreite
    private double fieldOffsetRight;                //Def Ausweiche Offset von rechts
    private double fieldOffsetLeft;                 //Def Ausweiche Offset von links
    private double fieldOffsetTop;                  //Def Ausweiche Offset von oben
    private double fieldOffsetBottom;               //Def Ausweiche Offset von unten
    private double distObstLeft;                    //Def minimal Distanz zu Hindernis links
    private double distObstRight;                   //Def minimal Distanz zu Hindernis rechts

    //Def Floats
    private float maxSpeed = 0f;                    //Def Paramter max. Geschwindigkeit
    private float frontInfraredSafetyDistance;      //Def Vergleichswert vordere Infrarotsensor
    private float infraredSafetyDistance;           //Def Vergleichswert Infrarotsensoren
    private float xSpeed;                           //Def Aktuelle X-Geschwindigkeit
    private float xAvoidDecelParam;                 //Def Paramter X-Geschwindigkeit für Ausweichen
    private float yAvoidDecelParam;                 //Def Parameter Y-Geschwindigkeit für Ausweichen

    //Def Booleans
    private boolean isAvoidingLeft = false;         //Def Merker es wird links ausgewichen
    private boolean isAvoidingRight = false;        //Def Merker es wird rechts ausgewichen

    //Def Klassen
    private MqttCom mqtt;                           //Def Mosquito Broker
    private Properties prop;                        //Def Persistierung
    private Speed speed;                            //Def Speedklasse zum Senden per Broker
    private Speed actualSpeed;                      //Def Speedklasse aktuele Geschwindigkeit
    private Speed tmpSpeed;                         //Def temporäre Speicherklasse für Vergleich
    private Coord actCoord;                         // Def  aktuelle Koordinaten
    private Laserscanner ls;                        // Instanzierung der aktuellen Laserdaten Singelton

    //Def Sensorklassen
    private final DistanceSensor sensor0;           //Def Sensor0
    private final DistanceSensor sensor1;           //Def Sensor1
    private final DistanceSensor sensor2;           //Def Sensor2
    private final DistanceSensor sensor3;           //Def Sensor3
    private final DistanceSensor sensor4;           //Def Sensor4
    private final DistanceSensor sensor5;           //Def Sensor5
    private final DistanceSensor sensor6;           //Def Sensor6
    private final DistanceSensor sensor7;           //Def Sensor7
    private final DistanceSensor sensor8;           //Def Sensor8

    /**
     * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden
     * die konfigurierbaren Werte aus den Entsprechenden Files ausgelesen und in
     * die lokalen Variabeln geschrieben. Ausgelesen wird:
     */
    public WayAnalyzer()
    {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
        prop = new Properties();//Laden von File via Input Stream
        speed = new Speed(0f, 0f, 0f);      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
        actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
        tmpSpeed = new Speed(0f, 0f, 0f);//Insatnzierung der Vegleichsgeschwindigkeitsklasse
        ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten Singelton
        try
        {
            FileInputStream fis = new FileInputStream("./config/drive.xml");//Instanzeirung des InputStreams auf Pfad "./config/drive.xml"
            prop.loadFromXML(fis);//Auslesen des XML Files
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Schreiben der Roboter Höchstgeschwindigkeit
            infraredSafetyDistance = Float.valueOf(prop.getProperty("infraredSafetyDistance"));
            frontInfraredSafetyDistance = Float.valueOf(prop.getProperty("frontInfraredSafetyDistance"));
            xAvoidDecelParam = Float.valueOf(prop.getProperty("xAvoidDecelParam"));//Parameter für X-Achsen Geschwindigkeits verzögerung
            yAvoidDecelParam = Float.valueOf(prop.getProperty("yAvoidDecelParam"));//Parameter für Y-Achsen Ausweichestärke
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");//Instanzeirung des InputStreams auf Pfad "./config/staticDistanceParams.xml"
            prop.loadFromXML(gis);//Auslesen des XML Files
            /*
             Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren.
             Es werden diverse Parameter ausgelsen um per Distanz die Geschwindigkeit des Roboters zu lesen
             */
            wide = Double.valueOf(prop.getProperty("wide"));//Distanz um Ausweichen einzuleiten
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
         Sensornummern werden zugewiesen. Sensoren werden in Fahrtrichtung beschrieben.
         */
        sensor0.setSensorNumber(0); //Sensor vorne zentral
        sensor1.setSensorNumber(1); //Sensor vorne links
        sensor2.setSensorNumber(2); //Sensor links vorderer
        sensor3.setSensorNumber(3); //Sensor links hinterer
        sensor4.setSensorNumber(4); //Sensor hinten links
        sensor5.setSensorNumber(5); //Sensor hinten rechts
        sensor6.setSensorNumber(6); //Sensor rechts hinterer
        sensor7.setSensorNumber(7); //Sensor rechts vorderer
        sensor8.setSensorNumber(8); //Sensor vorne rechts

        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);//Aufruf eines eigenen unabhängigen Schedulers
        exSrv.scheduleAtFixedRate(this, 3000, 50, TimeUnit.MILLISECONDS);//Parameter des Scheduler executor Services
    }

    @Override
    public void run()
    {

        actCoord = Drive.actual;//Auslesen der aktuellen Roboter Koordinaten 
        targetDistance = Math.sqrt(Math.pow(Drive.target.sub(Drive.actual).getX(), 2) + Math.pow(Drive.target.sub(Drive.actual).getY(), 2));//Errechnen der Distanz bis zum Ziel
        laserValues = ls.getDistances();//Zuweisen der Laserwerte
        // routeBlocked();//Aufruf der Methode der welche die direkte Bahn Analysiert
        smallestLaserValueLeft = 65000;//Hochsetzen des linken Laservergleichswertes, damit ie kleinste Messung korrekt wird
        smallestLaserValueRight = 65000;//Hochsetzen des rechten Laservergleichswertes, damit ie kleinste Messung korrekt wird

        if (Drive.actual.getY() > 0)
        {
            avoidingDetector();//Aufruf des Detectors für die Ausweichrichtung
        }
    }

    /**
     * Wertet die Laserdaten aus und eitscheidet ob ausgewichen werden muss. Der
     * "avoidingDetector" berechnet mittels Parameter eine Schneise welche bis
     * zum Ziel reicht. Diese wird mit den aktuellen Laserdaten verglichen.
     * Sollte nun ein Hindernis auf der linken Seite detektiert werden wird die
     * "avoidRight" Methode aufgerufen. Wird ein Hindernis auf der rechten Seite
     * detektiert wird die "avoidLeft" Methode aufgerufen. Sollte das Hindernis
     * beide Seiten betreffen wird vergichen auf welcher Seite das Hindernis
     * mehr Laserpunkte abdeckt. Wenn das Hindernis auf beiden Seiten gleich
     * viele Laserpunkte abdeckt wird links ausgewichen. Um ausweichen zu können
     * müssen um die parametrierte Anzahl von Laserpunkten nacheinander ein
     * Hindernis detektieren ansonsten wird nicht ausgewichen.
     *
     */
    public void avoidingDetector()
    {

        while (arrayposLeftside <= 225)//Vorgang wird wiederhohlt bis die Laserpositionen 135 bis 225 durchgearbeitet sind das entspricht 91 bis 180 Grad
        {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));//Umrechnen von Grad zu Radiant, -135 um aktuelle Arrayposition in korrekte Anzahl Grad umzurechnen
            int tmpLaserValueLeft = laserValues[arrayposLeftside];//Nur einmal aus dem Array auslesen

            /**
             * Algorithmus um kleinsten Laserwert und entsprechenden Winkel zu
             * speichern wenn Laserwert grösser als "80" und der aktuelle
             * Laserwert kleiner ist als der vorgängig gespeicherte
             */
            if (smallestLaserValueLeft > tmpLaserValueLeft && tmpLaserValueLeft > 80)
            {
                smallestLaserValueLeft = tmpLaserValueLeft;
                smallestAngleLeft = Math.toRadians(arrayposLeftside - 135);
            }

            /**
             * Wenn Gegenkatete des Laser kleiner ist als der Parameter und der
             * Roboter auf 20 Grad genau ausgerichtet ist und die Laserdistanz
             * kleiner ist als die Distanz zum Ziel addiert mit der
             * Reservedistanz, wird der Zähler welcher die Kritischen Werte
             * zählt um 1 erhöht. Sollte ein Wert nicht kritisch sein wird der
             * Zähler wieder auf 0 gesetzt. Anschliessend wird überprüft ob der
             * Zähler der kritischen Werte den Parameterwert überschreitet. Ist
             * dies der Fall, wird die Ausweichspriorität rechts um 1 erhöht
             */
            if (tmpLaserValueLeft * Math.sin(angleLeftRad) <= widthOfLane
                    && Drive.actual.inRangePhi(Drive.tmpCoord, 20)
                    && ((double) tmpLaserValueLeft / 1000) < (targetDistance + 0.1)
                    && tmpLaserValueLeft > 80
                    && tmpLaserValueLeft < 700) //Wenn Gegenkateten einen ungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterLeft++;
            } else
            {
                criticalCounterLeft = 0;
            }
            if (criticalCounterLeft >= valueTillAvoid)
            {
                avoidLeftCounter++;
                criticalCounterLeft = 0;
            }
            arrayposLeftside++;
        }
        /**
         * Nach Abschluss der Schlaufe wird der Kritische Werte-Counter und die
         * linke Arrayposition auf ihre ursprünglichen Werte zurückgesetzt
         */
        criticalCounterLeft = 0;
        arrayposLeftside = 135;

        while (arrayposRightside <= 134)//Vorgang wird wiederhohlt bis die Laserpositionen 45 bis 134 durchgearbeitet sind das entspricht 0 bis 89 Grad
        {
            angleRightRad = Math.toRadians(arrayposRightside - 45);//Umrechnen von Grad zu Radiant, -135 um aktuelle Arrayposition in korrekte Anzahl Grad umzurechnen
            int tmpLaserValueRight = laserValues[arrayposRightside];//Nur einmal aus dem Array auslesen

            /*Algorithmus um kleinsten Laserwert und entsprechenden
             Winkel zu speichern solange Laserwert nicht "0 entspricht"*/
            if (smallestLaserValueRight > tmpLaserValueRight && tmpLaserValueRight > 80)
            {
                smallestLaserValueRight = tmpLaserValueRight;
                smallestAngleRight = Math.toRadians(arrayposRightside - 45);
            }

            /**
             * Wenn Gegenkatete des Laser kleiner ist als der Parameter und der
             * Roboter auf 20 Grad genau ausgerichtet ist und die Laserdistanz
             * kleiner ist als die Distanz zum Ziel addiert mit der
             * Reservedistanz, wird der Zähler welcher die Kritischen Werte
             * zählt um 1 erhöht. Sollte ein Wert nicht kritisch sein wird der
             * Zähler wieder auf 0 gesetzt. Anschliessend wird überprüft ob der
             * Zähler der kritischen Werte den Parameterwert überschreitet. Ist
             * dies der Fall, wird die Ausweichspriorität nach links um 1 erhöht
             */
            if (tmpLaserValueRight * Math.cos(angleRightRad) <= widthOfLane
                    && Drive.actual.inRangePhi(Drive.tmpCoord, 20)
                    && ((double) tmpLaserValueRight / 1000) < (targetDistance + 0.1)
                    && tmpLaserValueRight > 80
                    && tmpLaserValueRight < 700) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterRight++;
            } else
            {
                criticalCounterRight = 0;
            }
            if (criticalCounterRight >= valueTillAvoid)
            {
                avoidRightCounter++;
                criticalCounterRight = 0;
            }
            arrayposRightside++;
        }
        /**
         * Nach Abschluss der Schlaufe wird der kritische Werte-Counter und die
         * linke Arrayposition auf ihre ursprünglichen Werte zurückgesetzt
         */
        criticalCounterRight = 0;
        arrayposRightside = 45;//45

        /**
         * Wenn die Ausweichsprioritätenzähler für links und rechts nicht erhöht
         * wurden und der Roboter ausserhalb der Winkeltoleranz steht bleibt die
         * Vorwärtsgeschwindigkeit gleich.
         *
         */
        if (avoidLeftCounter == 0 && avoidRightCounter == 0)
        {
            speed.setSpeed(10f, 0f, 10f);// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
            isAvoidingLeft = false;
            isAvoidingRight = false;
        } else
        {
            /**
             * Wenn die Ausweichspriorität der rechten Seite höher oder gleich
             * gross ist als die Ausweichspriorität links, wird die überprüft ob
             * auch nach rechts ausgewichen werden darf.
             */
            if (avoidRightCounter >= avoidLeftCounter)
            {

                /**
                 * Roboter darf während dem Ausweichen nicht aus dem Feld
                 * fahren. Wenn der Roboter mit der linken Seite am Rande des
                 * Feldes steht, oder links ein Objekt detektiert wird, oder er
                 * bereits nach rechts ausweicht, darf er nicht nach links
                 * ausweichen
                 */
                if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && (actCoord.getX() < fieldOffsetLeft || actCoord.getY() > fieldOffsetTop)
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && (actCoord.getY() < fieldOffsetBottom || actCoord.getX() < fieldOffsetLeft)
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && (actCoord.getX() > fieldOffsetRight || actCoord.getY() < fieldOffsetBottom)
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && (actCoord.getY() > fieldOffsetTop || actCoord.getX() > fieldOffsetRight)
                        || checkLeftSide() || isAvoidingRight)
                {
                    setAvoidspeedRight(smallestLaserValueRight, Math.PI / 2 - smallestAngleRight);
                } else// if (isAvoidingRight == false)
                {
                    setAvoidspeedLeft(smallestLaserValueRight, smallestAngleRight);
                }
                /**
                 * Wenn die Ausweichspriorität der rechten Seite kleiner ist als
                 * die Ausweichspriorität links, wird die überprüft ob auch nach
                 * links ausgewichen werden darf.
                 */
            } else if (avoidRightCounter < avoidLeftCounter)
            {
                /**
                 * Roboter darf während dem Ausweichen nicht aus dem Feld
                 * fahren. Wenn der Roboter mit der rechten Seite am Rande des
                 * Feldes steht, oder rechts ein Objekt detektiert wird, oder er
                 * bereits nach links ausweicht, darf er nicht nach rechts
                 * ausweichen
                 */
                if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && (actCoord.getY() < fieldOffsetBottom || actCoord.getX() > fieldOffsetRight)
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && (actCoord.getX() > fieldOffsetRight || actCoord.getY() > fieldOffsetTop)
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && (actCoord.getY() > fieldOffsetTop || actCoord.getX() < fieldOffsetLeft)
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && (actCoord.getX() < fieldOffsetLeft || actCoord.getY() < fieldOffsetBottom)
                        || checkRightSide() || isAvoidingLeft)
                {
                    setAvoidspeedLeft(smallestLaserValueLeft, Math.PI / 2 - smallestAngleLeft);
                } else
                {
                    setAvoidspeedRight(smallestLaserValueLeft, smallestAngleLeft);
                }
            }
        }

        infraredSensoring();

        /**
         * Sobald sich dann entsprechend nach den Methoden die
         * Robotergeschwindigkeit oder Winkel geändert hat wird per Broker auf
         * das Topic avoidingSpeed die Ausweichsgeschwindigkeit geschrieben.
         * Damit der Broker nicht unnötig belastet wird.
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
     * Ausweichgeschwindigkeits-Algorythmus Links. Die übergebenen Laserdaten
     * werden auf die auf einen einen parametrierbaren Wert verglichen. Ist der
     * Laser-Wert grösser, Wird 0 Float auf die Y-Geschwindigkeit geschrieben
     * und auf die restlichen Geschwindigkeiten 10 Float (zum Ausfiltern von
     * ungültigen Werten wird 10f geschrieben). Ist der Laserwert kleiner,
     * werden die X- und Y-Geschwindigkeiten durch mathematische Formeln
     * berechnet und auf den Broker gesendet.
     *
     * @param disObstacle Distanz zum Hindernis als int (1 Integer-Wert = 1mm)
     * @param angle Winkel von in Radiant zu welchem die Distanz (disObstacle).
     * Der Winkel muss von 0 Grad aus gemessen werden.
     */
    public void setAvoidspeedLeft(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {

        isAvoidingRight = false;
        if (disObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            speed.setSpeed(10f, 0f, 10f);
            isAvoidingLeft = false;
        } else
        {
            float avoidSpeed = (float) (disObstacle / wide);
            avoidSpeed = 1 - avoidSpeed;
            /**
             * Diese Formel sollte einige Ausweichprobleme beheben. Leider
             * konnen wir diese nicht Testen da wir am Robocup keine Zeit mehr
             * und in der Diplomarbeit keine Robotinos mehr zur verfègung
             * hatten.
             *
             * Bitte testet diese Formel und wenn es besser geht kénnt ihr sie
             * so lassen. Die Theoretischen Parameter sollten wide= 400 und
             * yAvoidDecelParam = 0.7
             *
             * Die X Geschwindigkeit wird berechnet indem von der Distanz zum
             * Objekt ein Parameter subtrahiert wird. Dieser Parameter wird mit
             * der aktuellen Geschwindigkeit multipliziert damit der Robotino
             * bei hohen Geschwindigkeiten auf eine grössere Distanz reagiert.
             *
             * Die Y Geschwindigkeit ist vom Winkel des kleinsten Laserwertes
             * abhängig. Befindet sich ein Hindernis auf der Seite des Robotinos
             * so wird die Y Geschwindigkeit sehr klein oder sogar 0.
             *
             * Damit die maximale Geschwindigkeit nicht überschritten wird wird
             * das Resultat noch mit maxSpeed multipliziert.
             * *****************************************************************
             */
//            speed.setSpeed((float) (((float) (disObstacle / 1000) - wide*(1+xSpeed)) * maxSpeed), (float) (avoidSpeed * Math.sin(angle) * maxSpeed * yAvoidDecelParam), 10f);
            /**
             * *****************************************************************
             * Diese Formel basiert auf einem ähnlichen Prinzip. Die
             * Geschwindigkeit wird durch eine Division der Laserdaten durch den
             * wide Parameter und danach noch einige Abzüge berechnet. In diesen
             * Abzügen befindet sich auch wieder die aktuelle Geschwindigkeit.
             *
             * Der Y Wert wird wie bei der ersten Methode berechnet.
             */
            speed.setSpeed((float) ((disObstacle / wide - xAvoidDecelParam - xSpeed) * maxSpeed), (float) (avoidSpeed * Math.sin(angle) * maxSpeed * yAvoidDecelParam), 10f);
            isAvoidingLeft = true;
        }
    }

    /**
     * Ausweichgeschwindigkeits-Algorythmus Rechts. Die übergebenen Laserdaten
     * werden auf die auf einen einen parametrierbaren Wert verglichen. Ist der
     * Laser-Wert grösser, Wird 0 Float auf die Y-Geschwindigkeit geschrieben
     * und auf die restlichen Geschwindigkeiten 10 Float (zum Ausfiltern von
     * ungültigen Werten wird 10f geschrieben). Ist der Laserwert kleiner,
     * werden die X- und Y-Geschwindigkeiten durch mathematische Formeln
     * berechnet und auf den Broker gesendet.
     *
     * @param disObstacle Distanz zum Hindernis als int (1 Integer-Wert = 1mm)
     * @param angle Winkel von in Radiant zu welchem die Distanz (disObstacle).
     * Der Winkel muss von 90 Grad aus gemessen werden.
     */
    public void setAvoidspeedRight(int disObstacle, double angle) // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {

        isAvoidingLeft = false;
        if (disObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            speed.setSpeed(10f, 0f, 10f);
            isAvoidingRight = false;
        } else
        {
            float avoidSpeed = (float) (disObstacle / wide);
            avoidSpeed = 1 - avoidSpeed;
//            speed.setSpeed((float) (((float) (disObstacle / 1000) - wide*(1+xSpeed)) * maxSpeed), (float) (avoidSpeed * Math.sin(angle) * -maxSpeed * yAvoidDecelParam), 10f);
            speed.setSpeed((float) ((disObstacle / wide - xAvoidDecelParam - xSpeed) * maxSpeed), (float) (avoidSpeed * Math.cos(angle) * -maxSpeed * yAvoidDecelParam), 10f);
            isAvoidingRight = true;
        }
    }

    /**
     * Überprüft ob keine Gegenstände auf der linken Seite sind.
     * Methode (Algorythmus) zu der Überprüfung ob sich während dem Ausweichen
     * nach links ein Hindernis befindet oder nähert.
     */
    public boolean checkLeftSide()
    {
        boolean ok = false;
        int cnt = 0;

        while (arrayPosObstLeft <= 240)
        {

            if (laserValues[arrayPosObstLeft] < (distObstLeft) && laserValues[arrayPosObstLeft] > 80)
            {

                cnt++;
            } else
            {
                cnt = 0;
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
     * Überprüft ob keine Gegenstände auf der linken Seite sind.
     * Methode (Algorythmus) zu der Überprüfung ob sich während dem Ausweichen
     * nach rechts ein Hindernis befindet oder nähert.
     */
    public boolean checkRightSide()
    {
        boolean ok = false;
        int cnt = 0;

        while (arrayPosObstRight <= 60)
        {

            if (laserValues[arrayPosObstRight] < (distObstRight) && laserValues[arrayPosObstRight] > 80)
            {
                cnt++;
            } else
            {
                cnt = 0;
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
    @Deprecated
    public boolean routeBlocked(int laserArrayPosition)
    {
        int localLaserArrayPosition;
        localLaserArrayPosition = laserArrayPosition;

        boolean routeIsBlocked;

        /*
         Wenn die gemessene Distanz kleiner ist als die Zieldistanz 
         und der Roboter in der Winkeltoleranz steht, wird "true" zurückgegeben.
         Ansonsten false
         */
        if (((double) laserValues[localLaserArrayPosition] / 1000) < (targetDistance) && actCoord.inRangePhi(drive.Drive.target, 20))
        {

            routeIsBlocked = true;

        } else
        {
            routeIsBlocked = false;
        }

        return routeIsBlocked;

    }

    /**
     * Wertet die Infrarotsensoren aus und setzt die Ausweichgeschwindigkeit.
     * infraredSensoring() wertet alle 9 Infrarotsensoren aus. Die gemessenen
     * Distanzwerte, werden auf eine parametrirbaren Wert verglichen. Ist die
     * gemmessene Distanz kleiner, wird ausgewichen bis die Distanz zum Objekt
     * wieder in einem gültigen Zustand steht. Die Geschwindigkeit wird auf den
     * Broker gesendet.
     *
     * Die Sensoren 0, 1 und 8 Werten die Front aus. Bei ungültigen Wert wird
     * negativer Wert auf X-Achse geschrieben Die Sensoren 2 und 3 Werten die
     * linke Seite aus. Bei ungültigen Wert wird negativer Wert auf X-Achse
     * geschrieben Die Sensoren 6 und 7 Werten die rechte Seite aus. Bei
     * ungültigen Wert wird negativer Wert auf X-Achse geschrieben Die Sensoren
     * 4 und 5 Werten die Rückseite aus. Bei ungültigen Wert wird negativer Wert
     * auf X-Achse geschrieben
     */
    public void infraredSensoring()
    {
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
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("WayAnalyzer has lost the connection to the local Broker.");
    }

    /**
     * Methode messageArrived(String string, MqttMessage mm). Broker Meldungen
     * empfangen. aktuelle Geschwindigkeit auf x-Achse wird durch den Broker
     * empfangen
     *
     * @param string
     * @param mm
     * @throws Exception
     */
    @Override
    public void messageArrived(String string, MqttMessage mm) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(mm.getPayload());
        try
        {
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            actualSpeed = (Speed) d;
            if (actualSpeed.getVx() < 0f)
            {
                xSpeed = 0f;
            } else
            {
                xSpeed = actualSpeed.getVx();
            }
        } catch (IOException | ClassNotFoundException ex)
        {
            System.out.println(ex);
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
    }

}
