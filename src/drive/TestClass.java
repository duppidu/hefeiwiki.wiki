/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.RobotCom;

/**
 *
 * @author Bryan
 */
public class TestClass
{
    static RobotCom com;
    static PositionController pc;
    static Coords c;

    public static void main(String[] args)
    {
        com = new RobotCom();
        com.setAddress("192.168.0.201");
        com.connectToServer();
        
        
        pc = new PositionController();
        c = new Coords();
        c.setPosition(0, 0, 0);
        pc.setPosition(c);
    }
}
