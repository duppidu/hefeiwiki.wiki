/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package stateMachine;

import cam.MarkerDetection;
import comm.MqttCom;
import drive.Coord;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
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

    private String phase = "PRE_GAME", filteredPhase = "", subState = "Wait";//Providurisch!!!!
    private String state = "INIT";
    private MqttCom mqttLocal;
    private MqttCom mqttGeneral;
    private MarkerDetection md;
    private final String BROKERLOCIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String BROKERGENIP = "tcp://" + StartUp.cfg.mqttBrokerIp + ":1883";
    private final int roboNr = StartUp.cfg.roboNr;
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
    private final String PATHONFIELD = "/field/stateMachine/onField";
    private final String PATHMACHINEPHASE = "/robo/local/statemachine/phase";
    private boolean sent = false;
    private boolean changed = false;
    private final String team = StartUp.cfg.teamColor;
    private String lastPhase = "";
    private int roboOnField = 0;
    private String id;
    private String tmpState = "";
    // private ColorDetection cd;

    /**
     * Konstruktor. Ein Array of Coord wird mit Koordinaten gefüllt. Ein Thread
     * wird gestartet.
     */
    public StateMachine()
    {

        connectMqtt();
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 50, TimeUnit.MILLISECONDS);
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

            mqttGeneral.setCallback(this, PATHONFIELD);
        } catch (MqttException ex)
        {
            Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public void handlePause()
    {
        if (!tmpState.equals(state))
        {
            tmpState = state;
            switch (state)
            {
                case "RUNNING":
                    try
                    {
                        mqttLocal.sendString(PATHACTIONS, "play");
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    break;
                case "WAIT_START":
                case "PAUSED":
                case "INIT":
                    try
                    {
                        mqttLocal.sendString(PATHACTIONS, "pause");
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    break;
                default:
                    System.out.println("Invalid State:" + state);
                    break;
            }
        }
    }

    /**
     * In dieser Methode werden die verschiedenen Spielphasen gehandelt.
     */
    public void handle()
    {
        if (getHmMachine().size() < 12 && phase.equals("PRODUCTION"))
        {
            filteredPhase = "EXPLORATION";
        } else
        {
            filteredPhase = phase;
        }
        if (!lastPhase.equals(filteredPhase))
        {
            changed = true;
            lastPhase = filteredPhase;
        } else
        {
            changed = false;
        }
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
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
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
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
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
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
                break;
            default:
                System.out.println("Invalid Phase: " + phase);
                break;
        }
    }

    /**
     * Diese Methode handelt die Setupphase.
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
        //subState="Wait";
        switch (subState)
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
                System.out.println("CheckInit");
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
                System.out.println("InitCoords");
            }
            break;
            case "DriveToField":
            {
                try
                {
                    Thread.sleep(200);
                } catch (InterruptedException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            Coord target = new Coord(actual.getX(), (actual.getY() + 1.5), actual.getPhi());
            {
                try
                {
                    mqttLocal.send(PATHTARGET, target);
                    Thread.sleep(100);
                    mqttLocal.sendString(PATHACTIONS, "goToTarget");
                } catch (MqttException | InterruptedException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            subState = "StartExplo";
            System.out.println("DriveToField");
            break;
            case "StartExplo":
                if (actual.getY() > 0)
                {
                    try
                    {
                        mqttLocal.sendString(PATHSTATEZONES, "start");
                    } catch (MqttException ex)
                    {
                        Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    if (StartUp.cfg.teamColor.equals("Magenta"))
                    {
                        if ((actual.getX() > -2 || actual.getX() < -4) && (actual.getY() > 1.5))
                        {
                            try
                            {
                                mqttGeneral.sendString(PATHONFIELD, "" + roboNr);
                            } catch (MqttException ex)
                            {
                                Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                            }
                            subState = "Explo";
                        }
                    } else
                    {
                        if ((actual.getX() < 2 || actual.getX() > 4) && (actual.getY() > 1.5))
                        {
                            try
                            {
                                mqttGeneral.sendString(PATHONFIELD, "" + roboNr);
                            } catch (MqttException ex)
                            {
                                Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                            }
                            subState = "Explo";
                        }
                    }
                    System.out.println("StartExplo");
                }
                break;
            case "Explo":
                break;
            case "field":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "explore");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
                System.out.println("field");
                break;
            case "mps":
                try
                {
                    md = new MarkerDetection();
                } catch (IOException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("mps");
                break;
            case "HandleTag":
                if (handleTag(id).equals("Output"))
                {
                    subState = "Approach";
                } else
                {
                    subState = "DriveToOtherSide";
                }
                System.out.println("HandleTag");
                break;
            case "Approach":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "approach");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
                System.out.println("Approach");
                break;
            case "DriveToOtherSide":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "calcOtherSide");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
                System.out.println("DriveToOtherSide");
                break;
            case "belt":
                try
                {
                    Runtime.getRuntime().exec(new String[]
                    {
                        "java", "-jar", "/home/robotino/hefei/ColorDetection.jar"
                    });
                } catch (IOException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
                System.out.println("belt");
                break;
            case "Backwards":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "backwards");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
                System.out.println("Backwards");
                break;
            default:
                System.out.println("Invalid substate: " + subState);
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
     * Run Methode des Threads. Sie führt die handle Methode aus.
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
        System.out.println("Fehler! Verbindung zu Broker verloren!");
        System.out.println("Versuche Verbindungsaufbau");
        try
        {
            Thread.sleep(500);
        } catch (InterruptedException ex)
        {
            Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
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
            case PATHSTATE:
                state = message.toString();
                //handlePause();
                break;
            case PATHONFIELD:
                roboOnField = Integer.parseInt(message.toString());
                subState = "CheckInit";
                break;
            //Empfängt die aktuelle Spielphase von der Refbox.
            case PATHPHASE:
                phase = message.toString();
                break;
            //Empfängt die Bestätigung, dass die Position gesetzt wurde.
            case PATHINIT:
                if (message.toString().equals("coordsSetted"))
                {
                    subState = "DriveToField";
                } else
                {
                    System.out.println("Ungültige message von " + PATHINIT + "! " + message);
                }
                break;
            //Empfängt die aktuelle Position des Robotinos.
            case PATHINPOS:
                if (!phase.equals("SETUP"))
                {
                    if (!message.toString().equals("backwards") && !message.toString().equals("next"))
                    {
                        subState = message.toString();
                    }
                }
                break;
            //Empfängt das erkannte Tag von der Kamera.
            case PATHTAG:
                id = message.toString();
                subState = "HandleTag";
                break;
            //Empfängt die Meldung, wenn die Farben erkannt wurden.
            case PATHCOLOR:
                subState = "Backwards";
                break;
            default:
                //System.out.println("Ungültiges topic!");
                break;
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {

    }

    /**
     * handle Tag: Wird durch die Message arrived Methode aufgerufen und
     * überprüft das erkannte ALVAR Tag auf Input oder Output. Wird ein Input
     * erkannt, wird die Maschine angefahren. Wird ein Output erkannt wird um
     * die Maschine herum gefahren.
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
        System.out.println(side);
        return side;
    }
}
