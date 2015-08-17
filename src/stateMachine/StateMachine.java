
package stateMachine;

import cam.MarkerDetection;
import comm.MqttCom;
import drive.Coord;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import main.LogFact;
import static drive.Drive.actual;
import static fieldcommander.Mps.getHmMachine;

/**
 * Die StateMachine steuert die Abläufe der verschiedenen Spielphasen, sofern
 * dies nicht andere Handler übernehmen.
 *
 * @author Michael Johner
 */
public class StateMachine implements Runnable, MqttCallback
{
    //setzen der Konstanten
    private final int roboNr = StartUp.cfg.roboNr;
    private final String BROKERLOCIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String BROKERGENIP = "tcp://" + StartUp.cfg.mqttBrokerIp + ":1883";
    private final String CLIENTID = "StateMachine" + roboNr;
    private final String PATHACTIONS = "/robo/local/pos/actions";
    private final String PATHINPOS = "/robo/local/pos/inpos";
    private final String PATHTAG = "/robo/local/cam/tag";
    private final String PATHCOLOR = "/robo/local/cam/color";
    private final String PATHOUTPUT = "/robo/local/pos/output";
    private final String PATHPHASE = "/robo/local/refbox/phase";
    private final String PATHSTATE = "/robo/local/refbox/state";
    private final String PATHINIT = "/robo/local/pos/init";
    private final String PATHTARGET = "/robo/local/pos/target";
    private final String PATHREFZONES = "/robo/local/refbox/zones";
    private final String PATHSTATEZONES = "/robo/local/statemachine/zones";
    private final String PATHONFIELD = "/field/stateMachine/onfield";
    private final String PATHMACHINEPHASE = "/robo/local/statemachine/phase";
    
    //instanzieren der Strings
    private String phase = "PRE_GAME", filteredPhase = "", subState = "Wait";
    private String state = "INIT";
    private String id;
    private String tmpState = "";
    private String lastPhase = "";
    
    //instanzieren der booleans
    private boolean sent = false;
    private boolean changed = false;
    
    //instanzieren der ints
    private int roboOnField = 0;
    
    //diverse Instanzen
    private static org.apache.log4j.Logger smLog;
    private MqttCom mqttLocal;
    private MqttCom mqttGeneral;
    private MarkerDetection md;

    /**
     * Konstruktor. Ein Thread wird gestartet. Ein Logger wird geholt.
     */
    public StateMachine()
    {
        connectMqtt();
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
        StateMachine.smLog = LogFact.getStateMachine();// Logger
    }

    /**
     * Die Methode verbindet sich mit dem Broker und subscribet sich auf die
     * richtigen Topics.
     */
    public void connectMqtt()
    {
        try
        {
            mqttLocal = new MqttCom(BROKERLOCIP, CLIENTID);
            mqttGeneral = new MqttCom(BROKERGENIP, CLIENTID);

            //Topics von lokalem Broker
            mqttLocal.setCallback(this, PATHACTIONS);
            mqttLocal.setCallback(this, PATHINPOS);
            mqttLocal.setCallback(this, PATHTAG);
            mqttLocal.setCallback(this, PATHCOLOR);
            mqttLocal.setCallback(this, PATHOUTPUT);
            mqttLocal.setCallback(this, PATHPHASE);
            mqttLocal.setCallback(this, PATHSTATE);
            mqttLocal.setCallback(this, PATHINIT);
            mqttLocal.setCallback(this, PATHTARGET);
            mqttLocal.setCallback(this, PATHREFZONES);
            mqttLocal.setCallback(this, PATHSTATEZONES);

            //Topics von allgemeinen Broker
            mqttGeneral.setCallback(this, PATHONFIELD);
        } catch (MqttException ex)
        {
            smLog.error("Callback Exception", ex);
        }
    }

    /**
     * Die Methode überprüft, ob sich der der Spielstatus seit dem letzten Zyklus
     * geändert hat. Wenn dies der Fall ist, wird je nach Spielstatus eine Nachricht
     * mit "play" oder "pause" via Broker an das Drive gesendet.
     */
    public void handlePause()
    {
        //Überprüfung ob sich der Status seit dem letzen Zyklus geändert hat
        if (!tmpState.equals(state))
        {
            tmpState = state;
            switch (state)
            {
                //Fälle in welchen der Robotino fahren darf
                case "RUNNING":
                    try
                    {
                        mqttLocal.sendString(PATHACTIONS, "play");
                        smLog.debug("sent 'play' on "+PATHACTIONS);
                    } catch (MqttException ex)
                    {
                        smLog.error("'play' not sent", ex);
                    }
                    break;
                //Fälle in welchen der Robotino nicht fahren darf
                case "WAIT_START":
                case "PAUSED":
                case "INIT":
                    try
                    {
                        mqttLocal.sendString(PATHACTIONS, "pause");
                        smLog.debug("sent 'pause' on "+PATHACTIONS);
                    } catch (MqttException ex)
                    {
                        smLog.error("'pause' not sent", ex);
                    }
                    break;
                default:
                    smLog.debug("Invalid State: "+state);
                    break;
            }
        }
    }

