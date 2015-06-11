/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import rec.robotino.api2.*;

/**
 *
 * @author Bryan
 */
public class CrashControll 
{
    Bumper b;
    public CrashControll()
    {
        b = new Bumper();
    }
    public boolean crash()
    {
        return b.value();
    }

   
}
