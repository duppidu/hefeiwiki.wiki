/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

/**
 *
 * @author Felix
 */
public class ZoneCommander
{

    private String ZoonDedector(double x, double y)
    {
        if ((x > 0 && x < 2000) && (y > 0 && y < 1500))
        {
            return "Z1";
        }
        else if((x>1500 && x<3000) && (y>0 && y<2000))
        {
            return "Z2";
        }
        else if((x>2000 && x<4000)&&(y>0 && y<1500))
        {
        return "Z5";
        }
        
       return null;
    }
    

    
    

    public static void main(String[] args)
    {

    }
}

