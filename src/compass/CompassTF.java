package compass;

import com.tinkerforge.BrickIMU;
import com.tinkerforge.IPConnection;

/**
 *
 * @author ramon.daester, michael.johner
 * @version 1.0 "01.04.2015"
 * 
 * Die ServoControl Klasse, ermöglicht es einen Servo über einen Tinkerforge Servo-Brick zu steueren.
 * Dabei wurden zwei Methoden für das öffnen bzw. schliessen eines Greifers erstellt. Hier kann die gewünschte Position direkt übergeben werden.
 * UID muss für jeden Brick angepasst werden. Die Softwarec "BrickViewer" für das Auslesen der BrickID kann unter: http://www.tinkerforge.com/de/doc/Downloads.html geladen werden. 
 * Java API kann unter: http://download.tinkerforge.com/bindings/java/tinkerforge_java_bindings_2_1_4.zip geladen werden.
 */
public class CompassTF
{

    private static final String HOST = "localhost"; //localhost fuer den Anschluss des IMU via USB
    private static final int PORT = 4223; //4223 fuer den Anschluss des IMU via USB
    private static String UID;
    private static float x, y, z, w;
    private static double degree, zAngle;

    IPConnection ipcon;
    BrickIMU imu;

    public CompassTF(String ImuID) throws Exception     //CompassTF konstruktor inkl. uebergabe der ImuID
    {                                                   //ID des IMU, muss zuerst ueber die Tinkerforge Software ausgelesen werden
        ipcon = new IPConnection(); //Instanzieren der Verbindung
        UID = ImuID;
        imu = new BrickIMU(UID, ipcon); //Instanzieren eines neuen IMU
        ipcon.connect(HOST, PORT); //Verbindung mit dem IMU Herstellen
    }

    public void setQuaternion() throws Exception
    {
        x = imu.getQuaternion().x; //Abfrage des Quaternion X-Achse
        y = imu.getQuaternion().y; //Abfrage des Quaternion y-Achse
        z = imu.getQuaternion().z; //Abfrage des Quaternion z-Achse
        w = imu.getQuaternion().w; //Abfrage des Quaternion w-Achse
    }

    public double getDegreeAngle()
    {
        zAngle = (Math.atan2(-2.0 * (x * y + w * z), 1.0 - 2.0 * (x * x + z * z)) * 180 / Math.PI); //Umrechnung Quaternion in Grad

        degree = zAngle + 180; //Kompenstation des negativ Winkels

        degree = degree * 100;              //Kürzung des Winkels auf zwei Stellen nach dem Komma
        degree = Math.round(degree);
        degree = degree / 100;

        return degree;  //Rueckgabe des Winkels in Grad
    }

    public double getRadAngle()
    {
        double rad = Math.toRadians(degree); //Umrechnung des Winkels von Grad in Rad

        rad = rad * 100;                    //Kürzung des Radianten auf zwei Stellen nach dem Komma
        rad = Math.round(rad);
        rad = rad / 100;

        return rad; //Rueckgabe des Winkels in Rad
    }

    public static void main(String args[]) throws Exception //Testen der Winkelausgabe in Grad und Rad
    {
        CompassTF crf = new CompassTF("63n425"); //Instanzieren eines neuen Kompass inkl. uebergabe der ImuID

        while (true)
        {
            crf.setQuaternion();

            System.out.println("Grad:\t" + crf.getDegreeAngle()); //Anzeigen Grad
            System.out.println("Rad:\t" + crf.getRadAngle() + "\n"); //Anzeigen Rad

            Thread.sleep(500);  //Sleeptime, als wiederholungsrate
        }
    }
}
