
package Master;

import comm.MqttCom;
import fieldcommander.Mps;
import fieldcommander.Zones;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import main.LogFact;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Handelt alle Übergeordneten/Kordinativen Aufgaben die in der Explorationsphase statfinden.
 * Diese Klasse wird auf dem Maincomputer (nicht auf einem Robotino) aufgerufen.
 * 
 * Von der Refbox gesendeten ExplorationsZonen werden in einem Array gespeichrt, so dass es Sortiert werden kann.
 * Diverse Felder bekommen höhere Prioritäten, damit diese früher als andere Zonen Exploriert werden.
 * 
 * Zudem dient die Klasse ExploControllMain  dazu, den Robotinos bei anfrage auf einem
 * Bestimmten MQTT Topic eine neue Nummer eines zu entdeckenden Feldes
 * zu Senden. die Felder werden werden auf einen MQTT Topic
 * Übermittelt.
 * 
 *
 *
 * @author Lukas Hofmann, Felix Bärtschi
 */
public class ExploControllMain implements MqttCallback, Runnable {

    private Boolean sendExploJobRobi1 = false;//Bei true wird im run() eine Jobanfrage von Robi 1 gesendet
    private Boolean sendExploJobRobi2 = false;//Bei true wird im run() eine Jobanfrage von Robi 2 gesendet
    private Boolean sendExploJobRobi3 = false;//Bei true wird im run() eine Jobanfrage von Robi 3 gesendet
    private Boolean recievedZones = false;//Befehl zum Splitet der erhaltenen Zonen der Refbox
    private String Zone;//Sendet die Anzufahrende Zone dem Robi (neuer Job)
    private String actualRef;//Speichern von gesplitteten Zonen von RefBox
    private String[] actParts;//Speichern der erhaltenen Zonen von RefBox in Array (zum Sortieren vorbereiten)

    //Banötigte instanzen werden erstellt.
    Zones z = new Zones();
    Mps m = new Mps();

    //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    private final String PATHMWTTUSER = "ExploControllMain";//Username für Broker
    private final String PATHNEWEXPLOJOB = "/robo/local/explo/newjob";//Robi 1
    private final String PATHNEEDEXPLOJOB = "/field/explo/getjob";// Auf dieses Topic werden von den Robis anfragen für neue JExplorations Jobs gesendet.
    private final String PATHZONE = "/field/refbox/zones";//Erhaltene Zonen von Refbox

    private String ipMaster;//IP von Master PI
    private String ipRobi1;//IP von Robi 1
    private String ipRobi2;//IP von Robi 2
    private String ipRobi3;//IP von Robi 3

    static List<String> exploJobs = new ArrayList<>();//Speichern von allen Explorations Jobs

    private static org.apache.log4j.Logger ecm;

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ExploControllMain() throws MqttException {

        System.out.println("-----------------------------------------------------------Start ExploControlMain-----------------------------------------------------------");

        ipMaster = "tcp://" + main.StartUp.cfg.ipMaster + ":1883";//IP von Master PI
        ipRobi1 = "tcp://" + StartUp.cfg.ipRobi1 + ":1883";//IP von Robi 1
        ipRobi2 = "tcp://" + StartUp.cfg.ipRobi2 + ":1883";//IP von Robi 2
        ipRobi3 = "tcp://" + StartUp.cfg.ipRobi3 + ":1883";//IP von Robi 3

        mqttRobi1 = new MqttCom(ipRobi1, PATHMWTTUSER);//Neue Com zu Robi 1
        mqttRobi2 = new MqttCom(ipRobi2, PATHMWTTUSER);// Neue Com zu Robi 2
        mqttRobi3 = new MqttCom(ipRobi3, PATHMWTTUSER);//Neue Com zu Robi 3
        mqttMaster = new MqttCom(ipMaster, PATHMWTTUSER);// Neue Com zu Master PI
        ExploControllMain.ecm = LogFact.getMaster();// Logger

        try {

            mqttMaster.setCallback(this, PATHNEEDEXPLOJOB);
            mqttMaster.setCallback(this, PATHZONE);

        } catch (MqttException ex) {
            //Gibt allfällige exceptions aus.
            ecm.error("Callback Exception", ex);
        }
        //Scheduler im allgemeinen Pool starten.
        Main.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
    }

