package servo;

import com.tinkerforge.AlreadyConnectedException;
import com.tinkerforge.BrickServo;
import com.tinkerforge.IPConnection;
import com.tinkerforge.NotConnectedException;
import com.tinkerforge.TimeoutException;
import comm.MqttCom;
import static fieldcommander.ExploControll.actParts;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Simon.Zeltner
 * @version 1.1 "12.6.2015"
 *
 * Die ServoControl Klasse, ermöglicht es einen Servo über einen Tinkerforge
 * Servo-Brick zu steueren. Dabei wurden zwei Methoden für das öffnen bzw.
 * schliessen eines Greifers erstellt. Hier kann die gewünschte Position direkt
 * übergeben werden. UID muss für jeden Brick angepasst werden. Die Softwarec
 * "BrickViewer" für das Auslesen der BrickID kann unter:
 * http://www.tinkerforge.com/de/doc/Downloads.html geladen werden. Java API
 * kann unter:
 * http://download.tinkerforge.com/bindings/java/tinkerforge_java_bindings_2_1_4.zip
 * geladen werden.
 */
public class ServoControl implements MqttCallback
{

    public ServoControl()
    {
    }

    private static final String HOST = "localhost";  // set localhost when Brick is connected to USB-Port
    private static final int PORT = 4223; // set port 4223 when Brick is connected to USB-Port
    private static final String UID = "6xi9Hh"; // set Brick ID
    private static final int minPulse = 1000, maxPulse = 2000; // min and max Pulse value
    private static final int minDegree = -10000, maxDegree = 10000; // min and max Degree Value
    private static final int Periode = 19500; // periode value
    private static final int openAcceleration = 0x7777, closeAcceleration = 0xFFFF; // open and close acceleration value
    private static final int openVelocity = 0x8888, closeVelocity = 0xFFFF; // open and close Verlocity value
    private static final int servoNr = 0; // servo connection port0
     private static final int servoNr2 = 1; // servo connection port0
    IPConnection ipcon = new IPConnection(); // Create IP connection
    BrickServo servo = new BrickServo(UID, ipcon); // Create device object
    //MqttCom com = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "GripperControl"); //MqttCom for Robotino
    MqttCom com = new MqttCom("tcp://172.26.1.1:1883", "GripperControl"); //For testing on own PC not on Robotino
    
    private String pathGripperControl = "/robo/local/grippercontrol";

    

    public void initializeMqtt() throws MqttException
    {
       
        com.setCallback(this, pathGripperControl);
                
    }

    public void setServoSettings() throws NotConnectedException, TimeoutException, IOException, AlreadyConnectedException
    {
        try
        {
            System.out.println("Initialize Gripperservo Parameters...");
            ipcon.connect(HOST, PORT);
            
            servo.setDegree((short) servoNr, (short) minDegree, (short) maxDegree); // set Degree parameter
            servo.setPulseWidth((short) servoNr, minPulse, maxPulse); // set PulseWidth parameter
            servo.setPeriod((short) servoNr, Periode); // set Period parameter
            servo.setAcceleration((short) servoNr, openAcceleration); // set Acceleration parameter
            servo.setVelocity((short) servoNr, openVelocity); // set Velocity parameter
            servo.enable((short) servoNr); //active Servo1
            
            
            servo.setDegree((short) servoNr2, (short) minDegree, (short) maxDegree); // set Degree parameter
            servo.setPulseWidth((short) servoNr2, minPulse, maxPulse); // set PulseWidth parameter
            servo.setPeriod((short) servoNr2, Periode); // set Period parameter
            servo.setAcceleration((short) servoNr2, openAcceleration); // set Acceleration parameter
            servo.setVelocity((short) servoNr2, openVelocity); // set Velocity parameter
            servo.enable((short) servoNr2); //active Servo2
            
            Thread.sleep(500);
            System.out.println("Initialized!");
        } catch (InterruptedException ex)
        {
            Logger.getLogger(ServoControl.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    public void openGripper(int pos) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {

        servo.setPosition((short) servoNr, (short) pos); // set Position of left Servo
        servo.setPosition((short) servoNr2, (short) -pos); // set Position of Right Servo
        

    }

    public void closeGripper(int pos) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {

        servo.setPosition((short) servoNr, (short) -pos); // setPositon of LeftServo
        servo.setPosition((short) servoNr2, (short) pos); // setPositon Right Servo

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
    

        
        if (topic.equals(pathGripperControl))
        {
            if (message.toString().equals("open gripper"))
            {
                System.out.println("open gripper...");
                openGripper(9000);
                Thread.sleep(2000);
                System.out.println("gripper open!");
            }
            if (message.toString().equals("close gripper"))
            {
                System.out.println("close gripper...");
                closeGripper(9000);
                Thread.sleep(2000);
                System.out.println("gripper closed!");
            }
           

        }
        
   
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    
    public static void main(String args[]) throws Exception // Main Test
    {

        ServoControl sc = new ServoControl();
        sc.setServoSettings();
        sc.initializeMqtt();
    }
}
