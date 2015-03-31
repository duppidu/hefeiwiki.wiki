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
public class Position implements Serializable
{

    private double x;
    private double y;
    private double phi;
    private double deltaX;
    private double deltaY;
    private double deltaPhi;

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

    public Position diff(Position position)
    {
        deltaX = this.x - position.getX();
        deltaY = this.y - position.getY();
        deltaPhi = this.phi - position.getPhi();
        Position difference = new Position();
        difference.setPosition(deltaX, deltaY, deltaPhi);
        return difference;
    }
}
