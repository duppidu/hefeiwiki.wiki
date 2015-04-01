/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

/**
 *
 * @author Ken Kaufmann
 */
public class WayController {

    public void goToTargetPosition() {
        Drive drive = new Drive();

        drive.setTarget(null);

        /*while (drive.acceleratePhi() == false) {
            drive.acceleratePhi();
        }
*/
        while (drive.accelerateX() == false)
        {
            drive.accelerateX();
        }
        
       /* while (drive.accelerateY() == false) {
            drive.accelerateY();
        }*/

        while (drive.travelX() == false)
        {
            drive.travelX();
        }
        
        while (drive.accelerateX() == false)
        {
            drive.decelerateX();
        }
        
    }

}
