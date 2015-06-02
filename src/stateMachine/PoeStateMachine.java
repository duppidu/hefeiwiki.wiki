package stateMachine;

import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;

//Package Imports
import cam.MarkerDetection;

//MQTT Imports
import comm.MqttCom;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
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
    private boolean approach = false;
    private String pathActions = "/robo/local/pos/actions";
    private String pathInPos = "/robo/local/pos/inpos";
    private String pathTag = "/robo/local/cam/tag";
    private String pathColor = "/robo/local/cam/color";
    private String pathOutput = "/robo/local/pos/output";
    private String brokerIp = "tcp://" + Main.cfg.robotIp + ":1883";
    private String clientId = "PoeRefBox";
    MarkerDetection md;

    public PoeStateMachine() throws MqttException
    {
        mqtt = new MqttCom(brokerIp, clientId);
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);

        mqtt.setCallback(this, pathActions);
        mqtt.setCallback(this, pathInPos);

    }

    public void handleTag(MqttMessage message) throws MqttException
    {
        int id;
        id = Integer.parseInt(message.toString());

        if (id == 1 || id == 17 || id == 33 || id == 177 || id == 65 || id == 81 || id == 97 || id == 113 || id == 129 || id == 145 || id == 161 || id == 49)
        {
            
            approach = true;
        }
        if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50)
        {
            System.out.println("Output Tag erkannt");
            System.out.println("Umfahren der Maschine nicht Unterstützt");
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
        if (inPosField)
        {
            try
            {
                mqtt.sendString(pathActions, "explore");
            } catch (MqttException ex)
            {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
            }
            inPosField = false;
        }
        if (approach)
        {
            try
            {
                mqtt.send(pathActions, "approach");
            } catch (MqttException ex)
            {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
            }
           approach = false;
        }
        if (backwards)
        {
            try
            {
                mqtt.sendString(pathActions, "backwards");
            } catch (MqttException ex)
            {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
            }
            backwards = false;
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
        if (topic.equals(pathActions))
        {
            
        }
        if (topic.equals(pathInPos))
        {

            if (message.toString().equals("field"))
            {
                inPosField = true;
            }
            if (message.toString().equals("mps"))
            {
                md = new MarkerDetection();
            }
            if (message.toString().equals("belt"))
            {

            }
        }

        if (topic.equals(pathTag))
        {
            handleTag(message);
        }
        if (topic.equals(pathColor))
        {
            backwards = true;
        }

    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    public static void main(String[] args)
    {

    }
}