    /**
     * Überprüfen von subscribten Topics auf eintreffende Nachrichten.
     * @param topic
     * @param message
     * @throws Exception 
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        switch (topic) {

            /**
             * Entsprechend der Zahl(Robot Nr), die auf das Topic PATHNEWEXPLOJOB
             * gesendet wird, wird  die Boolean sendExploJobRobi 1||2||3 auf
             * true gesetzt und  das Senden eines neuen Feldes veranlasst
             * Im messageArrived können keine Funktionen oder Sendebefehle veranlasst werden, dies führt zum Absturtz des Programmes.
             * Deshalb wird dies im run() gehandelt.
             */
            case PATHNEEDEXPLOJOB:
                if (message.toString().equals("1")) {
                    sendExploJobRobi1 = true;//Auslösen des Sendemechanismuss im run()
                    ecm.debug("Message: Need ExploJob From Robotino 1");

                }
                if (message.toString().equals("2")) {
                    sendExploJobRobi2 = true;//Auslösen des Sendemechanismuss im run()
                    ecm.debug("Message: Need ExploJob From Robotino 2");
                }
                if (message.toString().equals("3")) {
                    sendExploJobRobi3 = true;//Auslösen des Sendemechanismuss im run()
                    ecm.debug("Message: Need ExploJob From Robotino 3");

                }
                break;
            /**
             * Wird von der Refbox der String mit den Feldern, welche zu unserem
             * Team gehören gesendet, wird der String in ein Array aufgesplitted
             * und dieses der prioritySort Methode übergeben.
             */
            case PATHZONE:

                if (!recievedZones) {
                    actualRef = message.toString();
                    actParts = actualRef.split("-Z");
                    prioritySort(actParts);
                    recievedZones = true;
                }

                ecm.debug("MSG Refbx Zones: " + message.toString());

                break;

