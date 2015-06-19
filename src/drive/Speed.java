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
public class Speed implements Serializable
{

    private float vx;
    private float vy;
    private float omega;

    Speed(float vx, float vy, float omega) {
        this.vx = vx;
        this.vy = vy;
        this.omega = omega;
    }

    public Speed() {
    }
    
    

    public void setSpeed(float vx, float vy, float omega)
    {
        this.vx = vx;
        this.vy = vy;
        this.omega = omega;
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

    public String toString()
    {
        return "Data{" + "vx=" + vx + ", vy=" + vy + ", omega=" + omega + '}';
    }
    
}
