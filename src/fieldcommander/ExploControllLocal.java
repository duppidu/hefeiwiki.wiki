/**
 * Diese Klasse behandelt die Explorations-Phase des Spiels. Aufgerufen wird die
 * Klasse von der State Machine. Die Klasse stellt im Ablauf der
 * Explorationphase ein zentrales Kommunikationsglied zwischen den Klassen
 * Refbox, Waycontroller StateMachine, Marker-, LampDetection und den Anderen
 * Robotinos dar. Es werden fix einprogrammierte Ziele an die entsprechenden
 * Robis gesendet. Damit wird die Suche der MPS beschleunigt und verhindert,
 * dass zwei Robis am selbern Ort suchen. Zudem werden die Angefahrenen und
 * erkannten MPS Daten gespeichert und Übermittelt.
 */
package fieldcommander;

import cam.Lamps;
import comm.MqttCom;
import drive.Coord;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.LogFact;
import main.StartUp;

/**
 * @author Felix Bärtschi, Lukas Hofmann implements MqttCallback - Interface
 * Wird erzwungen durch den Einsatz von x.setCallback implements Runnable -
 * Interface wird durch das verwenden eines Schedulers erzwungen.
 *
 *
 */
public class ExploControllLocal implements MqttCallback, Runnable {

    //Variable Section
    String actualRef;//
    Coord coordIn;//Koordinaten von Inputseite der Maschine
    Coord coordOut;//Koordinaten der Output seite der Maschine
    Coord nextTarget;//Senden von nexter Kordinate
    String inPos;//
    public static String[] actParts;
    //Coord[] refbZone = new Coord[12];//Wir erhalten 12 Zonen, in denen sich unsere Maschinen befinden könnten.
    private int workNr = 1;//Aktueller Arbeitsschritt.
    private int idNr;//ID vom TAG gewandelt.
    private Lamps lamps;//Farben der Lampen.
    private int oldId = 22345;//Darf nicht 0 sein, ist zum Vergleich der ID's, dass nicht 2X gespeichert wird.      
    private boolean sendRefb = false; //Bei true, senden von Koordinaten und Befehl zum fahren.
    private boolean sendM = false;//Bei true, speichern der Maschine.
    private boolean sendMap = true;//Senden von HashMap Machine an Main Broker zur Sicherung
    private boolean sendNext = false; //Senden von nächster Zone. Fals keine Maschine gefunden wurde.
    private boolean getNext = false; //Senden von Robot Ip um den Nächsten Job zu erhalten
    private boolean statemInit = false;//
    private static org.apache.log4j.Logger ExLocLog;

    //MQTT Section
    MqttCom mqtt;
    MqttCom mq;
    //MQTT Topics Deklarieren
    private final String PATHSTATEM = "/robo/local/statemachine/zones";//
    private final String PATHACTIONS = "/robo/local/pos/actions";//Sendet neue Koordinaten die anzufahren sind.
    private final String PATHINPOS = "/robo/local/pos/inpos";//Abfangen der Nachricht, wann der Robi in Position ist
    private final String PATHNEWTARGET = "/robo/local/pos/target";//Empfangen der Nachricht einer neuen Zielanfrage für den Robi
    private final String PATHTAG = "/robo/local/cam/tag";//Empfangen des Erkannten Tags
    private final String PATHCOLOR = "/robo/local/cam/color";//Empfangen der dedectierten Lampensäule (Farbe)
    private final String PATHPOSIN = "/robo/local/pos/input";//Eintreffen der Inputkoordinaten der Explorierten Maschine.
    private final String PATHPOSOUT = "/robo/local/pos/output";//Eintreffen der Outputkoordinate der Explorierten Maschine
    private final String PAHTREFMACHINE = "/robo/local/refbox/machines";//Senden von Maschinen an Main Broker
    private final String PATHMACHINECOMP = "/field/complete/machine";//Entgegennehmen der Eplorierten Maschinen von den anderen Robis
    private final String PATHMAPMACHINE = "/field/map/machine";//Senden von allen Maschinen, wen alle erkannt wurden.
    private final String PATHNEWJOB = "/robo/local/explo/newjob";//Empfangen von neuem Job
    private final String PATHGETJOB = "/field/explo/getjob";//Senden von neuer Jobanfrage an Master Computer
    private final String PATHMQTTUSER = "ExploControll"+main.StartUp.cfg.roboNr;

