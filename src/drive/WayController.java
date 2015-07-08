/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.*;
import laser.Laserscanner;
import main.Main;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Ken Kaufmann Der Waycontroller steuert den ganzen Robotinofahrablauf
 * Zudem kommuniziert der Waycontroller per Broker mit der StateMachine
 *
 * Der Waycontroller wird in der Main Klasse instanziert
 *
 * @author Ken Kaufmann
 */
public class WayController implements MqttCallback, Runnable {

    private Coord coordTarget;      //Def Zielkoordinaten
    private Coord machinedirektCoord;//Def Maschinen Input Koordinaten
    private Coord machineCounterPartCoord;//Def Maschine Output Koordinaten
    private Coord actualRobotCoord;  //Def Aktueller Roboterstandpunkt
    private Coord tempActualRobotCoord;
    private Laserscanner ls;        //Def Laser
    private RobotCom com;           //Def Hardware Kommunikation
    private Drive drive;            //Def Driveklasse
    private WayAnalyzer wa;         //Def Wayanalyzer
    private CrashController cc;       //Def Crashcontroller

    private MqttCom mqtt;           //Def Mosquito Broker
    private Properties prop;        //Def Persistierung
    private FileInputStream fis;    //Def InputStream

    private String quest = "awaiting";//Def Aktueller Aufgabenträger
    private String memoryQuest;         //Def Aufgabenspeicher
    private String pathInPos = "/robo/local/pos/inpos"; //Def Link InPos Topic
    private String pathActions = "/robo/local/pos/actions"; //Def Link Action Topic
    private String pathTarget = "/robo/local/pos/target";   //Def Link Target Topic
    private String pathInit = "/robo/local/pos/init";       //Def Link Init Topic
    private String pathTag = "/robo/local/cam/tag";         //Def Link Tag erkennung
    private String mpsPosition = "";                        //Def String für Input oder Output Seiten Merker

    private double x, y, xOnField, yOnField, phi, phiRad, distance, distanceFromFile = 0, InToOutLenghtFromFile = 0, lengthInToOut, infraredSafetyDistance, target, tmpPhiRad;  //Def der Double Datentypen
    private int numInfraredSensor = 1;      //Def der Integer Datentypen
    private boolean enableExploring = false;    //Def der Boolean Datentypen

