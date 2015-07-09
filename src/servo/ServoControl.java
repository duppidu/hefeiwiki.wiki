package servo;

import com.tinkerforge.AlreadyConnectedException;
import com.tinkerforge.BrickServo;
import com.tinkerforge.IPConnection;
import com.tinkerforge.NotConnectedException;
import com.tinkerforge.TimeoutException;
import comm.MqttCom;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Simon.Zeltner
 * @version 1.2 "12.6.2015" Robocup Project 2015
 *
 * This Class controls the servos of the gripper. It listens to a mqtt-topic and
 * acts due to the input this topic receives.
 *
 *
 */
public class ServoControl implements MqttCallback
{

    private static final String HOST = "localhost";  // set localhost when Brick is connected to USB-Port
    private static final int PORT = 4223; // set Standardport 4223 when Brick is connected to USB-Port
    private static final String UID = "6xi9Hh"; // set Brick ID from thinkerforge
    private static final int minPulse = 1000, maxPulse = 2000; // min and max Pulse value
    private static final int minDegree = -9000, maxDegree = 9000; // min and max Degree Value
    private static final int Periode = 19500; // periodeTime value
    private static final int openAcceleration = 0x7777, closeAcceleration = 0xFFFF; // open and close acceleration value
    private static final int openVelocity = 0x8888, closeVelocity = 0xFFFF; // open and close Verlocity value
    private static final int servoNr1 = 0; // servo1 connection port0 (left Servo)
    private static final int servoNr2 = 1; // servo2 connection port1 (right Servo)
    IPConnection ipcon = new IPConnection(); // Create IP connection
    BrickServo servo = new BrickServo(UID, ipcon); // Create device object
    MqttCom com = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "GripperControl"); //MqttCom for Robotino
    //MqttCom com = new MqttCom("tcp://172.26.1.1:1883", "GripperControl"); //For testing on own PC not on Robotino

    private String pathGripperControl = "/robo/local/grippercontrol"; //Topic on the MQTT Broker which controls the gripper

    
    /**
     * Konstructor
     * 
     * @throws MqttException
     * @throws NotConnectedException
     * @throws TimeoutException
     * @throws IOException 
     */
    public ServoControl() throws MqttException, NotConnectedException, TimeoutException, IOException
    {
        try
        {
            setServoSettings();
            initializeMqtt();
        } catch (AlreadyConnectedException ex)
        {
            Logger.getLogger(ServoControl.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    /**
     *
     * This method initializes the communication to the rigth MQTT Topic
     *
     * @throws MqttException
     */
    public void initializeMqtt() throws MqttException
    {

        com.setCallback(this, pathGripperControl);

    }

    /**
     * This method sets all the needed different parameters for the Thinkerforge
     * Servobrick
     *
     * @throws NotConnectedException
     * @throws TimeoutException
     * @throws IOException
     * @throws AlreadyConnectedException
     */
    public void setServoSettings() throws NotConnectedException, TimeoutException, IOException, AlreadyConnectedException
    {
        try
        {
            System.out.println("Initialize Gripperservo Parameters...");
            ipcon.connect(HOST, PORT); //Connects the Servobrick to the Robotino

            servo.setDegree((short) servoNr1, (short) minDegree, (short) maxDegree); // set Degree parameter
            servo.setPulseWidth((short) servoNr1, minPulse, maxPulse); // set PulseWidth parameter
            servo.setPeriod((short) servoNr1, Periode); // set Period parameter
            servo.setAcceleration((short) servoNr1, openAcceleration); // set Acceleration parameter
            servo.setVelocity((short) servoNr1, openVelocity); // set Velocity parameter
            servo.enable((short) servoNr1); //active Servo1

            servo.setDegree((short) servoNr2, (short) minDegree, (short) maxDegree); // set Degree parameter
            servo.setPulseWidth((short) servoNr2, minPulse, maxPulse); // set PulseWidth parameter
            servo.setPeriod((short) servoNr2, Periode); // set Period parameter
            servo.setAcceleration((short) servoNr2, openAcceleration); // set Acceleration parameter
            servo.setVelocity((short) servoNr2, openVelocity); // set Velocity parameter
            servo.enable((short) servoNr2); //active Servo2

            Thread.sleep(500); //Sleep for 500 ms
            System.out.println("Initialized!");
        } catch (InterruptedException ex)
        {
            Logger.getLogger(ServoControl.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    /**
     * This method controls the RC-Servos when they should go to their
     * open-position
     *
     * @param posServo1 //Number position servo 1
     * @param posServo2//Number position servo 2
     * @throws IOException
     * @throws UnknownHostException
     * @throws AlreadyConnectedException
     * @throws TimeoutException
     * @throws NotConnectedException
     */
    public void openGripper(int posServo1, int posServo2) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {

        servo.setPosition((short) servoNr1, (short) posServo1); // set Position of left Servo OpenPos = +9000
        servo.setPosition((short) servoNr2, (short) posServo2); // set Position of Right Servo Openpos = -9000

    }

    /**
     * This method controls the RC-Servos when they should go to their
     * close-position
     *
     * @param posServo1 //Number position servo 1
     * @param posServo2//Number position servo 2
     * @throws IOException
     * @throws UnknownHostException
     * @throws AlreadyConnectedException
     * @throws TimeoutException
     * @throws NotConnectedException
     */
    public void closeGripper(int posServo1, int posServo2) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {

        servo.setPosition((short) servoNr1, (short) posServo1); // setPositon of LeftServo closePos = -6470
        servo.setPosition((short) servoNr2, (short) posServo2); // setPositon Right Servo closePos = 7800

    }

    /**
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     * This method checks, if a message arrived on the defined topic and checks
     * the input of it. In reference to the messages input, it decides to close
     * or open the gripper
     *
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        if (topic.equals(pathGripperControl))
        {
            if (message.toString().equals("open"))
            {
                System.out.println("open gripper...");
                openGripper(6000, -6000); //first Number Value for Servo 1, second Number Value for Servo 2
                Thread.sleep(2000); //Needed sleep for 2000ms to make sure the servos reached the desired positions
                System.out.println("gripper open!");
            }
            if (message.toString().equals("close"))
            {
                System.out.println("close gripper...");
                closeGripper(-6470, 7800);//first Number Value for Servo 1, second Number Value for Servo 2
                Thread.sleep(2000);//Needed sleep for 2000ms to make sure the servos reached the desired positions
                System.out.println("gripper closed!");
            }

        }

    }

    /**
     *
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    public static void main(String args[]) throws Exception // Main Test
    {

        ServoControl sc = new ServoControl();
      /*  sc.setServoSettings();
        sc.initializeMqtt();*/
    }
}
