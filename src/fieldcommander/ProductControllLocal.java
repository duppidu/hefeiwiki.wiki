/*
 * ProductController der Local auf dem Robi läuft und die einzelnen Schritte einers Productes abarbeitet
 */
package fieldcommander;

import cam.colorDetection.Lamps;
import comm.MqttCom;
import drive.Coord;
import static fieldcommander.Machine.hmMachine;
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

    private int assignment;
    private String NewJob = "";
    private Boolean sendNewCoord = false;//sendet bei true neue Koordinate an target topic
    private static int prodStep = 0;

    //MQTT Section
    MqttCom mqtt, mqttMain;
    private String PathMqttUser = "ProductControllLocal";
    //public String PathNewJob = "/robo/local/job/newjob" + main.Main.cfg.roboNr;// Bsp: ../job/newJob1 or ../job/newJob2 
    public String PathNewJob = "/robo/local/job/newjob1";
    public String PathGetJob = "/field/job/getjob";//auf dem Master Computer
    private String PathInPos = "/robo/local/pos/inpos";
    private String PathTarget = "/robo/local/pos/target";
    private String PathActions = "/robo/local/pos/actions";

    static List<Integer> jobs = new ArrayList<>();//Speichern von allen Jobs

    /**
     * Konstruktor
     *
     * @throws MqttException
     */
    public ProductControllLocal() throws MqttException
    {

        System.out.println("Scheduler startet");
        // mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqtt = new MqttCom("tcp://172.26.1.1:1883", PathMqttUser);//IP von dem Local Broker
        //mqtt = new MqttCom("tcp://172.26.1.1:1883", PathMqttUser);
        mqttMain = new MqttCom("tcp://172.26.0.2:1883", PathMqttUser);//IP von dem Main Computer

        try
        {
            mqtt.setCallback(this, PathNewJob);
            mqtt.setCallback(this, PathInPos);
            mqtt.setCallback(this, PathActions);
        } catch (MqttException ex)
        {
            System.out.println("Callback Exception");
        }

        Main.exSrv.scheduleAtFixedRate(this, 0, 2000, TimeUnit.MILLISECONDS);
    }

    /**
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        if (topic.equals(PathActions))
        {
            System.out.println("PathActios Message Arrive=true");
            if (message.toString().equals("backwards"))//Befehl das neue Coordinaten benötigt werden (Local)
            {
                
                sendNewCoord = true;//Senden von neuen Coordinaten im Run
                System.out.println("sendNewCoord= "+sendNewCoord);
                System.out.println("NewJob" + NewJob);
                
            }
        }
        if (topic.equals(PathNewJob))//Bei erhalten von neuem Job wird der Produktionsschritt auf 0 gesetzt.
        {
            NewJob = message.toString();
            System.out.println("Erhaltener Job: "+NewJob+"  >>>>> Produktionsschritt=0");
            prodStep = 0;

        }

    }

    @Override
    public void run()
    {
       
        if ((prodStep == -1) || (NewJob.isEmpty()))//Anfordern von neuem Job Extern über ProductControllMain   
        {

            try
            {

                mqttMain.sendString(PathGetJob, Main.cfg.roboNr + "");//Senden von Robo ID um neuen Job zu erhalten
                System.out.println("Robi Nr."+Main.cfg.roboNr+" hat neuen Job angefordert");

            } catch (MqttException ex)
            {
                System.out.println("1");
                System.out.println(ex);
            }
            // prodStep=0;
        }

        if (!NewJob.isEmpty()&&sendNewCoord)//Senden von neuen Coordinaten Local
        {
            
            
            System.out.println("senden neue Coord");
                try
                {
                    Coord NewCoord=initAssignement(Integer.parseInt(NewJob));
                    mqtt.send(PathTarget, NewCoord);
                    mqtt.sendString(PathActions, "goToTarget");
                    System.out.println("Neue Koordinaten gesendet: "+NewCoord);
                    sendNewCoord=false;

                } catch (MqttException ex)
                {
                    System.out.println("2");
                    System.out.println(ex);
                }
            
            
        }

    }

    /**
     * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt Speichert
     * die neue Coordinate zum anfahren in "coord" Als übergabewert dient die
     * Produkt Nummer (assignement)
     *
     * @param assignement
     * @return
     */
    public Coord initAssignement(int assignement)
    {

        ProductAssembly pa = new ProductAssembly();
        Machine m = new Machine();
        Coord machineCoord = null;

        switch (assignment)
        {

            case 0:
                pa.products = 0;//Case Wahl in ProductAssembly
                pa.initProdPlan();//Erstelen der 4 Arrays

                for (int i = 0; i < pa.product[assignment].size(); i++)
                {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep)
                {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }
                break;

            case 1:
                pa.products = 1;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[assignment].size(); i++)
                {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep)
                {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }
                break;

            case 2:
                pa.products = 2;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[assignment].size(); i++)
                {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep)
                {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }

                break;

            case 3:
                pa.products = 3;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[assignment].size(); i++)
                {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep)
                {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }

                break;

            default:
                break;
        }
        return machineCoord;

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

        System.out.println("Test");
        ProductControllLocal pc = new ProductControllLocal();
        Machine m = new Machine();
        System.out.println("Produktionsschritt: " + prodStep);
        pc.assignment = 0;

        Machine machine1 = new Machine(new Coord(31, 31, 31), new Lamps(false, false, false, true, true, true), 1);
        Machine machine2 = new Machine(new Coord(32, 32, 32), new Lamps(false, false, false, true, true, true), 1);
        Machine machine3 = new Machine(new Coord(33, 33, 33), new Lamps(false, false, false, true, true, true), 1);
        hmMachine.put("BSIn", machine1);
        hmMachine.put("CS2In", machine2);
        hmMachine.put("DSIn", machine3);

        MqttCom mc = new MqttCom("tcp://172.26.1.1:1883", "hugogaga");
        Thread.sleep(4000);
        // mc.sendString("/robo/local/job/newjob1", "0");
        mc.sendString("/robo/local/pos/actions", "backwards");
       
        /*
         System.out.println(pc.initAssignement(0));
         System.out.println("Produktionsschritt: " + prodStep);
         System.out.println(pc.initAssignement(0));
         System.out.println("Produktionsschritt: " + prodStep);
         System.out.println(pc.initAssignement(0));
         System.out.println("Produktionsschritt: " + prodStep);
         */
    }

}
