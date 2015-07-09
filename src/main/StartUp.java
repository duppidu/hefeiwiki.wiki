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
import cam.ColorDetection;
import com.tinkerforge.NotConnectedException;
import com.tinkerforge.TimeoutException;
import servo.ServoControl;
import stateMachine.StateMachine;

/**
 *
 * @author simon.zeltner
 *
 * Diese Klasse wurde weitestgehend von der Klasse Main übernommen. Der
 * wesentliche unterschied besteht darin, dass StartUp die Instanzierungen der
 * Programme überprüft und erst nach einem korrekten Instanzieren den nächsten
 * Programmteil startet.
 */
public class StartUp
{

    public static Cfg cfg;
    private static final XStream xstream;
    private static final File file;
    public static ScheduledExecutorService exSrv;   //Pseudo-Singleton

    static
    {
        xstream = new XStream(new DomDriver("UTF-8"));  //XML Loader
        file = new File("./config/cfg.xml");

        if (file.isFile())
        {
            loadFromFile();                               //load when valid File
        } else
        {
            createFile();                                 //create XML-File Structure
        }
        exSrv = Executors.newScheduledThreadPool(10); // creates a Threadpool for all users of total 10 Threads
    }

    /**
     * Create XML-File with default Content of Cfg Class
     */
    private static void createFile()
    {
        try
        {
            xstream.toXML(new Cfg(), new FileWriter(file));
        } catch (IOException ex)
        {
            System.out.println(ex);
        }
    }

    /**
     * Load cfg Object from File (which could be edited)
     */
    private static void loadFromFile()
    {
        InputStreamReader is;

        try
        {
            is = new InputStreamReader(new FileInputStream("./config/cfg.xml"));
            cfg = (Cfg) xstream.fromXML(is);
        } catch (FileNotFoundException ex)
        {
            System.out.println(ex);
        }
    }

    /**
     * This method controls the whole startup procedure. It makes instances of
     * the programparts and checks if they are correct.
     *
     * @throws MqttException
     * @throws InterruptedException
     * @throws IOException
     */
    private static void programStartup() throws MqttException, InterruptedException, IOException, TimeoutException, NotConnectedException
    {
        WayController wc = null;
        ExploControll ec = null;
        PoeRefbox re = null;
        ColorDetection cd = null;
        StateMachine sm = null;
        ServoControl sp = null;
        

        boolean repeat = true; //loopcontrol variable
        String cse = "start"; //controlvariable of the statemachine
        while (repeat == true)
        {
            try
            {
                switch (cse)
                {
                    case "start":
                    System.out.println(Main.cfg.teamColor);
                        System.out.println("Initialize Waycontroller...");
                        wc = new WayController();
                        if (wc != null)
                        {
                            System.out.println("Waycontroller initialized!");
                            cse = "initExplo";
                        } else
                        {
                            System.out.println("Error with initializing Waycontroller!");
                        }
                        break;
                    case "initExplo":
                        System.out.println("Initialize Explocontroller");
                        ec = new ExploControll();
                        if (ec != null)
                        {
                            System.out.println("Explocontroller Initialized!");
                            cse = "initRef";
                        } else
                        {
                            System.out.println("Error with initializing Explocontroller!");
                        }
                        break;
                    case "initRef":
                        System.out.println("Initialize Refbox...");
                        re = new PoeRefbox();

                        if (re != null)
                        {
                            System.out.println("Refbox initialized!");
                            cse = "colDetec";
                        } else
                        {
                            System.out.println("Error with initializing Refbox!");
                        }
                        break;
                    case "colDetec":
                        System.out.println("Initialize ColorDetection...");
                        cd = new ColorDetection();
                        if (cd != null)
                        {
                            System.out.println("ColorDetection initialized!");
                            cse = "gripper";
                        } else
                        {
                            System.out.println("Error with initializing ColorDetection!");
                        }
                        break;
                        case "gripper":
                        System.out.println("Initialize ServoControl...");
                        sp = new ServoControl();
                        if (sp != null)
                        {
                            System.out.println("ServoControl initialized!");
                            cse = "initStatem";
                        } else
                        {
                            System.out.println("Error with initializing ColorDetection!");
                        }
                        break;
                    case "initStatem":
                        System.out.println("Initialize Statemachine...");
                        sm = new StateMachine();
                        if (sm != null)
                        {
                            System.out.println("StateMachine initialized!");
                            repeat = false;
                        } else
                        {
                            System.out.println("Error with initializing Statemachine!");
                        }
                        break;
                    default:
                        System.out.println("Startup In Default state");
                        break;

                }

            } catch (IOException ex)
            {
                Logger.getLogger(Main.class.getName()).log(Level.SEVERE, null, ex);
            }

        }
        re.start(); //starts the Refbox Communication
    }

    public static void main(String[] args) throws MqttException, InterruptedException, IOException, TimeoutException, NotConnectedException
    {
        StartUp su = new StartUp();
        su.programStartup();
    }
}
