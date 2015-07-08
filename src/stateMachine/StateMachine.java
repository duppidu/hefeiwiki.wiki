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

/**
 * Die StateMachine steuert die Abläufe der verschiedenen Spielphasen, sofern
 * dies nicht andere Handler übernehmen.
 *
 * @author Michael Johner
 */
public class StateMachine implements Runnable, MqttCallback
{
    private String phase = "PRE_GAME", subState = "CheckInit";//Providurisch!!!!
    private String state;
    private MqttCom mqttLocal;
    private MqttCom mqttGeneral;
    private MarkerDetection md;
    private final String BROKERLOCIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String BROKERGENIP = "tcp://" + StartUp.cfg.mqttBrokerIp + ":1883";
    private final String CLIENTID = "StateMachine";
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
    private boolean sent = false;
    private final String team = StartUp.cfg.teamColor;
    private final int roboNr = StartUp.cfg.roboNr;
    private int roboOnField = 0;
    private String zones;
    private String id;
    private final Coord[] startCoords;

    /**
     * Konstruktor. Ein Array of Coord wird mit Koordinaten gefüllt. Ein Thread
     * wird gestartet.
     */
    public StateMachine()
    {
        startCoords = new Coord[3];
        startCoords[0] = new Coord(3, 1, 90);
        startCoords[1] = new Coord(3, 1.5, 90);
        startCoords[2] = new Coord(3, 2, 90);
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
        if (state.equals("RUNNING"))
        {
            try
            {
                mqttLocal.sendString(PATHACTIONS, "play");
            } catch (MqttException ex)
            {
                Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
            }
        } else
        {
            try
            {
                mqttLocal.sendString(PATHACTIONS, "pause");
            } catch (MqttException ex)
            {
                Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    /**
     * In dieser Methode werden die verschiedenen Spielphasen gehandelt.
     */
    public void handle()
    {
        switch (phase)
        {
            case "PRE_GAME":
                handleSetup();
                break;
            case "EXPLORATION":
                handleExplo();
                break;
            case "PRODUCTION":
                handleProd();
                break;
            default:
                System.out.println("Invalid Phase!");
                break;
        }
    }

    /**
     * Diese Methode handelt die Setupphase.
     */
    public void handleSetup()
    {
        switch (subState)
        {
            case "Wait":

                break;
            case "CheckInit":
                if (roboOnField == roboNr - 1)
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
            {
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
                    Thread.sleep(5000);
                    mqttGeneral.sendString(PATHONFIELD, "" + roboNr);
                } catch (MqttException | InterruptedException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Wait";
                //phase = "EXPLORATION";//Provisorisch!!!!
            }
            break;
            case "Break":

                break;
            default:

                break;
        }
    }

    /**
     * Die Methode handelt die Explorationsphase.
     */
    public void handleExplo()
    {
        System.out.println("mache handleExplo wine more "+subState);
        switch (subState)
        {
            case "Wait":
                System.out.println("explo started!!");
                subState = "StartExplo";//Provisorisch!!!!!
                break;
            case "StartExplo":
            {
                try
                {
                    mqttLocal.sendString(PATHSTATEZONES, zones);
                    System.out.println("Explo started!!");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                subState = "Explo";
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
                System.out.println("drägedi");
                subState = "Explo";
                break;
            case "mps":
                try
                {
                    md = new MarkerDetection();
                } catch (IOException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("drügedi");
                subState = "Explo";
                break;
            case "HandleTag":
                System.out.println("Handling the fucking Tag!!!!!");
                if (handleTag(id).equals("Input"))
                {
                    subState = "Approach";
                    System.out.println("Approachieren!!!");
                } else
                {
                    subState = "DriveToOtherSide";
                }
                break;
            case "Approach":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "approach");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("drögedi");
                subState = "Explo";
                break;
            case "DriveToOtherSide":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "toOtherSide");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("dachiefedi");
                subState = "Explo";
                break;
            case "belt":
                try
                {
                    mqttLocal.sendString(PATHCOLOR, "start");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("halal");
                subState = "Explo";
                break;
            case "Backwards":
                try
                {
                    mqttLocal.sendString(PATHACTIONS, "backwards");
                } catch (MqttException ex)
                {
                    Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                }
                System.out.println("koscher");
                subState = "Explo";
                break;
            case "Break":

                break;
            default:
                System.out.println("Invalid substate "+subState);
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
            case "Break":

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
            case PATHONFIELD:
                roboOnField = Integer.parseInt(message.toString());
                subState = "CheckInit";
                break;
            //Empfängt die aktuelle Spielphase von der Refbox.
            case PATHPHASE:
                phase = message.toString();
                break;
            case PATHSTATE:
                state = message.toString();
                //handlePause();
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
            //Empfängt die Zielzonen von der Refbox und speichtert sie zwischen.
            case PATHREFZONES:
                zones = message.toString();
                break;
            //Empfängt die aktuelle Position des Robotinos.
            case PATHINPOS:
                if (!phase.equals("PRE_GAME"))
                {
                    if (!message.toString().equals("backwards"))
                    {
                        subState = message.toString();
                    }
                }
                break;
            //Empfängt das erkannte Tag von der Kamera.
            case PATHTAG:
                id=message.toString();
                System.out.println("Das blöde Tag ist "+id);
                subState = "HandleTag";
                System.out.println("Substate now handleTag: "+subState);
                break;
            //Empfängt die Meldung, wenn die Farben erkannt wurden.
            case PATHCOLOR:
                if (!message.toString().equals("start"))
                {
                    subState = "Backwards";
                }
                break;
            default:
                //System.out.println("Ungültiges topic!");
                break;
        }
        System.out.println("Message erhalten!");
        System.out.println(subState);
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
     * @param ids MQTT Nachricht die vom Broker kam
     * @return String Input oder Output
     */
    public String handleTag(String ids)
    {
        String side = null;
        int id;
        id = Integer.parseInt(ids);

        if (id == 1 || id == 17 || id == 33 || id == 177 || id == 65 || id == 81 || id == 97 || id == 113 || id == 129 || id == 145 || id == 161 || id == 49)
        {
            side = "Input";
            System.out.println("Input");
        } else if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50)
        {
            side = "Output";
            System.out.println("Output");
        }
        return side;
    }
}
