package comm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import org.eclipse.paho.client.mqttv3.*;

/**
 * Simple MQTT-Facade-Class to demonstrate the simplest Features of MQTT needs
 * mqtt-client-0.4.0.jar The Subscriber class has to implements MqttCallback to
 * set with method setCallback(..,)
 *
 * @author alain.rohr
 */
public class MqttCom
{

    private MqttClient client;
    private MqttMessage message;

    public void setQos(int qos)
    {
        message.setQos(qos);
    }

    public MqttCom(String brokerAddr, String clientId)
    {
        init(brokerAddr, clientId);
    }

    private void init(String brokerAddr, String clientId) 
    {
        try
        {
            client = new MqttClient(brokerAddr, clientId);
            //client = new MqttAsyncClient(); 
            client.connect();
            try
            {
                Thread.sleep(1000);
            } catch (InterruptedException ex)
            {
            }
            message = new MqttMessage();
        } catch (MqttException ex)
        {
            System.out.println(ex);
        }
    }

    /**
     * set the Receive Handler for this topic
     *
     * @param receiver
     * @param topic
     * @throws org.eclipse.paho.client.mqttv3.MqttException
     */
    public void setCallback(MqttCallback receiver, String topic) throws MqttException
    {
        client.subscribe(topic);
        client.setCallback(receiver);
    }

    public void subscribe(String topic) throws MqttException
    {
        client.subscribe(topic);
    }

    public void unsubscribe(String topic) throws MqttException
    {
        client.unsubscribe(topic);
    }

    /**
     * Send serializeable object on spezified topic
     *
     * @param topic
     * @param obj serializable
     * @throws MqttException
     */
    public void send(String topic, Serializable obj) throws MqttException
    {
        ObjectOutputStream o = null;
        try
        {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            o = new ObjectOutputStream(b);
            o.writeObject(obj);
            message.setPayload(b.toByteArray());
            client.publish(topic, message);       //blockieren auf setTimeToWait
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
    
    public void sendString(String topic, String msg) throws MqttException
    {

        message.setPayload(msg.getBytes());
        client.publish(topic, message);
    }
    
    public void sendString(String topic, String msg, boolean retained) throws MqttException
    {
        message.setRetained(retained);
        message.setPayload(msg.getBytes());
        client.publish(topic, message);
    }

    /**
     * Send serializeable object on spezified topic and with quality of service
     *
     * @param topic
     * @param obj
     * @param qos
     * @throws MqttException
     */
    public void send(String topic, Serializable obj, int qos) throws MqttException
    {
        message.setQos(qos);
        send(topic, obj);
    }

    /**
     * Send serializeable object on spezified topic and with quality of service
     * and possibility to retain the last message
     *
     * @param obj
     * @param topic
     * @param qos
     * @param retained
     * @throws MqttException
     */
    public void send(String topic, Serializable obj, int qos, boolean retained) throws MqttException
    {
        message.setRetained(retained);
        send(topic, obj, qos);
    }
}
