/*
 *Die Drive Class wird nur von der WayController Class benutzt. Die dirve Class regelt nur das Anfahren, Fahren und Abbremsen des Robotinos.
 *Dies ist nötig um mögichst wenig Schlupf zu haben.
 */
package drive;

import _snippets.mqtt.serializedDemo.MqttRecv;
import comm.MqttCom;
import comm.RobotCom;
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
    private RelativOdo rodo;
    private Coord target;
    private Coord actual;
    private Coord difference;

    private static double toleranz;
    private static double breakDistance;

    private static float maxSpeed;
    private float xSpeed;
    private float ySpeed;
    private float omega;
    private static float beschleunigung;
    private static float aproachSpeed;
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
        rodo = new RelativOdo();
        rodo.setPos(new Coord(0,0,0));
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
        } catch (IOException ex)
        {
            ex.printStackTrace();
        }
    }
    
    public void test()
    {
        System.out.println(rodo.getPos());
    }
    
   
    private boolean travel()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean moderateVelocity()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean approach()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean turnoutRight()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean turnoutLeft()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean setAngle()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    public boolean emergencyBreak()
    {
        boolean finish;
        
        finish = false;
        
        finish = true;
         return finish;
    }
    

    public void setTarget(Coord target)
    {
        this.target = target;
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
    public boolean accelerateX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > toleranz || difference.getX() < -toleranz)
        {
            if (xSpeed < maxSpeed && xSpeed > -maxSpeed)
            {
                if (difference.getX() > 0)
                {
                    xSpeed = xSpeed + beschleunigung;
                } else
                {
                    xSpeed = xSpeed - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            xSpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean accelerateY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > toleranz || difference.getY() < -toleranz)
        {
            if (ySpeed < maxSpeed && ySpeed > -maxSpeed)
            {
                if (difference.getY() > 0)
                {
                    ySpeed = ySpeed + beschleunigung;
                } else
                {
                    ySpeed = ySpeed - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            ySpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean acceleratePhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > toleranz || difference.getPhi() < -toleranz)
        {
            if (omega < maxSpeed && omega > -maxSpeed)
            {
                if (difference.getPhi() > 0)
                {
                    omega = omega + beschleunigung;
                } else
                {
                    omega = omega - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            omega = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    /**
     * Befindet sich der Roboter innerhalb des Bremsbereiches wird true
     * ausgegeben. Befindet er sich jedoch nicht in diesem Bereich fährt der
     * Robotino weiter.
     *
     * @author Bryan, Ramon
     *
    public boolean travelX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > breakDistance || difference.getX() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    public boolean travelY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > breakDistance || difference.getY() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    public boolean travelPhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > breakDistance || difference.getPhi() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    /**
     * Der Robotino bremst langsam ab bis er sich mit der Aproachgeschwindigkeit
     * an den Zielpunkt heranfährt. ist der Zielpunkt erreicht stopt er und die
     * Methode gibt ein true zurück.
     *
     * @author Bryan, Ramon
     *
    public boolean decelerateX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > toleranz || difference.getX() < -toleranz)
        {
            if (xSpeed > aproachSpeed || xSpeed < -aproachSpeed)
            {
                if (difference.getX() > 0)
                {
                    xSpeed = xSpeed - beschleunigung;
                } else
                {
                    xSpeed = xSpeed + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            xSpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean decelerateY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > toleranz || difference.getY() < -toleranz)
        {
            if (ySpeed > aproachSpeed || ySpeed < -aproachSpeed)
            {
                if (difference.getY() > 0)
                {
                    ySpeed = ySpeed - beschleunigung;
                } else
                {
                    ySpeed = ySpeed + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            ySpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean deceleratePhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > toleranz || difference.getPhi() < -toleranz)
        {
            if (omega > aproachSpeed || omega < -aproachSpeed)
            {
                if (difference.getPhi() > 0)
                {
                    omega = omega - beschleunigung;
                } else
                {
                    omega = omega + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            omega = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }
    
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
