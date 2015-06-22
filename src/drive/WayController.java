/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.*;
import environmentSensing.Laserscanner;
import main.Main;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Ken Kaufmann
 */
public class WayController implements MqttCallback, Runnable {
    
    Coord coordTarget;
    Coord machineInputCoord;
    Coord machineOutputCoord;
    Coord actualRobotCoord;
    Laserscanner ls = Laserscanner.getINSTANCE();// Instanzierung der aktuellen Laserdaten
    
    double target;
    boolean enableExploring = false;
    String quest = "awaiting";
    String responseToStateMachine;
    private String pathInPos = "/robo/local/pos/inpos";
    private String pathActions = "/robo/local/pos/actions";
    private String pathTarget = "/robo/local/pos/target";
    private String pathInit = "/robo/local/pos/init";
    
    double x;
    double y;
    double xOnField;
    double yOnField;
    double phi;
    double phiRad;
    float distanceFromFile = 0, InToOutLenghtFromFile = 0;
    double distance;
    double lengthInToOut;
    int numInfraredSensor = 1;
    double infraredSafetyDistance = 0;//Die Variable muess o dobe definiert werde
    private String memoryQuest;

    RobotCom com;
    Drive drive;
    Coord coord;
    MqttCom mqtt;
    Properties prop;
    FileInputStream fis;
     
    WayAnalyzer wa;
    CrashControll cc;
    
    public WayController() throws MqttException, IOException {
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayController");
        
        com = new RobotCom();
        com.setAddress(Main.cfg.robotIp);
        com.connectToServer();
        
        prop = new Properties();
        try {
            
            fis = new FileInputStream("./config/drive.xml");
            
            prop.loadFromXML(fis);
            
        } catch (FileNotFoundException ex) {
            Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        distanceFromFile = Float.valueOf(prop.getProperty("OffsetMaschinIn"));
        InToOutLenghtFromFile = Float.valueOf(prop.getProperty("InToOutLenghtFromFile"));
        
        coord = new Coord();

        wa = new WayAnalyzer();
        
        drive = new Drive();
        drive.temp();
        
        mqtt.setCallback(this, pathTarget);
        mqtt.setCallback(this, pathActions);
        mqtt.setCallback(this, pathInPos);
        mqtt.setCallback(this, pathInit);
        
        cc = new CrashControll();
        Main.exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);
    }
    
