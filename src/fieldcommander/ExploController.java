/**
 *Diese Klasse behandelt die Explorations-Phase des Spiels.
 *Aufgerufen wird die Klasse von der State Machine.
 *Die Klasse stellt im Ablauf der Explorationphase ein zentrales Kommunikationsglied zwischen den Klassen Refbox,
 *Waycontroller StateMachine, Marker-, LampDetection und den Anderen Robotinos dar. Es werden fix einprogrammierte Ziele an die entsprechenden Robis gesendet.
 *Damit wird die Suche der MPS beschleunigt und verhindert,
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
 * Not in Use Any More
 * @see ExploControllLocal
 * @author Felix Bärtschi, Lukas Hofmann
 * @deprecated 
 */
public class ExploController implements MqttCallback, Runnable
{

    //Variable Section
    String actualRef;
    Coord coordIn;
    Coord coordOut;
    String inPos;
    public static String[] actParts;
    Coord[] refbZone = new Coord[12];//Wir erhalten 12 Zonen, in denen sich unsere Maschinen befinden könnten.
    private int workNr = 1;//Aktueller Arbeitsschritt.
    private int idNr;//ID vom TAG gewandelt.
    private Lamps lamps;//Farben der Lampen.
    private int oldId = 22345;//Darf nicht 0 sein, ist zum Vergleich der ID's, dass nicht 2X gespeichert wird.      
    private boolean sendRefb = false; //Bei true, senden von Koordinaten und Befehl zum fahren.
    private boolean sendM = false;//Bei true, speichern der Maschine.
    private boolean sendMap = true;//Senden von HashMap Machine an Main Broker zur Sicherung
    private boolean sendNext = false; //Senden von nächster Zone. Fals keine Maschine gefunden wurde.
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
     *@deprecated
     */
    public ExploController() throws MqttException
    {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", PathMqttUser);
        mq = new MqttCom("tcp://" + StartUp.cfg.mqttBrokerIp + ":1883", PathMqttUser);
        ExploController.ExploLog = LogFact.getFieldcommander();// Logger
        
        try
        {
            /**
             * Mit dem x.setCallback wird definiert, wer welchen  Topics zuhört.
             * Das This in der Klammer definiert, wer die Nachrichten erhält.
             * Der hintere String definiert auf das zu hörende Topic.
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
            //Gibt allfällige exceptions aus.
            ExploLog.error("Callback Exception", ex);
        }
        //Scheduler im allgemeinen Pool starten.
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);

    }

    /**
     * In dieser Klasse mussten wir eine Run Methode einfügen, weil aus der
     * Methode messageArrived() nicht gesendet werden kann. Wird es doch gemacht,
     * fällt die gesammte Klasse in einen Error, welcher nur durch einen Neustart
     * behoben werden kann.
     * @deprecated
     */
    @Override
    public void run()
    {
        /**
         * Ist die Message Backwards auf dem Topic PathActions eingetroffen, wird
         * sendM true. Damit wird die Methode saveMachine() aufgerufen und die
         * erhaltenen Attribute wie: -Lampen -Coordianten -ID zu speichern.
         * Danach wird ein System Out aufgerufen um den Speichervorgang im
         * Terminal anzuzeigen. Am ende, wird  die Boolean sendM  auf
         * false gesetzt um nur 1 mal die Infos zu senden.
         */
        if (sendM)
        {
            try
            {

                saveMachine();//Speichern der Maschine.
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
         * Wird die Boolean sendNext auf true gesetzt, wird auf den Topic
         * PathNewTarget mithilfe der jobHandler() Methode, ein neues Ziel
         * gesetzt und mit goToField auf dem Topic PathActions das Fahren
         * ausgelöst. Dann wird  die Boolean sendNext  auf false
         * gesetzt um nur 1 mal die Infos zu senden.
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
         * den Main Broker retained gesendet (zur Sicherung).
         * 
         */
        if (sendMap && (m.hmMachine.size() >= 12))
        {
            try
            {
                mq.send(PathMapMachine, (Serializable) m.hmMachine,1,true);
                ExploLog.debug("Senden von hmMachine zum Speichern an Main Broker");
                System.out.println(m.hmMachine.toString());
                sendMap = false;//Stopen vom senden der HM
            } catch (MqttException ex)
            {
                ExploLog.error("MQTT Exception SendHashMap",ex);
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
     * @deprecated
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /**
         * Wird auf dem Topic PathInPos backwards gesendet, so wird die Boolean
         * sendRefb auf true gesetzt. Damit wird das nächste Ziel gesendet.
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
         * IF Message backwards Arrived from Path actions, wird die Boolean sendM
         * auf true gesetzt. Damit wird die Maschine  gespeichert.
         */
        if (topic.equals(PathActions))
        {

            if (message.toString().equals("backwards"))//Message: wartet auf neuer Befehl
            {

                sendM = true;
            }
        }

        /**
         * Auf dem PathRefbox trifft ein String mit dem FeldNamen ein. Bsp:
         * "-Z1-Z2-Z3-Z4-Z5-Z6"  wir er in actualRef gespeicher. Danach wird
         * der String mit der x.split("-Z") nach -Z abgesucht und das minus wird
         * entfehrnt.
         */
        if (topic.equals(PathRefbox))
        {
            actualRef = message.toString();
            actParts = actualRef.split("-Z");
            handleexploCoords(actParts);
            ExploLog.debug("ActualRef: " + actualRef);
  
        }
        /**
         * IF Message Arrived from PathTag wird die ID gespeicher. Um die
         * Maschine zu ergänzen.
         */
        if (topic.equals(PathTag))
        {
            idNr = Integer.parseInt(message.toString());
            ExploLog.debug("Tag Recieved: " + idNr);
        }
        /**
         * IF Message Arrived from PathColor wird die erkannte Lampe mit ihren
         * zuständen gespeichert. Um die Maschine zu ergänzen.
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
         * IF Message Arrived from PathPosIn vom Wayanalyzer, werden die Input
         * Koordinaten der aktuellen Maschine gesendet.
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
         * Koordinaten der aktuellen Maschine gesendet.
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
         * IF Message Arrived from Path Machine. Die erkannten und gesendeten
         * Maschinen werden hier entgegengenommen und gespeichert
         */
        if (topic.equals(PathMachine))
        {
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            saveMachine((Mps) d);//Speichert die empfangene Maschine in HM
            ExploLog.debug("Machine From Broker Recieved: "+((Mps) d).toString());

        }
    }

    /**
     * Von dem Interface MqttCallback erzwungene Methode.
     *
     * @param thrwbl
     * @deprecated
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        ExploLog.error("MQTT Connection Lost");
    }

    /**
     * Vom Interface MqttCallback erzwungene Methode
     *
     * @param imdt - Weiss Nicht
     * @deprecated
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     * Get info from Refbox via MQTT communicated sendexploCoords(String[]
     * string) Class gets an array of Strings withch get converted to a bunch of
     * int. These ints displays the Fields occupyed with our machines further we
     * communicate with the Drive where to go
     *
     * @param string -Übergibt ein Array von Strings die Zonen beinhalten
     * @deprecated
     */
    public void handleexploCoords(String[] string)
    {
        int i = 0;
        int j = 0;
        String temp;

        /**
         * Der erste Arrayplatz wird durch die split Methode leer beschrieben.
         * Alle Werte, werden im Array um 1Platz hochgeschoben. Der dazugehörige,
         * übergeordnete String wird in eine themporäre Variable geschriben. 
         * Die Variable wird in den aktuellen Platz Kopiert.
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
         * Nun werden die Strings mit getCoord() in Koordinaten umgewandelt. Im
         * while wird jedoch nicht das ganze Array berüksichtigt. Da sich auf den
         * letzten 2 Plätzen die selbe Zahl befindet. Die Koordinaten werden
         * verarbeitet, die Variabel sendRefb wird auf true gesetzt, das Senden wird
         * ausgelöst.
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
     * Verteilt die Koordinaten den jeweiligen Robis. Jedem Robotino werden 
     * 2 Maschinen fix zugewiesen.
     *
     * @return Coord -gibt koordinaten zurück
     * @deprecated
     */
    public Coord jobHandler()
    {

        Coord newCoord;
        /**
         * Robi 1 fixe Arbeitszuweisung. Die Arrayplätze sind fix Zugewiesen und
         * geben beim Aufruf ihre Koordinaten zurück. Eine Variable wird 
         * hochgezählt, um ein doppeltes Senden zu verhindern.
         */
        if (main.StartUp.cfg.roboNr == 1)//Robi 1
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
             * Robi 2 fixe Arbeitszuweisung. Die Arrayplätze sind fix zugewiesen.
             * Sie geben beim Aufruf ihre Koordinaten zurück. Dazu wird eine
             * Variabel hochgezählt um ein doppeltes Senden zu verhindern.
             */

        } else if (main.StartUp.cfg.roboNr == 2)//Robi 2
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
             * Robi 3 Fixe Arbeitszuweisung. Die Arrayplätze sind fix zugewiesen.
             * Sie geben bei Aufruf ihre Koordinaten zurück. Eine
             * Variabel wird hochgezählt, um ein doppetes Senden zu verhindern.
             */
        } else if (main.StartUp.cfg.roboNr == 3)//Robi 3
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
     * @deprecated
     */
    public void saveMachine() throws MqttException
    {

        if (oldId != idNr)//ueberprueft ob es wirklich eine neue Maschine ist
        {
            Mps machineIn = new Mps(coordIn, lamps, idNr);
            Mps machineOut = new Mps(coordOut, new Lamps(false, false, false, false, false, false), idNr + 1);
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
    public void saveMachine(Mps machine) throws MqttException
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
     * @deprecated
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
