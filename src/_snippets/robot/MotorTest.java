package _snippets.robot;

import rec.robotino.api2.Com;
import rec.robotino.api2.OmniDrive;

public class MotorTest
{
  MyOdometry odo;
  OmniDrive o;
  //Motor m1 = new Motor();
  //Motor m2 = new Motor();
  //Motor m3 = new Motor();
  
  Com com = new Com();

  public MotorTest()
  {
    odo = new MyOdometry(0,0,0);
    o = new OmniDrive();
    //  m1.setMotorNumber(0);
    //  m2.setMotorNumber(1);
    //  m3.setMotorNumber(2);
  }

  public void drive(int ms) throws InterruptedException
  {
    while (ms > 0)
    {
      //m3.setSpeedSetPoint(1000);
      //m2.setSpeedSetPoint(1000);
      //m1.setSpeedSetPoint(1000);
      o.setVelocity(1.0f, 0f, 0f);
      Thread.sleep(100);
      ms -= 100;
    }
  }

  public void connect(String hostname, boolean block)
  {
    System.out.println("Connecting...");
    com.setAddress(hostname);
    com.connectToServer();
  }

  public void disconnect()
  {
    com.disconnectFromServer();
  }

  public static void main(String[] args)
  {
    String hostname = "127.0.0.1";
    MotorTest robotino = new MotorTest();
    try
    {
      robotino.connect(hostname, true);
      robotino.drive(1000);
      robotino.disconnect();
    } catch (Exception e)
    {
      System.out.println(e.toString());
    }
    System.exit(0);
  }
}
