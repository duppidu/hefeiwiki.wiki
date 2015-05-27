
package stateMachine;

import comm.MqttCom;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;
import drive.WayController;
import drive.Drive;
import refBox.PoeRefbox;
import cam.*;
import fieldcommander.ExploControll;

/**
 *
 * Lukas Hofmann
 */
public class PoeStateMachine implements Runnable
{

    MqttCom mqtt;
    

    /**
     * In dieser Methode werden die verschiedenen Zustände im Spiel und deren
     * Subzustände des Robotinos gehandelt und auf den Brocker gehört     
     */
    public void handle() throws MqttException
    {
        //System.out.println("Start: Waycontroller");
        //WayController wc = new WayController();     //Create instance of Waycontroller
        //System.out.println("Enable Waycontroller");
        //wc.enableWayController();                   //Start Waycontroller
        System.out.println("Start: ExploController");
        ExploControll ec = new ExploControll();     //Create instance of Explocontroller
        System.out.println("Start: RefBox");
        PoeRefbox re = new PoeRefbox();             //Create instance of Refbox
        re.start();
        /*
        
        */
    }

    /**
     * Nur zu Testzwecken...
     *
     * @param args
     * 
     * Run Methode für den Scheduler
     */
    @Override
    public void run()
    {
        try
        {
            handle();
        } catch (MqttException ex)
        {
            Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    

    public static void main(String[] args)
    {
        PoeStateMachine sm = new PoeStateMachine();
        try
        {
            sm.handle();
        } catch (MqttException ex)
        {
            Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}