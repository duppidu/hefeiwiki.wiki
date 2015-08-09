/*
 * ProductController der Local auf dem Robi läuft und die einzelnen Schritte des zu produzierenden Productes abarbeitet.
 */
package fieldcommander;

import cam.Lamps;
import comm.MqttCom;
import drive.Coord;
import static fieldcommander.Mps.hmMachine;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import main.StartUp;
//import main.Main;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Some Text
 * 
 * @author Felix Bärtschi, Lukas Hofmann
 */
public class ProductControllLocal implements MqttCallback, Runnable {

    private int assignment;//Nummer des zu produzierendes Produkt
    private String NewJob = "";//Abzuarbeitender Job
    private Boolean sendNewCoord = false;//Sendet bei true neue Koordinate an target Topic
    private static int prodStep = 0;//Aktueller Produktionsschritt
    
    ProductAssembly pa=new ProductAssembly();

    //MQTT Section
    MqttCom mqtt, mqttMain;
    private final String PathMqttUser = "ProductControllLocal"+main.StartUp.cfg.roboNr;
    public String PathNewJob = "/robo/local/job/newjob";// Erhalten von neuem Job des Master Computers
    private final String PathGetJob = "/field/job/getjob";//Sendet auf den Master Computer eine Anfrage um einen neuen Job zu erhalten
    private final String PathInPos = "/robo/local/pos/inpos";//Empfangen von Signal, dass der Robi in der Position ist
    private final String PathTarget = "/robo/local/pos/target";//Senden einer neuen Koordinate, die als nächstes angefahren werden muss
    private final String PathActions = "/robo/local/pos/actions";//Erhalten der Anfrage um neue Koordinaten zu erhalten
    private static org.apache.log4j.Logger pc;
    
    static List<Integer> jobs = new ArrayList<>();//Speichern von allen Jobs

    /**
     * Konstruktor
     * Kommunikationsverbindungen werden Aaufgebaut
     * @throws MqttException
     */
    public ProductControllLocal() throws MqttException {

        System.out.println("Scheduler startet");
        // mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", PathMqttUser);
        mqtt = new MqttCom("tcp://172.20.1.1:1883", PathMqttUser);//IP von dem Local Broker
        //mqtt = new MqttCom("tcp://172.20.1.1:1883", PathMqttUser);
        mqttMain = new MqttCom("tcp://172.20.0.2:1883", PathMqttUser);//IP von dem Main Computer

        try {
            mqtt.setCallback(this, PathNewJob);
            mqtt.setCallback(this, PathInPos);
            mqtt.setCallback(this, PathActions);
        } catch (MqttException ex) {
            System.out.println("Callback Exception");
        }

        StartUp.exSrv.scheduleAtFixedRate(this, 0, 2000, TimeUnit.MILLISECONDS);
    }

