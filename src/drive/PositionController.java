/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import rec.robotino.api2.Odometry;
/**
 *Die SolidOdometry Class berechnet die Theoretische Position des Robotinos anhand der Drehgeber die in den Motoren integriert sind.
 *Die Class verfügt über mehrere Setter und Getter. Die Koordinaten können zusammen oder separat eingegeben werden.
 *Die Koordinaten oder Geschwindigkeiten werden jedoch separat ausgelesen. 
 * @author Bryan
 */
public class PositionController extends Odometry
{

    private double x, y, phi; //Koordinaten werden in Meter angegeben, Winkel in rad
    private float vx, vy, omega; //Geschwindigkeiten in m/s oder rad/s
    MqttCom mqtt;

    public void setPosition(Coords position)
    {
       x=position.getX();
       y=position.getY();
       phi=position.getPhi();
       set(x, y, phi);
    }
        
    public Coords getPosition()
    {
        Coords p = new Coords();
        p.setPosition(x, y, phi);
        return p;        
    }
    
    public Speed getSpeed()
    {
        Speed v = new Speed(vx, vy, omega);
        return v;        
    }

    public PositionController()
    {
        mqtt = new MqttCom("tcp://127.0.0.1:1883", "PositionController");
    }

    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        this.x = x;
        this.y = y;
        this.phi = phi;
        this.vx = vx;
        this.vy = vy;
        this.omega = omega;
        
    }
   }
