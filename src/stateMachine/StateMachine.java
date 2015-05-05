/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package stateMachine;

import comm.MqttCom;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;

/**
 *
 * @author Michael Johner, Ramon Däster
 */
public class StateMachine
{
    MqttCom mqtt;
    private String state, subState;

    public StateMachine()
    {
        mqtt = new MqttCom("tcp://192.168.0.201:1883", "StateMachine");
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
            if (mqtt != null)
            {
                try
                {
                    mqtt.send("robo/local/state", state);
                } catch (MqttException ex)
                {
                }
            }
        switch (state)
        {
            case "Setup":

                switch (subState)
                {
                    case "RefBoxConnect":

                        break;
                    case "SelfTest":

                        break;
                    case "SetCoords":

                        break;
                    case "WaitForExplo":
                        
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
                    case "WaitForStart":

                        break;
                    case "DriveToField":

                        break;
                    case "DriveToCoords":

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
/**
 * Nur zu Testzwecken...
 * @param args 
 */
    public static void main(String[] args)
    {
        StateMachine sm = new StateMachine();
        sm.handle();
    }
}
