/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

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

/**
 *
 * @author Felix
 */
public class ExploControll implements MqttCallback
{

    MqttCom mqtt;
   // Coord actual = new Coord();
    Coord[] actual = new Coord[6];
    private String PfadMyMachineZone = "robo/local/pos/actual";
    private String PfadPosActual = "robo/local/pos/actual";

    /**
     * Mqtt Connection Section connects in the default Constructor to the MQTT
     * Broker to pull the Important Messages messageArrived getts Called every
     * time the Broker gests a Message
     *
     */
    public ExploControll()
    {
        

        mqtt = new MqttCom("tcp://147.87.112.238:1883", "ExploControll");
        try
        {
            mqtt.setCallback(this, PfadPosActual);
        } catch (MqttException ex)
        {

            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }

    }


    @Override
    public void messageArrived(String string, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        try
        {
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            System.out.println(d);
            actual = (Coord[]) d;
            for (Coord act :actual)
            {
                System.out.println();
            }
        } catch (IOException | ClassNotFoundException ex)
        {
            System.out.println(ex);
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
        System.out.println(actual.toString());
    }

    /**
     * Durchlaufen von geschpeicherten MaschinenCoords. Senden von nötigen
     * MaschinenCoords an Broker
     *
     * @throws MqttException
     */
    public void ExploHandler() throws MqttException
    {
        WayController wc = new WayController();
    
        MqttCom mqttc = new MqttCom("tcp://147.87.112.238:1883", "FcCoExpl");   //Verbindung Herstellen

        /**
         * Laden von ZonenDaten in denen sich unsere Maschinen befinden
         */
        if (main.Main.cfg.roboNr == 1)//für Robi 1
        {
            for (int i = 0; i <= 1;)//Durchlaufen von MaschinenCoords
            {
                if (/*wc.isRobotInWorkPosition() ==*/ true)
                {

                    mqttc.send(PfadMyMachineZone, actual[i]);
                    i++;
                }
            }
        }
        if (main.Main.cfg.roboNr == 2)//für Robi 2
        {
            for (int i = 2; i <= 3;)//Durchlaufen von MaschinenCoords
            {
                if (wc.isRobotInWorkPosition() == true)
                {
                    mqttc.send(PfadMyMachineZone, actual[i]);
                    i++;
                }
            }
        }
        if (main.Main.cfg.roboNr == 3)//für Robi 3
        {
            for (int i = 4; i <= 5;)//Durchlaufen von MaschinenCoords
            {
                if (wc.isRobotInWorkPosition() == true)
                {
                    mqttc.send(PfadMyMachineZone, actual[i]);
                    i++;
                }
            }
        }
    }
    
    

    public static void main(String[] args) throws MqttException
    {
        ExploControll ex = new ExploControll();

        MqttCom mqttc = new MqttCom("tcp://147.87.112.238:1883", "FcCoExpl");

        Coord[] zones = new Coord[6];

        for (int i = 0; i < 5; i++)
        {
            zones[i] = new Coord(i, i + 5, i * i);
        }

        mqttc.send("robo/local/pos/actual", zones);
        
        ex.ExploHandler();
        
        
        

    }

}
