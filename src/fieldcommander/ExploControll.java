/*
 *Diese Klasse handelt die Explorations-Phase des Spiels.
 *Aufgerufen wird die Klasse von der State Machine.
 *Die Klasse Stellt im Ablauf der Explorationphase ein zentrales Kommunikationsglied zwischen den Klassen Refbox,
 *Waycontroller StateMachine, Marker-, LampDetection und den Anderen Robotinos dar. Es werden fix einprogrammierte Ziele an die entsprechenden Robis gesendet,
 *damit wird die Suche der MPS beschleunigt und verhindert,
 *dass zwei Robis am selbern Ort suchen.
 *Zudem werden die Angefahrenen und erkannten MPS Daten gespeichert und Übermittelt.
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
 * Wird erzwungen durch den einsatz von x.setCallback implements Runnable -
 * Interface wird durch das verwenden eines schedulers erzwungen
 *
 *
 */
public class ExploControll implements MqttCallback, Runnable
{

    //Variable Section
    String actualRef;
    Coord coordIn;
    Coord coordOut;
    String inPos;
    public static String[] actParts;
    Coord[] refbZone = new Coord[12];//Wir erhalten 12 Zonen in denen sich unsere Maschinen befinden könnten
    private int workNr = 1;//Act Arbeitsschritt
    private int idNr;//ID vom TAG gewandelt
    private Lamps lamps;//Farben der Lampen
    private int oldId = 22345;//nicht 0 ist zum vergleich der id's dass nicht 2X gespeichert wird      
    private boolean sendRefb = false; //bei true, senden von Koordinaten und befehl zum fahen
    private boolean sendM = false;//bei true, speichern der Maschine
    private boolean sendMap = true;//Senden von HashMap Machine an Main Broker zur Sicherung
    private boolean sendNext = false; //Senden von nächster zone da keine maschine gefunden wurde
    private static org.apache.log4j.Logger ExploLog;

    //MQTT Section
    MqttCom mqtt;
    MqttCom mq;
    //MQTT Topics Deklarieren
    private final String PathRefbox = "/robo/local/statemachine/zones";
    private final String PathActions = "/robo/local/pos/actions";
    private final String PathInPos = "/robo/local/pos/inpos";
    private final String PathNewTarget = "/robo/local/pos/target";
    private final String PathTag = "/robo/local/cam/tag";
    private final String PathColor = "/robo/local/cam/color";
    private final String PathPosIn = "/robo/local/pos/input";
    private final String PathPosOut = "/robo/local/pos/output";
    private final String PathMachine = "/field/complete/machine";
    private final String PathMqttUser = "ExploControll";
    private final String PathMapMachine = "/field/map/machine";

    //Banötigte instanzen werden erstellt 
    Zones z = new Zones();
    Machine m = new Machine();

