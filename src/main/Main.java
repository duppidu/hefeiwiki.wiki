/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package main;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/**
 *
 * @author Lukas Hofmann, Alain Rohr
 */
public class Main
{
  Properties prop = new Properties();

  public Main()
  {
    init();

    FileInputStream fis;
    try
    {
      fis = new FileInputStream("./config/main.xml");
      prop.loadFromXML(fis);// load from the xml that we saved earlier
      prop.list(System.out);   // print the properties list
    } catch (Exception ex)
    {
    }
  }

  public void init()
  {
    // add some properties
    prop.put("RoboNr", "1");
    prop.put("FieldHalf", "Magenta");
    prop.put("TeamName", "Solidus");
    
    try
    {
      // create a output and input as a xml file
      FileOutputStream fos = new FileOutputStream("./config/main.xml");
      prop.storeToXML(fos, null);    // store the properties in the specific xml
    } catch (Exception ex)
    {
      System.out.println(ex);
    }
  }

  public static void main(String[] args)
  {
    new Main();
  }
}
