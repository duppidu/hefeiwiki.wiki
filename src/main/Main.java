package main;

import com.thoughtworks.xstream.XStream;
import com.thoughtworks.xstream.io.xml.DomDriver;
import drive.WayController;
import fieldcommander.ExploController;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;
import refBox.PoeRefbox;
//import stateMachine.PoeStateMachine;

/**
 *
 * @author Lukas Hofmann, Alain Rohr
 */
public class Main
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
        exSrv = Executors.newScheduledThreadPool(10);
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

    public static void main(String[] args) throws MqttException, InterruptedException, IOException
    {
        try
        {
            System.out.println(Main.cfg.teamColor);
            
            System.out.println("Start: Waycontroller");
            WayController wc = new WayController();//Start Refbox
            System.out.println("Start: ExploController");
            ExploController ec = new ExploController();     //Create instance of Explocontroller
            System.out.println("Start: RefBox");
            PoeRefbox re = new PoeRefbox();             //Create instance of Refbox
            System.out.println("Start: StateMachine");
            //PoeStateMachine sm = new PoeStateMachine();
            re.start();
        } catch (IOException ex)
        {
            Logger.getLogger(Main.class.getName()).log(Level.SEVERE, null, ex);
        }

    }
}
