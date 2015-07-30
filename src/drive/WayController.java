package drive;

import comm.*;
import laser.Laserscanner;
import main.StartUp;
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
public class WayController implements MqttCallback, Runnable
{

    private Coord coordTarget;      //Def Zielkoordinaten
    private Coord machinedirektCoord;//Def Maschinen Input Koordinaten
    private Coord machineCounterPartCoord;//Def Maschine Output Koordinaten
    private Coord repairCoord;
    private Laserscanner ls;        //Def Laser
    private RobotCom com;           //Def Hardware Kommunikation
    private Drive drive;            //Def Driveklasse
    private WayAnalyzer wa;         //Def Wayanalyzer
    private CrashController cc;       //Def Crashcontroller

    private MqttCom mqtt;           //Def Mosquito Broker
    private Properties prop;        //Def Persistierung
    private FileInputStream fis;    //Def InputStream

    private String quest = "awaiting";//Def Aktueller Aufgabenträger
    private String memoryQuest = "awaiting";         //Def Aufgabenspeicher
    private String phase = "empty"; //Def Aktueller Statusträger
    private String pathInPos = "/robo/local/pos/inpos"; //Def Link InPos Topic
    private String pathActions = "/robo/local/pos/actions"; //Def Link Action Topic
    private String pathTarget = "/robo/local/pos/target";   //Def Link Target Topic
    private String pathInit = "/robo/local/pos/init";       //Def Link Init Topic
    private String pathTag = "/robo/local/cam/tag";         //Def Link Tag erkennung
    private String pathPhase = "/robo/local/statemachine/phase";         //Def Link Tag erkennung

    private double x, y, phiRad, distanceFromFile = 0, InToOutLenghtFromFile = 0, tmpPhiRad;  //Def der Double Datentypen

    @SuppressWarnings("LeakingThisInConstructor")

    public WayController() throws MqttException, IOException
    {  //Waycontroller Konstruktor
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "WayController");//Instanz von Broker Kommunikation
        com = new RobotCom();   //Instanz RobotCom Klasse
        com.setAddress(StartUp.cfg.robotIp);   //setzten von Ip Adresse via config-File
        com.connectToServer();

        machinedirektCoord = new Coord();
        machineCounterPartCoord = new Coord();
        repairCoord = new Coord();

