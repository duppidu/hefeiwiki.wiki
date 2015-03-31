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

    private double toleranz;
    private double breakDistance;

    private float maxSpeed;
    private float xSpeed;
    private float ySpeed;
    private float omega;
    private float beschleunigung;
    private float aproachSpeed;

    OmniDrive od;

    public Drive()
    {
        od = new OmniDrive();
    }

    public void setTarget(Position target)
    {
        this.target = target;
    }

    /**
     * Vergleicht ob der Robotino sich in der geforderten Toleranz befindet.
     * Wenn ja fährt er nicht an. Wenn nein beschleunigt der Robotino langsam
     * auf die Reisegeschwindigkeit. Ist diese erreicht wird true ausgegeben.
     *
     * @author Bryan, Ramon
     */
    public boolean accelerateX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > toleranz || difference.getX() < -toleranz)
        {
            if (xSpeed < maxSpeed && xSpeed > -maxSpeed)
            {
                if (difference.getX() > 0)
                {
                    xSpeed = xSpeed + beschleunigung;
                } else
                {
                    xSpeed = xSpeed - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            xSpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean accelerateY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > toleranz || difference.getY() < -toleranz)
        {
            if (ySpeed < maxSpeed && ySpeed > -maxSpeed)
            {
                if (difference.getY() > 0)
                {
                    ySpeed = ySpeed + beschleunigung;
                } else
                {
                    ySpeed = ySpeed - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            ySpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean acceleratePhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > toleranz || difference.getPhi() < -toleranz)
        {
            if (omega < maxSpeed && omega > -maxSpeed)
            {
                if (difference.getPhi() > 0)
                {
                    omega = omega + beschleunigung;
                } else
                {
                    omega = omega - beschleunigung;
                }
                finish = false;
            } else
            {
                finish = true;
            }
        } else
        {
            omega = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    /**
     * Befindet sich der Roboter innerhalb des Bremsbereiches wird true
     * ausgegeben. Befindet er sich jedoch nicht in diesem Bereich fährt der
     * Robotino weiter.
     *
     * @author Bryan, Ramon
     */
    public boolean travelX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > breakDistance || difference.getX() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    public boolean travelY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > breakDistance || difference.getY() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    public boolean travelPhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > breakDistance || difference.getPhi() < -breakDistance)
        {
            od.setVelocity(xSpeed, ySpeed, omega);
            finish = false;
        } else
        {
            finish = true;
        }
        return false;
    }

    /**
     * Der Robotino bremst langsam ab bis er sich mit der Aproachgeschwindigkeit
     * an den Zielpunkt heranfährt. ist der Zielpunkt erreicht stopt er und die
     * Methode gibt ein true zurück.
     *
     * @author Bryan, Ramon
     */
    public boolean decelerateX()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getX() > toleranz || difference.getX() < -toleranz)
        {
            if (xSpeed > aproachSpeed || xSpeed < -aproachSpeed)
            {
                if (difference.getX() > 0)
                {
                    xSpeed = xSpeed - beschleunigung;
                } else
                {
                    xSpeed = xSpeed + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            xSpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean decelerateY()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getY() > toleranz || difference.getY() < -toleranz)
        {
            if (ySpeed > aproachSpeed || ySpeed < -aproachSpeed)
            {
                if (difference.getY() > 0)
                {
                    ySpeed = ySpeed - beschleunigung;
                } else
                {
                    ySpeed = ySpeed + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            ySpeed = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

    public boolean deceleratePhi()
    {
        boolean finish;
        difference = target.diff(actual);
        if (difference.getPhi() > toleranz || difference.getPhi() < -toleranz)
        {
            if (omega > aproachSpeed || omega < -aproachSpeed)
            {
                if (difference.getPhi() > 0)
                {
                    omega = omega - beschleunigung;
                } else
                {
                    omega = omega + beschleunigung;
                }
                finish = false;
            } else
            {
                finish = false;
            }
        } else
        {
            omega = 0f;
            finish = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return finish;
    }

}
