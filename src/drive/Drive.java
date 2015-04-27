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
    public Coord actual;

    private String schrittkette;

    private double toleranz;
    private double drehtoleranz;
    private double drehtolfaktor;
    private double breakDistance;

    private float maxSpeed;
    private float xSpeed;
    private float ySpeed;
    private float omega;
    private float beschleunigung;
    private float aproachSpeed;
    private float drehgesch;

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
        actual = new Coord(0, 0, 0);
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
            FileInputStream fis = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis);
            toleranz = Double.valueOf(prop.getProperty("toleranz"));
            breakDistance = Double.valueOf(prop.getProperty("breakDistance"));
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
            beschleunigung = Float.valueOf(prop.getProperty("beschleunigung"));
            aproachSpeed = Float.valueOf(prop.getProperty("aproachSpeed"));
            drehtoleranz = Float.valueOf(prop.getProperty("drehtoleranz"));
            drehtolfaktor = Float.valueOf(prop.getProperty("drehtolfaktor"));
            drehgesch = Float.valueOf(prop.getProperty("drehgesch"));
        } catch (IOException ex)
        {
            ex.printStackTrace();
        }
    }

    public void setTarget(Coord target)
    {
        this.target = target;
        schrittkette = "align";
    }

    public void backwards()
    {
        od.setVelocity(-aproachSpeed, 0f, 0f);
    }
    boolean choice = false, turnLeft;

    /**
     * Die align Methode rechnet den Winkel aus den es braucht um das Ziel
     * möglichst schnell erreichen zu können und richtet danach den Robotino
     * aus. Das Drehen geschieht mit zwei verschiedenen Geschwindigkeiten, da
     * sonst der Robotino zu lange hätte oder nicht genau genug ist. Das
     * Anfahren wird nicht durch eine Rampe gesteuert.
     *
     * @return
     */
    public boolean align()
    {
        boolean done;

        /**
         * Das erste IF überprüft ob sich der Robotino in der Gewünschten
         * Toleranz befindet. Dabei wurde die Toleranz noch durch einen Faktor
         * für das "grobe" Fahren multipliziert. Danach wird ermittelt in welche
         * Richtung sich der Robotino bewegen muss damit er einen möglichst
         * kleinen Weg hinterlegt.
         */
        if (target.inRangePhi(new Coord(0, 0, target.anglediff(actual)), drehtoleranz, drehtolfaktor) == false)
        {
            if (((target.anglediff(actual) < 180 && target.anglediff(actual) > 0) || target.anglediff(actual) < -180) && (choice == false))
            {
                turnLeft = false;
                choice = true;
            } else
            {
                turnLeft = true;
                choice = true;
            }
            if (turnLeft)
            {
                omega = -drehgesch * 10;
            } else
            {
                omega = drehgesch * 10;
            }
            done = false;
        } else
        {
            /**
             * Überpüft ob sich der Robotino in der gewünschten Toleranz
             * befindet, wenn nicht dreht sich der Robotino in die entsprechende
             * Richtung um die Position zu erreichen.
             */
            if (target.inRangePhi(new Coord(0, 0, target.anglediff(actual)), drehtoleranz) == false)
            {
                if (target.anglediff(actual) > 0)
                {
                    omega = drehgesch;
                } else
                {
                    omega = -drehgesch;
                }
                done = false;
            } else
            {
                choice = false;
                omega = 0f;
                done = true;
            }
        }
        if (target.inRangeXY(actual, 0.05)) // Damit der Robotino gegen Schluss nicht schwenkt.
        {
            omega = 0f;
        }
        od.setVelocity(xSpeed, ySpeed, omega);

        return done;
    }

    private boolean align(Coord target) // Muss noch verbessert werden....
    {
        boolean done;

        /**
         * Der Unterschied zu ersten align ist dass der Winkel zwischen
         * aktueller und Ziel Position nicht mehr ausgerechnet werden muss da
         * Der Robotion sich auf die Maschine ausrichten muss.
         *
         * Das erste IF überprüft ob sich der Robotino in der Gewünschten
         * Toleranz befindet. Dabei wurde die Toleranz noch durch einen Faktor
         * für das "grobe" Fahren multipliziert. Danach wird ermittelt in welche
         * Richtung sich der Robotino bewegen muss damit er einen möglichst
         * kleinen Weg hinterlegt.
         */
        if (actual.inRangePhi(target, drehtoleranz, drehtolfaktor) == false)
        {
            if ((target.anglediff(actual) > 0 || target.anglediff(actual) < -180) && (choice == false))
            {
                turnLeft = false;
                choice = true;
            } else if ((target.anglediff(actual) < 0 || target.anglediff(actual) > -180) && (choice == false))
            {
                turnLeft = true;
                choice = true;
            }
            if (turnLeft)
            {
                omega = -drehgesch * 10;
            } else
            {
                omega = drehgesch * 10;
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
                if (target.anglediff(actual) > 0)
                {
                    omega = drehgesch;
                } else
                {
                    omega = -drehgesch;
                }
                done = false;
            } else
            {
                choice = false;
                omega = 0f;
                done = true;
            }
        }
        if (target.inRangeXY(actual, 0.05)) // Damit der Robotino gegen Schluss nicht schwenkt.
        {
            omega = 0f;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    public boolean accelerate()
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

    public boolean decelerate()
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

        System.out.println(done);
        System.out.println(actual);
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    private boolean approache()
    {
        return false;
    }

    public boolean goToTarget()
    {
        boolean done;

        switch (schrittkette)
        {
            case "align":
                align();
                done = false;
                if (align())
                {
                    schrittkette = "accelerate";
                }
                break;

            case "accelerate":
                accelerate();
                align();
                done = false;
                if (accelerate())
                {
                    schrittkette = "travel";
                }
                break;

            case "travel":
                travel();
                align();
                done = false;
                if (travel())
                {
                    schrittkette = "decelerate";
                }
                break;

            case "decelerate":
                decelerate();
                align();
                if (decelerate())
                {
                    done = true;
                } else
                {
                    done = false;
                }
                break;

            default:
                done = false;
                break;
        }

        return done;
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
