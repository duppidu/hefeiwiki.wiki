/**
 *
 */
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
 * Die Klasse ExploControllMain dient dazu, den Robotinos bei anfrage auf einem
 * Bestimmten MQTT Topic eine neue Nummer eines zu entdeckenden Feldes
 * zuzusenden. die Felder werden der Klasse der Refbox auf einem MQTT Topic
 * Übermittelt
 *
 *
 * @author Lukas Hofmann, Felix Bärtschi
 */
public class ExploControllMain implements MqttCallback, Runnable {

    private Boolean sendExploJobRobi1 = false;
    private Boolean sendExploJobRobi2 = false;
    private Boolean sendExploJobRobi3 = false;
    private Boolean recievedZones = false;
    private String Zone;//Sendet die Anzufahrende Zone dem Robi (neuer Job)
    private String actualRef;
    private String[] actParts;

    //Banötigte instanzen werden erstellt.
    Zones z = new Zones();
    Mps m = new Mps();

    //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    private final String PATHMWTTUSER = "ExploControllMain";
    private final String PATHNEWEXPLOJOB = "/robo/local/explo/newjob";//Robi 1
    private final String PATHNEEDEXPLOJOB = "/field/explo/getjob";//Master PC
    private final String PATHZONE = "/field/refbox/zones";//Erhaltene Zonen von Refbox

    private String ipMaster;
    private String ipRobi1;
    private String ipRobi2;
    private String ipRobi3;

    static List<String> exploJobs = new ArrayList<>();//Speichern von allen ExploJobs