    /**
     * Diese methode wird immer aufgerufen, wenn auf einem x.setCallback
     * subscribten Topic eine nachricht gesendet wird. Bei dem Aufruf wird immer
     * der entsprechende Topic und die nachricht übergeben.
     *
     * @param topic -Topic on witch the message is transmitted
     * @param message -Message Transmitted on the Broker
     * @throws Exception -MQTT Error
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        /**
         * Sobald auf dem Topic PathActions die Nachricht Backwards übermittelt
         * wird wird die Boolean sendNewCoord auf true gesetzt da neue Target
         * Koordinaten benötigt werden
         */
        if (topic.equals(PathActions)) {
            if (message.toString().equals("backwards")) {

                sendNewCoord = true;//Senden von neuen Coordinaten im Run
                System.out.println("NewJob" + NewJob);

            }
        }
        /**
         * Wird auf dem Topic PathNewJob ein neuer Job erhalten wird dieser
         * NewJob zugeordnet und Produktionsschritt auf 0 gesetzt 
         */
        if (topic.equals(PathNewJob))//Bei erhalten von neuem Job wird der Produktionsschritt auf 0 gesetzt.
        {
            NewJob = message.toString();
            System.out.println("Erhaltener Job: " + NewJob + "  >>>>> Produktionsschritt=0");
            prodStep = 0;

        }

    }

    /**
     * Auch in dieser Klasse mussten wir eine Run Methode einfügen, weil aus der
     * Methode messageArrived() nicht gesendet werden kann. Wird es doch gemacht
     * Fällt die gesamte Klasse in einen Error welcher nur durch einen Neustart
     * behoben werden kann
     */
    @Override
    public void run() {
        
        /**
         * Ist der Produktionsschritt auf 0 oder ist der String NewJob Leer
         * wird dem ProductControllMain eine Nachricht mit der eigenen Robot Nr
         * gesendet um einen neuen Job zu erhalten
         */
        if ((prodStep == -1) || (NewJob.isEmpty()))//Anfordern von neuem Job Extern über ProductControllMain   
        {

            try {

                mqttMain.sendString(PathGetJob, StartUp.cfg.roboNr + "");//Senden von Robo ID um neuen Job zu erhalten
                System.out.println("Robi Nr." + StartUp.cfg.roboNr + " hat neuen Job angefordert");

            } catch (MqttException ex) {
                System.out.println(ex);
            }
             prodStep=0;//Dient dazu dass die schlaufe nicht widerholt wird.
        }
        /**
         * Ist der NewJob nicht Leer und SendNewCoord true wird auf dem PathTarget eine Neue
         * Koordinate und auf den PahtActions den String goToTarget gesendet um den nächsten punkt
         * anzufahren
         */
        if (!NewJob.isEmpty() && sendNewCoord)//Senden von neuen Coordinaten Local
        {

           // System.out.println("senden neue Coord");
            try {
                Coord NewCoord = initAssignement(Integer.parseInt(NewJob));//erarbeiten von neuen Koordinaten
                mqtt.send(PathTarget, NewCoord);//senden von den neuen Koordinaten
                mqtt.sendString(PathActions, "goToTarget");//Befehl zum losfahren
               // System.out.println("Neue Koordinaten gesendet: " + NewCoord);
                sendNewCoord = false;

            } catch (MqttException ex) {
                System.out.println(ex);
            }

        }

    }

    /**
     * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt Speichert
     * die neue Coordinate zum anfahren in "coord" Als übergabewert dient die
     * Produkt Nummer (assignement)
     *
     * @param assignement -Herzustellendes Produkt
     * @return -gibt die nächsten anzufahrenden Koordinaten zurück
     */
    public Coord initAssignement(int assignement) {

        ProductAssembly pa = new ProductAssembly();
        Mps m = new Mps();
        Coord machineCoord = null;

        switch (assignment) {

            case 0:
                pa.products = 0;//Case Wahl in ProductAssembly
                pa.initProdPlan();//Erstelen der 4 Arrays

                for (int i = 0; i < pa.product[assignment].size(); i++) {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                    if(m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getLamps()==new Lamps(true,true,true,true,true,true))
                    {
                    pa.extraBase=true;
                    pa.countBaseCS2++;
                    }else
                    {
                        pa.extraBase=false;
                    }
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep) {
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

                if (pa.product[assignment].size() <= prodStep) {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }
                break;

            case 2:
                pa.products = 2;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[assignment].size(); i++) {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep) {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }

                break;

            case 3:
                pa.products = 3;
                pa.initProdPlan();
                for (int i = 0; i < pa.product[assignment].size(); i++) {
                    machineCoord = m.hmMachine.get(pa.product[assignment].get(prodStep) + "").getCoord();//Coordinate von Maschine speichern
                }

                prodStep++;//Erhöhen des Produktionsschrittes

                if (pa.product[assignment].size() <= prodStep) {
                    prodStep = -1;//bedeutet Produkt ist fertiggestellt
                }

                break;

            default:
                break;
        }
        return machineCoord;

    }
    /**
     * Gibt das aktuell produzierte Produkt aus
     * @return -Produktnummer
     */
    @Override
    public String toString() {
        return "ProductControll{" + "NewJob=" + NewJob + '}';
    }
    
    /**
     *  Vom Interface MqttCallback erzwungene Methode
     * 
     * @param thrwbl 
     */
    @Override
    public void connectionLost(Throwable thrwbl) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    
    /**
     *  Vom Interface MqttCallback erzwungene Methode
     * 
     * @param imdt 
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt) {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    /**
     * Main Methode zum Stand alone Testen des Programm Teils
     * Darin sind einige Codezeilen zum Testen der einzelnen Klasse welche sonst
     * nicht gebraucht werden
     * 
     * @param args
     * @throws MqttException
     * @throws InterruptedException 
     */
    public static void main(String[] args) throws MqttException, InterruptedException {

        System.out.println("Test");
        ProductControllLocal pc = new ProductControllLocal();
        Mps m = new Mps();
        System.out.println("Produktionsschritt: " + prodStep);
        pc.assignment = 0;

        Mps machine1 = new Mps(new Coord(31, 31, 31), new Lamps(false, false, false, true, true, true), 1);
        Mps machine2 = new Mps(new Coord(32, 32, 32), new Lamps(false, false, false, true, true, true), 1);
        Mps machine3 = new Mps(new Coord(33, 33, 33), new Lamps(false, false, false, true, true, true), 1);
        hmMachine.put("BSIn", machine1);
        hmMachine.put("CS2In", machine2);
        hmMachine.put("DSIn", machine3);

        MqttCom mc = new MqttCom("tcp://172.20.1.1:1883", "mainTest");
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
