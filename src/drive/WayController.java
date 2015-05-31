/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import comm.RobotCom;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Ken Kaufmann
 */
public class WayController implements Runnable, MqttCallback
{

    Coord coordTarget;
    Coord machineInputCoord;
    Coord machineOutputCoord;
    Coord actualRobotCoord;

    double target;
    boolean enableExploring = false;
    String quest = "awaiting";
    String responseToStateMachine;
    
    RobotCom com;
    Drive drive;
    Coord coord;
    //Laser laser;
    //WayAnalyzer wa;        
    //Bumper bumper;        
    MqttCom mqtt;
    //DistanceSensor infrared;    

    public WayController()
    {
        coord = new Coord();
        //laser = new Laser();
        //wa = new WayAnalyzer();
        //bumper = new Bumper();
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "WayController");
        //  DistanceSensorArray infrared = new DistanceSensorArray();
        // infrared = new DistanceSensor();
        com = new RobotCom();
        com.setAddress(Main.cfg.robotIp);
        com.connectToServer();
        drive = new Drive();
        drive.test();

        try
        {
            mqtt.setCallback(this, "/robo/local/pos/target");
            mqtt.setCallback(this, "/robo/local/pos/actions");
            mqtt.setCallback(this, "/robo/local/pos/inpos");
        } catch (MqttException ex)
        {
            System.out.println("Niid guet");
            Logger.getLogger(WayAnalyzer.class.getName()).log(Level.SEVERE, null, ex);
        }

        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);
    }

    public void enableWayController()
    {
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);

    }

    @Override
    public void run()
    {
        
        //bumperControl();
        //infraredSensoring();

        switch (quest)
        {
            case "goToTarget":
                if (drive.goToTarget())
                {
                    try
                    {
                        mqtt.sendString("/robo/local/pos/inpos","field");
                    } catch (MqttException ex)
                    {
                        System.out.println("Niid guet Send Field");
                        //Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                break;

            case "explore":

                if (drive.explore() == false)
                {
                    drive.explore();
                } else
                {
                    try
                    {
                        mqtt.sendString("/robo/local/pos/actions", "mps");
                    } catch (MqttException ex)
                    {
                        System.out.println("Niid guet");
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

            case "approachIn":

                if (drive.approache("in") == false)
                {
                    drive.approache("in");
                } else
                {
                    /*
                    try
                    {
                        mqtt.send("/robo/local/pos/inpos", "belt");
                        calcMaschineInOutCoord();
                    } catch (MqttException | IOException ex)
                    {
                        System.out.println("Niid guet");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    */
                }
                break;
            case "approachOut":     // Nicht für ExplorationPhase

                if (drive.approache("out") == false)
                {
                    drive.approache("out");
                } else
                {
                    try
                    {
                        mqtt.sendString("/robo/local/pos/inpos", "belt");
                    } catch (MqttException ex)
                    {
                        System.out.println("Niid guet");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }

                }

                break;

            case "backwards":

                if (drive.backwards() == false)
                {
                    drive.backwards();
                } else
                {
                    try
                    {
                        mqtt.sendString("/robo/local/pos/inpos", "backwards");
                    } catch (MqttException ex)
                    {
                        System.out.println("Niid guet");
                        Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                    }

                }

                break;

            case "firstposition":

                /*          rm.singleScan();
                 laserValues = rm.getDistances();
                     
                 drive.initPos(laserDist);*/
                break;
            case "awaiting":
                //Awaiting Command 
                
                break;

            default:
                quest = "awaiting";
                try
                {
                    mqtt.sendString("/robo/local/pos/actions", "fail");
                } catch (MqttException ex)
                {
                    System.out.println("Niid guet");
                    Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
        }

    }
    /*
     public void calcMaschineInOutCoord() throws IOException
     {
     double x;
     double y;
     double xOnField;
     double yOnField;
     double phi;
     double phiRad;
     float distanceFromFile = 0, InToOutLenghtFromFile = 0;
     double distance;
     double lengthInToOut;

     Properties prop = new Properties();

     try
     {
     FileInputStream fis;
     fis = new FileInputStream("./config/drive.xml");
     prop.loadFromXML(fis);
     distanceFromFile = Float.valueOf(prop.getProperty("OffsetMaschinIn"));
     InToOutLenghtFromFile = Float.valueOf(prop.getProperty("InToOutLenghtFromFile"));
     } catch (FileNotFoundException ex)
     {
     Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
     }

     distance = (double) distanceFromFile;
     actualRobotCoord = drive.actual;
     phi = actualRobotCoord.getPhi();
     phiRad = Math.toRadians(phi);
     xOnField = actualRobotCoord.getX();
     yOnField = actualRobotCoord.getY();
     if (phi <= 90 && phi >= 0)
     {
     y = (Math.sin(phiRad) * distance);
     x = (Math.cos(phiRad) * distance);
     machineInputCoord.setX((xOnField - x));
     machineInputCoord.setY((yOnField - y));
     } else if (phi <= 180 && phi >= 90)
     {
     y = (Math.sin(phiRad) * distance);
     x = (Math.cos(phiRad) * distance);
     machineInputCoord.setX((xOnField - x));
     machineInputCoord.setY((yOnField - y));
     } else if (phi <= 270 && phi >= 180)
     {
     x = (Math.sin(phiRad) * distance);
     y = (Math.cos(phiRad) * distance);
     machineInputCoord.setX((xOnField - x));
     machineInputCoord.setY((yOnField - y));
     } else if (phi <= 360 && phi >= 270)
     {
     x = (Math.sin(phiRad) * distance);
     y = (Math.cos(phiRad) * distance);
     machineInputCoord.setX((xOnField + x));
     machineInputCoord.setY((yOnField + y));
     } else if (phi == 0)
     {
     machineInputCoord.setX((xOnField - distance));
     machineInputCoord.setY((yOnField));
     } else if (phi == 90)
     {
     machineInputCoord.setX((xOnField));
     machineInputCoord.setY((yOnField + distance));
     } else if (phi == 180)
     {
     machineInputCoord.setX((xOnField + distance));
     machineInputCoord.setY((yOnField));
     } else if (phi == 270)
     {
     machineInputCoord.setX((xOnField));
     machineInputCoord.setY((yOnField - distance));
     }

     machineInputCoord.setPhi(phi);
     lengthInToOut = (double) InToOutLenghtFromFile;

     if (phi <= 90 && phi >= 0)
     {
     y = (Math.sin(phiRad) * lengthInToOut);
     x = (Math.cos(phiRad) * lengthInToOut);
     machineOutputCoord.setX((machineInputCoord.getX() + x));
     machineOutputCoord.setY((machineInputCoord.getY() + y));
     machineOutputCoord.setPhi((phi + 180));
     } else if (phi <= 180 && phi >= 90)
     {
     y = (Math.sin(phiRad) * lengthInToOut);
     x = (Math.cos(phiRad) * lengthInToOut);
     machineOutputCoord.setX((machineInputCoord.getX() + x));
     machineOutputCoord.setY((machineInputCoord.getY() + y));
     machineOutputCoord.setPhi((phi + 180));
     } else if (phi <= 270 && phi >= 180)
     {
     x = (Math.sin(phiRad) * lengthInToOut);
     y = (Math.cos(phiRad) * lengthInToOut);
     machineOutputCoord.setX((machineInputCoord.getX() + x));
     machineOutputCoord.setY((machineInputCoord.getY() + y));
     machineOutputCoord.setPhi((phi - 180));
     } else if (phi <= 360 && phi >= 270)
     {
     x = (Math.sin(phiRad) * lengthInToOut);
     y = (Math.cos(phiRad) * lengthInToOut);
     machineOutputCoord.setX((machineInputCoord.getX() - x));
     machineOutputCoord.setY((machineInputCoord.getY() - y));
     machineOutputCoord.setPhi((phi - 180));
     } else if (phi == 0)
     {
     machineOutputCoord.setX((machineInputCoord.getX() + lengthInToOut));
     machineOutputCoord.setY((machineInputCoord.getY()));
     machineOutputCoord.setPhi((phi + 180));
     } else if (phi == 90)
     {
     machineOutputCoord.setX((machineInputCoord.getX()));
     machineOutputCoord.setY((machineInputCoord.getY() + lengthInToOut));
     machineOutputCoord.setPhi((phi + 180));
     } else if (phi == 180)
     {
     machineOutputCoord.setX((machineInputCoord.getX() - lengthInToOut));
     machineOutputCoord.setY((machineInputCoord.getY()));
     machineOutputCoord.setPhi((phi - 180));
     } else if (phi == 270)
     {
     machineOutputCoord.setX((machineInputCoord.getX()));
     machineOutputCoord.setY((machineInputCoord.getY() - lengthInToOut));
     machineOutputCoord.setPhi((phi - 180));
     }

     try
     {
     mqtt.send("/robo/local/pos/input", machineInputCoord);
     mqtt.send("/robo/local/pos/output", machineOutputCoord);
     } catch (MqttException ex)
     {
     Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
     }
     }
     */

    public void bumperControl()
    {
        /*
         if (bumper.value() == true)
         {
         drive.stop();
         System.out.println(bumper.value());

         }*/
    }

    public void infraredSensoring()
    {
        /*
         long numInfraredSensor = 1;
         float infraredSafetyDistance = 0f;

         Properties prop = new Properties();
         try
         {
         FileInputStream fis;
         fis = new FileInputStream("./config/drive.xml");
         prop.loadFromXML(fis);
         infraredSafetyDistance = Float.valueOf(prop.getProperty("infraredSafetyDistance"));

         } catch (FileNotFoundException ex)
         {
         Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
         } catch (IOException ex)
         {
         Logger.getLogger(WayController.class.getName()).log(Level.SEVERE, null, ex);
         }

         // if ( infrared.distances(numInfraredSensor))
         while (numInfraredSensor <= 8)
         {
         infrared.setSensorNumber(numInfraredSensor);
         if (infrared.distance() < infraredSafetyDistance)
         {

         drive.stop();

         }
         numInfraredSensor++;
         } */
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
        //System.out.printf("von Topic:(%s) Meldung:%s.\n", topic, message.toString());

        //IF Message Arrived from Path RefBox DO
        if (topic.equals("/robo/local/pos/target"))
        {
            System.out.println("KenTry");
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                coordTarget = (Coord) d;
                System.out.println(coordTarget.toString());
                drive.setTarget(coordTarget);
                System.out.println("KenTarget");

            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);

            }
        }

        if (topic.equals("/robo/local/pos/actions"))
        {

            quest = message.toString();
            System.out.println("Ken ig has becho" + quest);

        }

    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {     
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

}
