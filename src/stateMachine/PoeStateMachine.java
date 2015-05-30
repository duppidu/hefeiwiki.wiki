package stateMachine;

import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;

//Package Imports
import drive.WayController;
import drive.Drive;
import refBox.PoeRefbox;
import cam.*;
import fieldcommander.ExploControll;

//MQTT Imports
import comm.MqttCom;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * Lukas Hofmann
 */
public class PoeStateMachine implements Runnable, MqttCallback
{

    MqttCom mqtt;
    private boolean inPosField = false;
    private boolean backwards = false;
    private String pathActions = "/robo/local/pos/action";
    private String pathInPos = "/robo/local/pos/inpos";
    private String pathTag = "/robo/local/cam/tag";
    private String pathColor = "/robo/local/cam/color";
    private String pathOutput = "/robo/local/pos/output";
    private String brokerIp = "tcp://" + Main.cfg.robotIp + ":1883";
    private String clientId = "HFTMSample";

    public void PoeStateMachine()
    {
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
        try
        {
            mqtt = new MqttCom(brokerIp, clientId);
            mqtt.setCallback(this,pathActions);
            mqtt.setCallback(this,pathInPos);
        } catch (MqttException ex)
        {
        }

    }

    /**
     * State Machine
     */
    public void handleState() throws MqttException
    {
        System.out.println("Handle");
        //System.out.println("Start: Waycontroller");
        //WayController wc = new WayController();     //Create instance of Waycontroller
        //System.out.println("Enable Waycontroller");
        //wc.enableWayController();
        System.out.println("Start: ExploController");
        ExploControll ec = new ExploControll();     //Create instance of Explocontroller
        System.out.println("Start: RefBox");
        PoeRefbox re = new PoeRefbox();             //Create instance of Refbox
        re.start();                                 //Start Refbox
    }

    public void handleTag(MqttMessage message) throws MqttException
    {
        int id;
        id =  Integer.parseInt(message.toString());
        
        if (id==1||id==17||id==33||id==177||id==65||id==81||id==97||id==113||id==129||id==145||id==161||id==49)
        {
            mqtt.send(pathActions,"approach");
        }
        if (id==2||id==18||id==34||id==178||id==66||id==82||id==98||id==114||id==130||id==146||id==162||id==50)   
        {
            System.out.println("Figg Di Mir wei ke Output");   
        }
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
            if (inPosField)
            {
                mqtt.send(pathActions, "explore");
                inPosField = false;
            }
            if (backwards)
            {
                mqtt.send(pathActions, "backwards");
                backwards = false;
            }

        } catch (MqttException ex)
        {
            Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    /*
     MQTT interface Methods
     */

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        //---------------------------------------------------------------
        //If a message is send on the actions Topic
        if (topic.equals(pathActions))
        {

        }
        //---------------------------------------------------------------
        //If a message is send on the inPos Topic
        if (topic.equals(pathInPos))
        {
            if (message.toString().equals("field"))
            {
                inPosField = true;
            } else
            {
                inPosField = false;
            }
            if (message.toString().equals("mps"))
            {
                MarkerDetection md = new MarkerDetection();
            }
            if (message.toString().equals("belt"))
            {
                ColorDetectionRobiRdy color = new ColorDetectionRobiRdy();
            }

        //Set inPosField to false in the else case
        }

        //---------------------------------------------------------------
        //If a message is send on the tag Topic
        if (topic.equals(pathTag))
        {
            handleTag(message);
        }
        //---------------------------------------------------------------
        //If a message is send on the Color Topic from the Cam
        if (topic.equals(pathColor))
        {
            backwards = true;
        }

    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    public static void main(String[] args)
    {
        PoeStateMachine sm = new PoeStateMachine();
        try
        {
            sm.handleState();
        } catch (MqttException ex)
        {
            Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
