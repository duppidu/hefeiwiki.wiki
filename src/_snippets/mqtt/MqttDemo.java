package _snippets.mqtt;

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
  String topic = "/hftm";
  String content = "Message from MqttPublishSample";
  int qos = 2;
  String broker = "tcp://iot.eclipse.org:1883";
  String clientId = "HFTMSample";

  public MqttDemo()
  {
    init();
  }

  public void init()
  {
    try
    {
      client = new MqttClient(broker, clientId);
      client.connect();
      client.setCallback(this);
      client.subscribe(topic);
      
    } catch (MqttException ex)
    {
    }
  }

  public void send(String msgTxt)
  {
    try
    {
      MqttMessage message = new MqttMessage();
      message.setPayload(msgTxt.getBytes());
      client.publish(topic, message);
    } catch (MqttException ex)
    {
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
    System.out.println(message);
  }

  @Override
  public void deliveryComplete(IMqttDeliveryToken token)
  {
    System.out.println("deliveryComplete");
  }

  public static void main(String[] args)
  {
    MqttDemo demo = new MqttDemo();
    demo.send("A single message from my computer");
  }
}
