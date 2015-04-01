/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import java.io.Serializable;

/**
 *
 * @author Bryan
 */
public class Coords implements Serializable
{

    private double x;
    private double y;
    private double phi;
    private double deltaX;
    private double deltaY;
    private double deltaPhi;

    Coords difference;

    public Coords()
    {
    }

    public Coords(double x, double y, double phi)
    {
        setPosition(x, y, phi);
    }

    public void setPosition(double x, double y, double phi)
    {
        this.x = x;
        this.y = y;
        this.phi = phi;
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

    public Coords diff(Coords position)
    {
        deltaX = this.x - position.getX();
        deltaY = this.y - position.getY();
        deltaPhi = this.phi - position.getPhi();
        difference = new Coords();
        difference.setPosition(deltaX, deltaY, deltaPhi);
        return difference;
    }

    @Override
    public String toString()
    {
        return "Coords{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
    }
    
    
}