    /**
     * In dieser Methode werden die verschiedenen Spielphasen gehandelt.
     * Wenn noch nicht alle Maschinen in der Explorationsphase gefunden wurden,
     * wird die Spielphase "Exploration" zurückgehalten. Dies geschieht so lange
     * bis alle Maschinen entdeckt wurden.
     */
    public void handle()
    {
        //Überprüfung ob alle Maschinen gefunden wurden
        if (getHmMachine().size() <= 12 && phase.equals("PRODUCTION"))
        {
            filteredPhase = "EXPLORATION";
        } else
        {
            filteredPhase = phase;
        }
        //Überprüfung ob die Phase seit dem letzen Zyklus geändert hat
        if (!lastPhase.equals(filteredPhase))
        {
            changed = true;
            lastPhase = filteredPhase;
        } else
        {
            changed = false;
        }
        //Handling je nach Phase
        switch (filteredPhase)
        {
            case "PRE_GAME":
                break;
            case "SETUP":
                handleSetup();
                if (changed)
                {
                    try
                    {
                        mqttLocal.sendString(PATHMACHINEPHASE, "SETUP");
                        smLog.debug("sent 'SETUP' on "+PATHMACHINEPHASE);
                    } catch (MqttException ex)
                    {
                        smLog.error("'SETUP' not sent", ex);
                    }
                    changed = false;
                }
                break;
            case "EXPLORATION":
                handleExplo();
                if (changed)
                {
                    try
                    {
                        mqttLocal.sendString(PATHMACHINEPHASE, "EXPLORATION");
                        smLog.debug("sent 'EXPLORATION' on "+PATHMACHINEPHASE);
                    } catch (MqttException ex)
                    {
                        smLog.error("'EXPLORATION' not sent", ex);
                    }
                }
                break;
            case "PRODUCTION":
                handleProd();
                if (changed)
                {
                    try
                    {
                        mqttLocal.sendString(PATHMACHINEPHASE, "PRODUCTION");
                        smLog.debug("sent 'PRODUCTION' on "+PATHMACHINEPHASE);
                    } catch (MqttException ex)
                    {
                        smLog.error("'PRODUCTION' not sent", ex);
                    }
                }
                break;
            case "POST_GAME":
                break;
            default:
                smLog.debug("Invalid filtered phase: "+filteredPhase);
                break;
        }
    }

    /**
     * Diese Methode handelt die Setupphase.
     * ***************************************
     * Änderung an Robocup 2015. Da die Robotinos nicht in der Explorationsphase
     * auf dem Spielfeld starten dürfen, wurde der komplette Ablauf des Setups in
     * den Anfang der Explorationsphase gesetzt.
     * Siehe: {@link #handleExplo() handleExplo()}
     * Siehe auch Änderungen in anderen Klassen: {@link drive.Drive#initPos() Drive.initPos()}
     */
    public void handleSetup()
    {
        /*switch (subState)
         {
         case "Wait":
         if (state.equals("RUNNING"))
         {
         subState = "CheckInit";
         }
         break;
         case "CheckInit":
         if (roboOnField == (roboNr - 1))
         {
         subState = "InitCoords";
         } else
         {
         subState = "Wait";
         }
         break;
         case "InitCoords":
         {
         if (sent == false)
         {
         try
         {
         mqttLocal.sendString(PATHACTIONS, "initCoords");
         } catch (MqttException ex)
         {
         Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
         }
         sent = true;
         }
         }
         break;
         case "DriveToField":
         Coord target = null;
         target = startCoords[roboNr - 1];

         if (team.equals("Magenta"))
         {
         target.setX(-target.getX());
         }
         try
         {
         mqttLocal.send(PATHTARGET, target);
         Thread.sleep(100);
         mqttLocal.sendString(PATHACTIONS, "goToTarget");

         } catch (MqttException | InterruptedException ex)
         {
         Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
         }
         subState = "WaitToField";
         break;
         case "WaitToField":
         if (actual.getY() > 0)
         {
         try
         {
         mqttGeneral.sendString(PATHONFIELD, "" + roboNr);
         } catch (MqttException ex)
         {
         Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
         }
         subState = "Wait";
         }
         break;
         default:
         System.out.println("Invalid subState: " + subState);
         break;
         }*/
    }