            default:
                ecm.error("Message Arrive in Default Case MSG: " + message.toString());
                break;
        }
    }

    @Override
    public void connectionLost(Throwable thrwbl) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void run() {
        /**
         * Wir die Boolean sendExploJobRobi1 auf true gesetzt, wird dem Robotino
         * Nr 1 das nächste Feld zum Entdecken gesendet und die Boolean wider
         * auf false gesetzt.
         */
        if (sendExploJobRobi1)//Senden an Robi 1
        {
            try {
                mqttRobi1.sendString(PATHNEWEXPLOJOB, jobHandler());//Durchsuchen der Liste nach neuem Explorations Job gemäss JobHandler Priorität
                sendExploJobRobi1 = false;//Stoppen von Sendevorgang
            } catch (MqttException ex) {
                ecm.error("Exception Send Job to Robi 1", ex);
            }
        }

        /**
         * Wir die Boolean sendExploJobRobi2 auf true gesetzt, wird dem Robotino
         * Nr 2 das nächste Feld zum entdecken gesendet und die Boolean wider
         * auf false gesetzt.
         */
        if (sendExploJobRobi2)//Senden an Robi 2
        {
            try {
                mqttRobi2.sendString(PATHNEWEXPLOJOB, jobHandler());//Durchsuchen der Liste nach neuem Explorations Job gemäss JobHandler Priorität
                sendExploJobRobi2 = false;//Stoppen von Sendevorgang
            } catch (MqttException ex) {
                ecm.error("Exception Send Job to Robi 2", ex);
            }
        }

        /**
         * Wir die Boolean sendExploJobRobi3 auf true gesetzt, wird dem Robotino
         * Nr 3 das nächste Feld zum Entdecken gesendet und die Boolean wider
         * auf false gesetzt.
         */
        if (sendExploJobRobi3)//Senden an Robi 3
        {
            try {
                mqttRobi3.sendString(PATHNEWEXPLOJOB, jobHandler());//Durchsuchen der Liste nach neuem Explorations Job gemäss JobHandler Priorität
                sendExploJobRobi3 = false;//Stoppen von Sendevorgang
            } catch (MqttException ex) {
                ecm.error("Exception Send Job to Robi 3", ex);
            }
        }
    }

    /**
     * Sobald von der Refbox ein String mit den Feldern eintrift, wird der String in ein
     * Array aufgesplittet und zum Sortieren Übergeben. Sortiert Wird nach den
     * Feststehenden 4 Felder in denen in jedem Fall eine MPS stehen wird.
     * (21/16 || 9/4)
     *
     * @param string -Array von Strings mit Feldnummern
     */
    public void prioritySort(String[] string) throws MqttException {

     
        int hei = 0;
        String tempZ4 = null;
        String tempZ5 = null;
        String tempZ16 = null;
        String tempZ17 = null;
        
         /**
         * Als erstes Wird die in der /config/cfg.xml gesetzte Teamfarbe
         * Überprüft
         */
        if (main.StartUp.cfg.teamColor.equals("Magenta")) {
            /**
             * Mit einer For-Schlaufe, wird das Array nach wichtigen Zonen durchsucht.
             */
            for (int k = 0; k < string.length; k++) {

                /**
                 * Mit diesem if wird das array nach den Zohnen abgesucht, in
                 * welchen mit grosser warscheinlichkeit keine Maschinen stehen
                 * werden und diese Themporär gespeichert
                 */
                if (string[k].equals("17")) {

                    tempZ17 = "17";
                    //string[k] = "0";      //Wir haben festgestellt, dass hier doch Maschinen stehen können

                }

                /**
                 * Ist die Zahl 16 gefunden, Wird die Zahl in der List
                 * hinzugefügt und der Arrayplatz mit 0 überschrieben.
                 * Das Feld 16 beinhaltet zu 100% die Deliveristation des Teams Magenta
                 * So dass diese Zone als eine der ersten Exploriert wird.
                 */
                if (string[k].equals("16")) {       //Weill bei dieser MPS die Lampen verschoben montiert sind und dies schwirigkeiten beim Erkennen gibt, Explorieren wir diese erst am ende.
                    tempZ16 = "16";                 //Wen wir falsche Lampen erkennen und melden gibt es -6 Punkte
                    string[k] = "0";

                    /**
                     * In einer Weiteren For-Schlaufe wird nach der Zahl 21
                     * gesucht.Dieses Feld enthält zu 100% die Basestation des Teams Magenta.
                     * Ist auch diese gefunden, wird auch sie in der
                     * List hinzugefügt und der Arrayplatz Überschrieben.
                     * So dass diese Zone als eine der Ersten Exploriert wird.
                     */
                    for (int i = 0; i < string.length; i++) {
                        if (string[i].equals("21")) {
                            exploJobs.add(string[i]);
                            string[i] = "0";

                            /**
                             * Als Letztes werden alle die Arrayplätze, welche
                             * einer 0 entsprechen oder Leer sind in der
                             * Liste hinzugefügt und auch diese Plätze auf 0
                             * gesetzt
                             */
                            for (int j = 0; j < string.length; j++) {
                                if (!string[j].equals("0") && !string[j].isEmpty()) {
                                    exploJobs.add(string[j]);
                                    string[j] = "0";
                                  
                                }
                            }
                            //exploJobs.add(tempZ17);
                            exploJobs.add(tempZ16);//Hinzufügen der Zone 16 am ende der Liste. Aufgrund der Lampen Erkennungs Probleme
                        }
                    }
                }
            }
        }
        if (main.StartUp.cfg.teamColor.equals("Cyan")) {
            /**
             * Mit einer For-Schlaufe, wird das Array nach der Zahl 5,4,9
             * durchsucht.
             */
            for (int k = 0; k < string.length; k++) {

                /**
                 * Mit diesem if wird das Array nach den Zonen abgesucht, in
                 * denen mit grosser warscheinlichkeit keine Maschinen stehen
                 * werden und diese Themporär gespeichert
                 */
                if (string[k].equals("5")) {

                    tempZ5 = "5";
                    //string[k] = "0";      //Wir haben festgestellt, dass hier doch Maschinen stehen können

                }

                /**
                 * Ist die Zahl 4 gefunden, wird die Zahl in der List
                 * hinzugefügt und der Arrayplatz mit 0 überschrieben.
                 * In dieser Zone ist zu 100% die Deliveristation des Teams Cyan.
                 */
                if (string[k].equals("4")) {            //Weill bei dieser MPS die Lampen verschoben montiert sind und dies schwirigkeiten beim Erkennen gibt, Explorieren wir diese erst am ende.
                    tempZ4 = "4";                       //Wen wir falsche Lampen erkennen und melden gibt es -6 Punkte
                    string[k] = "0";

                    /**
                     * In einer Weiteren For-Schlaufe wird nach der Zahl 9
                     * gesucht. Ist  diese gefunden, wird  sie in der
                     * List hinzugefügt und der Arrayplatz Überschrieben.
                     * In der Zone befindet sich zu 100% die Basestation des Teams Cyan.
                     */
                    for (int i = 0; i < string.length; i++) {
                        if (string[i].equals("9")) {
                            exploJobs.add(string[i]);
                            string[i] = "0";

                            /**
                             * Als Letztes werden alle  Arrayplätze, welche
                             * einer 0 entsprechen oder Leer sind in der
                             * Liste hinzugefügt und auch diese Plätze auf 0
                             * gesetzt.
                             */
                            for (int j = 0; j < string.length; j++) {
                                if (!string[j].equals("0") && !string[j].isEmpty()) {
                                    exploJobs.add(string[j]);
                                    string[j] = "0";
                                   
                                }
                            }
                            //exploJobs.add("5");
                            exploJobs.add(tempZ4);//Hinzufügen der Zone 4 am ende der Liste. Aufgrund der Lampen Erkennungs Probleme
                        }
                    }
                }
            }
            System.out.println("hei" + hei);
        }
        //Debug meldungen mit der Reihenfolge der Felder in der Liste
        ecm.debug("Sorted List With Fields to Explore");
        for (String st : exploJobs) {
            ecm.debug("Map: "+ st);
        }
        ecm.debug("Zones Array Handled and Emptyed");

        /**
         * Senden der ersten 3 Jobs auf die Robotinos damit mit dem explorieren
         * begonnen werden kann.
         * Alle weiteren Jobs werden nur auf Anfrage von einem Robi gesendet.
         */
        mqttRobi1.sendString(PATHNEWEXPLOJOB, jobHandler());
        mqttRobi2.sendString(PATHNEWEXPLOJOB, jobHandler());
        mqttRobi3.sendString(PATHNEWEXPLOJOB, jobHandler());

    }

    /**
     *  Die Jobhandler Methode, nimmt immer den ersten job in der Liste, gibt ihn
     *  als Rückgabewert zurück und entfernt ihn  aus der Liste.
     *  Die Liste ist so aufgebaut, dass Jobs mit höherer Priorität oben in der Liste sind.
     *  In unserem falle sind das die einfachen Jobs wie z.B Produkt 0
     * @return -Zonen Nummer Als String
     */
    public String jobHandler() {
        String temp = null;
        temp = exploJobs.get(0);//temporaire Speicherung des Jobs
        ecm.debug("Found New Zone to Explore: " + temp);
        exploJobs.remove(0);//Löschen des Jobs aus dr Liste
        ecm.debug("zone removed and returned");
        return temp;//Rükgabe von Temporär gespeichertem Job
    }

    /**
     * Main
     *
     * @param args
     * @throws org.eclipse.paho.client.mqttv3.MqttException
     */
    public static void main(String[] args) throws MqttException, Exception {
        ExploControllMain ex = new ExploControllMain();

        //System.out.println("Variabeltest: " + ex.sendExploJobRobi1);
        // MqttCom mqttMaster = new MqttCom("tcp://172.20.0.2:1883", "ExploControllMainMain");
        //MqttCom mqttcLocal = new MqttCom("tcp://172.20.1.1:1883", "ExploControllMainMain");
        //mqttMaster.sendString("/field/refbox/zones", "-Z1-Z2-Z3-Z16-Z21-Z15-Z4");//Zonen von Refbox
        /**
         * Thread.sleep(2000);
         *
         * mqttMaster.sendString("/field/explo/getjob", "1");
         *
         * Thread.sleep(2000);
         *
         * mqttMaster.sendString("/field/explo/getjob", "1");
         *
         * Thread.sleep(2000);
         *
         * mqttMaster.sendString("/field/explo/getjob", "1"); *
         */
    }
}