    //Banötigte instanzen werden erstellt.
    Zones z = new Zones();
    Mps m = new Mps();

    /**
     * ExploControll Class Lisents to different Topics on a MQTT Brocker each
     * time a message arrives messageArrived(String topic, MqttMessage message)
     * gets Callet with if (topic.equals("Topic")) you can check on witch topic
     * the Message arrived.
     *
     * then the different Messages ar followed by different Actions
     *
     */
    public ExploControllLocal() throws MqttException {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", PATHMQTTUSER);
        mq = new MqttCom("tcp://" + StartUp.cfg.mqttBrokerIp + ":1883", PATHMQTTUSER);
        ExploControllLocal.ExLocLog = LogFact.getFieldcommander();// Logger
        try {
            /**
             * Local Callback Mit dem x.setCallback wird definiert, wer welchen
             * Topics zuhört. Das This in der Klammer definiert, wer die
             * Nachrichten erhält. Der hintere String definiert auf das zu
             * hörende Topic.
             */
            
            mqtt.setCallback(this, PATHINPOS);
            mqtt.setCallback(this, PATHSTATEM);
            mqtt.setCallback(this, PATHNEWTARGET);
            mqtt.setCallback(this, PATHTAG);
            mqtt.setCallback(this, PATHCOLOR);
            mqtt.setCallback(this, PATHPOSIN);
            mqtt.setCallback(this, PATHPOSOUT);
            mqtt.setCallback(this, PATHACTIONS);
            mqtt.setCallback(this, PATHNEWJOB);
            /**
             * Field Callback
             */
            mq.setCallback(this, PATHMACHINECOMP);
            
        } catch (MqttException ex) {
            //Gibt allfällige exceptions aus.
            ExLocLog.error("Callback Exception", ex);
        }
        //Scheduler im allgemeinen Pool starten.
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
        
    }

    /**
     * In dieser Klasse mussten wir eine Run Methode einfügen, weil aus der
     * Methode messageArrived() nicht gesendet werden kann. Wird es doch
     * gemacht, fällt die gesammte Klasse in einen Error, welcher nur durch
     * einen Neustart behoben werden kann.
     */
    @Override
    public void run() {
        /**
         * Ist die Message Backwards auf dem Topic PathActions eingetroffen,
         * wird sendM true. Damit wird die Methode saveMachine() aufgerufen und
         * die erhaltenen Attribute wie: -Lampen -Coordianten -ID zu speichern.
         * Danach wird ein System Out aufgerufen um den Speichervorgang im
         * Terminal anzuzeigen. Am ende, wird die Boolean sendM auf false
         * gesetzt um nur 1 mal die Infos zu senden.
         */
        if (sendM) {
            try {
                
                saveMachine();//Speichern der Maschine.
                ExLocLog.debug("Saved A Machine into the Map  ID In: " + idNr + "|ID Out: " + (idNr - 1) + " |CoordIn: " + coordIn.toString() + " |CoordOut: " + coordOut.toString() + " |Lamps: " + lamps.toString());
                sendM = false;
            } catch (MqttException ex) {
                ExLocLog.error("MQTT Exception SaveMachine ", ex);
            }
        }
        /**
         * Wird die Boolean sendRefb auf true gesetzt wird auf den topic
         * PathNewTarget mithilfe der jobHandler() methode ein neues Ziel
         * gesetzt und mit goToField auf dem Topic PathActions das Fahren
         * ausgelöst zum schluss wird noch die Boolean sendRefb wider auf false
         * gesetzt um nur 1 mal die Infos zu senden
         */
        if (sendRefb && statemInit) {
            try {
                mqtt.send(PATHNEWTARGET, nextTarget);
                mqtt.sendString(PATHACTIONS, "goToField");
                ExLocLog.debug("Sende neues Target und go to Field");
                sendRefb = false;
            } catch (MqttException ex) {
                ExLocLog.error("MQTT Exception Neues Feld Senden", ex);
            }
        }

        /**
         * Sobald die HashMap Machine voll ist, wird die komplette HashMap an
         * den Main Broker retained gesendet (zur Sicherung).
         *
         */
        if (sendMap && (m.hmMachine.size() >= 12)) {
            try {
                /**
                 * Sobald die alle Maschinen gefunden wurden, wird die theoretische Position für die zusätzlichen Base Stationen gespeichert
                 */
                Mps.hmMachine.put("CS1In1", Mps.hmMachine.get("CS1In"));
                Mps.hmMachine.put("CS1In2", Mps.hmMachine.get("CS1In"));
                Mps.hmMachine.put("CS1In3", Mps.hmMachine.get("CS1In"));
                
                Mps.hmMachine.put("CS2In1", Mps.hmMachine.get("CS2In"));
                Mps.hmMachine.put("CS2In2", Mps.hmMachine.get("CS2In"));
                Mps.hmMachine.put("CS2In3", Mps.hmMachine.get("CS2In"));
                
                mq.send(PATHMAPMACHINE, (Serializable) m.hmMachine, 1, true);
                ExLocLog.debug("Senden von hmMachine zum Speichern an Main Broker");
                System.out.println(m.hmMachine.toString());
                sendMap = false;//Stopen vom senden der HM
            } catch (MqttException ex) {
                ExLocLog.error("MQTT Exception SendHashMap", ex);
            }
        }
        /**
         * Sobald das auf dem Topic PATHINPOS die Nachricht
         * back oder next ankommt, wird Über den Zentralen Broker ein
         * neues Feld zum erkunden angefordert. Das neue Feld wird von der
         * ExploContorllMain klasse an den Robotino zurück gesendet.
         * 
         */
        if (getNext) {
            try {
                mq.sendString(PATHGETJOB, "" + main.StartUp.cfg.roboNr);
                getNext = false;
            } catch (MqttException ex) {
                ExLocLog.debug("MQTT get Job Excetption", ex);
            }
        }     
    }

