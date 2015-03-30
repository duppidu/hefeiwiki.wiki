package _snippets.mqtt.serializedDemo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Simple MQTT-Client-Example to demonstrate the simplest Features of MQTT needs
 * mqtt-client-0.4.0.jar
 *
 * @author alain.rohr
 */
public class MqttDemo implements MqttCallback
{
  MqttClient client;
  String topic = "ch.hftm/demo/v1";
  String content = "Message from MqttPublishSample";
  int qos = 2;
  //String broker = "tcp://127.0.0.1:1883";
  String broker = "tcp://192.168.0.201:1883";
  //String broker = "tcp://147.87.112.238:1883";
  //String broker = "tcp://iot.eclipse.org:1883";
  String clientId = "ch.hftm.schb";   //Der letzte, der sich mit 'der gleichen ID' connected erhält die Session, der 'andere' wird disconnected.

  public MqttDemo()
  {
    init();
  }

  public void init()
  {
    try
    {
      client = new MqttClient(broker, clientId);
      //client = new MqttAsyncClient(); 
      client.connect();
      client.setCallback(this);
      client.subscribe(topic);
    } catch (MqttException ex)
    {
    }
  }

  public void send(Serializable obj) throws MqttException
  {
    ObjectOutputStream o = null;
    try
    {
      MqttMessage message = new MqttMessage();
      ByteArrayOutputStream b = new ByteArrayOutputStream();
      o = new ObjectOutputStream(b);
      o.writeObject(obj);
      message.setPayload(b.toByteArray());
      client.publish(topic, message); //blockieren auf setTimeToWait
    } catch (IOException ex)
    {
      System.out.println(ex);
    } finally
    {
      try
      {
        o.close();
      } catch (IOException ex)
      {
      }
    }
  }

  @Override
  public void connectionLost(Throwable cause)
  {
    System.out.println("connectionLost");
  }

  @Override
  public void messageArrived(String topic, MqttMessage message) throws Exception
  {
    //System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());
    ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
    try
    {
      ObjectInputStream o = new ObjectInputStream(b);
      Serializable d = (Serializable) o.readObject();
      System.out.println(d);
    } catch (IOException ex)
    {
      System.out.println(ex);
    } catch (ClassNotFoundException ex)
    {
      System.out.println(ex);
    }
  }

  @Override
  public void deliveryComplete(IMqttDeliveryToken imdt)
  {
  }

  public static void main(String[] args) throws MqttException
  {
    MqttDemo demo = new MqttDemo();
    long t1 = System.currentTimeMillis();
    for (int i = 0; i < 10; i++)
    {
      demo.send(new Coord(i, i, i));
    }
    long t2 = System.currentTimeMillis();
    System.out.println("elapsed time:" + (t2 - t1));
  }
}