        prop = new Properties();    //Instanz Persistierung
        try
        {
            fis = new FileInputStream("./config/drive.xml");//Instanz Input Stream via File-Link
            prop.loadFromXML(fis);  //Laden von File via Input Stream
        } catch (FileNotFoundException ex)
        {    //Exeption catcher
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
        mqtt.setCallback(this, pathPhase);//Anmeldung auf Broker mit Klasse(Waycontroller) und Pfad(/robo/local/refbox/phase)

        StartUp.exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);//Parameter für Waycontroller des Scheduler Executer Services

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
    @SuppressWarnings("static-access")
    public void run()
    { //Run Methode des Schedulers, wird immer nach eingestellter Zeit aufgerufen
        /*
         Die crash Methode wird während jedem Zykluss aufgerufen.
         Sobald die Methode True zurückgibt, fällt der Wycontroller in den Stopp-Zustand
         */
        if (cc.crash())
        {
            memoryQuest = quest;    //Der Aktuelle Auftrag zyklisch gespeichert
            System.out.println("Stop! Crash");
            quest = "stop";
        }

        switch (quest)
        {    //Auftrags-Case. Der String "quest" schaltet das case in den richtigen Ablauf
            /*
             Der Auftrag goToTarget gibt der Driveklasse den Auftrag zur Zielkoordinate zu fahren.
             Es wird die Methode "goToTarget" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "goToTarget":

                if (drive.goToTarget())
                {
                    try
                    {

                        mqtt.sendString(pathInPos, "target");
                        quest = "awaiting";
                    } catch (MqttException ex)
                    {

                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                break;
            case "goToField":

                if (drive.goToTarget())
                {
                    try
                    {

                        mqtt.sendString(pathInPos, "field");
                        quest = "awaiting";
                    } catch (MqttException ex)
                    {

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

                if (drive.explore())
                {
                    try
                    {
                        mqtt.sendString(pathInPos, "mps");
                    } catch (MqttException ex)
                    {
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
                    try
                    {
                        Thread.sleep(1000);
                    } catch (InterruptedException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    if (drive.goToTarget() == false)
                    {
                        quest = memoryQuest;
                    }
                }
                break;

            case "pause":

                drive.stop();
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
                tmpPhiRad = Math.toRadians(drive.actual.getPhi());//umrechnen des Winkels nach Radiant

                if (drive.actual.getPhi() <= 180)
                {
                    y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                    x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                    drive.setTarget(new Coord(drive.actual.getX() + x, drive.actual.getY() + y, drive.actual.getPhi() + 180));
                } else
                {
                    y = (Math.sin(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
                    x = (Math.cos(tmpPhiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
                    drive.setTarget(new Coord(drive.actual.getX() + x, drive.actual.getY() + y, drive.actual.getPhi() - 180));
                }
                quest = "toOtherSide";

                break;
            case "toOtherSide":
            case "goToMPS":

                if (drive.goToTarget())
                {
                    try
                    {
                        mqtt.sendString(pathInPos, "mps");
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }
                break;

            /*
             Der Auftrag "approach" gibt der Driveklasse den Auftrag die MPS anzufahren und sich dabei nach dem Tag
             auszurichten.  Es wird die Methode "approach" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "approach":

                switch (phase)
                {
                    /*
                     Während der Explorations-Phase werden die Koordinaten der optimalen Anfahrtsposition berechnet
                     sobald drive.approach(0) "true" zurück gibt.
                     */
                    case "EXPLORATION":

                        if (drive.approach(0))
                        {

                            try
                            {

                                calcInOutCoord();

                                mqtt.sendString(pathInPos, "belt");

                            } catch (MqttException | IOException ex)
                            {
                                Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                            }
                            quest = "awaiting";
                        }
                        break;
                    /**
                     * Während der Produktions-Phase werden die Koordinaten des
                     * gepeicherten Punktes auf die Aktuelle Position
                     * umgerechnet sobald drive.approach(0) "true" zurück gibt.
                     */
                    case "PRODUCTION":
                        if (drive.approach(0))
                        {

                            calcActCoord();

                            try
                            {
                                mqtt.sendString(pathInPos, "belt");

                            } catch (MqttException ex)
                            {
                                Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                            }
                            quest = "awaiting";
                        }

                        break;
                    /*
                     Deafult-Fall wenn keine Phase bekannt ist
                     */
                    default:
                        phase = "empty";
                        System.out.println("Invalid Case in WayController, No Phase avaiable: " + phase);
                        break;
                }
                break;

            /**
             * Der Auftrag "approach.1" gibt der Driveklasse den Auftrag die MPS
             * anzufahren und sich dabei der ersten Offsetposition auszurichten.
             * Es wird die Methode "approach" der Driveklasse aufgerufen. Sobald
             * diese den Wert "true" zurück gibt, wird der Auftrag zu "abwarten"
             * geschaltet und es wird per Broker das Feedback gesendet
             */
            case "approach.1":

                if (drive.approach(1))
                {

                    try
                    {
                        mqtt.sendString(pathInPos, "belt.1");

                    } catch (MqttException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;
            /**
             * Der Auftrag "approach.2" gibt der Driveklasse den Auftrag die MPS
             * anzufahren und sich dabei der zweiten Offsetposition
             * auszurichten. Es wird die Methode "approach" der Driveklasse
             * aufgerufen. Sobald diese den Wert "true" zurück gibt, wird der
             * Auftrag zu "abwarten" geschaltet und es wird per Broker das
             * Feedback gesendet
             */
            case "approach.2":

                if (drive.approach(2))
                {

                    try
                    {
                        mqtt.sendString(pathInPos, "belt.2");

                    } catch (MqttException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;
            /**
             * Der Auftrag "approach.3" gibt der Driveklasse den Auftrag die MPS
             * anzufahren und sich dabei der dritten Offsetposition
             * auszurichten. Es wird die Methode "approach" der Driveklasse
             * aufgerufen. Sobald diese den Wert "true" zurück gibt, wird der
             * Auftrag zu "abwarten" geschaltet und es wird per Broker das
             * Feedback gesendet
             */
            case "approach.3":

                if (drive.approach(3))
                {

                    try
                    {
                        mqtt.sendString(pathInPos, "belt.3");

                    } catch (MqttException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }

                break;
                
            /**
             * Der Auftrag "approach.4" gibt der Driveklasse den Auftrag die MPS
             * anzufahren und sich dabei der vierten Offsetposition
             * auszurichten. Es wird die Methode "approach" der Driveklasse
             * aufgerufen. Sobald diese den Wert "true" zurück gibt, wird der
             * Auftrag zu "abwarten" geschaltet und es wird per Broker das
             * Feedback gesendet
             */
            case "approach.4":

                if (drive.approach(4))
                {

                    try
                    {
                        mqtt.sendString(pathInPos, "belt.4");

                    } catch (MqttException ex)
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
                if (drive.backwards())
                {
                    try
                    {
                        mqtt.sendString(pathInPos, "backwards");
                    } catch (MqttException ex)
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
            case "tagNotFound":
                if (drive.backwards())
                {
                    try
                    {
                        mqtt.sendString(pathInPos, "backwards2");
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "mps";
                }

                break;

            /*
             Der Auftrag "initCoords" gibt der Driveklasse den Auftrag sich in der Einfahrschneise zu positionieren.
             Es wird die Methode "initCoords" der Driveklasse aufgerufen. Sobald diese den Wert "true"
             zurück gibt, wird der Auftrag zu "abwarten" geschaltet und es wird per Broker das Feedback gesendet
             */
            case "initCoords":

                if (drive.initPos(ls.getDistances()))
                {
                    try
                    {

                        mqtt.sendString(pathInit, "coordsSetted");
                        quest = "awaiting";
                    } catch (MqttException ex)
                    {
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
                System.out.println("Invalid Case in WayController, no quest avaiable: " + quest);
                quest = "awaiting";
                break;
        }

    }

    /**
     * Die Methode "calcInOutCord()" berechnet von den aktuellen
     * Roboterkoordinaten mit einer parametrierbaren Distanz den Punkt der Input
     * Seite der MPS. Anschliessend errechnet sie Anhand der Inputkoordinaten
     * den anzufahrenden Punkt der Output Seite der MPS. Nach den Kalkulationen
     * werden die Koordinaten per Broker an das entsprechende Topic gesendet.
     * Diese Methode wird für die Exploration benötigt. Damit die berechnungen
     * stimmen muss der Roboter rechtwinklig vor der Input Seite der MPS stehen
     *
     * @throws IOException
     */
    public void calcInOutCoord() throws IOException
    {

        phiRad = Math.toRadians(drive.actual.getPhi());//umrechnen des Winkels nach Radiant

        /*
         Trigonometrische berechnungen für den Punkt auf der selben Maschinenseite auf welcher der Roboter steht
         */
        y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        machinedirektCoord.setX((drive.actual.getX() - x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        machinedirektCoord.setY((drive.actual.getY() - y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        machinedirektCoord.setPhi(drive.actual.getPhi());//Setzen von Phi

        /*
         Trigonometrische berechnungen für den Punkt auf der gegenüberliegenden Maschinenseite
         */
        y = (Math.sin(phiRad) * InToOutLenghtFromFile);//Errechnen der Y-Achsen Distanz von Input Position zu Output Position
        x = (Math.cos(phiRad) * InToOutLenghtFromFile);//Errechnen der X-Achsen Distanz von Input Position zu Output Position
        machineCounterPartCoord.setX((machinedirektCoord.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert addieren und auf Koordinaten Klasse schreiben
        machineCounterPartCoord.setY((machinedirektCoord.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert addieren und auf Koordinaten Klasse schreiben

        /*
         Bei der gegenüberliegenden Seite muss der Winkel "Phi" um 180° gedreht werden.
         Wenn Phi kleiner als 180° werden 180° addiert.
         Wenn Phi grösser als 180° werden 180° subtrahiert.
         Dies weil der der Integer keine Winkel kennt.
         */
        if (drive.actual.getPhi() <= 180)
        {

            machineCounterPartCoord.setPhi((drive.actual.getPhi() + 180));
        } else
        {
            machineCounterPartCoord.setPhi((drive.actual.getPhi() - 180));
        }

        /*
         Senden der berechneten Koordinaten auf die Entsprechenden Topics
         */
        try
        {

            mqtt.send("/robo/local/pos/input", machineCounterPartCoord);// Gegenüberliegende Koordinaten zu "input"
            mqtt.send("/robo/local/pos/output", machinedirektCoord);// Aniegende Koordinaten zu "Output"
        } catch (MqttException ex)
        {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * Die Methode "calcActCoord()" berrechnet von den gespeicherten Koordinaten
     * der Input und Output Seiten der MPS und der aktuellen Koordinaten der
     * Drehgeber, die wirkliche Position. Dies um die Drehgeber Abweichungen zu
     * korrigieren.
     */
    public void calcActCoord()
    {

        phiRad = Math.toRadians(coordTarget.getPhi());//umrechnen des Winkels nach Radiant

        /*
         
         */
        y = (Math.sin(phiRad) * distanceFromFile);//Errechnen der Y-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        x = (Math.cos(phiRad) * distanceFromFile);//Errechnen der X-Achsen Distanz von aktuellem Punkt zu Zielpunkt
        repairCoord.setX((coordTarget.getX() + x));//Aktuelle Errechntete X-Achsen Distanz von aktuellem X-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        repairCoord.setY((coordTarget.getY() + y));//Aktuelle Errechntete Y-Achsen Distanz von aktuellem Y-Achsen Wert abziehen und auf Koordinaten Klasse schreiben
        repairCoord.setPhi(coordTarget.getPhi());//Setzen von Phi
        drive.pc.setPos(repairCoord);

    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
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
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /*
         Wenn das Topic auf dem Pfad "target" geschrieben wurde, wird die Zielkoordinate empfangen.
         Diese wird direkt nach dem Empfang an die Driveklasse übergeben.
         */
        if (topic.equals(pathTarget))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordTarget = (Coord) d;
                drive.setTarget(coordTarget);

            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }

        /*
         Wenn das Topic auf dem Pfad "actions" geschrieben wurde, wird ein neuer Auftrag empfangen
         */
        if (topic.equals(pathActions))
        {
            if (message.toString().equals("pause"))
            {
                /*
                 Wenn Pause empfangen wird, wird der aktuelle Auftrag gespeichert,
                 und das System in Pausiert.
                 Anschliessend wird Auftrg zugewiesen
                 */
                memoryQuest = quest;
            }
            quest = message.toString();
        }

        /*
         Überprüfen  auf aktuelle Phase
         */
        if (topic.equals(pathPhase))
        {

            phase = message.toString();
        }

    }

    @Override
    public synchronized void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates. 
    }

}
