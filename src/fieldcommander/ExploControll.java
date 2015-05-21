/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

import main.Cfg;
import comm.MqttCom;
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

/**
 *
 * @author Felix
 */
public class ExploControll implements MqttCallback
{

    //Variable Section
    String actualRef;
    Coord actualCor;
    String needWork;
    Coord[] refbZone = new Coord[6];
    private int i = 0;
    private int j = 0;
    private int workNr=1;//Act Arbeitsschritt

    //MQTT Section
    MqttCom mqtt;
  
    private String PathRefbox = "/robo/local/refbox/zones";
    private String InPos = "/robo/local/pos/inpos";
    private String NewTarget= "/robo/local/pos/target";
    private String ipMqttLocal = "tcp://147.87.112.238:1883";
    private String mqttUser = "ExploControll";
    
    Zones z = new Zones();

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

        mqtt = new MqttCom(ipMqttLocal, mqttUser);
        try
        {
            //Subscribe to Each Topc needed
            /**
             * Auf diese Topics wirde "gehört"
             */
            mqtt.setCallback(this, PathRefbox);
            mqtt.setCallback(this, InPos);

        } catch (MqttException ex)
        {

            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());

        //IF Message Arrived from Path RefBox DO
        if (topic.equals(InPos))
        {
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                needWork = (String) d;
                mqtt.send(NewTarget, jobHandler());
                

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
               // System.out.println("actual:" + actualRef);
                String[] actParts = actualRef.split("-Z");//Ausschneiden von Z. Uebrig bleibt die Zahl als String. Speichern in Array
                handleexploCoords(actParts);//Auszuführende Funktion
               // System.out.println(actParts[1]);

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
        i = 0;
        j = 0;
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
     * @return 
     */
    public Coord jobHandler()
    {
        Coord newCoord;//return Wert "Coord"
       
        if (main.Main.cfg.roboNr == 1)//Robi 1
        {
           
            if(workNr==1)//Erster Arbeitsschritt
            {
              newCoord= refbZone[0];
              workNr++;//Anzahl Arbeitsschritte erhöhen
              return newCoord;
             
            }else if(workNr==2)//Zweiter Arbeitsschritt
            {
              newCoord=refbZone[1];
              return newCoord;
                
            }
            
        } else if (main.Main.cfg.roboNr == 2)//Robi 2
        {
            
            if(workNr==1)//Erster Arbeitsschritt
            {
              newCoord= refbZone[2];
              workNr++;//Anzahl Arbeitsschritte erhöhen
              return newCoord;
             
            }else if(workNr==2)//Zweiter Arbeitsschritt erhöhen
            {
              newCoord=refbZone[3];
              return newCoord;
                
            }
        }else if (main.Main.cfg.roboNr == 3)//Robi 3
        {
            
            if(workNr==1)//Erster Arbeitsschritt
            {
              newCoord= refbZone[4];
              workNr++;//Anzahl Arbeitsschritte erhöhen
              return newCoord;
             
            }else if(workNr==2)//Zweiter Arbeitsschritt
            {
              newCoord=refbZone[5];
              return newCoord;
                
            }
        }
        
        
        
return null;
    }

    public static void main(String[] args) throws MqttException
    {
        //erhalten Zonen ab Brocker
        ExploControll ex = new ExploControll();

        MqttCom mqttc = new MqttCom("tcp://147.87.112.238:1883", "FcCoExpl");
        mqttc.send("/robo/local/refbox/zones", "-Z6-Z2-Z3-Z4-Z5-Z7");
        //mqttc.send("robo/local/pos/actual", new Coord(1, 2, 3));
        mqttc.send("/robo/local/pos/inpos", "test");

    }

}