    public WayController() throws MqttException, IOException {  //Waycontroller Konstruktor
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayController");//Instanz von Broker Kommunikation
        com = new RobotCom();   //Instanz RobotCom Klasse
        com.setAddress(Main.cfg.robotIp);   //setzten von Ip Adresse via config-File
        com.connectToServer();

        prop = new Properties();    //Instanz Persistierung
        try {
            fis = new FileInputStream("./config/drive.xml");//Instanz Input Stream via File-Link
            prop.loadFromXML(fis);  //Laden von File via Input Stream
        } catch (FileNotFoundException ex) {    //Exeption catcher
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        }
        distanceFromFile = Double.valueOf(prop.getProperty("OffsetMaschinIn"));//Auslesen von Positionsabstand zu MPS
        InToOutLenghtFromFile = Double.valueOf(prop.getProperty("InToOutLenghtFromFile"));//Auslesen von Distanz zwischen MPS Input- und Outputpunkt

        ls = Laserscanner.getINSTANCE();  // Instanzierung der aktuellen Laserdaten Singelton  
        wa = new WayAnalyzer();           //Instanz des Wayanalyzers
        drive = new Drive();              //Instanz der Driveklasse
        //drive.temp();
        cc = new CrashController();         //Instanz des Crashcontrollers

        mqtt.setCallback(this, pathTarget);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/pos/target)
        mqtt.setCallback(this, pathActions);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/pos/actions)
        mqtt.setCallback(this, pathInPos);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/pos/inPos)
        mqtt.setCallback(this, pathInit);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/pos/init)
        mqtt.setCallback(this, pathTag);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/pos/init)

        Main.exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);//Parameter für Waycontroller des Scheduler Executer Services

    }

    /**
     * In der Run-Methode wird alles um die eingestellte Scheduler Zeit zyklisch
     * abgearbeitet Die crash Methode wird während jedem Zykluss aufgerufen. Die
     * cc.crash()-Methode wird auf ihren Wert abgefragt. Sobald diese Methode
     * True zurückgibt, fällt der Wycontroller in den Stopp-Zustand Das
     * Aufrags-Case wird nach jedem Durchgang auf änderungen überprüft. Wenn
     * drive.goToTarget() true zurückgibt, wird die Meldung auf den Broker
     * gesendet und der Zustand fällt auf "awaiting" Wenn drive.explore() true
     * zurückgibt wird, die Meldung auf den Broker gesendet und der Zustand
     * fällt auf "awaiting" Wenn drive.toOtherSide() true zurückgibt, wird die
     * Meldung auf den Broker gesendet und der Zustand fällt auf "awaiting" Wenn
     * drive.approach() true zurückgibt, wird die Meldung auf den Broker
     * gesendet und der Zustand fällt auf "awaiting" Wenn drive.backwards() true
     * zurückgibt, wird die Meldung auf den Broker gesendet und der Zustand
     * fällt auf "awaiting" Wenn drive.initCoords() true zurückgibt, wird die
     * Meldung auf den Broker gesendet und der Zustand fällt auf "awaiting" Wenn
     * drive.stop() true zurückgibt wird, diese Methode eine Sekunde ausgeführt.
     */
    @Override
    public void run() { //Run Methode des Schedulers, wird immer nach eingestellter Zeit aufgerufen

        /*
         Die crash Methode wird während jedem Zykluss aufgerufen.
         Sobald die Methode True zurückgibt, fällt der Wycontroller in den Stopp-Zustand
         */
        if (cc.crash()) {
            memoryQuest = quest;    //Der Aktuelle Auftrag zyklisch gespeichert
            quest = "stop";
        }

        switch (quest) {    //Auftrags-Case. Der String "quest" schaltet das case in den richtigen Ablauf
            /*
             Der Auftrag goToTarget gibt der Driveklasse den Auftrag zur Zielkoordinate zu fahren.
             Es wird die Methode "goToTarget" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "goToTarget":

                if (drive.goToTarget()) {
                    try {

                        mqtt.sendString(pathInPos, "target");
                        quest = "awaiting";
                    } catch (MqttException ex) {

                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                break;
            case "goToField":

                if (drive.goToTarget()) {
                    try {

                        mqtt.sendString(pathInPos, "field");
                        quest = "awaiting";
                    } catch (MqttException ex) {

                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                break;
            /*
             Der Auftrag "goToTarget" gibt der Driveklasse den Auftrag das Aktuelle Feld zu erkunden.
             Es wird die Methode "explore" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "explore":

                if (drive.explore()) {
                    try {
                        mqtt.sendString(pathInPos, "mps");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;
            /*
             Der Auftrag "stop" gibt der Driveklasse den Auftrag das Aktuelle Feld zu erkunden.
             Es wird die Methode "stop" der Driveklasse aufgerufen. Dannach wird der Thread um 1 Sekunde gestoppt.
             Wenn der Roboter nicht verfährt, wird der zuletzt aktive Auftrag wieder gesetzt.
             */
            case "stop":

                drive.stop();
                 {
                    System.out.println("stop!");
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    if (drive.goToTarget() == false) {
                        quest = memoryQuest;
                    }
                }
                break;

            case "pause":

                drive.stop();
                System.out.println("stop!");
                break;

            case "play":

                quest = memoryQuest;
                break;
            /*
             Der Befehl "toOtherSide" gibt der Driveklasse den Auftrag die Maschinenseite zu wechseln.
             Es wird die Methode "round" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "calcOtherSide":

                tempActualRobotCoord = drive.actual;//auslesen der aktuellen Roboterkoordinaten

                tmpPhiRad = Math.toRadians(drive.actual.getPhi());//umrechnen des Winkels nach Radiant

                if (drive.actual.getPhi() <= 180) {
                    y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                    x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                    drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() + 180));
                } else {
                    y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                    x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                    drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() - 180));
                }

                /* if (drive.actual.getPhi() < 90 && drive.actual.getPhi() >= 0) {
                 y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                 x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                 drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() + 180));

                 } 
                 Berechnungen von Input zu Output wenn Roboter zwischen 90 bis 180 Grad steht
                 else if (drive.actual.getPhi() < 180 && drive.actual.getPhi() >= 90) {
                 y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                 x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                 drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() + 180));

                 } 
                 Berechnungen von Input zu Output wenn Roboter zwischen 180 bis 270 Grad steht
                 else if (drive.actual.getPhi() < 270 && drive.actual.getPhi() >= 180) {
                 x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                 y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                 drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() - 180));

                 } 
                 Berechnungen von Input zu Output wenn Roboter zwischen 270 bis 360 Grad steht
                 else if (drive.actual.getPhi() < 360 && drive.actual.getPhi() >= 270) {
                 x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                 y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                 drive.setTarget(new Coord(tempActualRobotCoord.getX() + x, tempActualRobotCoord.getY() + y, tempActualRobotCoord.getPhi() - 180));*/
                quest = "toOtherSide";

                break;
            case "toOtherSide":

                if (drive.goToTarget()) {
                    try {
                        mqtt.sendString(pathInPos, "mps");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
                break;

            /*
             Der Auftrag "approach" gibt der Driveklasse den Auftrag die MPS anzufahren und sich dabei auszurichten.
             Es wird die Methode "approach" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "approach":

                if (drive.approach()) {

                    try {
                        System.out.println("approach is true");
                        mqtt.sendString(pathInPos, "belt");
                        //calcInOutCoord(mpsPosition);

                    } catch (MqttException ex)// | IOException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;

            /*
             Der Auftrag "backward" gibt der Driveklasse den Auftrag rüchwärts zu fahren.
             Es wird die Methode "backwards" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "backwards":
                System.out.println("mach backwards");
                if (drive.backwards()) {
                    try {
                        mqtt.sendString(pathInPos, "backwards");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;

            /*
             Der Auftrag "initCoords" gibt der Driveklasse den Auftrag sich in der Einfahrschneise zu positionieren.
             Es wird die Methode "initCoords" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "initCoords":

                if (drive.initPos(ls.getDistances())) {
                    try {

                        mqtt.sendString(pathInit, "coordsSetted");
                        quest = "awaiting";
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;

            /*
             Der Auftrag "awaiting" lässt den Waycontroller abwarten auf einen neuen Auftrag.
             Es wird kein Methode in diesem Zustand aufgerufen
             */
            case "awaiting":
                //Awaiting Command 

                break;

            /*
             Sollte der Broker einen ungültigen Auftrag setzten wird im deafult-Fall
             "fail" auf das Broker Topic zurückgesendet.
             Anschliessend wird der Auftrag auf "awaiting" gesetzt.
             */
            default:

                try {
                    mqtt.sendString(pathActions, "fail");
                } catch (MqttException ex) {;
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                quest = "awaiting";
                break;
        }

    }

    /**
     * Die Methode "calcInOutCord()" berechnet von den aktuellen
     * Roboterkoordinaten mit einer parametrierbaren Distanz den Punkt der Input
     * Seite der MPS. Anschliessend errechnet sie Anhand der Inputkoordinaten
     * den anzufahrenden Punkt der Output Seite der MPS. Nach den Kalkulationen
     * werden die koordinaten per Broker an das entsprechende Topic gesendet.
     * Diese Methode wird für die Exploration benötigt. Damit die berechnungen
     * stimmen muss der Roboter rechtwinklig vor der Input Seite der MPS stehen
     *
     * @param mpsPosition String gibt der Methode die Seite an welcher der
     * Roboter steht
     * @throws IOException
     */
    public void calcInOutCoord(String mpsPosition) throws IOException {

        actualRobotCoord = drive.actual;//auslesen der aktuellen Roboterkoordinaten
        phi = actualRobotCoord.getPhi();//auslesen des aktuellen Winkels
        phiRad = Math.toRadians(drive.actual.getPhi());//umrechnen des Winkels nach Radiant
        xOnField = actualRobotCoord.getX();//auslesen der X-Position
        yOnField = actualRobotCoord.getY();//auslesen der Y-Position
        /*
         Berechnungen wenn Roboter zwischen 0 bis 90 Grad steht
         */

        y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        machinedirektCoord.setX((xOnField - x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        machinedirektCoord.setY((yOnField - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        machinedirektCoord.setPhi(phi);//Setzen von Phi

        /*
         if (phi < 90 && phi > 0) {
         y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         machinedirektCoord.setX((xOnField - x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         machinedirektCoord.setY((yOnField - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         } /*
         Berechnungen zu Input wenn Roboter zwischen 90 bis 180 Grad steht
         else if (phi < 180 && phi > 90) {
         x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         machinedirektCoord.setX((xOnField - x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         machinedirektCoord.setY((yOnField - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         } /*
         Berechnungen zu Input wenn Roboter zwischen 180 bis 270 Grad steht
         else if (phi < 270 && phi > 180) {
         x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         machinedirektCoord.setX((xOnField - x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         machinedirektCoord.setY((yOnField - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
         } /*
         Berechnungen zu Input wenn Roboter zwischen 270 bis 360 Grad steht
         else if (phi < 360 && phi > 270) {
         x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
         machinedirektCoord.setX((xOnField + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machinedirektCoord.setY((yOnField + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         }*/
        machinedirektCoord.setPhi(phi);//Setzen von Phi


        /*
         Berechnungen von Input zu Output wenn Roboter zwischen 0 bis 90 Grad steht
         */
        y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
        x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
        machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
        machineCounterPartCoord.setY((machinedirektCoord.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben

        if (phi <= 180) {

            machineCounterPartCoord.setPhi((phi + 180));
        } else {
            machineCounterPartCoord.setPhi((phi - 180));
        }

        /* if (phi < 90 && phi >= 0) {
         y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
         x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
         machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setY((machinedirektCoord.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setPhi((phi + 180));
         } /*
         Berechnungen von Input zu Output wenn Roboter zwischen 90 bis 180 Grad steht
         else if (phi < 180 && phi >= 90) {
         y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
         x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
         machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setY((machinedirektCoord.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setPhi((phi + 180));
         } /*
         Berechnungen von Input zu Output wenn Roboter zwischen 180 bis 270 Grad steht
         else if (phi < 270 && phi >= 180) {
         x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
         y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
         machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setY((machinedirektCoord.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setPhi((phi - 180));
         } /*
         Berechnungen von Input zu Output wenn Roboter zwischen 270 bis 360 Grad steht
         else if (phi < 360 && phi >= 270) {
         x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
         y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
         machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert subtrahieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setY((machinedirektCoord.getY() - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert subtrahieren und auf Koordinaten Klasse schreiben
         machineCounterPartCoord.setPhi((phi - 180));
         }*/
        System.out.println("send calc coords");
        switch (mpsPosition) {
            case "input":
                try {

                    mqtt.send("/robo/local/pos/input", machinedirektCoord);
                    mqtt.send("/robo/local/pos/output", machineCounterPartCoord);
                } catch (MqttException ex) {
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
            case "output":
                try {
                    mqtt.send("/robo/local/pos/input", machineCounterPartCoord);
                    mqtt.send("/robo/local/pos/output", machinedirektCoord);
                } catch (MqttException ex) {
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
            default:

                break;
        }
    }

    @Override
    public void connectionLost(Throwable thrwbl) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     * Methode Broker Meldungen empfangen Aufträge der State Machine werden
     * durch den Broker empfangen
     *
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /*
         Wenn das Topic auf dem Pfad "target" geschrieben wurde, wird die Zielkoordinate empfangen.
         Diese wird direkt nach dem Empfang an die Driveklasse übergeben.
         */
        if (topic.equals(pathTarget)) {
            try {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordTarget = (Coord) d;
                drive.setTarget(coordTarget);

            } catch (IOException | ClassNotFoundException ex) {
                System.out.println(ex);

            }
        }

        /*
         Wenn das Topic auf dem Pfad "actions" geschrieben wurde, wird ein neuer Auftrag empfangen
         */
        if (topic.equals(pathActions)) {
            if (message.toString().equals("pause")) {
                memoryQuest = quest;
            }
            quest = message.toString();
        }

        /*
         Wenn das Topic auf dem Pfad "tag" geschrieben wurde, wir in ein String mit einer ID empfangen, dieser wird zu einem Integer geparst.
         Je nach dem Was für eine ID erkannt wird wird festgelegt ob der Roboter an einer Input oder Output Position steht
         */
        if (topic.equals(pathTag)) {
            int id;
            id = Integer.parseInt(message.toString());

            if (id == 1 || id == 17 || id == 33 || id == 177 || id == 65 || id == 81 || id == 97 || id == 113 || id == 129 || id == 145 || id == 161 || id == 49)//Input Tag IDs
            {
                mpsPosition = "input";
                System.out.println("id input" + id);

            }
            if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50)//Output Tag IDs
            {
                mpsPosition = "output";
                System.out.println("id output " + id);

            }
        }

    }

    @Override
    public synchronized void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates. 
    }

}
