/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import laser.Laser;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Ken Kaufmann
 */
public class WayController implements Runnable, MqttCallback {

    Coord coordTarget;
    Coord machineInputCoord;
    Coord machineOutputCoord;
    double target;
    boolean enableExploring = false;
    String quest;

    Drive drive = new Drive();
    Coord coord = new Coord();
    Laser laser = new Laser();
    WayAnalyzer wa = new WayAnalyzer();

    MqttCom mqtt = new MqttCom("tcp://147.87.112.238:1883", "hallo");

    public WayController() {

        try {
            mqtt.setCallback(this, "/robo/local/pos/target");
            mqtt.setCallback(this, "/robo/local/pos/explore");
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            mqtt.send("/robo/local/pos/input", machineInputCoord);
            mqtt.send("/robo/local/pos/output", machineOutputCoord);
        } catch (MqttException ex) {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    public void enableWayController() {

        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);

    }

    @Override
    public void run() {

        drive.setTarget(coordTarget);

        switch (quest) {
            case "goToTarget":
                
                if (drive.goToTarget() == false)
                {
                drive.goToTarget();
                }
                else{
                   //Rückgabewert? 
                }
                
                break;

            case "explore":

                if (drive.recognizeMachine() == false)
                {
                drive.recognizeMachine();
                }
                else if (drive.recognizeMachine() == true){
                   //Rückgabewert? 
                }
                
                break;

            case "stop":

                drive.stop();
                
                break;

            case "setFirstPosition":
                
             /*   if (drive.initPos(laserDist) == false)
                {
                drive.initPos(laserDist);
                }
                else{
                   //Rückgabewert? 
                }*/
                break;

            case "":

                break;

            case "1":

                break;

            default:

                break;
        }

    }

    @Override
    public void connectionLost(Throwable thrwbl) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());

        //IF Message Arrived from Path RefBox DO
        if (topic.equals("/robo/local/pos/target")) {
            try {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordTarget = (Coord) d;

            } catch (IOException | ClassNotFoundException ex) {
                System.out.println(ex);

            }
        }

        if (topic.equals("/robo/local/pos/explore")) {
            try {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                quest = (String) d;

            } catch (IOException | ClassNotFoundException ex) {
                System.out.println(ex);

            }

        }

    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

}