    /**
     * Die Methode handelt die Explorationsphase.
     */
    public void handleExplo()
    {
        switch (subState)
        {
            case "Wait":
                if (state.equals("RUNNING"))
                {
                    subState = "CheckInit";
                }
                break;
            //Überprüfung ob der aktuelle Robotino seine Position setzen kann
            case "CheckInit":
                if (roboOnField == (roboNr - 1))
                {
                    subState = "InitCoords";
                } else
                {
                    subState = "Wait";
                }
                break;
            // Setzen der Position
            case "InitCoords":
            {
                if (sent == false)
                {
                    try
                    {
                        mqttLocal.sendString(PATHACTIONS, "initCoords");
                        smLog.debug("sent 'initCoords' on "+PATHACTIONS);
                    } catch (MqttException ex)
                    {
                        smLog.error("'initCoords' not sent", ex);
                    }
                    sent = true;
                }
            }
            break;
            // Auf das Spielfeld fahren
            case "DriveToField":
            {
                try
                {
                    Thread.sleep(200);
                } catch (InterruptedException ex)
                {
                    smLog.error("no sleep", ex);
                }
            }
            Coord target = new Coord(actual.getX(), (actual.getY() + 1.5), actual.getPhi());
            {
                try
                {
                    mqttLocal.send(PATHTARGET, target);
                    smLog.debug("sent new target "+target.toString()+" on "+PATHTARGET);
                    Thread.sleep(100);
                    mqttLocal.sendString(PATHACTIONS, "goToTarget");
                    smLog.debug("sent 'goToTarget' on "+PATHACTIONS);
                } catch (MqttException | InterruptedException ex)
                {
                    smLog.error("target not sent or 'goToTarget' not sent or no sleep", ex);
                }
            }
            subState = "StartExplo";
            break;
            //Starten der Exploration
            case "StartExplo":
                if (actual.getY()>0.6)
                {
                    try
                    {
                        mqttGeneral.sendString(PATHONFIELD, "" + roboNr);
                        smLog.debug("sent "+roboNr+" on "+PATHONFIELD);
                        Thread.sleep(100);
                        mqttLocal.sendString(PATHSTATEZONES, "start");
                        smLog.debug("sent 'start' on "+PATHSTATEZONES);
                    } catch (MqttException | InterruptedException ex)
                    {
                        smLog.error("roboNr not sent or 'start' not sent or no sleep", ex);
                    }
                    subState = "Explo";
                }
                break;
            //Abfangen eines States welcher keine Funktion hat aber nicht in den Defaultfall gehört
            case "Explo":
                break;
            //Der Robotino steht im richtigen Feld
            case "field":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "explore");
                    smLog.debug("sent 'explore' on "+PATHACTIONS);
                } catch (MqttException ex)
                {
                    smLog.error("'explore' not sent", ex);
                }
                subState = "Explo";
                break;
            //Der Robotino steht vor der Maschine
            case "mps":
                try
                {
                    md = new MarkerDetection();
                    smLog.debug("MarkerDetection instanziert");
                } catch (IOException ex)
                {
                    smLog.error("MarkerDetection nicht instanziert", ex);
                }
                break;
            //Wenn die MarkerDetection eine Zeit nichts gefunden hat
            case "TimeOut":
                try
                {
                    mqttLocal.sendString(PATHTAG, "tagNotFound");
                    smLog.debug("sent 'tagNotFound' on "+PATHTAG);
                } catch (MqttException ex)
                {
                    smLog.error("'tagNotFound' not sent", ex);
                }
                subState="Explo"; 
            break;
            //Auswerten des gefundenen Tags
            case "HandleTag":
                if (handleTag(id).equals("Output"))
                {
                    subState = "Approach";
                } else
                {
                    subState = "DriveToOtherSide";
                }
                smLog.debug("Tag handlet");
                break;
            //Ausrichten vor der Maschine
            case "Approach":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "approach");
                    smLog.debug("sent 'approach' on "+PATHACTIONS);
                } catch (MqttException ex)
                {
                    smLog.error("'approach' not sent", ex);
                }
                subState = "Explo";
                break;
            //Wenn der Robotino auf der falschen Seite steht
            case "DriveToOtherSide":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "calcOtherSide");
                    smLog.debug("sent 'calcOtherSide' on "+PATHACTIONS);
                } catch (MqttException ex)
                {
                    smLog.error("'calcOtherSide' not sent", ex);
                }
                subState = "Explo";
                break;
            //Ausführen der ColorDetection
            case "belt":
                try
                {
                    Runtime.getRuntime().exec(new String[]
                    {
                        "java", "-jar", "/home/robotino/hefei/ColorDetection.jar"
                    });
                    smLog.debug("ColorDetection started");
                } catch (IOException ex)
                {
                    smLog.error("ColorDetection not started", ex);
                }
                subState = "Explo";
                break;
            //Wenn der Robotino die Maschine fertig erkannt hat
            case "Backwards":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "backwards");
                    smLog.debug("sent 'backwards' on "+PATHACTIONS);
                } catch (MqttException ex)
                {
                    smLog.error("backwards' not sent", ex);
                }
                subState = "Explo";
                break;
            default:
                smLog.debug("Invalid subState:"+ subState);
                subState = "Wait";
                break;
        }
    }

    /**
     * Diese Methode handelt die Produktionsphase.
     */
    public void handleProd()
    {
        switch (subState)
        {
            case "Work":

                break;
            case "Error":

                break;
            default:

                break;
        }
    }

    /**
     * Run Methode des Threads. Sie führt die handle Methode und die handlePause Methode aus.
     */
    @Override
    public void run()
    {
        handle();
        handlePause();
    }

    /**
     * Diese Methode versucht sich nach einem Verbindungsverlust wieder neu zu
     * verbinden.
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        smLog.debug("Connection to broker lost");
        try
        {
            Thread.sleep(500);
        } catch (InterruptedException ex)
        {
            smLog.error("no sleep", ex);
        }
        connectMqtt();
    }

    /**
     * Wird ausgeführt wenn eine Nachricht empfangen wird und verteilt sie zu
     * den richtigen Befehlen.
     *
     * @param topic 
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        switch (topic)
        {
            //Empfängt neuer Status
            case PATHSTATE:
                state = message.toString();
                smLog.debug("new State "+state+" from "+PATHSTATE);
                break;
            //Empfängt Robotinonummer auf dem Feld
            case PATHONFIELD:
                roboOnField = Integer.parseInt(message.toString());
                subState = "CheckInit";
                smLog.debug("Robo on field");
                break;
            //Empfängt die aktuelle Spielphase von der Refbox.
            case PATHPHASE:
                phase = message.toString();
                smLog.debug("new Phase "+phase+" from "+PATHPHASE);
                break;
            //Empfängt die Bestätigung, dass die Position gesetzt wurde.
            case PATHINIT:
                if (message.toString().equals("coordsSetted"))
                {
                    subState = "DriveToField";
                    smLog.debug("coordsSetted from "+PATHINIT);
                }
                break;
            //Empfängt die aktuelle Position des Robotinos.
            case PATHINPOS:
                if (!phase.equals("SETUP"))
                {
                    if (!message.toString().equals("backwards") && !message.toString().equals("next"))
                    {
                        subState = message.toString();
                        smLog.debug("new subState "+subState+" from "+PATHINPOS);
                    }
                }
                break;
            //Empfängt das erkannte Tag von der Kamera.
            case PATHTAG:
                if (message.toString().equals("Timeout"))
                {
                    subState = "TimeOut";
                } else
                {
                    id = message.toString();
                    subState = "HandleTag";
                    smLog.debug("Tag arrived from "+PATHTAG);
                }
                break;
            //Empfängt die Meldung, wenn die Farben erkannt wurden.
            case PATHCOLOR:
                subState = "Backwards";
                smLog.debug("Color arrived from "+PATHCOLOR);
                break;
            default:
                
                break;
        }
    }

    /**
     * Wird ausgeführt wenn eine Message gesendet wurde
     * 
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {

    }

    /**
     * handle Tag: Wird durch die Message arrived Methode aufgerufen und
     * überprüft das erkannte ALVAR Tag auf Input oder Output.
     *
     * @param ids ID als String
     * @return String Input oder Output
     */
    public String handleTag(String ids)
    {
        String side = null;
        int id;
        id = Integer.parseInt(ids);

        if (id == 1 || id == 17 || id == 33 || id == 177 || id == 65 || id == 97 || id == 113 || id == 129 || id == 145 || id == 161)
        {
            side = "Input";
        } else if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50 || id == 49 || id == 81)
        {
            side = "Output";
        }
        smLog.debug("Tag handlet: "+id+"="+side);
        return side;
    }
}