    private static org.apache.log4j.Logger ecm;

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ExploControllMain() throws MqttException {

        System.out.println("-----------------------------------------------------------Start ExploControlMain-----------------------------------------------------------");

        ipMaster = "tcp://" + main.StartUp.cfg.ipMaster + ":1883";
        ipRobi1 = "tcp://" + StartUp.cfg.ipRobi1 + ":1883";
        ipRobi2 = "tcp://" + StartUp.cfg.ipRobi2 + ":1883";
        ipRobi3 = "tcp://" + StartUp.cfg.ipRobi3 + ":1883";

        mqttRobi1 = new MqttCom(ipRobi1, PATHMWTTUSER);
        mqttRobi2 = new MqttCom(ipRobi2, PATHMWTTUSER);
        mqttRobi3 = new MqttCom(ipRobi3, PATHMWTTUSER);
        mqttMaster = new MqttCom(ipMaster, PATHMWTTUSER);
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

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        switch (topic) {

            /**
             * Entsprechend der Zahl(Robot Nr) die auf das Topic PATHNEWEXPLOJOB
             * gesendet wird wird das die Boolean sendExploJobRobi 1||2||3 auf
             * true gesetzt und somit das Senden eines neuen Feldes veranlasst
             */
            case PATHNEEDEXPLOJOB:
                if (message.toString().equals("1")) {
                    sendExploJobRobi1 = true;
                    ecm.debug("Message: Need ExploJob From Robotino 1");

                }
                if (message.toString().equals("2")) {
                    sendExploJobRobi2 = true;
                    ecm.debug("Message: Need ExploJob From Robotino 2");
                }
                if (message.toString().equals("3")) {
                    sendExploJobRobi3 = true;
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
         * Nr 1 das nächste Feld zum entdecken gesendet und die Boolean wider
         * auf false gesetzt.
         */
        if (sendExploJobRobi1)//Senden an Robi 1
        {
            try {
                mqttRobi1.sendString(PATHNEWEXPLOJOB, jobHandler());
                sendExploJobRobi1 = false;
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
                mqttRobi2.sendString(PATHNEWEXPLOJOB, jobHandler());
                sendExploJobRobi2 = false;
            } catch (MqttException ex) {
                ecm.error("Exception Send Job to Robi 2", ex);
            }
        }

        /**
         * Wir die Boolean sendExploJobRobi3 auf true gesetzt, wird dem Robotino
         * Nr 3 das nächste Feld zum entdecken gesendet und die Boolean wider
         * auf false gesetzt.
         */
        if (sendExploJobRobi3)//Senden an Robi 3
        {
            try {
                mqttRobi3.sendString(PATHNEWEXPLOJOB, jobHandler());
                sendExploJobRobi3 = false;
            } catch (MqttException ex) {
                ecm.error("Exception Send Job to Robi 3", ex);
            }
        }
    }

    /**
     * Sobald von der Refbox ein String mit den Feldern eintrift, wird er in ein
     * Array aufgesplittet und zum Sortieren Übergeben. Sortiert Wird nach den
     * Feststehenden 4 Felder in denen in jedem Fall eine MPS stehen wird.
     * (21/16 || 9/4)
     *
     * @param string -Array von Strings mit Feldnummern
     */
    public void prioritySort(String[] string) throws MqttException {

        /**
         * Als erstes Wird die in der /config/cfg.xml gesetzte Teamfarbe
         * Überprüft
         */
        int hei = 0;
        String tempZ4 = null;
        String tempZ5 = null;
        String tempZ16 = null;
        String tempZ17 = null;
        if (main.StartUp.cfg.teamColor.equals("Magenta")) {
            /**
             * Mit einer For-Schlaufe, wird das Array nach der Zahl 16
             * durchsucht.
             */
            for (int k = 0; k < string.length; k++) {

                /**
                 * Mit diesem if wird das array nach den Zohnen abgesucht, in
                 * welchen mit grosser warscheinlichkeit keine Maschinen stehen
                 * werden und diese Themporär gespeichert
                 */
                if (string[k].equals("17")) {

                    tempZ17 = "17";
                    //string[k] = "0";

                }

                /**
                 * Ist die Zahl 16 gefunden, Wird die Zahl in der List
                 * hinzugefügt und der Arrayplatz mit 0 überschrieben.
                 */
                if (string[k].equals("16")) {
                    tempZ16 = "16";
                    string[k] = "0";

                    /**
                     * In einer Weiteren For-Schlaufe wird nach der Zahl 21
                     * gesucht. Ist auch diese gefunden, wird auch sie in der
                     * List hinzugefügt und der Arrayplatz Überschrieben.
                     */
                    for (int i = 0; i < string.length; i++) {
                        if (string[i].equals("21")) {
                            exploJobs.add(string[i]);
                            string[i] = "0";

                            /**
                             * Als Letztes werden alle die Arrayplätze, welche
                             * Weder einer 0 entsprechen oder Leer sind in der
                             * Liste hinzugefügt und auch diese Plätze auf 0
                             * gesetzt
                             */
                            for (int j = 0; j < string.length; j++) {
                                if (!string[j].equals("0") && !string[j].isEmpty()) {
                                    exploJobs.add(string[j]);
                                    string[j] = "0";
                                    hei++;
                                }
                            }
                            //exploJobs.add(tempZ17);
                            exploJobs.add(tempZ16);
                        }
                    }
                }
            }
        }
        if (main.StartUp.cfg.teamColor.equals("Cyan")) {
            /**
             * Mit einer For-Schlaufe, wird das Array nach der Zahl 16
             * durchsucht.
             */
            for (int k = 0; k < string.length; k++) {

                /**
                 * Mit diesem if wird das array nach den Zohnen abgesucht, in
                 * welchen mit grosser warscheinlichkeit keine Maschinen stehen
                 * werden und diese Themporär gespeichert
                 */
                if (string[k].equals("5")) {

                    tempZ5 = "5";
                    //string[k] = "0";

                }

                /**
                 * Ist die Zahl 16 gefunden, Wird die Zahl in der List
                 * hinzugefügt und der Arrayplatz mit 0 überschrieben.
                 */
                if (string[k].equals("4")) {
                    tempZ4 = "4";
                    string[k] = "0";

                    /**
                     * In einer Weiteren For-Schlaufe wird nach der Zahl 21
                     * gesucht. Ist auch diese gefunden, wird auch sie in der
                     * List hinzugefügt und der Arrayplatz Überschrieben.
                     */
                    for (int i = 0; i < string.length; i++) {
                        if (string[i].equals("9")) {
                            exploJobs.add(string[i]);
                            string[i] = "0";

                            /**
                             * Als Letztes werden alle die Arrayplätze, welche
                             * Weder einer 0 entsprechen oder Leer sind in der
                             * Liste hinzugefügt und auch diese Plätze auf 0
                             * gesetzt
                             */
                            for (int j = 0; j < string.length; j++) {
                                if (!string[j].equals("0") && !string[j].isEmpty()) {
                                    exploJobs.add(string[j]);
                                    string[j] = "0";
                                    hei++;
                                }
                            }
                            //exploJobs.add("5");
                            exploJobs.add(tempZ4);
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
         * Senden der ersten Jobs auf die Robotinos damit mit dem explorieren
         * begonnen werden kann
         */
        mqttRobi1.sendString(PATHNEWEXPLOJOB, jobHandler());
        mqttRobi2.sendString(PATHNEWEXPLOJOB, jobHandler());
        mqttRobi3.sendString(PATHNEWEXPLOJOB, jobHandler());

    }

    /**
     * Die Jobhandler Methode, nimmt immer den ersten job in der Liste, gibt ihn
     * als Rückgabewert zurück und entfehrnt ihn danach aus der Liste.
     *
     * @return -Zonen Nummer Als String
     */
    public String jobHandler() {
        String temp = null;
        temp = exploJobs.get(0);
        ecm.debug("Found New Zone to Explore: " + temp);
        exploJobs.remove(0);
        ecm.debug("zone removed and returned");
        return temp;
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