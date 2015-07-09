/**
 *
 */
package Master;

import comm.MqttCom;
import fieldcommander.Mps;
import fieldcommander.Zones;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.LogFact;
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

    private Boolean sendExploJobRobi1 = false;
    private Boolean sendExploJobRobi2 = false;
    private Boolean sendExploJobRobi3 = false;
    private String Zone;//Sendet die Anzufahrende Zone dem Robi (neuer Job)
    private String actualRef;
    public static String[] actParts;

    //Banötigte instanzen werden erstellt.
    Zones z = new Zones();
    Mps m = new Mps();

    //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    private final String PathMqttUser = "ProductControll";
    private final String PathNewExploJob1 = "/robo/local/explo/newjob1";//Robi 1
    private final String PathNewExploJob2 = "/robo/local/explo/newjob2";//Robi 2
    private final String PathNewExploJob3 = "/robo/local/explo/newjob3";//Robi 3
    private final String NeedExploJob = "/field/explo/getjob";//Master PC
    private final String PathZone = "/robo/local/refbox/zones";//Erhaltene Zonen von Refbox

    private final String IpMaster = "tcp://172.26.0.2:1883";
    private final String IpRobi1 = "tcp://172.26.1.1:1883";
    private final String IpRobi2 = "tcp://172.26.1.2:1883";
    private final String IpRobi3 = "tcp://172.26.1.3:1883";

    static List<String> exploJobs = new ArrayList<>();//Speichern von allen ExploJobs

    private static org.apache.log4j.Logger ecm;

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ExploControllMain() throws MqttException
    {

        mqttRobi1 = new MqttCom(IpRobi1, PathMqttUser);
        //mqttRobi2 = new MqttCom(IpRobi2, PathMqttUser);
        //mqttRobi3 = new MqttCom(IpRobi3, PathMqttUser);
        mqttMaster = new MqttCom(IpMaster, PathMqttUser);
        ExploControllMain.ecm = LogFact.getMaster();// Logger

        try
        {

            mqttMaster.setCallback(this, NeedExploJob);
            mqttMaster.setCallback(this, PathZone);

        } catch (MqttException ex)
        {
            //Gibt allfällige exceptions aus.
            ecm.error("Callback Exception", ex);
        }
        //Scheduler im allgemeinen Pool starten.
        Main.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        if (topic.equals(NeedExploJob))
        {
            
            if (message.toString().equals("1"))
            {
                sendExploJobRobi1 = true;
                ecm.debug("Message: Need ExploJob From Robotino 1");
                
                
            }
            if (message.toString().equals("2"))
            {
                sendExploJobRobi2 = true;
                ecm.debug("Message: Need ExploJob From Robotino 2");
            }
            if (message.toString().equals("3"))
            {
                sendExploJobRobi3 = true;
                ecm.debug("Message: Need ExploJob From Robotino 3");

            }

        }
        if (topic.equals(PathZone))
        {

            actualRef = message.toString();
            actParts = actualRef.split("-Z");
            handleexploCoords(actParts);
            ecm.debug("ActualRef: " + actualRef);

        }

    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void run()
    {
        if (sendExploJobRobi1)//Senden an Robi 1
        {
            try
            {
                mqttRobi1.sendString(PathNewExploJob1, Zone);
            } catch (MqttException ex)
            {
                ecm.error("Exception Send Job to Robi 1", ex);
            }
        } else if (sendExploJobRobi2)//Senden an Robi 2
        {
            try
            {
                mqttRobi2.sendString(PathNewExploJob2, Zone);
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControllMain.class.getName()).log(Level.SEVERE, null, ex);
            }
        } else if (sendExploJobRobi3)//Senden an Robi 3
        {
            try
            {
                mqttRobi3.sendString(PathNewExploJob3, Zone);
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControllMain.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    /**
    public void prioritiSort()
    {
        String temp;
        if(actParts.equals("Z21"))
        {
       
        }
        
        
    }
    * **/

    public void handleexploCoords(String[] string)
    {
        int i = 0;
        String temp;

        /**
         * Der erste Arrayplatz wird durch die split Methode leer beschrieben.
         * Alle Werte, werden im Array um 1Platz hochgeschoben. Der
         * dazugehörige, übergeordnete String wird in eine themporäre Variable
         * geschriben. Die Variable wird in den aktuellen Platz Kopiert.
         */
        if (string[i].contains(""))
        {
            while (i < (string.length - 1))
            {
                temp = string[i + 1];
                string[i] = temp;
                i++;
            }
        }
        if(main.StartUp.cfg.teamColor.equals("Magenta"))
        {
            String v1;
            String v2;
            for (int k = 0; k <= string.length-1; k++)
            {
                if(string[k].equals("16"))
                {
                    v1 = string[k];
                }
                if(string[k].equals("21"))
                {
                    v2 = string[k];
                } 
            }
            
        }
        if(main.StartUp.cfg.teamColor.equals("Cyan"))
        {
            
        }
        //check if Team color und dann
        //Cyan 9/4 filtern
        //Magenta 21/16 filtern

        ecm.debug("Coords Array Handled");
    }

   
    

    
    /**
     * Main
     *
     * @param args
     * @throws org.eclipse.paho.client.mqttv3.MqttException
     */
    public static void main(String[] args) throws MqttException, Exception
    {
       ExploControllMain explo=new ExploControllMain();
        System.out.println("Variabeltest: "+explo.sendExploJobRobi1);
        MqttCom mqttMaster = new MqttCom("tcp://172.26.0.2:1883", "ExploControllMain");
        MqttCom mqttcLocal = new MqttCom("tcp://172.26.1.1:1883", "ExploControllMain");
        
        mqttMaster.sendString("/field/refbox/zones", "-Z1-Z2-Z3-Z21-Z16-Z15");//Zonen von Refbox
        
        Thread.sleep(2000);
        
        mqttMaster.sendString("/field/explo/getjob", "1");
        Thread.sleep(2000);
        System.out.println("Variabeltest: "+explo.sendExploJobRobi1);
        
        for(int i = 1; i <= actParts.length; i++)
        {
        System.out.println(actParts[i]);
        }
        
        
        
        
       
        
        
   
    }
}
