/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package refBox;

import comm.MqttCom;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

import main.StartUp;
import org.eclipse.paho.client.mqttv3.MqttException;

/**
 *
 * @author Lukas Hofmann
 */
public class PoeRefbox
{
    Scanner in = new Scanner(System.in, "ISO-8859-1");
    MqttCom mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "Refbox2");
    public void start() throws MqttException
    {
       {
       //System.out.println("Enter: start to Start");
       //String userInput = in.nextLine();
       //if(userInput.equals("start"))
      // {
           System.out.println("Send Zones: Z1 Z2 Z3 Z4 Z5 Z7");
           mqtt.sendString("/robo/local/refbox/zones", "-Z17-Z13-Z3-Z4-Z5-Z7");
           System.out.println("Sent");
           try
           {
               Thread.sleep(100);
           } catch (InterruptedException ex)
           {
               Logger.getLogger(PoeRefbox.class.getName()).log(Level.SEVERE, null, ex);
           }
           mqtt.sendString("/robo/local/refbox/state", "RUNNING");
           try
           {
               Thread.sleep(40000);
               // }
           } catch (InterruptedException ex)
           {
               Logger.getLogger(PoeRefbox.class.getName()).log(Level.SEVERE, null, ex);
           }
           mqtt.sendString("/robo/local/refbox/phase", "EXPLORATION");
       }   
    }
    
    public static void main(String[] args)
    {
        
    }
     
}
