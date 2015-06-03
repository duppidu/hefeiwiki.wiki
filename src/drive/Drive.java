/*
 *Die Drive Class wird nur von der WayController Class benutzt. Die dirve Class regelt nur das Anfahren, Fahren und Abbremsen des Robotinos.
 *Dies ist nötig um mögichst wenig Schlupf zu haben.
 */
package drive;

import cam.MarkerCoordinates;
import comm.MqttCom;
import environmentSensing.RecMachine;
import java.awt.Point;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import rec.robotino.api2.*;

/**
 *
 * @author Bryan, Ramon
 */
public class Drive implements MqttCallback
{

    public static Coord target;
    public static Coord actual;

    private Speed avoidSpeed;

    private String goToTargetCase;
    private String exploreCase = "recMachine";
    private String approacheCase = "start";

    private static double toleranz;
    private double drehtoleranz;
    private double drehtolfaktor;
    private double breakDistance;
    private double bandDistX;            //Distanz der X Bande vom Nullpunkt
    private double bandDistY;            //Distanz der Y Bande vom Nullpunkt
    private double distToMachine;

    private float maxSpeed;
    public static float xSpeed;
    public static float ySpeed;
    public static float omega;
    private float beschleunigung;
    private float aproachSpeed;
    private float drehgesch;

    private int backcycle = 0;
    private int laserTol;             //Toleranz zum Ausrichten mit dem Laser in mm
    private int cntDone;              //Zählt die Zyklen welche der Robotino gerade steht
    private int beltversatz;

    private Point middlePoint;

    MqttCom mqtt;
    OmniDrive od;
    PositionController pc;
    RecMachine rm;
    DistanceSensor ds;
    MarkerCoordinates md;

