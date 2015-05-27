/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

import main.Cfg;
import comm.MqttCom;
import cam.colorDetection.Lamps;
import drive.Coord;
import drive.WayController;
import drive.Drive;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import java.lang.String;
import java.util.Arrays;

public class ExploControll implements MqttCallback
{

    //Variable Section
    String actualRef;
    Coord actualCor;
    String InPos;
    Coord[] refbZone = new Coord[6];
    private int workNr = 1;//Act Arbeitsschritt
    public int idNr;//ID vom TAG
    private Lamps lamps;//Farben der Lampen

    //MQTT Section
    MqttCom mqtt;
    
    private String PathRefbox = "/robo/local/refbox/zones";
    private String PathInPos = "/robo/local/pos/inpos";
    private String PathNewTarget = "/robo/local/pos/target";
    private String PathTag = "/robo/local/cam/tag";
    private String PathColor = "/robo/local/cam/color";
    private String PathPosAct = "/robo/local/pos/actual";
    private String PathIpMqttLocal = "tcp://147.87.112.238:1883";
    private String PathMqttUser = "ExploControll";
    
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
    public ExploControll()
    {
        
        mqtt = new MqttCom(PathIpMqttLocal, PathMqttUser);
        try
        {
            //Subscribe to Each Topc needed
            /**
             * Auf diese Topics wirde "gehört"
             */
            mqtt.setCallback(this, PathRefbox);
            mqtt.setCallback(this, PathInPos);
            mqtt.setCallback(this, PathPosAct);
            mqtt.setCallback(this, PathTag);
            mqtt.setCallback(this, PathColor);
            mqtt.setCallback(this, PathNewTarget);
            
        } catch (MqttException ex)
        {
            
            System.out.println("Callback Exception");
        }
        
    }
    
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
     //  System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString);

        /**
         * IF Message Arrived from Path RefBox DO Input Signal wen Robi in
         * Position ist
         */
        if (topic.equals(PathInPos))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                InPos = (String) d;
                System.out.println(".........................TEST...........................");
                
               
             
               // mqtt.send(PathNewTarget,jobHandler());//JobHandler Return=Coord
            
                System.out.println("............................................NeedWork............................................." + InPos);
                
                saveMachine(idNr, actualCor, lamps);
                System.out.println(".........................34324342...............");
                
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
                
            }
            
        }

        /**
         * IF Message Arrived from Path RefBox DO Erhalten von String mit
         * FeldNamen bsp: "-Z1-Z2-Z3-Z4-Z5-Z6"
         */
        if (topic.equals(PathRefbox))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                actualRef = (String) d;
                String[] actParts = actualRef.split("-Z");//Ausschneiden von Z. Uebrig bleibt die Zahl als String. Speichern in Array
                handleexploCoords(actParts);//Auszuführende Funktion
                System.out.println("ActualRef" + actualRef);
                
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
            }
        }
        /**
         * IF Message Arrived from Path cam/tag Abfragen der Tag ID
         */
        if (topic.equals(PathTag))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                idNr = (int) d;
                System.out.println("idNr " + idNr);
                
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
                
            }
            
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
         * Abfragen von Actueller Position
         */
        if (topic.equals(PathPosAct))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                actualCor = (Coord) d;
                System.out.println("PosAct" + actualCor);
                
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
                
            }
            
        }
        
    }
    
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    
    public void act()
    {
        System.out.println(actualRef.toString());
    }

    /**
     * get info from Refbox via MQTT communicated sendexploCoords(String[]
     * string) Class gets an array of Strings withch get converted to a bunch of
     * int. These ints displays the Fields occupyed with our machines further we
     * communicate with the Drive where to go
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
        for (Coord c : refbZone)
        {
            //   System.out.println("X:" + c.getX() + "  Y:" + c.getY() + " Phi:" + c.getPhi());
        }
        
    }

    /**
     * Verteilt die Koordinaten den jeweiligen Robis
     *
     * @return
     */
    public Coord jobHandler()
    {
        Coord newCoord;//return Wert "Coord"
        /**
         * Robi 1
         * Fixe Arbeitszuweisung
         */
        if (main.Main.cfg.roboNr == 1)//Robi 1
        {
            
            if (workNr == 1)//Erster Arbeitsschritt
            {
               
                newCoord = refbZone[0];
                System.out.println("Work"+workNr+": "+newCoord.toString());//Test
                workNr++;//Anzahl Arbeitsschritte erhöhen  
                return newCoord;
                
            } else if (workNr == 2)//Zweiter Arbeitsschritt
            {
                newCoord = refbZone[1];
                System.out.println("Work"+workNr+": "+newCoord.toString()); //Test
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
     * Erstellt eine neue Maschine und speichert diese in der HaschMap Maschine
     * ab
     *
     * @param idNr
     * @param actualCor
     * @param lamps
     */
    public void saveMachine(int idNr, Coord actualCor, Lamps lamps)
    {
        int oldId = 2;//Zum testen nicht "0"
        
        if ((oldId != idNr)&&(oldId != 0))//ueberprueft ob es wirklich eine neue Maschine ist
        {
            m.fill(idNr, actualCor, lamps);
            oldId = idNr;
            
        }
        
    }
    
    public static void main(String[] args) throws MqttException,Exception
    {
        //erhalten Zonen ab Brocker
        ExploControll ex = new ExploControll();
        
        MqttCom mqttc = new MqttCom("tcp://147.87.112.238:1883", "FcCoExpl");
        
        mqttc.send("/robo/local/refbox/zones", "-Z6-Z2-Z3-Z4-Z5-Z7");
        mqttc.send("/robo/local/pos/actual", new Coord(32, 32, 90));
        Thread.sleep(1000);
        mqttc.send("/robo/local/cam/color", new Lamps(true, true, false, true, false, true));
        mqttc.send("/robo/local/cam/tag", 1);
        
        mqttc.send("/robo/local/pos/inpos", "test");
//        System.out.println(Machine.hmMachine.get("CS1In").getCoord());

       // ex.jobHandler();
    }
    
}
