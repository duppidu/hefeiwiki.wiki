/*
 * 
 */
package fieldcommander;

import comm.MqttCom;
import drive.Coord;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import sun.print.PSPrinterJob;

public class ProductControll implements MqttCallback,Runnable
{

    private int assignment, res = 0;
    public String NewJob;
    private Boolean sendJobRobi1=false;
    private Boolean sendJobRobi2=false;
    private Boolean sendJobRobi3=false;
    Coord coord = null;

    //MQTT Section
    MqttCom mqttRobi1,mqttRobi2,mqttRobi3,mqttMaster;
    private String PathMqttUser = "ProductControll";
    public String PathNewJob = "/robo/local/job/newJob";
    private String IpRobi1="tcp://172.26.1.1:1883";
    private String IpRobi2="tcp://172.26.1.2:1883";
    private String IpRobi3="tcp://172.26.1.3:1883";
    

    static ArrayList<String> jobs = new ArrayList<>();//Speichern von allen Jobs

    /**
     * Konstruktor
     * @throws MqttException 
     */
    public ProductControll() throws MqttException
    {
        ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(1);
        exSrv.scheduleAtFixedRate((Runnable) this, 0, 200, TimeUnit.MILLISECONDS);
        System.out.println("Scheduler startet");
        mqttRobi1 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttRobi2 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttRobi3 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttMaster = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        
        try
        {
            //Subscribe to Each Topc needed
            /**
             * Auf diese Topics wirde "gehört"
             */

            mqttRobi1.setCallback((MqttCallback) this, PathNewJob);
            mqttRobi2.setCallback((MqttCallback) this, PathNewJob);
            mqttRobi3.setCallback((MqttCallback) this, PathNewJob);

        } catch (MqttException ex)
        {

            System.out.println("Callback Exception");
        }

    }
    /**
     * 
     * @param topic
     * @param message
     * @throws Exception 
     */
     @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
       ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
       /**
        * Wie weiss ich von welcher IP das Topic ist?
        */
       if (topic.equals(PathNewJob))
        {
           // NewVariabel = message.toString();
            sendJobRobi1=true;
        }
    }
    
    @Override
    public void run()
    {
        if (sendJobRobi1)//Auftrag für Robi1
        {
       try
            {
                mqttRobi1.send(PathNewJob, "Robi1");
                mqttRobi1.sendString(PathNewJob,"Robi1");
                sendJobRobi1 = false;//Reset von Sendebefehl
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        if (sendJobRobi2)//Auftrag für Robi2
        {
            try
            {
                mqttRobi2.send(PathNewJob, "Robi2");
                mqttRobi2.sendString(PathNewJob,"Robi2");
                sendJobRobi2 = false;//Reset von Sendebefehl
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        if(sendJobRobi3)//Auftrag ür Robi3
        {
        try
            {
                
                mqttRobi3.sendString(PathNewJob,"Robi3");
                sendJobRobi3 = false;//Reset von Sendebefehl
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void initAssignement()
    {

        ProductAssembly pa = new ProductAssembly();
        Machine m = new Machine();

        /**
         * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt
         * Speichert die neue Coordinate zum anfahren in "coord" Als
         * übergabewert dient die Produkt Nummer (assignement)
         */
        switch (assignment)
        {

            case 0:
                pa.products = 0;//Case Wahl in ProductAssembly
                pa.initProducts();//Erstelen der 4 Arrays

                for (int i = 0; i < pa.product[0].size(); i++)
                {

                    //coord = m.hmMachine.get(pa.product[0].get(i)).getCoord();
                    System.out.println(pa.product[0].get(i));
                    System.out.println(coord);
                }

                break;

            case 1:
                pa.products = 1;
                pa.initProducts();
                for (int i = 0; i < pa.product[1].size(); i++)
                {
                    //coord = m.hmMachine.get(pa.product[1].get(i)).getCoord();
                    System.out.println(pa.product[1].get(i));
                    System.out.println(coord);

                }
                break;

            case 2:
                pa.products = 2;
                pa.initProducts();
                for (int i = 0; i < pa.product[2].size(); i++)
                {
                    //coord = m.hmMachine.get(pa.product[2].get(i)).getCoord();
                    System.out.println(pa.product[2].get(i));
                    System.out.println(coord);

                }

                break;

            case 3:
                pa.products = 3;
                pa.initProducts();
                for (int i = 0; i < pa.product[3].size(); i++)
                {
                    //coord = m.hmMachine.get(pa.product[3].get(i)).getCoord();
                    System.out.println(pa.product[3].get(i));
                    System.out.println(coord);

                }

                break;

            default:
                break;
        }

    }

    public void JobGenerator()
    {

        jobs.add(NewJob);

    }

    public void getJob()
    {
    
    }
    @Override
    public String toString()
    {
        return "ProductControll{" + "NewJob=" + NewJob + '}';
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
    
   
    public static void main(String[] args) throws MqttException
    {
     ProductControll pc=new ProductControll();
     
     

    }
}
