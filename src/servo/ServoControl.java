package servo;

import com.tinkerforge.AlreadyConnectedException;
import com.tinkerforge.BrickServo;
import com.tinkerforge.IPConnection;
import com.tinkerforge.NotConnectedException;
import com.tinkerforge.TimeoutException;
import java.io.IOException;
import java.net.UnknownHostException;

/**
 * 
 * @author ramon.daester
 * @version 1.0 "11.06.2015"
 * 
 * Die ServoControl Klasse, ermöglicht es einen Servo über einen Tinkerforge Servo-Brick zu steueren.
 * Dabei wurden zwei Methoden für das öffnen bzw. schliessen eines Greifers erstellt. Hier kann die gewünschte Position direkt übergeben werden.
 * UID muss für jeden Brick angepasst werden. Die Softwarec "BrickViewer" für das Auslesen der BrickID kann unter: http://www.tinkerforge.com/de/doc/Downloads.html geladen werden. 
 * Java API kann unter: http://download.tinkerforge.com/bindings/java/tinkerforge_java_bindings_2_1_4.zip geladen werden.
 */

public class ServoControl
{

    private static final String HOST = "localhost";  // set localhost when Brick is connected to USB-Port
    private static final int PORT = 4223; // set port 4223 when Brick is connected to USB-Port
    private static final String UID = "6xi9Hh"; // set Brick ID
    private static final int minPulse = 1000, maxPulse = 2000; // min and max Pulse value
    private static final int minDegree = -10000, maxDegree = 10000; // min and max Degree Value
    private static final int Periode = 19500; // periode value
    private static final int openAcceleration = 0xFFFF, closeAcceleration = 0xFFFF; // open and close acceleration value
    private static final int openVelocity = 0xFFFF, closeVelocity = 0xFFFF; // open and close Verlocity value
    private static final int servoNr = 0; // servo connection port

    public void openGripper(int pos) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {
        IPConnection ipcon = new IPConnection(); // Create IP connection
        BrickServo servo = new BrickServo(UID, ipcon); // Create device object

        ipcon.connect(HOST, PORT); // Connect to brick
        servo.setOutputVoltage(5000); // set Servo voltage

        servo.setDegree((short) servoNr, (short) minDegree, (short) maxDegree); // set Degree parameter
        servo.setPulseWidth((short) servoNr, minPulse, maxPulse); // set PulseWidth parameter
        servo.setPeriod((short) servoNr, Periode); // set Period parameter
        servo.setAcceleration((short) servoNr, openAcceleration); // set Acceleration parameter
        servo.setVelocity((short) servoNr, openVelocity); // set Velocity parameter
        servo.setPosition((short) servoNr, (short) pos); // set Position parameter
        servo.enable((short) servoNr); // activate Servo
    }

    public void closeGripper(int pos) throws IOException, UnknownHostException, AlreadyConnectedException, TimeoutException, NotConnectedException
    {
        IPConnection ipcon = new IPConnection(); // Create IP connection
        BrickServo servo = new BrickServo(UID, ipcon); // Create device object

        ipcon.connect(HOST, PORT); // Connect to brickd
        servo.setOutputVoltage(5000); // set Servo voltage

        servo.setDegree((short) servoNr, (short) minDegree, (short) maxDegree); // set Degree parameter
        servo.setPulseWidth((short) servoNr, minPulse, maxPulse); // set PulseWidth parameter
        servo.setPeriod((short) servoNr, Periode); // set Period parameter
        servo.setAcceleration((short) servoNr, closeAcceleration); // set Acceleration parameter
        servo.setVelocity((short) servoNr, closeVelocity); // set Velocity parameter

        servo.setPosition((short) servoNr, (short) -pos); // setPositon parameter
        servo.enable((short) servoNr); //active Servo
    }

    public static void main(String args[]) throws Exception // Main Test
    {
        ServoControl tS = new ServoControl();

        tS.closeGripper(4000);
        Thread.sleep(5000);
        tS.openGripper(9000);
    }
}
