/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package fieldcommander;

import comm.MqttCom;
import drive.Coord;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.LogFact;
import main.Main;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
/**
 *
 * @author Felix
 */
public class ExploControllMain implements MqttCallback, Runnable
{
    
     //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    private final String PathMqttUser = "ProductControll";
    private final String PathNewExploJob1 = "/robo/local/explo/newjob1";//Robi 1
    private final String PathNewExploJob2 = "/robo/local/explo/newjob2";//Robi 2
    private final String PathNewExploJob3 = "/robo/local/explo/newjob3";//Robi 3
    private final String NeedExploJob = "/field/explo/getjob";//Master PC
 
    private final String ipMaster = "tcp://172.26.0.2:1883";
    private final String IpRobi1 = "tcp://172.26.1.1:1883";
    private final String IpRobi2 = "tcp://172.26.1.2:1883";
    private final String IpRobi3 = "tcp://172.26.1.3:1883";

    static List<Integer> exploJobs = new ArrayList<>();//Speichern von allen ExploJobs
    
    private static org.apache.log4j.Logger pc;

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ExploControllMain() throws MqttException
    {
        //ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        
        mqttRobi1 = new MqttCom(IpRobi1, PathMqttUser);
        //mqttRobi2 = new MqttCom(IpRobi2, PathMqttUser);
        //mqttRobi3 = new MqttCom(IpRobi3, PathMqttUser);
        mqttMaster = new MqttCom(ipMaster, PathMqttUser);
        
        mqttMaster.setCallback(this,NeedExploJob);
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
    }

    
     @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
                
                
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void run()
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }


    
    
    
}
