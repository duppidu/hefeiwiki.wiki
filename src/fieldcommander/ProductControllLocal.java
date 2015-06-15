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
        if (sendJobRobi1)//Auftrag für Robi1
        {
            try
            {
                mqttRobi1.sendString(PathNewJob1, jobHandler() + "");//Rückgabewert vom Jobhandler in String gewandelt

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

                mqttRobi2.sendString(PathNewJob2, jobHandler() + "");//Rückgabewert vom Jobhandler in String gewandelt
                sendJobRobi2 = false;//Reset von Sendebefehl
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        if (sendJobRobi3)//Auftrag ür Robi3
        {
            try
            {

                mqttRobi3.sendString(PathNewJob3, jobHandler() + "");//Rückgabewert vom Jobhandler in String gewandelt
                sendJobRobi3 = false;//Reset von Sendebefehl
            } catch (MqttException ex)
            {
                Logger.getLogger(ExploControll.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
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

    /**
     * Sucht einen Job aus der Liste aus Bevorzugt einfachere Jobs
     *
     * @return
     */
    public Integer jobHandler()
    {
        int NewJob = 0;
        System.out.println("Start JobHandler");
        for (int k = 0; k <= 3; k++)
        {
            if (k == 0)//Suchen nach Job mit Produkt 0
            {
                for (int i = 0; i <= jobs.size() - 1; i++)
                {

                    if (jobs.get(i) == 0)
                    {
                        System.out.println("Gefundener Job: " + k);//Teast
                        NewJob = jobs.get(i);//Speichern des gefundenen Auftrages
                        jobs.remove(i);//löschen des gefundenen Auftrages
                        System.out.println("Removed Job: " + k);//Test
                        i = jobs.size();//beenden der Schleife
                        k = 3;//beenden der Schleife
                        System.out.println("JobHandler Schleife exit");//Test
                    }
                }

            } else if (k == 1)//Suchen nach Job mit Produkt 1
            {
                for (int i = 0; i <= jobs.size() - 1; i++)
                {

                    if (jobs.get(i) == 1)
                    {
                        System.out.println("Gefundener Job: " + k);//Teast
                        NewJob = jobs.get(i);//Speichern des gefundenen Auftrages
                        jobs.remove(i);//löschen des gefundenen Auftrages
                        System.out.println("Removed Job: " + k);//Test
                        i = jobs.size();//beenden der Schleife
                        k = 3;//beenden der Schleife
                        System.out.println("JobHandler Schleife exit");//Test
                    }
                }
            } else if (k == 2)//Suchen nach Job mit Produkt 2
            {
                for (int i = 0; i <= jobs.size() - 1; i++)
                {

                    if (jobs.get(i) == 2)
                    {
                        System.out.println("Gefundener Job: " + k);//Teast
                        NewJob = jobs.get(i);//Speichern des gefundenen Auftrages
                        jobs.remove(i);//löschen des gefundenen Auftrages
                        System.out.println("Removed Job: " + k);//Test
                        i = jobs.size();//beenden der Schleife
                        k = 3;//beenden der Schleife
                        System.out.println("JobHandler Schleife exit ");//Test
                    }
                }
            } else if (k == 3)//Suchen nach Job mit Produkt 3
            {
                for (int i = 0; i <= jobs.size() - 1; i++)
                {

                    if (jobs.get(i) == 3)
                    {
                        System.out.println("Gefundener Job: " + k);//Teast
                        NewJob = jobs.get(i);//Speichern des gefundenen Auftrages
                        jobs.remove(i);//löschen des gefundenen Auftrages
                        System.out.println("Removed Job: " + k);//Test
                        i = jobs.size();//beenden der Schleife
                        k = 3;//beenden der Schleife
                        System.out.println("JobHandler Schleife exit");//Test
                    }
                }

            }
        }

        return NewJob;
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

        System.out.println(pc.jobHandler());

        System.out.println("New Size: " + pc.jobs.size());

    }

}