    /**
     * Diese Methode wird immer aufgerufen, wenn auf einem x.setCallback
     * subscribten Topic eine Nachricht gesendet wird. Bei dem Aufruf wird immer
     * der entsprechende Topic Name und die Nachricht übergeben.
     *
     * @param topic -Topic on witch the message is transmitted
     * @param message -Message Transmitted on the Broker
     * @throws Exception -MQTT Error
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        switch (topic) {
            
            case PATHINPOS:
                /**
                 * Wird auf dem Topic PathInPos backwards gesendet, so wird die
                 * Boolean sendRefb auf true gesetzt. Damit wird das nächste
                 * Ziel gesendet.
                 *
                 */
                if (message.toString().equals("backwards")) {
                    
                    getNext = true;
                    ExLocLog.debug("Message get next coord from InPos Topic");
                }
                if (message.toString().equals("next")) {
                    
                    getNext = true;
                    ExLocLog.debug("Message get Next Coord from InPos Topic");
                    
                }
                break;
            
            case PATHACTIONS:
                /**
                 * IF Message backwards Arrived from Path actions, wird die
                 * Boolean sendM auf true gesetzt. Damit wird die Maschine
                 * gespeichert.
                 */
                if (message.toString().equals("backwards"))//Message: wartet auf neuer Befehl
                {
                    ExLocLog.debug("Message Backwards from Actions Topic ");
                    sendM = true;
                }
                break;
            
            case PATHTAG:
                /**
                 * IF Message Arrived from PathTag wird die ID gespeicher. Um
                 * die Maschine zu ergänzen.
                 */
                idNr = Integer.parseInt(message.toString());
                ExLocLog.debug("Tag Recieved: " + idNr);
                break;
            
            case PATHCOLOR:
                /**
                 * IF Message Arrived from PathColor wird die erkannte Lampe mit
                 * ihren zuständen gespeichert. Um die Maschine zu ergänzen.
                 */
                try {
                    ObjectInputStream o = new ObjectInputStream(b);
                    Serializable d = (Serializable) o.readObject();
                    lamps = (Lamps) d;
                    ExLocLog.debug("Lamp Recieved: " + lamps.toString());
                    
                } catch (IOException | ClassNotFoundException ex) {
                    System.out.println(ex);
                    
                }
                break;
            
