/*
 * ProductController der Local auf dem Robi läuft und die einzelnen Schritte einers Productes abarbeitet
 */
package Master;

import static Master.Job.jobs;
import static Master.Job.jobsTimeDown;
import comm.MqttCom;
import drive.Coord;
import fieldcommander.ExploController;
import java.io.ByteArrayInputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.LogFact;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *  Some Text
 * 
 * @author Felix Bärtschi, Lukas Hofmann
 */
public class ProductControllMain implements MqttCallback, Runnable
{

    private int res = 0;
    private String NewJob;//Abspeichern eines neuen Jobs
    private Boolean sendJobRobi1 = false;//Befehl zum Senden eines neuen Jobs auf Robi 1
    private Boolean sendJobRobi2 = false;//Befehl zum Senden eines neues Jobs auf Robi 2
    private Boolean sendJobRobi3 = false;//Befehl zum Senden eines neuen Jobs auf Robi 3
    Coord coord = null;

    Job j = new Job();

    //MQTT Section
    MqttCom mqttRobi1, mqttRobi2, mqttRobi3, mqttMaster;
    
    private final String PathMqttUser = "ProductControll";// Username zum Senden von Meldungen
    private final String PathNewJob = "/robo/local/job/newjob";//Sende Topic für neuen Job
    private final String NeedJob = "/field/job/getjob";//Anfrage für einen neuen Job von einem Robi
    private final String PhathNewJob = "/field/job/newjob";//In Arbeit

    private String ipMaster;
    private String ipRobi1;
    private String ipRobi2;
    private String ipRobi3;

    private static org.apache.log4j.Logger pc;

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ProductControllMain() throws MqttException
    {

        ipMaster = "tcp://" + main.StartUp.cfg.ipMaster + ":1883";//IP von Master Broker
        ipRobi1 = "tcp://" + StartUp.cfg.ipRobi1 + ":1883";//IP von Robi 1
        ipRobi2 = "tcp://" + StartUp.cfg.ipRobi2 + ":1883";//IP von Robi 2
        ipRobi3 = "tcp://" + StartUp.cfg.ipRobi3 + ":1883";//IP von Robi 3

        mqttRobi1 = new MqttCom(ipRobi1, PathMqttUser);//Neue Com zu Robi 1
        mqttRobi2 = new MqttCom(ipRobi2, PathMqttUser);//Neue Com zu Robi 2
        mqttRobi3 = new MqttCom(ipRobi3, PathMqttUser);//Neue Com zu Robi 3
        mqttMaster = new MqttCom(ipMaster, PathMqttUser);//Neue Com zum Master Broker

        mqttMaster.setCallback(this, NeedJob);
        ProductControllMain.pc = LogFact.getMaster();// Logger
        Main.exSrv.scheduleAtFixedRate(this, 0, 200, TimeUnit.MILLISECONDS);
    }

    /**
     * 
     * Alle einkommenden Nachrichten werden hier verarbeitet
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /**
         * Auswertung der Jobanfragen von den 3 Robis
         * Auswahl des Robis
         */
        if (topic.equals(NeedJob))
        {
            if (message.toString().equals("1"))//Job Anfrage von Robi 1
            {
                sendJobRobi1 = true;//Sendebefehl setzen
                pc.debug("Message: Need Job From Robotino 1");
            }
            if (message.toString().equals("2"))//Job Anfrage von Robi 2
            {
                sendJobRobi2 = true;//Sendebefehl setzen
                pc.debug("Message: Need Job From Robotino 2");
            }
            if (message.toString().equals("3"))//Job Anfrage von Robi 3
            {
                sendJobRobi3 = true;//sendebefehl setzen
                pc.debug("Message: Need Job From Robotino 3");

            }

        }
        if (topic.equals(PhathNewJob))
        {
            //in Arbeit
        }

    }
