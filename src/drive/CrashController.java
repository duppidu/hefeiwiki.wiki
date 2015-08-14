package drive;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import rec.robotino.api2.Bumper;
import rec.robotino.api2.DistanceSensor;
//import rec.robotino.api2.DistanceSensorArray;

/**
 * Die Klasse CrashControll ist die Schnittstelle zum Bumper. Sobald der Bumper
 * True zurückgibt gibt die Crash Methode auch ein true zurück.
 *
 * @author Ken Kaufmann
 */
public class CrashController
{

    Bumper bumper;          //Def Bumper
    //Die Ifrarotsensoren könnten auch für einen Notstop verwendet werden. Zeit hat aber nicht gereicht zum Programmieren und testen.
    DistanceSensor sensor0; //Def Sensor0
    DistanceSensor sensor1; //Def Sensor1
    DistanceSensor sensor2; //Def Sensor2
    DistanceSensor sensor3; //Def Sensor3
    DistanceSensor sensor4; //Def Sensor4
    DistanceSensor sensor5; //Def Sensor5
    DistanceSensor sensor6; //Def Sensor6
    DistanceSensor sensor7; //Def Sensor7
    DistanceSensor sensor8; //Def Sensor8
    
  /*  DistanceSensor[] sensors = new DistanceSensor[9];
     DistanceSensorArray dsa;
     int laserArrayPos = 1;*/

    private float infraredSafetyDistance = 0f;      //Def Infrarot sicherheits Abstand
    private float frontInfraredSafetyDistance = 0f; //Def Front Infrarot sicherheits Abstand

    private Properties prop;        //Def Persistierung
    private FileInputStream fis;    //Def Input Stream

    public CrashController()
    {
        bumper = new Bumper();          //Instanz Bumper

        /*   ACHTUNG FEHLERHAFT!
         Möglichkeit die Infrarotsensoren in einem Arry zu instanzieren
        
         for (int i = 0; i < sensors.length; i++) {
         sensors[i] = new DistanceSensor();
         }*/
        /* Sensoren werden nun im WayAnalyzer abgerufen.
         sensor0 = new DistanceSensor(); //Instanz Infrarotsensor 0
         sensor1 = new DistanceSensor(); //Instanz Infrarotsensor 1
         sensor2 = new DistanceSensor(); //Instanz Infrarotsensor 2
         sensor3 = new DistanceSensor(); //Instanz Infrarotsensor 3
         sensor4 = new DistanceSensor(); //Instanz Infrarotsensor 4
         sensor5 = new DistanceSensor(); //Instanz Infrarotsensor 5
         sensor6 = new DistanceSensor(); //Instanz Infrarotsensor 6
         sensor7 = new DistanceSensor(); //Instanz Infrarotsensor 7
         sensor8 = new DistanceSensor(); //Instanz Infrarotsensor 8
         */
        /**
         * Zuweisen der Sensornummern
         */
        /* Sensoren werden nun im WayAnalyzer abgerufen.
         sensor0.setSensorNumber(0);
         sensor1.setSensorNumber(1);
         sensor2.setSensorNumber(2);
         sensor3.setSensorNumber(3);
         sensor4.setSensorNumber(4);
         sensor5.setSensorNumber(5);
         sensor6.setSensorNumber(6);
         sensor7.setSensorNumber(7);
         sensor8.setSensorNumber(8);
         */
        // sensors = new DistanceSensor[9]; 
        /* Sensoren werden nun im WayAnalyzer abgerufen.
         prop = new Properties();        //Laden von File via Input Stream
         try
         {

         fis = new FileInputStream("./config/drive.xml");//Instanzeirung des InputStreams auf Pfad "./config/drive.xml"
         prop.loadFromXML(fis);                          //Auslesen von XML File

         } catch (FileNotFoundException ex)
         {
         Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
         } catch (IOException ex)
         {
         Logger.getLogger(CrashController.class.getName()).log(Level.SEVERE, null, ex);
         }

         infraredSafetyDistance = Float.valueOf(prop.getProperty("infraredSafetyDistance"));//Zuweisen des Infrarot Sicherheits Wertes
         frontInfraredSafetyDistance = Float.valueOf(prop.getProperty("frontInfraredSafetyDistance"));//Zuweisen des Front Infrarot Sicherheits Wertes
         */
    }

    /**
     * Überprüft des Status des Bumpers. Sobald der Bumper Kontakt zu einem
     * Hindernis hat gibt diese Methode true zurück.
     *
     * @return "true" wenn wenn Bumper Kontakt mit Objekt
     */
    public synchronized boolean crash()
    {
        return bumper.value();
    }

    /**
     * "infraredSensoring()" wertet acht von neun Infrarot Sensoren aus. Der
     * Frontale Infrarotsensor wird nicht ausgewertet.
     *
     * @return "true" wenn einer der Sensoren den parametrierten Wert
     * unterschreitet, ansonsten "false"
     *
     * @author Ken Kaufmann
     */
    @Deprecated
    public synchronized boolean infraredSensoring()
    {

        boolean stopFromSensors = false;

        /*   ACHTUNG FEHLERHAFT!
         Überprüfung des Arrays mit den instanzeirten Infrarotsensoren auf Distanz
        
         while (laserArrayPos <= 9) {
         sensors[laserArrayPos].setSensorNumber(laserArrayPos);//Zuweisen der Sensornummer

         if (sensors[laserArrayPos].distance() < infraredSafetyDistance) {//Überprüfen der Distanz

         stopFromSensors = true;

         }
         }
         laserArrayPos = 1;
        
         if (sensors[0].distance() < frontInfraredSafetyDistance) {// Frontsensor wird auf eine separarte Distanz überprüft

         stopFromSensors = true;

         }*/
        stopFromSensors = sensor0.distance() < frontInfraredSafetyDistance
                || sensor1.distance() < infraredSafetyDistance
                || sensor2.distance() < infraredSafetyDistance
                || sensor3.distance() < infraredSafetyDistance
                || sensor4.distance() < infraredSafetyDistance
                || sensor5.distance() < infraredSafetyDistance
                || sensor6.distance() < infraredSafetyDistance
                || sensor7.distance() < infraredSafetyDistance
                || sensor8.distance() < infraredSafetyDistance;

        return stopFromSensors;

    }

}
