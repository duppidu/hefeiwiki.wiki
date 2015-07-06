/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package main;

import comm.MqttCom;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Lukas Hofmann
 */
public class Restart implements MqttCallback {

    private String PathMqttUser = "Restart";
    private String PathMachine = "/robo/local/restart";

    MqttCom mqtt;

    public void Restart() throws MqttException {
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", PathMqttUser);
        mqtt.setCallback(this, PathMachine);

    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        if (topic.equals(PathMachine)){
            if(message.toString().equals("restart")){
                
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