    /**
     * ExploControll Class Lisents to different Topics on a MQTT Brocker each
     * time a message arrives messageArrived(String topic, MqttMessage message)
     * gets Callet with if (topic.equals("Topic")) you can check on witch topic
     * the Message arrived
     *
     * then the different Messages ar followed by different Actions
     *
     */
    public ExploControll() throws MqttException
    {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", PathMqttUser);
        mq = new MqttCom("tcp://" + StartUp.cfg.mqttBrokerIp + ":1883", PathMqttUser);
        ExploControll.ExploLog = LogFact.getFieldcommander();// Logger
        
        try
        {
            /**
             * Mit dem x.setCallback wird definiert wer auf welche Topics hört.
             * das this in der Klammer definiert wer die Nachrichten erhält und
             * der Hintere String definiert den Topic auf welchen gehört wird.
             */

            mqtt.setCallback(this, PathInPos);
            mqtt.setCallback(this, PathRefbox);
            mqtt.setCallback(this, PathNewTarget);
            mqtt.setCallback(this, PathTag);
            mqtt.setCallback(this, PathColor);
            mqtt.setCallback(this, PathPosIn);
            mqtt.setCallback(this, PathPosOut);
            mqtt.setCallback(this, PathActions);
            mq.setCallback(this, PathMachine);

        } catch (MqttException ex)
        {
            //Gibt allfällige exceptions aus
            ExploLog.error("Callback Exception", ex);
        }
        //Scheduler im allgemeinen Pool starten
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);

    }

    /**
     * In dieser Klasse mussten wir eine Run Methode einfügen, weil aus der
     * Methode messageArrived() nicht gesendet werden kann. Wird es doch gemacht
     * Fällt die gesamte Klasse in einen Error welcher nur durch einen Neustart
     * 
     * behoben werden kann
     */
    @Override
    public void run()
    {
        /**
         * Ist die message Backwards auf dem Topic PathActions eingetroffen wird
         * sendM true damit wird die Methode saveMachine() aufgerufen um die
         * erhaltenen attribute wie: -Lampen -Coordianten -ID zu speichern.
         * Danach wird ein System Out aufgerufen um den Speichervorgang im
         * Terminal anzuzeigen zum schluss wird noch die Boolean sendM wider auf
         * false gesetzt um nur 1 mal die Infos zu senden
         */
        if (sendM)
        {
            try
            {

                saveMachine();//Speichern der Maschine
                ExploLog.debug("Saved A Machine into the Map  ID In: " +idNr+ "|ID Out: " +(idNr+1)+ " |CoordIn: " +coordIn.toString()+ " |CoordOut: " +coordOut.toString()+ " |Lamps: " +lamps.toString());
            } catch (MqttException ex)
            {
                ExploLog.error("MQTT Exception SaveMachine ", ex);
            }

            sendM = false;
        }
        /**
         * Wird die Boolean sendRefb auf true gesetzt wird auf den topic
         * PathNewTarget mithilfe der jobHandler() methode ein neues Ziel
         * gesetzt und mit goToField auf dem Topic PathActions das Fahren
         * ausgelöst zum schluss wird noch die Boolean sendRefb wider auf false
         * gesetzt um nur 1 mal die Infos zu senden
         */
        if (sendRefb)
        {
            try
            {
                mqtt.send(PathNewTarget, jobHandler());
                mqtt.sendString(PathActions, "goToField");
                sendRefb = false;
            } catch (MqttException ex)
            {
                ExploLog.error("MQTT Exception Neues Feld Senden", ex);
            }
        }
        /**
         * Wird die Boolean sendNext auf true gesetzt wird auf den topic
         * PathNewTarget mithilfe der jobHandler() methode ein neues Ziel
         * gesetzt und mit goToField auf dem Topic PathActions das Fahren
         * ausgelöst zum schluss wird noch die Boolean sendNext wider auf false
         * gesetzt um nur 1 mal die Infos zu senden
         */
        
        /**
        if (sendNext)
        {
           try
            {
                mqtt.send(PathNewTarget, jobHandler());
                mqtt.sendString(PathActions, "goToField");
                ExploLog.debug("Keine Maschine gefunden Sende Nächste Coord");
                sendNext = false;
            } catch (MqttException ex)
            {
                ExploLog.error("MQTT Exception Neues Feld Senden", ex);
            }  
        }**/
        /**
         * Sobald die HashMap Machine voll ist, wird die komplette HashMap an
         * den Main Broker Retained gesendet Zur Sicherung.
         * Wir die Nachricht nicht mit einer Leeren überschieben
         * wird sie bis dies getan ist an neu verbundene auf dem 
         * topic gesendet. 
         */
        if (sendMap && (m.hmMachine.size() >= 12))
        {
            try
            {
                mq.send(PathMapMachine, (Serializable) m.hmMachine,1,true);
                ExploLog.debug("Senden von hmMachine zum Speichern an Main Broker");
                System.out.println(m.hmMachine.toString());
                sendMap = false;//Stopen von senden der HM
            } catch (MqttException ex)
            {
                ExploLog.error("MQTT Exception SendHashMap",ex);
            }
        }

    }

    /**
     * Diese methode wird immer aufgerufen, wenn auf einem x.setCallback
     * subscribten Topic eine nachricht gesendet wird. Bei dem Aufruf wird immer
     * der entsprechende Topic und die nachricht übergeben.
     *
     * @param topic -Topic on witch the message is transmitted
     * @param message -Message Transmitted on the Broker
     * @throws Exception -MQTT Error
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /**
         * wird auf dem Topic PathInPos backwards gesendet wird die Boolean
         * sendRefb auf true gesetzt damit das nächste Ziel gesendet wird.
         *
         */
        if (topic.equals(PathInPos))
        {

            if (message.toString().equals("backwards"))
            {

                sendRefb = true;
            }
            if (message.toString().equals("next"))
            {
              
                sendRefb = true;
            }

        }

        /**
         * IF Message backwards Arrived from Path actions wird die Boolean sendM
         * auf true gesetzt um die Maschine zu speichern
         */
        if (topic.equals(PathActions))
        {

            if (message.toString().equals("backwards"))//Message: wartet auf neuer Befehl
            {

                sendM = true;
            }
        }

        /**
         * Kommt auf dem PathRefbox ein String mit FeldNamen bsp:
         * "-Z1-Z2-Z3-Z4-Z5-Z6" an wir er in actualRef gespeicher. Danach wird
         * der String mit der x.split("-Z") nach -Z abgesucht und diese
         * entfehrnt. das zurückgegebene Array
         */
        if (topic.equals(PathRefbox))
        {
            actualRef = message.toString();
            actParts = actualRef.split("-Z");
            handleexploCoords(actParts);
            ExploLog.debug("ActualRef: " + actualRef);
  
        }
        /**
         * IF Message Arrived from PathTag wird die ID gespeicher um die
         * Maschine zu ergänzen
         */
        if (topic.equals(PathTag))
        {
            idNr = Integer.parseInt(message.toString());
            ExploLog.debug("Tag Recieved: " + idNr);
        }
        /**
         * IF Message Arrived from PathColor wird die erkanne Lampe mit ihren
         * zuständen gespeichert um die Maschine zu ergänzen.
         */
        if (topic.equals(PathColor))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                lamps = (Lamps) d;
                ExploLog.debug("Lamp Recieved: "+lamps.toString());

            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }
        /**
         * IF Message Arrived from PathPosIn vom Wayanalyzer werden die Input
         * Koordinaten der aktuellen maschine gesendet um sie zu speichern
         */
        if (topic.equals(PathPosIn))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordIn = (Coord) d;
                ExploLog.debug("Input Coords Recieved: "+coordIn.toString());
            } catch (IOException | ClassNotFoundException ex)
            {
                ExploLog.error("MQTT coordIn Exception",ex);

            }
        }
        /**
         * IF Message Arrived from PathPosOut vom Wayanalyzer werden die Output
         * Koordinaten der aktuellen maschine gesendet um sie zu speichern
         */
        if (topic.equals(PathPosOut))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordOut = (Coord) d;
                ExploLog.debug("Output Coords Recieved: "+coordOut.toString());
            } catch (IOException | ClassNotFoundException ex)
            {
                ExploLog.error("MQTT CoordOUt Exception", ex);
            }
        }
        /**
         * IF Message Arrived from Path Machine Die erkannten und gesendeten
         * Maschinen werden hier entgegengenommen und gespeichert
         */
        if (topic.equals(PathMachine))
        {
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            saveMachine((Machine) d);//Speicher empfangene Maschine in HM
            ExploLog.debug("Machine From Broker Recieved: "+((Machine) d).toString());

        }
    }

    /**
     * Vom Interface MqttCallback erzwungene Methode
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        ExploLog.error("MQTT Connection Lost");
    }

    /**
     * Vom Interface MqttCallback erzwungene Methode
     *
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     * get info from Refbox via MQTT communicated sendexploCoords(String[]
     * string) Class gets an array of Strings withch get converted to a bunch of
     * int. These ints displays the Fields occupyed with our machines further we
     * communicate with the Drive where to go
     *
     * @param string -Übergibt ein Array von Strings die Zonen beinhalten
     */
    public void handleexploCoords(String[] string)
    {
        int i = 0;
        int j = 0;
        String temp;

        /**
         * da der erste arrayplatz durch die Split methode leer beschreiben wird
         * müssen wir alle werte hochschieben im Array um 1Platz dazu wird der
         * Übergeordnete String in eine themporäre variable geschriben danach
         * wir die Variable in den aktuellen Platz Kopiert
         */
        if (string[i].contains(""))
        {
            while (i < (string.length - 1))
            {
                temp = string[i + 1];
                string[i] = temp;
                i++;
            }

        }

        /**
         * Nun werden die Strings mit getCoord() in Koordinaten umgewandelt im
         * while wird jedoch nicht das ganze Array berüksichtigt da sich auf den
         * letzten 2 Plätzen die selbe Zahl befindet. Da nun die Koordinaten
         * verarbeitet haben, setzen wir sendRefb auf true um das Senden
         * auszulösen
         */
        while (j < (string.length - 1))
        {
            refbZone[j] = z.getCoord(Integer.parseInt(string[j]));
            j++;
        }
        sendRefb = true;
        ExploLog.debug("Coords Array Handled");
    }

    /**
     * Verteilt die Koordinaten den jeweiligen Robis jedem Robotino werden fest
     * 2 Maschinen zugewiesen
     *
     * @return Coord -gibt koordinaten zurück
     */
    public Coord jobHandler()
    {

        Coord newCoord;
        /**
         * Robi 1 Fixe Arbeitszuweisung Die Arrayplätze sind fest zugewiesen und
         * geben bei aufruf ihre Koordinaten zurück dazu wird eine Variable
         * hochgezählt um ein 2faches senden zu verhindern
         */
        if (main.Main.cfg.roboNr == 1)//Robi 1
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {
                newCoord = refbZone[0];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 2)//Zweiter Arbeitsschritt
            {
                newCoord = refbZone[1];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 3)//Dritter Arbeitsschritt
            {
                newCoord = refbZone[2];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 4)//Vierter Arbeitschritt
            {
                newCoord = refbZone[3];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString());
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());//Test
                return newCoord;
            } else
            {
                System.out.println("Keine Explore Ziel/Zone mehr");
                ExploLog.debug("Keine Explore Ziel/Zone mehr oder etwas Ist Falsch gelaufen");
            }
            /**
             * Robi 2 Fixe Arbeitszuweisung Die Arrayplätze sind fest zugewiesen
             * und geben bei aufruf ihre Koordinaten zurück dazu wird eine
             * Variable hochgezählt um ein 2faches senden zu verhindern
             */

        } else if (main.Main.cfg.roboNr == 2)//Robi 2
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {
                newCoord = refbZone[4];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Keine Explore Ziel/Zone mehr oder etwas Ist Falsch gelaufen");
                return newCoord;

            } else if (workNr == 2)//Zweiter Arbeitsschritt erhöhen
            {
                newCoord = refbZone[5];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 3)//Dritter Arbeitsschritt
            {
                newCoord = refbZone[6];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 4)//Vierter Arbeitschritt
            {
                newCoord = refbZone[7];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else
            {
                System.out.println("Keine Explore Ziel/Zone mehr");
                ExploLog.debug("Keine Explore Ziel/Zone mehr oder etwas Ist Falsch gelaufen");
            }
            /**
             * Robi 3 Fixe Arbeitszuweisung Die Arrayplätze sind fest zugewiesen
             * und geben bei aufruf ihre Koordinaten zurück dazu wird eine
             * Variable hochgezählt um ein 2faches senden zu verhindern
             */
        } else if (main.Main.cfg.roboNr == 3)//Robi 3
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {
                newCoord = refbZone[8];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;

            } else if (workNr == 2)//Zweiter Arbeitsschritt
            {
                newCoord = refbZone[9];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 3)//Dritter Arbeitsschritt
            {
                newCoord = refbZone[10];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else if (workNr == 4)//Vierter Arbeitschritt
            {
                newCoord = refbZone[11];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                ExploLog.debug("Work" + workNr + ": " + newCoord.toString());
                return newCoord;
            } else
            {
                System.out.println("Keine Explore Ziel/Zone mehr");
            }
        }

        return null;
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
    public void saveMachine() throws MqttException
    {

        if (oldId != idNr)//ueberprueft ob es wirklich eine neue Maschine ist
        {
            Machine machineIn = new Machine(coordIn, lamps, idNr);
            Machine machineOut = new Machine(coordOut, new Lamps(false, false, false, false, false, false), idNr + 1);
            // Machine machineOut = m.machineSecondSideGenerator(idNr, coordOut);

            if (("Cyan".equals(StartUp.cfg.teamColor)) && (m.ifCyan(idNr)))//Testet ob erhaltene ID zu unserer Farbe gehört(Cyan)
            {
                m.fill(machineIn);//Speichern von Maschine In in HM
                m.fill(machineOut);//Speichern von Maschine Out in HM
                mq.send(PathMachine, machineIn);//Senden von Machine In an Main Broker
                mq.send(PathMachine, machineOut);//Senden von Maschine Out an Main Broker
                oldId = idNr;//Aktuelle ID in alte ID schreiben
                ExploLog.debug("Cyan > Machine Input Side: "+machineIn.toString()+" Machine Output Side: "+machineOut.toString());
            } else if (("Magenta".equals(StartUp.cfg.teamColor)) && !(m.ifCyan(idNr)))//Testet ob erhaltene ID zu unserer Farbe gehört(Magenta)
            {
                m.fill(machineIn);//Speichern von Maschine In in HM
                m.fill(machineOut);//Speichern von MAschine Out in HM
                mq.send(PathMachine, machineIn);//Senden von Machine In an Main Broker
                mq.send(PathMachine, machineOut);//Senden von Machine Out an Main Broker
                oldId = idNr;//Aktuelle ID in alte ID schreiben
                ExploLog.debug("Magenta > Machine Input Side: "+machineIn.toString()+" Machine Output Side: "+machineOut.toString());
                
            } else
            {
                ExploLog.debug("Enemy Machine Detected");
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
    public void saveMachine(Machine machine) throws MqttException
    {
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
    public static void main(String[] args) throws MqttException, Exception
    {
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
        MqttCom mqttc = new MqttCom("tcp://172.26.0.2:1883", "MainExplo");
        mqttc.sendString("/robo/local/cam/tag", "1");//sende von input Tag ID
        mqttc.send("/robo/local/pos/input", coordIn);//
        mqttc.send("/robo/local/pos/output", coordOut);//
        mqttc.send("/robo/local/cam/color", lamps);//

        mqttc.sendString("/robo/local/pos/actions", "backwards");//befehl zum speichern der Maschine

        // ex.saveMachine();
        Thread.sleep(2000);
        System.out.println("ID: " + Machine.hmMachine.get("CS1In").getId());
        System.out.println("Coord: " + Machine.hmMachine.get("CS1In").getCoord());
        System.out.println("Lamps: " + Machine.hmMachine.get("CS1In").getLamps());

        System.out.println("ID: " + Machine.hmMachine.get("CS1Out").getId());
        System.out.println("Coord: " + Machine.hmMachine.get("CS1Out").getCoord());
        System.out.println("Lamps: " + Machine.hmMachine.get("CS1Out").getLamps());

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
