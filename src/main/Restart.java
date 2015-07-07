/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package main;

import comm.MqttCom;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;


/**
 *
 * @author Lukas Hofmann
 */
public class Restart implements MqttCallback {
    
        private static org.apache.log4j.Logger mainLog;
    private String PathMqttUser = "Restart";
    private String PathMachine = "/robo/local/restart";
    MqttCom mqtt;

    public void Restart() throws MqttException {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", PathMqttUser);
        mqtt.setCallback(this, PathMachine);
        Restart.mainLog = LogFact.getMain();

    }

    /**
     * Diese methode wird immer aufgerufen, wenn auf einem x.setCallback
     * subscribten Topic eine nachricht gesendet wird. Bei dem Aufruf wird immer
     * der entsprechende Topic und die nachricht übergeben.
     *
     * @param topic -Topic on witch the message is transmitted
     * @param message -Message Transmitted on the Broker
     * @throws Exception -MQTT Error
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        if (topic.equals(PathMachine)) {
            if (message.toString().equals("restart")) {
                
                
                mainLog.debug("Restart Command Recieved");
            }
        }

    }

    @Override
    public void connectionLost(Throwable thrwbl) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

}
