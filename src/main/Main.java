package main;

import com.thoughtworks.xstream.XStream;
import com.thoughtworks.xstream.io.xml.DomDriver;
import java.io.*;

/**
 *
 * @author Lukas Hofmann, Alain Rohr
 */
public class Main
{
  public static Cfg cfg;
  private static final XStream xstream;
  private static final File file;

  static
  {
    xstream = new XStream(new DomDriver("UTF-8"));  //XML Loader
    file = new File("./config/cfg.xml");

    if (file.isFile())
    {
      loadFromFile();                               //load when valid File
    } else
    {
      createFile();                                 //create XML-File Structure
    }
  }

  /**
   * Create XML-File with default Content of Cfg Class
   */
  private static void createFile()
  {
    try
    {
      xstream.toXML(new Cfg(), new FileWriter(file));
    } catch (IOException ex)
    {
      System.out.println(ex);
    }
  }

  /**
   * Load cfg Object from File (which could be edited)
   */
  private static void loadFromFile()
  {
    InputStreamReader is;

    try
    {
      is = new InputStreamReader(new FileInputStream("./config/cfg.xml"));
      cfg = (Cfg) xstream.fromXML(is);
    } catch (FileNotFoundException ex)
    {
      System.out.println(ex);
    }
  }

  public static void main(String[] args)
  {
    System.out.println(Main.cfg.teamColor);
  }
}
