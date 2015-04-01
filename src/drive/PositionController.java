/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import comm.RobotCom;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;
import rec.robotino.api2.Odometry;

/**
 * Die SolidOdometry Class berechnet die Theoretische Position des Robotinos
 * anhand der Drehgeber die in den Motoren integriert sind. Die Class verfügt
 * über mehrere Setter und Getter. Die Koordinaten können zusammen oder separat
 * eingegeben werden. Die Koordinaten oder Geschwindigkeiten werden jedoch
 * separat ausgelesen.
 *
 * @author Bryan
 */
public class PositionController extends Odometry
{

    private double x, y, phi; //Koordinaten werden in Meter angegeben, Winkel in rad
    private float vx, vy, omega;
    MqttCom mqtt;
    private Coords coords;
    private Speed speed;

    public void setPosition(Coords coords)
    {
        x = coords.getX();
        y = coords.getY();
        phi = coords.getPhi();
        set(x, y, phi);
    }

    public PositionController()
    {
        
        speed = new Speed();
        coords = new Coords();
        //MqttCom mqttCom = new MqttCom("tcp://127.0.0.1:1883", "Drive");
        mqtt = new MqttCom("tcp://192.168.0.201:1883", "Drive");
        
    }

    

    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        coords.setPosition(x, y, phi);
        speed.setSpeed(vx, vy, omega);
        System.out.println("funzet");
        /*
         try
         {
           mqtt.send("robo/local/pos/actual", coords);
           mqtt.send("robo/local/pos/speed", speed);
         } catch (MqttException ex)
         {
         Logger.getLogger(PositionController.class.getName()).log(Level.SEVERE, null, ex);
         }*/
    }
}
