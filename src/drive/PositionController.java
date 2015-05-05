/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.MqttException;
import rec.robotino.api2.Odometry;

/**
 * Die PositionController Class berechnet die Theoretische Position des
 * Robotinos anhand der Drehgeber die in den Motoren integriert sind. Die Class
 * verfügt über mehrere Setter und Getter. Die Koordinaten können zusammen oder
 * separat eingegeben werden. Die Koordinaten oder Geschwindigkeiten werden
 * jedoch separat ausgelesen.
 *
 * @author Bryan
 */
public class PositionController extends Odometry
{

    MqttCom mqtt;
    private Coord actualPos, lastcoords, difference;
    private Speed speed;
    public static final double tolerance = 0.001;
    private String ip;

    public void setPos(Coord coords)
    {
        set(coords.getX(), coords.getY(), (((coords.getPhi()) / 180) * Math.PI));
    }

    public PositionController()
    {
        speed = new Speed();
        actualPos = new Coord();
        lastcoords = new Coord();
        mqtt = new MqttCom("tcp://"+Main.cfg.robotIp+":1883", "PositionController");
    }

    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        if (phi > 0)
        {
            actualPos.setPosition(x, y, ((phi / Math.PI) * 180));
        } else
        {
            actualPos.setPosition(x, y, (360 + (phi / Math.PI) * 180));
        }
        speed.setSpeed(vx, vy, (float) ((omega / Math.PI) * 180));
        difference = actualPos.sub(lastcoords);
        if (mqtt != null && (difference.getX() > tolerance || difference.getX() < -tolerance || difference.getY() > tolerance || difference.getY() < -tolerance || difference.getPhi() > tolerance || difference.getPhi() < -tolerance))
        {
            try
            {
                mqtt.send("robo/local/pos/actual", actualPos, 1, true);
                mqtt.send("robo/local/pos/speed", speed, 1, true);
                lastcoords.setPosition(actualPos.getX(), actualPos.getY(), actualPos.getPhi());
            } catch (MqttException ex)
            {
            }
        }
    }
}
