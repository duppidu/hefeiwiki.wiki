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
import rec.robotino.api2.Bumper;
import rec.robotino.api2.DistanceSensor;
//import rec.robotino.api2.DistanceSensorArray;

/**
 * Die Klasse CrashControll ist die Schnittstelle zu den Infrarot-Sensoren und
 * Bumper. Sie wertet die Signale des Infrarotsensoren und das Bumpersignal aus.
 * Sobald der Bumper unter Druck steht wird ein "true" zurückgegeben. Es werden
 * acht Infrarotsensoren ausgewertet. Der Infrarot Sensor wird mit einem
 * parametrierbaren Wert verglichen. Wird dieser Wert unterschritten, wird ein
 * "true" zurückgegeben.
 *
 * @author Ken Kaufmann
 */
public class CrashController
{

    Bumper bumper;          //Def Bumper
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
         Zuweisen der Sensornummern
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
        // sensors = new DistanceSensor[9]; 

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

    }

    /**
     * Die Methode "crash()" ruft die Methoden "bumperControll()" und
     * "infraredSensoring()" auf und wertet diese dann aus. Wenn eine der beiden
     * aufgerufenen Methoden "true" zurückgibt, gibt "crash()" ebenfalls "true"
     * zurück.
     *
     * @return "true" wenn wenn Bumper = "true" oder Infrarot = "true"
     */
    public synchronized boolean crash()
    {
        boolean stop;
        if (bumperControl())//|| infraredSensoring()) {
        {
            stop = true;
        } else
        {
            stop = false;
        }
        return stop;
    }

    /**
     * "bumperControl()" wertet den Bumper aus.
     *
     * @return "true" wenn Bumper unter Druck, "false" wenn Bumper unbetätigt.
     */
    public synchronized boolean bumperControl()
    {
        boolean stopFromBumper;
        if (bumper.value())
        {

            stopFromBumper = true;

        } else
        {
            stopFromBumper = false;
        }
        return stopFromBumper;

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

        /*
         if (sensor0.distance() < frontInfraredSafetyDistance) {

         stopFromSensors = true;

         }

       

         if (sensor1.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

  

         if (sensor2.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

      

         if (sensor3.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

       

         if (sensor4.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

      

         if (sensor5.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

       

         if (sensor6.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

        

         if (sensor7.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }

       

         if (sensor8.distance() < infraredSafetyDistance) {

         stopFromSensors = true;

         }*/
        return stopFromSensors;

    }

}
