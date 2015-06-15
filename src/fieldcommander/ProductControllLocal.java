/*
 * ProductController der Local auf dem Robi läuft und die einzelnen Schritte einers Productes abarbeitet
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

public class ProductControllLocal implements MqttCallback, Runnable
{

    private int assignment, res = 0;
    public String NewJob;
    private Boolean sendJobRobi1 = false;
    private Boolean sendJobRobi2 = false;
    private Boolean sendJobRobi3 = false;
    Coord coord = null;

    //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    private String PathMqttUser = "ProductControll";
    public String PathNewJob1 = "/robo/local/job/newjob1";//Robi 1
    public String PathNewJob2 = "/robo/local/job/newjob2";//Robi 2
    public String PathNewJob3 = "/robo/local/job/newjob3";//Robi 3
    public String NeedJob = "/field/job/getjob";//Master PC
    
    private String IpRobi1 = "tcp://172.26.1.1:1883";
    private String IpRobi2 = "tcp://172.26.1.2:1883";
    private String IpRobi3 = "tcp://172.26.1.3:1883";

    static List<Integer> jobs = new ArrayList<>();//Speichern von allen Jobs

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ProductControllLocal() throws MqttException
    {

    /*    Main.exSrv.scheduleAtFixedRate((Runnable) this, 0, 200, TimeUnit.MILLISECONDS);
        System.out.println("Scheduler startet");
        mqttRobi1 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttRobi2 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttRobi3 = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqttMaster = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);

        switch (main.Main.cfg.roboNr)
        {
            case 1://Robi 1
                try
                {
                    mqttRobi1.setCallback((MqttCallback) this, PathNewJob1);
                } catch (MqttException ex)
                {
                    System.out.println("Callback Exception");
                }
                break;
            case 2://Robi 2
                try
                {
                    mqttRobi2.setCallback((MqttCallback) this, PathNewJob2);
                } catch (MqttException ex)
                {
                    System.out.println("Callback Exception");
                }
                break;

            case 3://Robi 3
                try
                {
                    mqttRobi3.setCallback((MqttCallback) this, PathNewJob3);
                } catch (MqttException ex)
                {
                    System.out.println("Callback Exception");
                }
                break;
        }*/

    }

    /**
     * Eingehende Job Anforderungen überwachen und setzen der entsprechenden
     * Boolien
     *
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic,
            MqttMessage message
    ) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /**
         * Auswahl des Robis
         */
        if (topic.equals(NeedJob))
        {
            if (message.toString().equals("1"))
            {
                sendJobRobi1 = true;
            }
            if (message.toString().equals("2"))
            {
                sendJobRobi2 = true;
            }
            if (message.toString().equals("3"))
            {
                sendJobRobi3 = true;
            }

        }

    }

    @Override
    public void run()
    {
        
    }

    /**
     * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt Speichert
     * die neue Coordinate zum anfahren in "coord" Als übergabewert dient die
     * Produkt Nummer (assignement)
     */
    public void initAssignement()
    {

        ProductAssembly pa = new ProductAssembly();
        Machine m = new Machine();

        switch (assignment)
        {

            case 0:
                pa.products = 0;//Case Wahl in ProductAssembly
                pa.initProdPlan();//Erstelen der 4 Arrays

                for (int i = 0; i < pa.product[0].size(); i++)
                {

                    //coord = m.hmMachine.get(pa.product[0].get(i)).getCoord();
                    System.out.println(pa.product[0].get(i));
                    System.out.println(coord);
                }

                break;

            case 1:
                pa.products = 1;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[1].size(); i++)
                {
                    //coord = m.hmMachine.get(pa.product[1].get(i)).getCoord();
                    System.out.println(pa.product[1].get(i));
                    System.out.println(coord);

                }
                break;

            case 2:
                pa.products = 2;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[2].size(); i++)
                {
                    //coord = m.hmMachine.get(pa.product[2].get(i)).getCoord();
                    System.out.println(pa.product[2].get(i));
                    System.out.println(coord);

                }

                break;

            case 3:
                pa.products = 3;
                pa.initProdPlan();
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

        ProductControllLocal pc = new ProductControllLocal();

        pc.jobs.add(3);
        pc.jobs.add(0);
        pc.jobs.add(1);
        pc.jobs.add(1);
        pc.jobs.add(1);
        pc.jobs.add(2);
        pc.jobs.add(3);

        System.out.println("Size: " + pc.jobs.size());


        System.out.println("New Size: " + pc.jobs.size());

    }

}
