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

import cam.colorDetection.Lamps;
import comm.MqttCom;
import drive.Coord;
import static fieldcommander.Machine.hmMachine;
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
import main.Main;

/**
 *
 * @author Felix Bärtschi, Lukas Hofmann
 */

public class ExploControll implements MqttCallback, Runnable
{

    //Variable Section
    String actualRef;
    Coord coordIn;
    Coord coordOut;
    String inPos;
    public static String[] actParts;
    Coord[] refbZone = new Coord[6];
    private int workNr = 1;//Act Arbeitsschritt
    public int idNr;//ID vom TAG gewandelt
    private Lamps lamps;//Farben der Lampen
    int oldId = 22345;//nicht 0 ist zum vergleich der id's dass nicht 2X gespeichert wird   
    
    //MQTT Section
    MqttCom mqtt;
    MqttCom mq;
    private boolean sendRefb = false;
    private boolean sendM = false;
    private String PathRefbox = "/robo/local/refbox/zones";
    private String PathActions = "/robo/local/pos/actions";
    private String PathInPos = "/robo/local/pos/inpos";
    private String PathNewTarget = "/robo/local/pos/target";
    private String PathTag = "/robo/local/cam/tag";
    private String PathColor = "/robo/local/cam/color";
    private String PathPosIn = "/robo/local/pos/input";
    private String PathPosOut = "/robo/local/pos/output";
    private String PathMachine = "/field/complete/machine";
    private String pathMqttUser = "ExploControll";
    //Other Instances 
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
        Main.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", pathMqttUser);
        mq = new MqttCom("tcp://" + Main.cfg.mqttBrokerIp +":1883", pathMqttUser);
        // mqtt=new MqttCom("tcp://172.26.0.2:1883",pathMqttUser);
        try
        {
            /**
             * Auf diese Topics wird "gehört"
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

            System.out.println("Callback Exception");
        }

    }

    @Override
    public void run()
    {

        if (sendM)
        {
            try {
                saveMachine();//Speichern der Maschine
                System.out.println(m.hmMachine.get(m.idToName(idNr)).toString());
            } catch (MqttException ex) {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }


            sendM = false;
        }
        if (sendRefb)
        {
            try
            {
                mqtt.send(PathNewTarget, jobHandler());
                mqtt.sendString(PathActions, "goToTarget");
                sendRefb = false;
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    /**
     * Method
     *
     * @param topic -Topic on witch the message is transmitted
     * @param message -Message Transmitted on the Broker
     * @throws Exception -MQTT Error
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        //System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());
        //System.out.println("Meldung von Topic: "+topic);

        /**
         * IF Message Arrived from Path RefBox DO Input Signal wen Robi in
         * Position ist
         */
        if (topic.equals(PathInPos))
        {

            if (message.toString().equals("backwards"))
            {

                sendRefb = true;
            }

        }

        /**
         * IF Message Arrived from Path actions
         */
        if (topic.equals(PathActions))
        {

            if (message.toString().equals("backwards"))//Message: wartet auf neuer Befehl
            {

                sendM = true;
            }
        }

        /**
         * IF Message Arrived from Path RefBox DO Erhalten von String mit
         * FeldNamen bsp: "-Z1-Z2-Z3-Z4-Z5-Z6"
         */
        if (topic.equals(PathRefbox))
        {
            actualRef = message.toString();
            actParts = actualRef.split("-Z");
            handleexploCoords(actParts);
            System.out.println("ActualRef" + actualRef);
        }
        /**
         * IF Message Arrived from Path cam/tag Abfragen der Tag ID
         */
        if (topic.equals(PathTag))
        {
            idNr = Integer.parseInt(message.toString());
        }
        /**
         * IF Message Arrived from Path cam/color Abfragen von Farben der Lampe
         */
        if (topic.equals(PathColor))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                lamps = (Lamps) d;
                System.out.println(lamps);

            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }
        /**
         * Input Coordinates To Save
         */
        if (topic.equals(PathPosIn))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordIn = (Coord) d;
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }
        /**
         * Output Coordinates To Save
         */
        if (topic.equals(PathPosOut))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordOut = (Coord) d;
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }
        
        //Save Incoming Machine

    }

    /**
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     *
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     *
     */
    public void act()
    {
        System.out.println(actualRef.toString());
    }

    /**
     * get info from Refbox via MQTT communicated sendexploCoords(String[]
     * string) Class gets an array of Strings withch get converted to a bunch of
     * int. These ints displays the Fields occupyed with our machines further we
     * communicate with the Drive where to go
     *
     * @param string -Ü
     */
    public void handleexploCoords(String[] string)
    {
        int i = 0;
        int j = 0;
        String temp;

        /**
         * hochschieben von allen werten in Array um 1Platz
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
         * holen von Explokoordinaten & Ausgabe
         */
        while (j < (string.length - 1))
        {
            refbZone[j] = z.getCoord(Integer.parseInt(string[j]));
            j++;
        }
        System.out.println("Coords Handled");
        sendRefb = true;
    }

    /**
     * Verteilt die Koordinaten den jeweiligen Robis
     *
     * @return Coord -gibt koordinaten zurück
     */
    public Coord jobHandler()
    {

        Coord newCoord;
        /**
         * Robi 1 Fixe Arbeitszuweisung
         */
        if (main.Main.cfg.roboNr == 1)//Robi 1
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {

                newCoord = refbZone[0];
                System.out.println("Work" + workNr + ": " + newCoord.toString());//Test
                workNr++;//Anzahl Arbeitsschritte erhöhen  
                return newCoord;

            } else if (workNr == 2)//Zweiter Arbeitsschritt
            {
                newCoord = refbZone[1];
                System.out.println("Work" + workNr + ": " + newCoord.toString()); //Test
                return newCoord;
            }

        } else if (main.Main.cfg.roboNr == 2)//Robi 2
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {
                newCoord = refbZone[2];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                return newCoord;

            } else if (workNr == 2)//Zweiter Arbeitsschritt erhöhen
            {
                newCoord = refbZone[3];
                return newCoord;
            }
        } else if (main.Main.cfg.roboNr == 3)//Robi 3
        {

            if (workNr == 1)//Erster Arbeitsschritt
            {
                newCoord = refbZone[4];
                workNr++;//Anzahl Arbeitsschritte erhöhen
                return newCoord;

            } else if (workNr == 2)//Zweiter Arbeitsschritt
            {
                newCoord = refbZone[5];
                return newCoord;
            }
        }

        return null;
    }

    /**
     * Erstellt eine neue Maschine und speichert diese in der HashMap Maschine
     * ab
     */
    public void saveMachine() throws MqttException
    {

        if (oldId != idNr)//ueberprueft ob es wirklich eine neue Maschine ist
        {
            Machine machineIn = new Machine(coordIn, lamps, idNr);
            Machine machineOut = m.machineSecondSideGenerator(idNr, coordOut);

            m.fill(machineIn);
            m.fill(machineOut);
            mq.send(PathMachine, machineIn);
            mq.send(PathMachine, machineOut);
            oldId = idNr;

        }

    }

    public static void main(String[] args) throws MqttException, Exception
    {
        ExploControll ex = new ExploControll();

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
