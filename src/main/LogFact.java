
package main;

import java.io.IOException;
import org.apache.log4j.ConsoleAppender;
import org.apache.log4j.FileAppender;
import org.apache.log4j.Logger;
import org.apache.log4j.PatternLayout;

/**
 * Contains all Logger, so it is easy to get the right logger and set the logger level
 * @author simon.buehlmann
 */
public class LogFact
{
    // Singleton
    private static LogFact instance;
    
    // Loggers
    public Logger MAIN_LOGGER;
    public Logger SPEED_PERCENT_LOGGER;
    public Logger MACHINE_LOGGER;
    public Logger FIELDCOMMANDER_LOGGER;
    public Logger ProdContrM_LOGGER;
    public Logger Master_LOGGER;
    public Logger StateMachine_LOGGER;
    
    private LogFact()
    {
        // Layout
         PatternLayout detailedLayout = new PatternLayout("%d{ISO8601} %-5p [%t] %m %n");  //Zeitstempel, Umwandlung, Threadname, Nachricht, Zeilenumbruch
        
         // Appender
         ConsoleAppender consoleAppender = new ConsoleAppender(detailedLayout, "System.out");
         
        //<editor-fold defaultstate="collapsed" desc="MAIN LOGGER">
         this.MAIN_LOGGER  = org.apache.log4j.Logger.getLogger("MAIN_LOGGER");
         this.MAIN_LOGGER.addAppender(consoleAppender);
         this.MAIN_LOGGER.setLevel(org.apache.log4j.Level.ALL);
         
         try
         {
             this.MAIN_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/main.log"));
         }
         catch (IOException ex)
         {
             this.MAIN_LOGGER.error("Not possible to add file appender to MAIN_LOGGER. Message: " + ex.getMessage());
         }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="SPEED PERCENT">
        this.SPEED_PERCENT_LOGGER  = org.apache.log4j.Logger.getLogger("SPEED_PERCENT_LOGGER");
        //this.SPEED_PERCENT_LOGGER.addAppender(consoleAppender);
        this.SPEED_PERCENT_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.SPEED_PERCENT_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/speedpercent.log"));
        }
        catch (IOException ex)
        {
            this.MAIN_LOGGER.error("Not possible to add fileappender to SPEED_PERCENT_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="MACHINE LOGGER">
        this.MACHINE_LOGGER  = org.apache.log4j.Logger.getLogger("MACHINE_LOGGER");
        this.MACHINE_LOGGER.addAppender(consoleAppender);
        this.MACHINE_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.MACHINE_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/machine.log"));
        }
        catch (IOException ex)
        {
            this.MAIN_LOGGER.error("Not possible to add fileappender to MACHINE_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="FIELDCOMMANDER LOGGER">
        this.FIELDCOMMANDER_LOGGER  = org.apache.log4j.Logger.getLogger("FIELDCOMMANDER_LOGGER");
        this.FIELDCOMMANDER_LOGGER.addAppender(consoleAppender);
        this.FIELDCOMMANDER_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.FIELDCOMMANDER_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/fieldcommander.log"));
        }
        catch (IOException ex)
        {
            this.MAIN_LOGGER.error("Not possible to add fileappender to FIELDCOMMANDER_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="Product Controll Main LOGGER">
        this.ProdContrM_LOGGER  = org.apache.log4j.Logger.getLogger("ProdContrM_LOGGER");
        this.ProdContrM_LOGGER.addAppender(consoleAppender);
        this.ProdContrM_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.ProdContrM_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/productmain.log"));
        }
        catch (IOException ex)
        {
            this.MAIN_LOGGER.error("Not possible to add fileappender to ProdContrM_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="Product Controll Master LOGGER">
        this.Master_LOGGER  = org.apache.log4j.Logger.getLogger("Master_LOGGER");
        this.Master_LOGGER.addAppender(consoleAppender);
        this.Master_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.Master_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/master.log"));
        }
        catch (IOException ex)
        {
            this.Master_LOGGER.error("Not possible to add fileappender to Master_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
        
        //<editor-fold defaultstate="collapsed" desc="StateMachine">
        this.StateMachine_LOGGER  = org.apache.log4j.Logger.getLogger("StateMachine_LOGGER");
        this.StateMachine_LOGGER.addAppender(consoleAppender);
        this.StateMachine_LOGGER.setLevel(org.apache.log4j.Level.ALL);
        try
        {
            this.StateMachine_LOGGER.addAppender(new FileAppender(detailedLayout, "logs/statemachine.log"));
        }
        catch (IOException ex)
        {
            this.StateMachine_LOGGER.error("Not possible to add fileappender to StateMachine_LOGGER. Message: " + ex.getMessage());
        }
        //</editor-fold>
    }
    
    public static Logger getMain()
    {
        return getInstance().MAIN_LOGGER;
    }
    
    public static Logger getSpeedPercent()
    {
        return getInstance().SPEED_PERCENT_LOGGER;
    }
    
    public static Logger getMachine()
    {
        return getInstance().MACHINE_LOGGER;
    }
    public static Logger getFieldcommander()
    {
        return getInstance().FIELDCOMMANDER_LOGGER;
    }
    
    public static Logger getProductControllMain()
    {
        return getInstance().ProdContrM_LOGGER;
    }
    public static Logger getMaster()
    {
        return getInstance().Master_LOGGER;
    }
    
    public static Logger getStateMachine()
    {
        return getInstance().StateMachine_LOGGER;
    }
    
    private static LogFact getInstance()
    {
        if(instance == null)
        {
            instance = new LogFact();
        }
        return instance;
    }
}
