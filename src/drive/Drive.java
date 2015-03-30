/*
 *Die Drive Class wird nur von der WayController Class benutzt. Die dirve Class regelt nur das Anfahren, Fahren und Abbremsen des Robotinos.
 *Dies ist nötig um mögichst wenig Schlupf zu haben.
 */
package drive;

import rec.robotino.api2.*;

/**
 *
 * @author Bryan, Ramon
 */
public class Drive
{

    private Position target;
    private Position actual;
    private Position difference;

    private Speed speed;

    private float maxSpeed;
    private float xSpeed;
    private float ySpeed;
    private float omega;

    private boolean accelerateOK;
    private boolean travelOK;
    private boolean decelerateOK;

    OmniDrive od;

    public Drive()
    {
        od = new OmniDrive();
    }

    public void setMaxSpeed(float maxSpeed)
    {
        this.maxSpeed = maxSpeed;
    }

    public void setTarget(Position target)
    {
        this.target = target;
    }

    public boolean accelerate()
    {
        difference = target.diff(actual);
        if (difference.getX() > 0.01 || difference.getX() < -0.01)
        {
            if (xSpeed <= maxSpeed && xSpeed >= -maxSpeed)
            {
                if (difference.getX() > 0)
                {
                    xSpeed = xSpeed + 0.01f;
                } else
                {
                    xSpeed = xSpeed - 0.01f;
                }
            }
        }
        else 
        {
            xSpeed = 0f;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return false;
    }

    public boolean travel()
    {
        od.setVelocity(xSpeed, ySpeed, omega);
        return false;
    }

    public boolean decelerate()
    {
        od.setVelocity(xSpeed, ySpeed, omega);
        return false;
    }
    
    public static void main(String[] args) //Drive Class testen.
    {
        Drive d =new Drive();
        
    }
}
