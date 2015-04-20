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
    static Coord c;
    static Drive drive;

    public static void main(String[] args)
    {
        com = new RobotCom();
        com.setAddress("192.168.0.201");
        com.connectToServer();
        pc = new PositionController();
        pc.setPos(new Coord(0, 0, 0));
        
        drive = new Drive();
        while (true)
        {
            drive.test();
        }
                
    }
}
