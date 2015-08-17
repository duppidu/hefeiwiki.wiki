
package Master;

import main.StartUp;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import main.LogFact;
import org.eclipse.paho.client.mqttv3.MqttException;

/**
 * Main Klasse die vor dem Start der Explophase aufgerufen werden muss, dass in der Expolophase die richtigen Zonen, die zu Eplorieren sind den jeweiligen Robis verteilt werden
 * und in der Produktionsphase die zu erledigenden Jobs den diversen Robis verteit werden.
 * @author Lukas Hofmann
 */
public class Main {

    public static ScheduledExecutorService exSrv = Executors.newScheduledThreadPool(5); // creates a Threadpool for all users of total 10 Thread
    private static org.apache.log4j.Logger mainLogger;
    

    public void programStartup() throws MqttException {
        
        Main.mainLogger = LogFact.getMaster();
        
        ExploControllMain ex = null;
        ProductControllMain pc = null;
        

        boolean repeat = true; //loopcontrol variable
        String cse = "start"; //controlvariable of the statemachine
        mainLogger.debug("Beginning Startup");
        while (repeat == true) {
            switch (cse) {
                case "start":
                    mainLogger.debug("Initialize Explocontrol Main...");
                    ex = new ExploControllMain();
                    if (ex != null) {
                        mainLogger.debug("Explocontrol Main initialized!");
                        cse = "initProd";
                    } else {
                        mainLogger.error("Error with initializing Explocontrol Main!");
                    }
                    break;
                case "initProd":
                    mainLogger.debug("Initialize Productcontrol Main");
                    pc = new ProductControllMain();
                    if (pc != null) {
                        mainLogger.debug("Productcontrol Main Initialized!");
                        cse = "initRef";
                        repeat = true;
                    } else {
                        mainLogger.error("Error with initializing Productcontrol Main!");
                    }
                    break;
                default:
                    //mainLogger.error("Startup In Default state");
                    break;
            }
        }
    }

    public static void main(String[] args) throws MqttException {
        Main m = new Main();
        m.programStartup();
    }
}
