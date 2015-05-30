/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package refBox;

import comm.MqttCom;
import java.util.Scanner;
import main.Main;
import org.eclipse.paho.client.mqttv3.MqttException;
import java.lang.String;

/**
 *
 * @author Lukas Hofmann
 */
public class PoeRefbox
{
    Scanner in = new Scanner(System.in, "ISO-8859-1");
    MqttCom mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "Refbox2");
    public void start() throws MqttException
    {
       {
      
       System.out.println("Enter: start to Start");
       String userInput = in.nextLine();
       if(userInput.equals("start"))
       {
           System.out.println("Send Zones: Z6 Z2 Z3 Z4 Z5 Z7");
           mqtt.sendString("/robo/local/refbox/zones", "-Z6-Z2-Z3-Z4-Z5-Z7");
           System.out.println("Sent");
       }
       
       
       }   
    }
    
    public static void main(String[] args)
    {
        
    }
     
}
