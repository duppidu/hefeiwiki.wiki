/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import rec.robotino.api2.Odometry;
/**
 *Die SolidOdometry Class berechnet die Theoretische Position des Robotinos anhand der Drehgeber die in den Motoren integriert sind.
 *Die Class verfügt über mehrere Setter und Getter. Die Koordinaten können zusammen oder separat eingegeben werden.
 *Die Koordinaten oder Geschwindigkeiten werden jedoch separat ausgelesen. 
 * @author Bryan
 */
public class SolidOdometry extends Odometry
{

    private double x, y, phi; //Koordinaten werden in Meter angegeben, Winkel in rad
    private float vx, vy, omega; //Geschwindigkeiten in m/s oder rad/s

    public void setX(double x)
    {
        this.x=x;
        set(x, y, phi);
    }

    public void setY(double y)
    {
        this.y=y;
        set(x, y, phi);
    }

    public void setPhi(double phi)
    {
        this.phi=phi;
        set(x, y, phi);
    }
    
    public void setXYPhi(double x, double y, double phi)
    {
        this.x=x;
        this.y=y;
        this.phi=phi;
        set(x,y,phi);
    }

    public double getX()
    {
        return x;
    }

    public double getY()
    {
        return y;
    }

    public double getPhi()
    {
        return phi;
    }

    public float getVx()
    {
        return vx;
    }

    public float getVy()
    {
        return vy;
    }

    public float getOmega()
    {
        return omega;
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
