package _snippets.mqtt.serializedDemo;

import comm.MqttCom;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Demo class to show how a Receiver (Subscriber) must be implemented
 *
 * @author Alain Rohr
 */
public class MqttRecv implements MqttCallback
{
  @Override
  public void messageArrived(String topic, MqttMessage message) throws Exception
  {
    System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());
    ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
    try
    {
      ObjectInputStream o = new ObjectInputStream(b);
      Serializable d = (Serializable) o.readObject();
      System.out.println(d);
    } catch (IOException | ClassNotFoundException ex)
    {
      System.out.println(ex);
    }
  }

  @Override
  public void connectionLost(Throwable thrwbl)
  {
    System.out.println("connectionLost");
  }

  @Override
  public void deliveryComplete(IMqttDeliveryToken imdt)
  {
  }

  public static void main(String[] args) throws MqttException, InterruptedException
  {
    MqttCom mqttCom = new MqttCom("tcp://147.87.112.238:1883", "robo1.demo");

    //Subscriber lines
    MqttRecv receive = new MqttRecv();
    mqttCom.setCallback(receive, "robo/1/pos/init");
    //connection.subscribe("robo/1/pos/end");

    //Sending lines
    mqttCom.send("robo/1/pos/init", new Coord(1000, 2000, 45));
    mqttCom.send("robo/1/pos/end", new Coord(2000, 3000, 90));

    /*Speed Test
     long t1 = System.currentTimeMillis();
     for (int i = 0; i < 10; i++)
     {
     connection.send(new Coord(i, i, i), "ch.hftm/demo/v1");
     }
     long t2 = System.currentTimeMillis();
     System.out.println("elapsed time:" + (t2 - t1));
     */
  }
}