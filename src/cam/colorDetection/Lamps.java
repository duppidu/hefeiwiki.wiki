/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package cam.colorDetection;

import java.io.Serializable;

/**
 *
 * @author thomas.duppenthaler
 */
public class Lamps implements Serializable
{
    boolean redOn,redFlashing,orangeOn,orangeFlashing,greenOn,greenFlashing;

    public Lamps(boolean redOn, boolean redFlashing, boolean orangeOn, boolean orangeFlashing, boolean greenOn, boolean greenFlashing)
    {
        this.redOn = redOn;
        this.redFlashing = redFlashing;
        this.orangeOn = orangeOn;
        this.orangeFlashing = orangeFlashing;
        this.greenOn = greenOn;
        this.greenFlashing = greenFlashing;
    }

   
    
    public Lamps()
    {
        
    }

    public void setRedOn(boolean redOn)
    {
        this.redOn = redOn;
    }

    public void setRedFlashing(boolean redFlashing)
    {
        this.redFlashing = redFlashing;
    }

    public void setOrangeOn(boolean orangeOn)
    {
        this.orangeOn = orangeOn;
    }

    public void setOrangeFlashing(boolean orangeFlashing)
    {
        this.orangeFlashing = orangeFlashing;
    }

    public void setGreenOn(boolean greenOn)
    {
        this.greenOn = greenOn;
    }

    public void setGreenFlashing(boolean greenFlashing)
    {
        this.greenFlashing = greenFlashing;
    }

    public boolean isRedOn()
    {
        return redOn;
    }

    public boolean isRedFlashing()
    {
        return redFlashing;
    }

    public boolean isOrangeOn()
    {
        return orangeOn;
    }

    public boolean isOrangeFlashing()
    {
        return orangeFlashing;
    }

    public boolean isGreenOn()
    {
        return greenOn;
    }

    public boolean isGreenFlashing()
    {
        return greenFlashing;
    }

    @Override
    public String toString()
    {
        return "Lamps{" + "redOn=" + redOn + ", redFlashing=" + redFlashing + ", orangeOn=" + orangeOn + ", orangeFlashing=" + orangeFlashing + ", greenOn=" + greenOn + ", greenFlashing=" + greenFlashing + '}';
    }

   
    
}
