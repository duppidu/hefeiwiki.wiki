/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

import _snippets.mqtt.serializedDemo.Coord;
import _snippets.mqtt.serializedDemo.MqttRecv;

import comm.MqttCom;
import drive.Coords;
import drive.Drive;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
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
    Coords actual = new Coords();
    /**
     * Mqtt Connection Section
     */
    public ExploControll()
    {
        System.out.println("BehinderetsChing");
        mqtt = new MqttCom("tcp://147.87.112.238:1883", "FcEx");
        try
        {
            mqtt.setCallback(this, "robo/local/pos/actual");
        } catch (MqttException ex)
        {
            System.out.println("FuckYou");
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
      Coords actual = (Coords) d;
      //System.out.println(actual.toString());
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
    
    public static void main(String[] args) throws MqttException
    {
        ExploControll ex = new ExploControll();
   
    MqttCom mqttc = new MqttCom("tcp://147.87.112.238:1883", "FcCoExpl");
    long t1 = System.currentTimeMillis();
    for (int i = 0; i < 10; i++)
    {
      mqttc.send("robo/local/pos/actual",new Coords(i,i,i));
    }
    long t2 = System.currentTimeMillis();
    System.out.println("elapsed time:" + (t2 - t1));


    }
    
}