            case PATHPOSIN:
                /**
                 * IF Message Arrived from PathPosIn vom Wayanalyzer, werden die
                 * Input Koordinaten der aktuellen Maschine gespeichert.
                 */
                try {
                    ObjectInputStream o = new ObjectInputStream(b);
                    Serializable d = (Serializable) o.readObject();
                    coordIn = (Coord) d;
                    ExLocLog.debug("Input Coords Recieved: " + coordIn.toString());
                } catch (IOException | ClassNotFoundException ex) {
                    ExLocLog.error("MQTT coordIn Exception", ex);
                    
                }
                break;
            
            case PATHPOSOUT:
                /**
                 * IF Message Arrived from PathPosOut vom Wayanalyzer werden die
                 * Output Koordinaten der aktuellen Maschine gesendet.
                 */
                try {
                    ObjectInputStream o = new ObjectInputStream(b);
                    Serializable d = (Serializable) o.readObject();
                    coordOut = (Coord) d;
                    ExLocLog.debug("Output Coords Recieved: " + coordOut.toString());
                } catch (IOException | ClassNotFoundException ex) {
                    ExLocLog.error("MQTT CoordOUt Exception", ex);
                }
                break;
            
            case PATHMACHINECOMP:
                /**
                 * IF Message Arrived from Path Machine. Die erkannten und
                 * gesendeten Maschinen werden hier entgegengenommen und
                 * gespeichert
                 */
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                saveMachine((Mps) d);//Speichert die empfangene Maschine in HM
                ExLocLog.debug("Machine From Broker Recieved: " + ((Mps) d).toString());
                break;
                
            case PATHNEWJOB:
                ExLocLog.debug("New Job Recieved: ");
                nextTarget = z.getCoord(Integer.parseInt(message.toString()));
                ExLocLog.debug("New Job Converted to Coords: "+nextTarget);
                sendRefb = true;
                break;
                
            case PATHSTATEM:
                if (message.toString().equals("start"))
                {
                    statemInit = true;
                    ExLocLog.debug("Start Command from Statemachine Recieved");
                }
                
