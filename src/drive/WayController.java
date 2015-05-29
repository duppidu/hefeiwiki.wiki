/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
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
    Coord actualRobotCoord;
    double target;
    boolean enableExploring = false;
    String quest;
    String responseToStateMachine;

    Drive drive = new Drive();
    Coord coord = new Coord();
    Laser laser = new Laser();
    WayAnalyzer wa = new WayAnalyzer();

    MqttCom mqtt = new MqttCom("tcp://147.87.112.238:1883", "hallo");

    public WayController() {

        try {
            mqtt.setCallback(this, "/robo/local/pos/target");
            mqtt.setCallback(this, "/robo/local/pos/explore");
            mqtt.setCallback(this, "/robo/local/pos/actions");
            mqtt.setCallback(this, "/robo/local/pos/inpos");
        } catch (MqttException ex) {
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    public void enableWayController() {

        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
        drive.setTarget(coordTarget);
    }

    @Override
    public void run() {

        switch (quest) {
            case "goToTarget":

                if (drive.goToTarget() == false) {
                    drive.goToTarget();
                } else {

                    try {
                        mqtt.send("/robo/local/pos/inpos", "field");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }

                }

                break;

            case "explore":

                if (drive.explore() == false) {
                    drive.explore();
                } else {
                    try {
                        mqtt.send("/robo/local/pos/actions", "mps");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                break;

            case "stop":

                drive.stop();

                break;

            case "round":

                /* Maschinenseite wechseln Methode  */
                break;

            case "approach":

                if (drive.approache() == false) {
                    drive.approache();
                } else {
                    try {
                        mqtt.send("/robo/local/pos/inpos", "belt");
                    } catch (MqttException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }

                }
                break;
            case "approa":

                break;
            case "approac":

                break;
            case "apprh":

                break;
            case "backwards":

                break;

            default:

                try {
                    mqtt.send("/robo/local/pos/actions", "fail");
                } catch (MqttException ex) {
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
        }

    }

    public void calcMaschinInOutCoord() throws IOException {
        double x = 0;
        double y = 0;
        double xOnField;
        double yOnField;
        double phi = actualRobotCoord.getPhi();
        double phiRad = Math.toRadians(phi);
        float distanceFromFile = 0, InToOutLenghtFromFile = 0;
        double distance;
        double lengthInToOut = 135;

        Properties prop = new Properties();

        try {
            FileInputStream fis;
            fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            distanceFromFile = Float.valueOf(prop.getProperty("OffsetMaschinIn"));
            InToOutLenghtFromFile = Float.valueOf(prop.getProperty("InToOutLenghtFromFile"));
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        }

        distance = (double) distanceFromFile;
        actualRobotCoord = drive.actual;
        phi = actualRobotCoord.getPhi();
        xOnField = actualRobotCoord.getX();
        yOnField = actualRobotCoord.getY();
        if (phi <= 90 && phi >= 0) {
            y = (Math.sin(phiRad) * distance);
            x = (Math.cos(phiRad) * distance);
            machineInputCoord.setX((xOnField - x));
            machineInputCoord.setY((yOnField - y));
        } else if (phi <= 180 && phi >= 90) {
            y = (Math.sin(phiRad) * distance);
            x = (Math.cos(phiRad) * distance);
            machineInputCoord.setX((xOnField - x));
            machineInputCoord.setY((yOnField - y));
        } else if (phi <= 270 && phi >= 180) {
            x = (Math.sin(phiRad) * distance);
            y = (Math.cos(phiRad) * distance);
            machineInputCoord.setX((xOnField - x));
            machineInputCoord.setY((yOnField - y));
        } else if (phi <= 360 && phi >= 270) {
            x = (Math.sin(phiRad) * distance);
            y = (Math.cos(phiRad) * distance);
            machineInputCoord.setX((xOnField + x));
            machineInputCoord.setY((yOnField + y));
        }

        machineInputCoord.setPhi(phi);

        if (phi <= 90 && phi >= 0) {
            y = (Math.sin(phiRad) * lengthInToOut);
            x = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
        } else if (phi <= 180 && phi >= 90) {
            y = (Math.sin(phiRad) * lengthInToOut);
            x = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
        } else if (phi <= 270 && phi >= 180) {
            x = (Math.sin(phiRad) * lengthInToOut);
            y = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
        } else if (phi <= 360 && phi >= 270) {
            x = (Math.sin(phiRad) * lengthInToOut);
            y = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() - x));
            machineOutputCoord.setY((machineInputCoord.getY() - y));
        }
        machineOutputCoord.setPhi(phi);

        try {
            mqtt.send("/robo/local/pos/input", machineInputCoord);
            mqtt.send("/robo/local/pos/output", machineOutputCoord);
        } catch (MqttException ex) {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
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

        if (topic.equals("/robo/local/pos/actions")) {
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
