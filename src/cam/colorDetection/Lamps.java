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
    boolean redShine,redBlink,orangeShine,greenShine;

    public Lamps(boolean redShine, boolean redBlink, boolean orangeShine, boolean greenShine)
    {
        this.redShine = redShine;
        this.redBlink = redBlink;
        this.orangeShine = orangeShine;
        this.greenShine = greenShine;
    }
    
    public Lamps()
    {
        
    }

    public boolean isRedShine()
    {
        return redShine;
    }

    public boolean isRedBlink()
    {
        return redBlink;
    }

    public boolean isOrangeShine()
    {
        return orangeShine;
    }

    public boolean isGreenShine()
    {
        return greenShine;
    }

    public void setRedShine(boolean redShine)
    {
        this.redShine = redShine;
    }

    public void setRedBlink(boolean redBlink)
    {
        this.redBlink = redBlink;
    }

    public void setOrangeShine(boolean orangeShine)
    {
        this.orangeShine = orangeShine;
    }

    public void setGreenShine(boolean greenShine)
    {
        this.greenShine = greenShine;
    }
    
}
