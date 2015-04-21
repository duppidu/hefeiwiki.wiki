/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

/**
 *
 * @author ramon.daester
 */
public class BetaAngle
{
    double beta;
    
    public double getBetaAngle(int x, int y)
    {
   
        if (x>0 && y >0)
        {
            beta = (Math.atan(y/x)*180/Math.PI);
        }

        return beta;
    }
    
    public static void main(String[] args)
    {
        BetaAngle a = new BetaAngle();
        
        System.out.println(a.getBetaAngle(4, 4));
    }
}
