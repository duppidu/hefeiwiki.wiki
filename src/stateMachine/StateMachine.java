/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package stateMachine;

import comm.MqttCom;
import drive.Coord;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author Michael Johner
 */
public class StateMachine implements Runnable, MqttCallback
{
    private String state, subState = "Wait";
    private MqttCom mqtt;
    private final String BROKERIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String CLIENTID = "StateMachine";
    private final String PATHACTIONS = "/robo/local/pos/actions";
    private final String PATHINPOS = "/robo/local/pos/inpos";
    private final String PATHPOS = "/robo/local/cam/tag";
    private final String PATHCOLOR = "/robo/local/cam/color";
    private final String PATHOUTPUT = "/robo/local/pos/output";
    private final String PATHSTATE = "/robo/local/refbox/state";
    private final String PATHINIT = "/robo/local/pos/init";
    private final String PATHTARGET = "/robo/local/pos/target";
    private final String PATHBREAK = "/robo/local/refbox/pause";
    private final String PATHREFZONES = "/robo/local/refbox/zones";
    private final String PATHSTATEZONES = "/robo/local/statemachine/zones";
    private boolean sent = false;
    private final String team = StartUp.cfg.teamColor;
    private final int roboNr = StartUp.cfg.roboNr;
    private String zones;

    public void connectMqtt()
    {
        mqtt = new MqttCom(BROKERIP, CLIENTID);
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);
        try
        {
            mqtt.setCallback(this, PATHACTIONS);
            mqtt.setCallback(this, PATHINPOS);
            mqtt.setCallback(this, PATHPOS);
            mqtt.setCallback(this, PATHCOLOR);
            mqtt.setCallback(this, PATHOUTPUT);
            mqtt.setCallback(this, PATHSTATE);
            mqtt.setCallback(this, PATHINIT);
            mqtt.setCallback(this, PATHTARGET);
            mqtt.setCallback(this, PATHBREAK);
            mqtt.setCallback(this, PATHREFZONES);
            mqtt.setCallback(this, PATHSTATEZONES);
        } catch (MqttException ex)
        {
            Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * Hier wird die Spielphase von der Refbox ausgelesen.
     */
    public void getStateFromRef()
    {

    }

    /**
     * In dieser Methode werden die verschiedenen Zustände im Spiel und deren
     * Subzustände des Robotinos gehandelt.
     */
    public void handle()
    {
        switch (state)
        {
            case "Setup":

                switch (subState)
                {
                    case "Wait":

                        break;
                    case "InitCoords":
                    {
                        if (sent == false)
                        {
                            try
                            {
                                mqtt.sendString(PATHACTIONS, "setCoords");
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
                        switch (roboNr)
                        {
                            case 1:
                                target = new Coord(0.4, 0.5, 90);
                                break;
                            case 2:
                                target = new Coord(1, 0.5, 90);
                                break;
                            case 3:
                                target = new Coord(1.6, 0.5, 90);
                                break;
                            default:
                                System.out.println("Ungültige roboNr!");
                                break;
                        }
                        if (team.equals("Magenta"))
                        {
                            target.setX(-target.getX());
                        }
                        try
                        {
                            mqtt.send(PATHTARGET, target);
                            Thread.sleep(100);
                            mqtt.sendString(PATHACTIONS, "goToTarget");
                        } catch (MqttException | InterruptedException ex)
                        {
                            Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                        }
                        subState = "Wait";
                    }
                    break;
                    case "Break":

                        break;
                    default:

                        break;
                }
                break;
            case "Exploration":

                switch (subState)
                {
                    case "Wait":

                        break;
                    case "StartExplo":
                    {
                        try
                        {
                            mqtt.sendString(PATHSTATEZONES, zones);
                        } catch (MqttException ex)
                        {
                            Logger.getLogger(StateMachine.class.getName()).log(Level.SEVERE, null, ex);
                        }
                        subState = "Explo";
                    }
                    break;
                    case "Explo":

                        break;
                    case "SearchTag":

                        break;
                    case "DriveToTag":

                        break;
                    case "DriveToOtherSide":

                        break;
                    case "RecognizeLamp":

                        break;
                    case "Break":

                        break;
                    default:

                        break;
                }

                break;
            case "Production":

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
                break;
            default:

                break;
        }
    }

    @Override
    public void run()
    {
        handle();
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        switch (topic)
        {
            case PATHSTATE:
                state = message.toString();
                break;
            case PATHINIT:
                if (message.toString().equals("coordsSetted"))
                {
                    subState = "DriveToField";
                } else
                {
                    System.out.println("Ungültige message!");
                }
                break;
            case PATHBREAK:
                subState = message.toString();
                break;
            case PATHREFZONES:
                zones = message.toString();
                break;
            default:
                System.out.println("Ungültiges topic!");
                break;
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
}
