/*
 *Die Drive Class wird nur von der WayController Class benutzt. Die dirve Class regelt nur das Anfahren, Fahren und Abbremsen des Robotinos.
 *Dies ist nötig um mögichst wenig Schlupf zu haben.
 */
package drive;

import comm.MqttCom;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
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

    private Coord target;
    private Coord actual;
    private Coord difference;

    private static double toleranz;
    private static double drehtoleranz;
    private static double drehfaktor;
    private static double breakDistance;

    private static float maxSpeed;
    private float xSpeed;
    private float ySpeed;
    private float omega;
    private static float beschleunigung;
    private static float aproachSpeed;
    private static float drehgesch;

    private int backcycle = 0;
    MqttCom mqtt;
    OmniDrive od;

    /**
     * Omnidrive wird instanziert und Drivedaten werden aus der config Datei
     * gelesen.
     *
     * @author Bryan, Ramon
     */
    public Drive()
    {
        od = new OmniDrive();
        //MqttCom mqttCom = new MqttCom("tcp://127.0.0.1:1883", "Drive");
        mqtt = new MqttCom("tcp://192.168.0.201:1883", "Drive");
        try
        {
            mqtt.setCallback(this, "robo/local/pos/actual");
        } catch (MqttException ex)
        {
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }
        Properties prop = new Properties();
        try
        {
            FileInputStream fis = new FileInputStream("DriveData.config.xml");
            prop.loadFromXML(fis);
            toleranz = Double.valueOf(prop.getProperty("toleranz"));
            breakDistance = Double.valueOf(prop.getProperty("breakDistance"));
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
            beschleunigung = Float.valueOf(prop.getProperty("beschleunigung"));
            aproachSpeed = Float.valueOf(prop.getProperty("aproachSpeed"));
            drehtoleranz = Float.valueOf(prop.getProperty("drehtoleranz"));
            drehfaktor = Float.valueOf(prop.getProperty("drehfaktor"));
            drehgesch = Float.valueOf(prop.getProperty("drehgesch"));
        } catch (IOException ex)
        {
            ex.printStackTrace();
        }
    }

    public void setTarget(Coord target)
    {
        this.target = target;
    }

    public void backwards()
    {
        od.setVelocity(-aproachSpeed, 0f, 0f);
    }
    boolean choice = false, turnRight;

    private boolean align()
    {
        boolean done;

        if (actual != null)
        {
            if (target.calcAngle(actual) - actual.getPhi() >= drehtoleranz * drehfaktor || target.calcAngle(actual) - actual.getPhi() <= -drehtoleranz * drehfaktor)
            {
                if ((target.calcAngle(actual) - actual.getPhi() > 0 || target.calcAngle(actual) - actual.getPhi() < -180) && (choice == false))
                {
                    turnRight = false;
                    choice = true;
                } else if ((target.calcAngle(actual) - actual.getPhi() < 0 || target.calcAngle(actual) - actual.getPhi() > -180) && (choice == false))
                {
                    turnRight = true;
                    choice = true;
                }
                if (turnRight)
                {
                    omega = -drehgesch * 10;
                } else
                {
                    omega = drehgesch * 10;
                }
                od.setVelocity(xSpeed, ySpeed, omega);
                done = false;
            } else
            {
                if (target.calcAngle(actual) - actual.getPhi() >= drehtoleranz || target.calcAngle(actual) - actual.getPhi() <= -drehtoleranz)
                {
                    if (target.calcAngle(actual) - actual.getPhi() > 0)
                    {
                        omega = drehgesch;
                    } else
                    {
                        omega = -drehgesch;
                    }
                    od.setVelocity(xSpeed, ySpeed, omega);
                    done = false;
                } else
                {
                    choice = false;
                    od.setVelocity(xSpeed, ySpeed, 0f);
                    done = true;
                }
            }
        } else
        {
            System.out.println("No actual Position");
            done = false;
        }
        return done;
    }
    
    private boolean accelerate()
    {
        return false;
    }
    
    private boolean travel()
    {
        return false;
    }
    
    public boolean decelerate()
    {
        return false;
    }
    
    private boolean approache()
    {
        return false;
    }
    
    public boolean goToTarget()
    {
        //Ken Kaufmann: Du braucht nur diese Methode zum rum fahren....
        return false;
    }
    /**
     * Veraltete Version
     *
     * Vergleicht ob der Robotino sich in der geforderten Toleranz befindet.
     * Wenn ja fährt er nicht an. Wenn nein beschleunigt der Robotino langsam
     * auf die Reisegeschwindigkeit. Ist diese erreicht wird true ausgegeben.
     *
     * @author Bryan, Ramon
     *
     * public boolean accelerateX() { boolean finish; difference =
     * target.diff(actual); if (difference.getX() > toleranz ||
     * difference.getX() < -toleranz) { if (xSpeed < maxSpeed && xSpeed >
     * -maxSpeed) { if (difference.getX() > 0) { xSpeed = xSpeed +
     * beschleunigung; } else { xSpeed = xSpeed - beschleunigung; } finish =
     * false; } else { finish = true; } } else { xSpeed = 0f; finish = true; }
     * od.setVelocity(xSpeed, ySpeed, omega); return finish; }
     *
     * public boolean accelerateY() { boolean finish; difference =
     * target.diff(actual); if (difference.getY() > toleranz ||
     * difference.getY() < -toleranz) { if (ySpeed < maxSpeed && ySpeed >
     * -maxSpeed) { if (difference.getY() > 0) { ySpeed = ySpeed +
     * beschleunigung; } else { ySpeed = ySpeed - beschleunigung; } finish =
     * false; } else { finish = true; } } else { ySpeed = 0f; finish = true; }
     * od.setVelocity(xSpeed, ySpeed, omega); return finish; }
     *
     * public boolean acceleratePhi() { boolean finish; difference =
     * target.diff(actual); if (difference.getPhi() > toleranz ||
     * difference.getPhi() < -toleranz) { if (omega < maxSpeed && omega >
     * -maxSpeed) { if (difference.getPhi() > 0) { omega = omega +
     * beschleunigung; } else { omega = omega - beschleunigung; } finish =
     * false; } else { finish = true; } } else { omega = 0f; finish = true; }
     * od.setVelocity(xSpeed, ySpeed, omega); return finish; }
     *
     * /**
     * Befindet sich der Roboter innerhalb des Bremsbereiches wird true
     * ausgegeben. Befindet er sich jedoch nicht in diesem Bereich fährt der
     * Robotino weiter.
     *
     * @author Bryan, Ramon
     *
     * public boolean travelX() { boolean finish; difference =
     * target.diff(actual); if (difference.getX() > breakDistance ||
     * difference.getX() < -breakDistance)
     * {
     * od.setVelocity(xSpeed, ySpeed, omega);
     * finish = false;
     * } else
     * {
     * finish = true;
     * }
     * return false;
     * }
     *
     * public boolean travelY()
     * {
     * boolean finish;
     * difference = target.diff(actual);
     * if (difference.getY() > breakDistance || difference.getY() < -breakDistance)
     * {
     * od.setVelocity(xSpeed, ySpeed, omega);
     * finish = false;
     * } else
     * {
     * finish = true;
     * }
     * return false;
     * }
     *
     * public boolean travelPhi()
     * {
     * boolean finish;
     * difference = target.diff(actual);
     * if (difference.getPhi() > breakDistance || difference.getPhi() <
     * -breakDistance) { od.setVelocity(xSpeed, ySpeed, omega); finish = false;
     * } else { finish = true; } return false; }
     *
     * /**
     * Der Robotino bremst langsam ab bis er sich mit der Aproachgeschwindigkeit
     * an den Zielpunkt heranfährt. ist der Zielpunkt erreicht stopt er und die
     * Methode gibt ein true zurück.
     *
     * @author Bryan, Ramon
     *
     * public boolean decelerateX() { boolean finish; difference =
     * target.diff(actual); if (difference.getX() > toleranz ||
     * difference.getX()
     * < -toleranz)
     * {
     * if (xSpeed > aproachSpeed || xSpeed
     * < -aproachSpeed)
     * {
     * if (difference.getX() > 0) { xSpeed = xSpeed - beschleunigung; } else {
     * xSpeed = xSpeed + beschleunigung; } finish = false; } else { finish =
     * false; } } else { xSpeed = 0f; finish = true; } od.setVelocity(xSpeed,
     * ySpeed, omega); return finish; }
     *
     * public boolean decelerateY() { boolean finish; difference =
     * target.diff(actual); if (difference.getY() > toleranz ||
     * difference.getY() < -toleranz)
     * {
     * if (ySpeed > aproachSpeed || ySpeed < -aproachSpeed)
     * {
     * if (difference.getY() > 0) { ySpeed = ySpeed - beschleunigung; } else {
     * ySpeed = ySpeed + beschleunigung; } finish = false; } else { finish =
     * false; } } else { ySpeed = 0f; finish = true; } od.setVelocity(xSpeed,
     * ySpeed, omega); return finish; }
     *
     * public boolean deceleratePhi() { boolean finish; difference =
     * target.diff(actual); if (difference.getPhi() > toleranz ||
     * difference.getPhi() < -toleranz)
     * {
     * if (omega > aproachSpeed || omega < -aproachSpeed)
     * {
     * if (difference.getPhi() > 0) { omega = omega - beschleunigung; } else {
     * omega = omega + beschleunigung; } finish = false; } else { finish =
     * false; } } else { omega = 0f; finish = true; } od.setVelocity(xSpeed,
     * ySpeed, omega); return finish; }
     *
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String string, MqttMessage message) throws Exception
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

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
}