                break;
            default:
                ExLocLog.error("Message Arrive in Default Case MSG: " + message.toString());
                break;
        }
    }

    /**
     * Von dem Interface MqttCallback erzwungene Methode.
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl) {
        ExLocLog.error("MQTT Connection Lost");
    }

    /**
     * Vom Interface MqttCallback erzwungene Methode
     *
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }


    /**
     * Die Methode saveMachine() speichert die erkannten daten als Maschine in
     * einer HashMap ab zudem wird aus den erkannten daten die Rückseite der
     * Maschine generiert mit dem machineSecondSideGeneartor() welcher auch die
     * Lampen auf einen Definierten wert setzt die generierten Maschinen werden
     * zudem an den Master Broker gesendet um die anderen HashMaps mit diesen
     * Maschinen zu komplettieren Integriert ist auch eine überprüfung die das
     * speichern von gegnerischen Maschinen verhindert!
     *
     * @throws MqttException
     */
    public void saveMachine() throws MqttException {
        
        if (oldId != idNr)//ueberprueft ob es wirklich eine neue Maschine ist
        {
           
            Mps machineOut = new Mps(coordOut, lamps, idNr);
            Mps machineIn = new Mps(coordIn, new Lamps(false, false, false, false, false, false), idNr - 1);//Achtung DS Out wird ID als 80 geschrieben. 80 giebt es nicht. Nicht schlimm DSOUT wird nie verwendet.
            // Machine machineOut = m.machineSecondSideGenerator(idNr, coordOut);

            if (("Cyan".equals(StartUp.cfg.teamColor)) && (m.ifCyan(idNr)))//Testet ob erhaltene ID zu unserer Farbe gehört(Cyan)
            {
                try {
                    m.fill(machineIn);//Speichern von Maschine In in HM
                    m.fill(machineOut);//Speichern von Maschine Out in HM
                    mq.send(PATHMACHINECOMP, machineOut);//Senden von Machine Out an Main Broker
                    mq.send(PAHTREFMACHINE, machineOut);//Senden von Maschine Out an Main Broker (Refbox)
                    Thread.sleep(500);
                    mq.send(PATHMACHINECOMP, machineIn);//Senden von Maschine In an Main Broker
                    oldId = idNr;//Aktuelle ID in alte ID schreiben
                    ExLocLog.debug("Cyan > Machine Input Side: " + machineIn.toString() + " Machine Output Side: " + machineOut.toString());
                } catch (InterruptedException ex) {
                    Logger.getLogger(ExploControllLocal.class.getName()).log(Level.SEVERE, null, ex);
                }
            } else if (("Magenta".equals(StartUp.cfg.teamColor)) && !(m.ifCyan(idNr)))//Testet ob erhaltene ID zu unserer Farbe gehört(Magenta)
            {
                try {
                    m.fill(machineIn);//Speichern von Maschine In in HM
                    m.fill(machineOut);//Speichern von MAschine Out in HM
                    mq.send(PATHMACHINECOMP, machineOut);//Senden von Machine Out an Main Broker
                    mq.send(PAHTREFMACHINE, machineOut);//Senden von Maschine Out an Main Broker (Refbox)
                    Thread.sleep(500);
                    mq.send(PATHMACHINECOMP, machineIn);//Senden von Machine In an Main Broker
                    oldId = idNr;//Aktuelle ID in alte ID schreiben
                    ExLocLog.debug("Magenta > Machine Input Side: " + machineIn.toString() + " Machine Output Side: " + machineOut.toString());
                } catch (InterruptedException ex) {
                    Logger.getLogger(ExploControllLocal.class.getName()).log(Level.SEVERE, null, ex);
                }
                
            } else {
                ExLocLog.debug("Enemy Machine Detected");
            }
            
        }
        
    }

    /**
     * Überlagerte saveMachine() Methode um alle auf dem MQTT ankommenden
     * maschinen in der HashMap zu speichern
     *
     * @param machine -Obiekt Maschine zum Speichern in der HashMap vom MQTT
     * erhalten
     * @throws MqttException
     */
    public void saveMachine(Mps machine) throws MqttException {
        m.fill(machine);
    }

    /**
     * Main Methode zum Stand alone Testen des Programm Teils Darin sind einige
     * Codezeilen zum Testen der einzelnen Klasse welche sonst nicht gebraucht
     * werden
     *
     * @param args
     * @throws MqttException
     * @throws Exception
     */
    public static void main(String[] args) throws MqttException, Exception {
        // ExploControll ex = new ExploControll();

        Coord coordIn = new Coord(32, 32, 90);
        Coord coordOut = new Coord(40, 40, 180);
        Lamps lamps = new Lamps(false, false, false, true, true, false);
        /* ex.idNr=1;
         ex.coordIn=new Coord(32,32,90);
         ex.coordOut=new Coord(40,40,180);
         ex.lamps=new Lamps(false,false,false,true,true,true);
         */

        //erhalten Zonen ab Brocker
        MqttCom mqttc = new MqttCom("tcp://172.20.0.2:1883", "MainExplo");
        mqttc.sendString("/robo/local/cam/tag", "1");//sende von input Tag ID
        mqttc.send("/robo/local/pos/input", coordIn);//
        mqttc.send("/robo/local/pos/output", coordOut);//
        mqttc.send("/robo/local/cam/color", lamps);//

        mqttc.sendString("/robo/local/pos/actions", "backwards");//befehl zum speichern der Maschine

        // ex.saveMachine();
        Thread.sleep(2000);
        System.out.println("ID: " + Mps.hmMachine.get("CS1In").getId());
        System.out.println("Coord: " + Mps.hmMachine.get("CS1In").getCoord());
        System.out.println("Lamps: " + Mps.hmMachine.get("CS1In").getLamps());
        
        System.out.println("ID: " + Mps.hmMachine.get("CS1Out").getId());
        System.out.println("Coord: " + Mps.hmMachine.get("CS1Out").getCoord());
        System.out.println("Lamps: " + Mps.hmMachine.get("CS1Out").getLamps());

        //mqttc.send("/robo/local/pos/inpos", "field");
        //mqttc.send("/robo/local/refbox/zones", "-Z6-Z2-Z3-Z4-Z5-Z7");
        // mqttc.send("/robo/local/pos/actual", new Coord(32, 32, 90));
        //Thread.sleep(1000);
        //mqttc.send("/robo/local/cam/color", new Lamps(true, true, false, true, false, true));
        //  mqttc.send("/robo/local/cam/tag", "1");
        //mqttc.send("/robo/local/pos/inpos", "test");
//        System.out.println(Machine.hmMachine.get("CS1In").getCoord());
        // ex.jobHandler();*/
    }
}