    /**
     * Omnidrive wird instanziert und Drivedaten werden aus der config Datei
     * gelesen.
     *
     * @author Bryan
     */
    public Drive()
    {
        actual = new Coord(0, 0, 0);
        od = new OmniDrive();
        pc = new PositionController();
        rm = new RecMachine();
        try
        {
            Thread.sleep(200);
        } catch (InterruptedException ex)
        {
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }
        rm.continiousScan();
        ds = new DistanceSensor();
        ds.setSensorNumber(0);
        md = new MarkerCoordinates();
        Properties prop = new Properties();
        try
        {
            FileInputStream fis1 = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis1);
            toleranz = Double.valueOf(prop.getProperty("toleranz"));
            breakDistance = Double.valueOf(prop.getProperty("breakDistance"));
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
            beschleunigung = Float.valueOf(prop.getProperty("beschleunigung"));
            aproachSpeed = Float.valueOf(prop.getProperty("aproachSpeed"));
            drehtoleranz = Float.valueOf(prop.getProperty("drehtoleranz"));
            drehtolfaktor = Float.valueOf(prop.getProperty("drehtolfaktor"));
            drehgesch = Float.valueOf(prop.getProperty("drehgesch"));
            bandDistX = Double.valueOf(prop.getProperty("bandDistX"));
            bandDistY = Double.valueOf(prop.getProperty("bandDistY"));
            laserTol = Integer.valueOf(prop.getProperty("laserTol"));
            beltversatz = Integer.valueOf(prop.getProperty("beltversatz"));
            distToMachine = Double.valueOf(prop.getProperty("distToMachine"));
        } catch (IOException ex)
        {
            ex.printStackTrace();
        }
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "Drive");
        try
        {
            mqtt.setCallback(this, "robo/local/pos/actual");
            mqtt.setCallback(this, "robo/local/pos/avoidingSpeed");
        } catch (MqttException ex)
        {
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public void setTarget(Coord target)
    {
        this.target = target;
        //System.out.println(this.target);
        goToTargetCase = "targetAlign";
    }

    public boolean backwards()
    {
        boolean done;
        if (backcycle <= 10)
        {
            od.setVelocity(-aproachSpeed, 0f, 0f);
            backcycle++;
            done = false;
        } else
        {
            done = true;
            backcycle = 0;
        }
        return done;
    }

    /**
     * Die align Methode rechnet den Winkel aus den es braucht um das Ziel
     * möglichst schnell erreichen zu können und richtet danach den Robotino
     * aus. Das Drehen geschieht mit zwei verschiedenen Geschwindigkeiten, da
     * sonst der Robotino zu lange hätte oder nicht genau genug ist. Das
     * Anfahren wird nicht durch eine Rampe gesteuert.
     *
     * @return
     */
    private boolean targetAlign()
    {
        boolean done;

        /**
         * Das erste IF überprüft ob sich der Robotino in der Gewünschten
         * Toleranz befindet. Dabei wurde die Toleranz noch durch einen Faktor
         * für das "grobe" Fahren multipliziert. Danach wird ermittelt in welche
         * Richtung sich der Robotino bewegen muss damit er einen möglichst
         * kleinen Weg hinterlegt.
         */
        //System.out.println(actual);
        if (target.inTargetRangePhi(new Coord(0, 0, target.calcAngle(actual)), drehtoleranz, drehtolfaktor) == false)
        {
            if ((target.calcAngle(actual) > 0 && target.calcAngle(actual) < 180) || target.calcAngle(actual) < -180)
            {
                omega = drehgesch * 10;
            } else
            {
                omega = -drehgesch * 10;
            }
            done = false;
        } else
        {
            /**
             * Überpüft ob sich der Robotino in der gewünschten Toleranz
             * befindet, wenn nicht dreht sich der Robotino in die entsprechende
             * Richtung um die Position zu erreichen.
             */
            if (target.inTargetRangePhi(new Coord(0, 0, target.calcAngle(actual)), drehtoleranz, 1) == false)
            {
                if ((target.calcAngle(actual) > 0 && target.calcAngle(actual) < 180) || target.calcAngle(actual) < -180)
                {
                    omega = drehgesch;
                } else
                {
                    omega = -drehgesch;
                }
                done = false;
            } else
            {
                omega = 0f;
                done = true;
            }
        }
        if (target.inRangeXY(actual, 0.01)) // Damit der Robotino gegen Schluss nicht schwenkt.
        {
            omega = 0f;
        }
        od.setVelocity(xSpeed, ySpeed, omega);

        return done;
    }

    private boolean machineAlign() // Ist diese Methode nötig? Mit Team absprechen!
    {
        boolean done;

        /**
         * Das erste IF überprüft ob sich der Robotino in der Gewünschten
         * Toleranz befindet. Dabei wurde die Toleranz noch durch einen Faktor
         * für das "grobe" Fahren multipliziert. Danach wird ermittelt in welche
         * Richtung sich der Robotino bewegen muss damit er einen möglichst
         * kleinen Weg hinterlegt.
         */
        if (target.inRangePhi(actual, drehtoleranz, drehtolfaktor) == false)
        {
            if ((target.getPhi() - actual.getPhi() > 0 && target.getPhi() - actual.getPhi() < 180) || target.getPhi() - actual.getPhi() < -180)
            {
                omega = drehgesch * 10;
            } else
            {
                omega = -drehgesch * 10;
            }
            done = false;
        } else
        {
            /**
             * Überpüft ob sich der Robotino in der gewünschten Toleranz
             * befindet, wenn nicht dreht sich der Robotino in die entsprechende
             * Richtung um die Position zu erreichen.
             */
            if (target.inRangePhi(actual, drehtoleranz) == false)
            {
                if ((target.getPhi() - actual.getPhi() > 0 && target.getPhi() - actual.getPhi() < 180) || target.getPhi() - actual.getPhi() < -180)
                {
                    omega = drehgesch;
                } else
                {
                    omega = -drehgesch;
                }
                done = false;
            } else
            {
                omega = 0f;
                done = true;
            }
        }
        od.setVelocity(xSpeed, ySpeed, omega);

        return done;
    }

    private boolean accelerate()
    {
        boolean done;
        if (xSpeed < maxSpeed)
        {
            xSpeed = xSpeed + beschleunigung;
            done = false;
        } else
        {
            done = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    private boolean travel()
    {
        boolean done;
        if (target.inRangeXY(actual, breakDistance))
        {
            done = true;
        } else
        {
            done = false;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    private boolean decelerate()
    {
        boolean done;

        xSpeed = aproachSpeed;

        if (target.inRangeXY(actual, toleranz))
        {
            xSpeed = 0f;
            done = true;
        } else
        {
            done = false;
        }

        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }
    /* Laserbasiert
     public boolean approache(String inOut) //Lasergesteuert recMachine gibt middlepint
     {
     boolean done = false;
     int i = 0;
     int anzahl=1;
     double durchschnitt = 0;
     laserAlign(rm.getDistances());
     while (i < anzahl)
     {
     String tmp = recognizeMachine();
     durchschnitt = durchschnitt + middlePoint.x;
     laserAlign(rm.getDistances());
     i++;
     }
     durchschnitt = durchschnitt / anzahl;

     switch (inOut)
     {
     case "Out":
     if (durchschnitt > beltversatz)
     {
     ySpeed = -aproachSpeed/2;
     approacheCase = "no";
     }
     if (durchschnitt < beltversatz)
     {
     ySpeed = aproachSpeed/2;
     approacheCase = "no";
     }
     if (durchschnitt < beltversatz + toleranz*2 && durchschnitt > beltversatz - toleranz*2)
     {
     ySpeed = 0f;
     approacheCase = "jes";
     }
     if (ds.distance() > distToMachine && approacheCase.equals("jes")) 
     {
     xSpeed = aproachSpeed;
     }
     if (ds.distance() < distToMachine&& approacheCase.equals("jes"))
     {
     xSpeed = -aproachSpeed;
     }
     if (ds.distance() < distToMachine + toleranz/2 && middlePoint.y > distToMachine - toleranz/2 || !approacheCase.equals("jes"))
     {
     xSpeed = 0f;
     done = laserAlign(rm.getDistances());
     }
     break;
     case "In":
     if (durchschnitt > -beltversatz)
     {
     ySpeed = -aproachSpeed/2;
     approacheCase = "no";
     }
     if (durchschnitt < -beltversatz)
     {
     ySpeed = aproachSpeed/2;
     approacheCase = "no";
     }
     if (durchschnitt < -beltversatz + toleranz*2 && durchschnitt > -beltversatz - toleranz*2)
     {
     ySpeed = 0f;
     approacheCase = "jes";
     }
     if (ds.distance() > distToMachine && approacheCase.equals("jes"))
     {
     xSpeed = aproachSpeed;
     }
     if (ds.distance() < distToMachine && approacheCase.equals("jes"))
     {
     xSpeed = -aproachSpeed;
     }
     if (ds.distance() < distToMachine + toleranz/2 && middlePoint.y > distToMachine - toleranz/2 || !approacheCase.equals("jes"))
     {
     xSpeed = 0f;
     done = laserAlign(rm.getDistances());
     }
     break;
     default:
     break;
     }
     od.setVelocity(xSpeed, ySpeed, omega);
     return done;
     }
     */
    /*
     OpenVC basiert
     */

    public boolean approache(String inOut) 
    {
        boolean done = false;
        try 
        {
            System.out.println("try");
            laserAlign(rm.getDistances());
            switch (approacheCase)
            {
                case "start":
                    System.out.println("start");
                    md.startCoordinateDetection();
                    System.out.println("dada");
                    approacheCase = "align";
                    break;

                case "align":
                    System.out.println("align");
                    double x = md.coordinatesDetection();
                    if (x > 320)
                    {
                        ySpeed = -aproachSpeed / 2;
                    }
                    if (x < 320)
                    {
                        ySpeed = aproachSpeed / 2;
                    }
                    if (x < 320 + 10 && x > 320 - 10)
                    {
                        ySpeed = 0f;
                        approacheCase = "approache";
                    }
                    break;

                case "approache":
                    System.out.println("approache");
                    double dis = ds.distance();
                    System.out.println(ds.distance());
                    if (dis > distToMachine)
                    {
                        xSpeed = aproachSpeed;
                    }
                    if (dis < distToMachine)
                    {
                        xSpeed = -aproachSpeed;
                    }
                    if (dis < distToMachine + toleranz/2 && dis > distToMachine - toleranz/2)
                    {
                        xSpeed = 0f;
                        approacheCase = "stop";
                    }
                    break;
                case "stop":
                    System.out.println("stop");
                    md.terminateCoordinateDetection();
                    done = true;
                    approacheCase = "start";
                    break;

                default:
                    approacheCase = "start";
                    break;
            }
        } catch (IOException ex)
        {
            System.out.println("catch");
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    public boolean goToTarget()
    {
        boolean done = false;

        switch (goToTargetCase)
        {
            case "targetAlign":
                //System.out.println("align");
                if (targetAlign())
                {
                    goToTargetCase = "accelerate";
                }
                break;

            case "accelerate":
                targetAlign();
                //System.out.println("accelerate");
                if (accelerate())
                {
                    goToTargetCase = "travel";
                }
                break;

            case "travel":
                targetAlign();
                //System.out.println("travel");
                if (travel())
                {
                    goToTargetCase = "decelerate";
                }
                break;

            case "decelerate":
                targetAlign();
                //System.out.println("decelerate");
                if (decelerate())
                {
                    goToTargetCase = "machineAlign";
                }
                break;

            case "machineAlign":
                //System.out.println("machineAlign");
                done = machineAlign();
                break;

            default:
                done = false;
                break;
        }

        return done;
    }

    /**
     * Die Methode laserAlign lässt den Robotino so lange in die richtige
     * Richtung drehen, bis zwei festgelegt Punkte die selbe Entfernung
     * aufweisen. Das heisst der Robotino steht gerade im rechten Winkel vor
     * einer Wand.
     *
     * @author michael johner
     * @param laserDist
     * @return
     */
    private boolean laserAlign(int[] laserDist)
    {
        boolean done = false;
        int startRange = 119;           //Rechter Wert
        int endRange = 149;             //Linker Wert

        if (laserDist[startRange] > laserDist[endRange] + laserTol) //Bedingung für Linksdrehung
        {
            omega = drehgesch / 2;
            cntDone = 0;
            System.out.println("Turn left");
        }
        if (laserDist[startRange] < laserDist[endRange] - laserTol) //Bedingung für Rechtsdrehung
        {
            omega = -drehgesch / 2;
            cntDone = 0;
            System.out.println("Turn right");
        }
        if (laserDist[startRange] <= laserDist[endRange] + laserTol && laserDist[startRange] >= laserDist[endRange] - laserTol) //Setzen der done Variable
        {
            omega = 0f;
            cntDone++;
            System.out.println("InRange");
        }
        if (cntDone == 20)
        {
            done = true;
        }
        od.setVelocity(0, 0, omega);
        return done;
    }

    /**
     * Die Methode wird aufgerufen, um die genaue Position am Anfang der
     * Setupphase zu bestimmen und zu setzen. Dazu muss der Robotino ungefähr
     * gerade in die Entryzone, Blick richtung Nullpunkt des Feldes, gesetzt
     * werden.
     *
     * @author michael johner
     * @param laserDist
     * @return
     */
    public boolean initPos(int[] laserDist)
    {
        boolean done = false;

        if (laserDist[134] > 440)
        {
            xSpeed = aproachSpeed;
            od.setVelocity(xSpeed, 0, 0);
        } else
        {
            if (laserAlign(laserDist))
            {
                if (Main.cfg.teamColor.equals("Cyan"))
                {
                    pc.setPos(new Coord(bandDistX + (laserDist[134] + 102.66 / 1000), bandDistY + (laserDist[224] / 1000), 180));     //Setzen der aktuell errechneten Werte. 102.66 ist die Distanz des Lesers zum Mittelpunkt
                    done = true;
                    System.out.println("InitPos!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
                } else if (Main.cfg.teamColor.equals("Magenta"))
                {
                    pc.setPos(new Coord(bandDistX - (laserDist[134] - 102.66 / 1000), bandDistY + (laserDist[44] / 1000), 0));     //Setzen der aktuell errechneten Werte. 102.66 ist die Distanz des Lesers zum Mittelpunkt
                    done = true;
                    System.out.println("InitPos!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
                }
            }
        }

        return done;
    }

    /**
     * Diese Methode dient dazu, einen Punkt vor einer erkannten Maschine auf
     * einen Punkt auf dem absoluten Koordinatenfeld zu berechnen.
     *
     * @author michael johner
     * @return
     */
    public String recognizeMachine()
    {
        String done = null;
        double actX, actY, actPhi, tX, tY, mX, mY, phi = 0, tmpT, tmpM;
        Point targetPoint;

        actX = actual.getX();
        actY = actual.getY();
        actPhi = actual.getPhi();
        System.out.println("Aktuelle Position: " + actX + " " + actY + " " + actPhi);

        targetPoint = rm.getTargetPoint();
        if (targetPoint.x == 0 && targetPoint.y == 0)
        {
            done = "notDetected";
        } else
        {
            middlePoint = rm.getMiddlePoint();

            tX = targetPoint.y;
            tY = -targetPoint.x;
            mX = middlePoint.y;
            mY = -middlePoint.x;
            actPhi = -actPhi;
            tmpT = tX;
            //Drehung (Rotation) der Koordinaten
            tX = tX * Math.cos(Math.toRadians(actPhi)) + tY * Math.sin(Math.toRadians(actPhi));
            tY = -tmpT * Math.sin(Math.toRadians(actPhi)) + tY * Math.cos(Math.toRadians(actPhi));

            tmpM = mX;
            mX = mX * Math.cos(Math.toRadians(actPhi)) + mY * Math.sin(Math.toRadians(actPhi));
            mY = -tmpM * Math.sin(Math.toRadians(actPhi)) + mY * Math.cos(Math.toRadians(actPhi));

            //Verschiebung (Translation) der Koordinaten
            tX = actX + (tX / 1000);
            tY = actY + (tY / 1000);

            mX = actX + (mX / 1000);
            mY = actY + (mY / 1000);

            //Berechnung des Winkels für jeden Viertel des Kreises
            if (mX > tX && mY > tY)
            {
                phi = Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
                System.out.println("1");
            }
            if (mX < tX && mY > tY)
            {
                phi = 180 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
                System.out.println("2");
            }
            if (mX < tX && mY < tY)
            {
                phi = 180 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
                System.out.println("3");
            }
            if (mX > tX && mY < tY)
            {
                phi = 360 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
                System.out.println("4");
            }
            System.out.println("Absolut X:" + tX + " Y:" + tY + " Phi:" + phi);
            setTarget(new Coord(tX, tY, phi));
            done = "detected";
        }
        return done;
    }

    public boolean explore()
    {
        boolean done = false;
        switch (exploreCase)
        {
            case "recMachine":
                String tmp = recognizeMachine();
                if (tmp.equals("detected"))
                {

                    exploreCase = "goToMPS";
                } else if (tmp.equals("notDetected"))
                {

                    exploreCase = "setTarget";
                }

                break;

            case "goToMPS":
                if (goToTarget())
                {
                    done = true;
                }
                break;

            case "setTarget":
                setTarget(new Coord(actual.getX(), actual.getY() + 1.5, 225));
                System.out.println(target);
                exploreCase = "goToCorner";
                break;

            case "goToCorner":
                if (goToTarget())
                {
                    exploreCase = "recMachine";
                }
                break;

            default:
                exploreCase = "recMachine";
                done = false;
                break;
        }

        return done;
    }

    public void stop()
    {
        goToTargetCase = "targetAlign";
        xSpeed = 0f;
        ySpeed = 0f;
        omega = 0f;
        od.setVelocity(xSpeed, ySpeed, omega);
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        if (topic.equals("robo/local/pos/actual"))
        {
            ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                actual = (Coord) d;
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
            }
        }
        if (topic.equals("robo/local/pos/avoidSpeed") && !goToTargetCase.equals("approache"))
        {
            ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                avoidSpeed = (Speed) d;
                xSpeed = avoidSpeed.getVx();
                ySpeed = avoidSpeed.getVy();
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
            }
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    public void test()
    {
        pc.setPos(new Coord(0, 0, 135));
    }
}