/**
 * Abarbeiten von Funktionen und Senden von Informationen auf Broker
 * 
 */
    @Override
    public void run()
    {

        /**
         * Senden von neuen Jobs auf jeweiligen Robi
         */
        if (sendJobRobi1)//Sendet einen Job auf Robi 1
        {
            try
            {
                mqttRobi1.sendString(PathNewJob, jobHandler() + "");//Senden von Rückgabewert des Jobhandler in String gewandelt
                sendJobRobi1 = false;//Reset von Sendebefehl
                pc.debug("Send New Job to Broker");
            } catch (MqttException ex)
            {
                pc.error("MQTT Exception ", ex);
            }
        }
        
         if (sendJobRobi2)//Sendet einen Job auf Robi 1
         {
         try
         {

         mqttRobi2.sendString(PathNewJob, jobHandler() + "");//Senden von Rückgabewert des Jobhandler in String gewandelt
         sendJobRobi2 = false;//Reset von Sendebefehl
         } catch (MqttException ex)
         {
             pc.error("MQTT Exception ", ex);
         }
         }
         if (sendJobRobi3)//Auftrag ür Robi3
         {
         try
         {

         mqttRobi3.sendString(PathNewJob, jobHandler() + "");//Senden von Rückgabewert des Jobhandler in String gewandelt
         sendJobRobi3 = false;//Reset von Sendebefehl
         } catch (MqttException ex)
         {
             pc.error("MQTT Exception ", ex);
         }
         }
    }

    /**
     * Sucht einen Job aus der Liste aus. Bevorzugt einfachere Jobs. Berüksichtigt
     * wird zuerst die Liste Jobs die alle Jobs enthält dessen Zeit noch nicht
     * abgelaufen ist. Ist diese Liste leer, wird aus der Liste JobsTimeDown ein
     * Produkt ermittelt (nach dem gleichen Algorythmuss)
     *
     * @return
     */
    public Integer jobHandler()
    {
        int NewJob = 0;
        j.deltaTimeSort();//Sortieren nach Zeit
        j.jobTimeDownClearer();//sortieren der Jobs dessen Zeit abgelaufen ist
        if (jobs.size() > 0)//Suchen von Jobs in Liste Jobs....
        {   
           System.out.println("");

            for (int k = 0; k <= 3; k++)
            {
                if (k == 0)//Suchen nach Job mit Produkt 0
                {
                    for (int i = 0; i <= jobs.size() - 1; i++)
                    {
                        if (jobs.get(i).getProduct() == 0)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobs.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobs.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobs.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }
                } else if (k == 1)//Suchen nach Job mit Produkt 1
                {
                    for (int i = 0; i <= jobs.size() - 1; i++)
                    {
                        if (jobs.get(i).getProduct() == 1)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobs.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobs.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobs.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }
                } else if (k == 2)//Suchen nach Job mit Produkt 2
                {
                    for (int i = 0; i <= jobs.size() - 1; i++)
                    {

                        if (jobs.get(i).getProduct() == 2)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobs.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobs.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobs.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }
                } else if (k == 3)//Suchen nach Job mit Produkt 3
                {
                    for (int i = 0; i <= jobs.size() - 1; i++)
                    {

                        if (jobs.get(i).getProduct() == 3)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobs.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobs.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobs.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }

                }
            }
        } else//Wen die Liste Jobs leer ist, wird ein Produkt aus der Liste mit der abgelaufenen Zeit genommen
        {
            System.out.println("Job Suche in JobsTimeDown Liste");
            for (int k = 0; k <= 3; k++)
            {
                if (k == 0)//Suchen nach Job mit Produkt 0
                {
                    for (int i = 0; i <= jobsTimeDown.size() - 1; i++)
                    {

                        if (jobsTimeDown.get(i).getProduct() == 0)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobsTimeDown.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobsTimeDown.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobsTimeDown.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }

                } else if (k == 1)//Suchen nach Job mit Produkt 1
                {
                    for (int i = 0; i <= jobsTimeDown.size() - 1; i++)
                    {

                        if (jobsTimeDown.get(i).getProduct() == 1)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobsTimeDown.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobsTimeDown.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobsTimeDown.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }
                } else if (k == 2)//Suchen nach Job mit Produkt 2
                {
                    for (int i = 0; i <= jobsTimeDown.size() - 1; i++)
                    {

                        if (jobsTimeDown.get(i).getProduct() == 2)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobsTimeDown.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobsTimeDown.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobsTimeDown.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }
                } else if (k == 3)//Suchen nach Job mit Produkt 3
                {
                    for (int i = 0; i <= jobsTimeDown.size() - 1; i++)
                    {

                        if (jobsTimeDown.get(i).getProduct() == 3)
                        {
                            pc.debug("Found Job: " + k);// Log Entry
                            NewJob = jobsTimeDown.get(i).getProduct();//Speichern des gefundenen Auftrages
                            jobsTimeDown.remove(i);//löschen des gefundenen Auftrages
                            pc.debug("Removed Job: " + k);// Log Entry
                            i = jobsTimeDown.size();//beenden der Schleife
                            k = 3;//beenden der Schleife
                            pc.debug("Return Job and Continue");// Log Entry
                        }
                    }

                }
            }

        }
        System.out.println("NewJob in JobHandler(): "+NewJob);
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
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.

    }

    public static void main(String[] args) throws MqttException, InterruptedException
    {

        //ProductControllMain pc = new ProductControllMain();
        Job j = new Job();
        ProductControllMain pcm = new ProductControllMain();
        /*  pc.jobs.add(3);
         pc.jobs.add(0);
         pc.jobs.add(1);
         pc.jobs.add(1);
         pc.jobs.add(1);
         pc.jobs.add(2);
         pc.jobs.add(3);
         MqttCom mqtt = new MqttCom("tcp://172.20.0.2:1883", "test");
         mqtt.sendString("/field/job/getjob", "1");*/

        j.saveJob(new Job(12, 2, 0, 401));//1
        j.saveJob(new Job(13, 232, 1, 24));//2         2letze Zahl = ProduktNummer
        j.saveJob(new Job(15, 32, 2, 84));//3           letzte zahl =DeltaTime 
        j.saveJob(new Job(51, 199999, 3, 94));//4          zweite Zahl =EndProdukt abgabe
        j.saveJob(new Job(81, 24, 3, 4));//5           erste Zahl = aktuelle System Zeit
        j.saveJob(new Job(81, 24, 3, 4));//6

        pcm.jobHandler();
        System.out.println(pcm.NewJob);
        pcm.jobHandler();
        System.out.println(pcm.NewJob);
        pcm.jobHandler();
        System.out.println(pcm.NewJob);

    }

}