    @Override
    public void run() {
        memoryQuest = quest;
        if (cc.crash()) {
            quest = "stop";
        }
        switch (quest) {
            case "goToTarget":
                
                if (drive.goToTarget()) {
                    try {
                        
                        mqtt.sendString(pathInPos, "field");
                        quest = "awaiting";
                    } catch (MqttException ex) {
                        System.out.println("goToTarget Mqtt fail");
                        //Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
                
                break;
            
            case "explore":
                
                if (drive.explore()) {
                    try {
                        mqtt.sendString(pathInPos, "mps");
                    } catch (MqttException ex) {
                        System.out.println("explore Mqtt fail");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }
                
                break;
            
            case "stop":
                
                drive.stop();
                 {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ex) {
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    if (drive.goToTarget() == false)
                    {
                        quest = memoryQuest;
                    }
                }
                break;
            
            case "round":

                /* Maschinenseite wechseln Methode  */
                break;
            
            case "approach":
                
                if (drive.approach()) {
                    try {
                        mqtt.sendString(pathInPos, "belt");
                        calcInOutCoord();
                    } catch (MqttException | IOException ex) {
                        System.out.println("approach Mqtt fail");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }
                
                break;
            
            case "backwards":
                
                if (drive.backwards()) {
                    try {
                        mqtt.sendString(pathInPos, "backwards");
                    } catch (MqttException ex) {
                        System.out.println("Niid guet");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    quest = "awaiting";
                }
                
                break;
            
            case "initCoords":

                    if (drive.initPos(ls.getDistances())) {
                    try {
                        
                        mqtt.sendString(pathInit, "coordsSetted");
                        quest = "awaiting";
                    } catch (MqttException ex) {
                        System.out.println("goToTarget Mqtt fail");
                        //Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }      
                 
                     
                 
                break;
            case "awaiting":
                //Awaiting Command 

                /*    bumperControl();
                 System.out.println("isch awaiting");*/
                break;
            
            default:
                quest = "awaiting";
                try {
                    mqtt.sendString(pathActions, "fail");
                } catch (MqttException ex) {
                    System.out.println("Niid guet");
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
        }
        
    }
    
    public void calcInOutCoord() throws IOException {
        
        distance = (double) distanceFromFile;
        actualRobotCoord = drive.actual;
        phi = actualRobotCoord.getPhi();
        phiRad = Math.toRadians(phi);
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
        } else if (phi == 0) {
            machineInputCoord.setX((xOnField - distance));
            machineInputCoord.setY((yOnField));
        } else if (phi == 90) {
            machineInputCoord.setX((xOnField));
            machineInputCoord.setY((yOnField + distance));
        } else if (phi == 180) {
            machineInputCoord.setX((xOnField + distance));
            machineInputCoord.setY((yOnField));
        } else if (phi == 270) {
            machineInputCoord.setX((xOnField));
            machineInputCoord.setY((yOnField - distance));
        }
        
        machineInputCoord.setPhi(phi);
        lengthInToOut = (double) InToOutLenghtFromFile;
        
        if (phi <= 90 && phi >= 0) {
            y = (Math.sin(phiRad) * lengthInToOut);
            x = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
            machineOutputCoord.setPhi((phi + 180));
        } else if (phi <= 180 && phi >= 90) {
            y = (Math.sin(phiRad) * lengthInToOut);
            x = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
            machineOutputCoord.setPhi((phi + 180));
        } else if (phi <= 270 && phi >= 180) {
            x = (Math.sin(phiRad) * lengthInToOut);
            y = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() + x));
            machineOutputCoord.setY((machineInputCoord.getY() + y));
            machineOutputCoord.setPhi((phi - 180));
        } else if (phi <= 360 && phi >= 270) {
            x = (Math.sin(phiRad) * lengthInToOut);
            y = (Math.cos(phiRad) * lengthInToOut);
            machineOutputCoord.setX((machineInputCoord.getX() - x));
            machineOutputCoord.setY((machineInputCoord.getY() - y));
            machineOutputCoord.setPhi((phi - 180));
        } else if (phi == 0) {
            machineOutputCoord.setX((machineInputCoord.getX() + lengthInToOut));
            machineOutputCoord.setY((machineInputCoord.getY()));
            machineOutputCoord.setPhi((phi + 180));
        } else if (phi == 90) {
            machineOutputCoord.setX((machineInputCoord.getX()));
            machineOutputCoord.setY((machineInputCoord.getY() + lengthInToOut));
            machineOutputCoord.setPhi((phi + 180));
        } else if (phi == 180) {
            machineOutputCoord.setX((machineInputCoord.getX() - lengthInToOut));
            machineOutputCoord.setY((machineInputCoord.getY()));
            machineOutputCoord.setPhi((phi - 180));
        } else if (phi == 270) {
            machineOutputCoord.setX((machineInputCoord.getX()));
            machineOutputCoord.setY((machineInputCoord.getY() - lengthInToOut));
            machineOutputCoord.setPhi((phi - 180));
        }
        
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
        //System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());

        //IF Message Arrived from Path RefBox DO
        if (topic.equals(pathTarget)) {
            try {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordTarget = (Coord) d;
                //System.out.println(coordTarget.toString());
                drive.setTarget(coordTarget);
                
            } catch (IOException | ClassNotFoundException ex) {
                System.out.println(ex);
                
            }
        }
        
        if (topic.equals(pathActions)) {
            
            quest = message.toString();
            
        }
        
    }
    
    @Override
    public synchronized void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates. 
    }
    
}