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
public class WayAnalyzer implements Runnable {

    private int[] laserValues = new int[270];//Def Array für Laserwerte
    private int valueTillAvoid, arrayposLeftside = 136, arrayposRightside = 45, criticalCounterLeft = 0, criticalCounterRight = 0, smallestLaserValueLeft = 40000, smallestLaserValueRight = 40000, avoidLeftCounter = 0, avoidRightCounter = 0;//Def der Integer
    private float maxSpeed = 0f;//Def float
    private double wide, middlelong, middle, middlesmall, small, targetDistance, angleLeftRad, angleRightRad, spareDistance, smallestAngleLeft, smallestAngleRight, widthOfLane, fieldOffsetRight, fieldOffsetLeft, fieldOffsetTop, fieldOffsetBottom;//Def double
    private Speed tmpSpeed;

    private MqttCom mqtt;   //Def Mosquito Broker
    private Properties prop;//Def Persistierung
    private Speed speed;      //Def Speedklasse
    private Coord actCoord;      // Def Koordinaten
    private Laserscanner ls;// Instanzierung der aktuellen Laserdaten Singelton

    /**
     *
     * Im Konstruktor wird der Scheduler instanziert und definiert. Zudem werden
     * die konfigurierbaren Werte aus den Entsprechenden Files ausgelesen und in
     * die lokalen Variabeln geschrieben. Ausgelesen wird:
     */
    public WayAnalyzer() {
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayAnalyzer");   // Anmelden auf Broker über hinterlegte IP und Benutzername
        prop = new Properties();//Laden von File via Input Stream
        speed = new Speed(0f, 0f, 0f);      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
        actCoord = new Coord();      // Instanzierung der Coord-Klasse um das aktuelle Ziel zu berechnen
        tmpSpeed = new Speed(0f, 0f, 0f);//Insatnzierung der Vegleichsgeschwindigkeitsklasse
        ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten Singelton
        try {
            FileInputStream fis = new FileInputStream("./config/drive.xml");//Instanzeirung des InputStreams auf Pfad "./config/drive.xml"
            prop.loadFromXML(fis);//Auslen des XML Files
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));     //Schreiben der Roboter Höchstgeschwindigkeit
            FileInputStream gis = new FileInputStream("./config/staticDistanceParams.xml");//Instanzeirung des InputStreams auf Pfad "./config/staticDistanceParams.xml"
            prop.loadFromXML(gis);//Auslesen des XML Files
            /*
             Auslesen der Distanzwerte um Ausweichsgeschwindigkeit zu definieren.
             Es werden diverse Parameter ausgelsen um per Distanz die Geschwindigkeit des Roboters zu lesen
             */
            wide = Double.valueOf(prop.getProperty("long"));             //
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
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);//Aufruf eines eigenen unabhängigen Schedulers
        exSrv.scheduleAtFixedRate(this, 3000, 50, TimeUnit.MILLISECONDS);//Parameter des Scheduler executor Services
    }

    /**
     * Run-Methode welche getaktet alle Methoden ausführt und Werte
     * aktualisiert.
     */
    @Override
    public void run() {

        actCoord = Drive.actual;//Auslesen der aktuellen Roboter Koordinaten 
        targetDistance = Math.sqrt(Math.pow(Drive.target.sub(Drive.actual).getX(), 2) + Math.pow(Drive.target.sub(Drive.actual).getY(), 2));//Errechnen der Distanz bis zum Ziel
        laserValues = ls.getDistances();//Zuweisen der Laserwerte
        // routeBlocked();//Aufruf der Methode der welche die direkte Bahn Analysiert
        smallestLaserValueLeft = 65000;//Hochsetzen des linken Laservergleichswertes, damit ie kleinste Messung korrekt wird
        smallestLaserValueRight = 65000;//Hochsetzen des rechten Laservergleichswertes, damit ie kleinste Messung korrekt wird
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
    public void avoidingDetector() {

        while (arrayposLeftside <= 225)//Vorgang wird wiederhohlt bis die Laserpositionen 136 bis 225 durchgearbeitet sind das entspricht 91 bis 180 Grad
        {
            angleLeftRad = Math.toRadians((arrayposLeftside - 135));//Umrechnen von Grad zu Radiant, -135 um aktuelle Arrayposition in korrekte Anzahl Grad umzurechnen
            int tmpLaserValueLeft = laserValues[arrayposLeftside];//Nur einmal aus dem Array auslesen

            /*Algorithmus um kleinsten Laserwert und entsprechenden
             Winkel zu speichern solange Laserwert nicht "0 entspricht"*/
            if (smallestLaserValueLeft > tmpLaserValueLeft && tmpLaserValueLeft > 0) {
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
            if (tmpLaserValueLeft * Math.sin(angleLeftRad) <= widthOfLane && Drive.actual.inRangePhi(Drive.tmpCoord, 20) && ((double) tmpLaserValueLeft / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einen ungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterLeft++;
            } else {
                criticalCounterLeft = 0;
            }
            if (criticalCounterLeft >= valueTillAvoid) {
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
            if (smallestLaserValueRight > tmpLaserValueRight && tmpLaserValueRight > 0) {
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
            if (tmpLaserValueRight * Math.cos(angleRightRad) <= widthOfLane && Drive.actual.inRangePhi(Drive.tmpCoord, 20) && ((double) tmpLaserValueRight / 1000) < (targetDistance + spareDistance)) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
            {
                criticalCounterRight++;
            } else {
                criticalCounterRight = 0;
            }
            if (criticalCounterRight >= valueTillAvoid) {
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
        if (avoidLeftCounter == 0 && avoidRightCounter == 0 && !actCoord.inRangePhi(Drive.target, 20)) {
            speed.setSpeed(10f, 0f, 10f);// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus

        } else {
            /*
             Wenn die Ausweichspriorität der rechten Seite höher oder gleich gross ist als die Ausweichspriorität links,
             wird um links auszuweichen die Methode "avoidLeft" aufgerufen und der kleinste Laserwert mit entsprechendem Winkel mitgegeben.
             */
            if (avoidRightCounter >= avoidLeftCounter) {
                /*
                 Roboter darf während dem Ausweichen nicht aus dem Feld fahren. Wenn der Roboter links ausweichen sollte und er dabei aus
                 dem Feld fahren würde oder die Schneise zu schmal wäre, wird er auf die rechte Seite ausweichen.
                 */
                 if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && actCoord.getX() < fieldOffsetLeft
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && actCoord.getY() < fieldOffsetBottom
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && actCoord.getX() > fieldOffsetRight
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && actCoord.getY() > fieldOffsetTop)
                /*if (actCoord.getPhi() > 180 && actCoord.getPhi() < 360 && actCoord.getX() > fieldOffsetRight
                        || (actCoord.getPhi() > 270 && actCoord.getPhi() < 360 || actCoord.getPhi() > 0 && actCoord.getPhi() < 90) && actCoord.getY() > fieldOffsetTop
                        || actCoord.getPhi() > 0 && actCoord.getPhi() < 180 && actCoord.getX() < fieldOffsetLeft
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 270 && actCoord.getY() < fieldOffsetBottom)*/
                 {
                    System.out.println("");
                    avoidRight(smallestLaserValueRight, smallestAngleRight);
                } else {

                    avoidLeft(smallestLaserValueRight, smallestAngleRight);
                }
            }
            /*
             Wenn die Ausweichspriorität der rechten Seite kleiner ist als die Ausweichspriorität links,
             wird um rechts auszuweichen die Methode "avoidRight" aufgerufen und der kleinste Laserwert mit entsprechendem Winkel mitgegeben.
             */
            if (avoidRightCounter < avoidLeftCounter) {
                /*
                 Roboter darf während dem Ausweichen nicht aus dem Feld fahren. Wenn der Roboter rechts ausweichen sollte und er dabei aus
                 dem Feld fahren würde oder die Schneise zu schmal wäre, wird er auf die linke Seite ausweichen.
                 */
                if (actCoord.getPhi() > 0 && actCoord.getPhi() < 90 && actCoord.getY() < fieldOffsetBottom
                        || actCoord.getPhi() > 90 && actCoord.getPhi() < 180 && actCoord.getX() > fieldOffsetRight
                        || actCoord.getPhi() > 180 && actCoord.getPhi() < 270 && actCoord.getY() > fieldOffsetTop
                        || actCoord.getPhi() > 270 && actCoord.getPhi() < 360 && actCoord.getX() < fieldOffsetLeft) 
                    /*  if (actCoord.getPhi() > 0 && actCoord.getPhi() < 180 && actCoord.getX() > fieldOffsetRight
                 || actCoord.getPhi() > 90 && actCoord.getPhi() < 270 && actCoord.getY() > fieldOffsetTop
                 || actCoord.getPhi() > 180 && actCoord.getPhi() < 360 && actCoord.getX() < fieldOffsetLeft
                 || (actCoord.getPhi() > 270 && actCoord.getPhi() < 360 || actCoord.getPhi() > 0 && actCoord.getPhi() < 90) && actCoord.getY() < fieldOffsetBottom) */ 
                {
                    System.out.println("Genuegend Abstand von rechts");
                    System.out.println(actCoord.getY() < fieldOffsetRight);
                    System.out.println("Genuegend Abstand von oben");
                    System.out.println(actCoord.getY() > fieldOffsetTop);
                    System.out.println("Genuegend Abstand von links");
                    System.out.println(actCoord.getX() < fieldOffsetLeft);
                    System.out.println("Genuegend Abstand von unten");
                    System.out.println(actCoord.getY() < fieldOffsetBottom);
                    avoidLeft(smallestLaserValueLeft, smallestAngleLeft);
                } else {
                    avoidRight(smallestLaserValueLeft, smallestAngleLeft);
                }
            }
        }
        /*
         Sobald sich dann entsprechend nach den Methoden die Robotergeschwindigkeit 
         oder Winkel geändert hat wird per Broker auf das Topic avoidingSpeed die 
         Ausweichsgeschwindigkeit geschrieben. Damit der Broker nicht unnötig belastet wird.
         */
        if (tmpSpeed.getVx() != speed.getVx() || tmpSpeed.getVy() != speed.getVy() || tmpSpeed.getOmega() != speed.getOmega()) {
            try {
                System.out.println("Send:                                " + speed);
                System.out.println("Geschwindigkeit" + speed);
                mqtt.send("/robo/local/pos/avoidingSpeed", speed);
            } catch (MqttException ex) {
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
        double calcDisObstacle = disObstacle; // * Math.sin(angle);//Berechnung effektive Hindernisdistanz
        //System.out.println("Winkel links    "+Math.toDegrees(angle));
        //System.out.println("Distanz   "+ disObstacle);
        //Je nach Distanz zum Hindernis werden di Geschwindigkeiten angepasst
        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong) {
            //System.out.println("1");
            speed.setSpeed(maxSpeed / 3, (maxSpeed / 5), 0f);

        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle) {
            //System.out.println("2");
            speed.setSpeed(maxSpeed / 4, (maxSpeed / 4), 0f);

        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall) {
            //System.out.println("3");
            speed.setSpeed(maxSpeed / 5, (maxSpeed / 3), 0f);

        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small) {
            //System.out.println("4");
            speed.setSpeed(maxSpeed / 6, (maxSpeed / 2), 0f);

        } else if (calcDisObstacle <= small) {
            //System.out.println("5");
            speed.setSpeed(0.01f, (maxSpeed), 0f);
        }
        if (calcDisObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            //System.out.println("nichts++++++++++++++++++++++++++++++++++++++++++");
            speed.setSpeed(10f, 0f, 10f);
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

        double calcDisObstacle = disObstacle;// * Math.cos(angle);
        //System.out.println("Winkel rechts    "+Math.toDegrees(angle));
        //System.out.println("Distanz   "+ disObstacle);
        //Je nach Distanz zum Hindernis werden di Geschwindigkeiten angepasst
        if (calcDisObstacle <= wide && calcDisObstacle >= middlelong) {
            //System.out.println("1");
            speed.setSpeed((maxSpeed / 3), (maxSpeed / -5), 0f);

        } else if (calcDisObstacle <= middlelong && calcDisObstacle >= middle) {
            //System.out.println("2");
            speed.setSpeed((maxSpeed / 4), (maxSpeed / -4), 0f);

        } else if (calcDisObstacle <= middle && calcDisObstacle >= middlesmall) {
            //System.out.println("3");
            speed.setSpeed((maxSpeed / 5), (maxSpeed / -3), 0f);

        } else if (calcDisObstacle <= middlesmall && calcDisObstacle >= small) {
            //System.out.println("4");
            speed.setSpeed((maxSpeed / 6), (maxSpeed / -2), 0f);

        } else if (calcDisObstacle <= small) {
            //System.out.println("5");
            speed.setSpeed((0.01f), (maxSpeed / -1), 0f);
        }
        if (calcDisObstacle > wide)// Wenn Hindernis in nicht relevanter Distanz in der Schneise steht, werden für x, y und phi 10Float gesendet. Drive filtert 10f heraus
        {
            //System.out.println("nichts-----------------------------------------");
            speed.setSpeed(10f, 0f, 10f);
        }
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
    public boolean routeBlocked(int laserArrayPosition) {
        int localLaserArrayPosition;
        localLaserArrayPosition = laserArrayPosition;

        boolean routeIsBlocked;

        /*
         Wenn die gemessene Distanz kleiner ist als die Zieldistanz plus Reservedistanz 
         und der Roboter in der Winkeltoleranz steht, wird "true" zurückgegeben.
         Ansonsten false
         */
        if (((double) laserValues[localLaserArrayPosition] / 1000) < (targetDistance + spareDistance) && actCoord.inRangePhi(drive.Drive.target, 20)) {

            routeIsBlocked = true;

        } else {
            routeIsBlocked = false;
        }
        return routeIsBlocked;

    }

}
