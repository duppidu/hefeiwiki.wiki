/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.RobotCom;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 *
 * @author Ken Kaufmann
 */
public class WayController //extends Application
{

    
    Drive drive;
    Coords cd;

    public WayController()
    {
        drive= new Drive();
        cd = new Coords();
    }

    
    
    public void goToTargetPosition()
    {
        cd.setPosition(1, 0, 0);

        drive.setTarget(cd);

        drive.setAngle();
        drive.travel();
        drive.approach();

    }

/*
    @Override
    public void start(Stage primaryStage) throws Exception
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    */
}
