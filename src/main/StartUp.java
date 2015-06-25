package main;

import com.thoughtworks.xstream.XStream;
import com.thoughtworks.xstream.io.xml.DomDriver;
import drive.WayController;
import fieldcommander.ExploControll;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;
import refBox.PoeRefbox;
import stateMachine.PoeStateMachine;
import cam.ColorDetectionRobiRdy;
import fieldcommander.ProductControllLocal;

/**
 *
 * @author Lukas Hofmann, Alain Rohr
 */
public class StartUp {

    public static Cfg cfg;
    private static final XStream xstream;
    private static final File file;
    public static ScheduledExecutorService exSrv;   //Pseudo-Singleton

    static {
        xstream = new XStream(new DomDriver("UTF-8"));  //XML Loader
        file = new File("./config/cfg.xml");

        if (file.isFile()) {
            loadFromFile();                               //load when valid File
        } else {
            createFile();                                 //create XML-File Structure
        }
        exSrv = Executors.newScheduledThreadPool(10);
    }

    /**
     * Create XML-File with default Content of Cfg Class
     */
    private static void createFile() {
        try {
            xstream.toXML(new Cfg(), new FileWriter(file));
        } catch (IOException ex) {
            System.out.println(ex);
        }
    }

    /**
     * Load cfg Object from File (which could be edited)
     */
    private static void loadFromFile() {
        InputStreamReader is;

        try {
            is = new InputStreamReader(new FileInputStream("./config/cfg.xml"));
            cfg = (Cfg) xstream.fromXML(is);
        } catch (FileNotFoundException ex) {
            System.out.println(ex);
        }
    }

    private static void programStartup() throws MqttException, InterruptedException, IOException {
        WayController wc = null;
        ExploControll ec = null;
        PoeRefbox re = null;
        ColorDetectionRobiRdy cd = null;
        PoeStateMachine sm = null;
        ProductControllLocal pc = null;
        boolean repeat = true;
        String cse = "start";
        while (repeat == true) {

            try {
                System.out.println(Main.cfg.teamColor);

                switch (cse) {
                    case "start":
                        System.out.println("Initialize Waycontroller...");
                        wc = new WayController();
                        if (wc != null) {
                            System.out.println("Waycontroller initialized!");
                            cse = "initExplo";
                        } else {
                            System.out.println("Error with initializing Waycontroller!");
                        }
                        break;
                    case "initExplo":
                        System.out.println("Initialize Explocontroller");
                        ec = new ExploControll();
                        if (ec != null) {
                            System.out.println("Explocontroller Initialized!");
                            cse = "initRef";
                        } else {
                            System.out.println("Error with initializing Explocontroller!");
                        }
                        break;
                    case "initRef":
                        System.out.println("Initialize Refbox...");
                        re = new PoeRefbox();

                        if (re != null) {
                            System.out.println("Refbox initialized!");
                            cse = "colDetec";
                        } else {
                            System.out.println("Error with initializing Refbox!");
                        }
                        break;
                    case "colDetec":
                        System.out.println("Initialize ColorDetection...");
                        cd = new ColorDetectionRobiRdy();
                        if (cd != null) {
                            System.out.println("ColorDetection initialized!");
                            cse = "initStatem";                      
                        } else {
                            System.out.println("Error with initializing ColorDetection!");
                        }
                        break;
                    case "initStatem":
                        System.out.println("Initialize Statemachine...");
                        sm = new PoeStateMachine();
                        if (sm != null) {
                            System.out.println("StateMachine initialized!");
                            cse = "prodContr";

                        } else {
                            System.out.println("Error with initializing Statemachine!");
                        }
                        break;
                        case "prodContr":
                        System.out.println("Initialize Productcontroll...");
                       // pc = new ProductControllLocal();
                        if (sm != null) {
                            System.out.println("Productcontroll initialized!");
                            repeat = false; //Shuts down the while state

                        } else {
                            System.out.println("Error with initializing Productcontroll!");
                        }
                        break;

                    default:
                        System.out.println("Startup In Default state");
                        break;

                }

            } catch (IOException ex) {
                Logger.getLogger(Main.class.getName()).log(Level.SEVERE, null, ex);
            }

        }
        re.start();
    }

    public static void main(String[] args) throws MqttException, InterruptedException, IOException {
        StartUp su = new StartUp();
        su.programStartup();
    }
}
