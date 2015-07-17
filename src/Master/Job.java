/**
 * 
 */
package Master;

import java.io.Serializable;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/**
 *
 * @author Felix
 */
public class Job implements Serializable
{

    private int actTime;
    private int endTime;
    private int deltaTime;
    private int product;

    static List<Job> jobs = new ArrayList<>();//Liste mit allen Produkten

    /**
     * 
     * @param startTime
     * @param endTime
     * @param product
     * @param deltaTime 
     */
    public Job(int startTime, int endTime, int product, int deltaTime)
    {
        this.actTime = startTime;
        this.endTime = endTime;
        this.product = product;
        this.deltaTime = deltaTime;
    }

    Job()
    {

    }
/**
 * Speichert einen neuen Job in der Liste Jobs.
 * @param job 
 */
    public void saveJob(Job job)
    {
        jobs.add(job);
    }
/**
 * Sortiert die Liste jobs nach der Delta Zeit.
 * Die Delta Zeit, ist die Differenz von der aktuellen Zeit zu der abzugebender Zeit.
 * 
 */
    public void deltaTimeSort()
    {
        Job temp;
        for (int i = jobs.size(); --i >= 0;)
        {
            System.out.println("i: "+i);
            for (int j = 0; j < i ; j++)
            {
                System.out.println("j: "+j);
                if (jobs.get(j).deltaTime > jobs.get(j + 1).deltaTime)
                {
                    System.out.println("change" + jobs.get(j) + " <<<<<with>>>>> " + jobs.get(j + 1));
                    temp = jobs.get(j);
                    jobs.set(j, jobs.get(j + 1));
                    jobs.set(j + 1, temp);

                } else
                {
                    System.out.println("no change");
                }
            }
        }

    }

    /**
     * Auslesen der aktuellen Systemzeit.
     * Rückgabe von aktueller Systemzeit  als int HHmmss Bsp: 141202
     * @return 
     */
    public Integer timeAct()
    {
        String Time;
        DateFormat formatter = new SimpleDateFormat("HHmmss");
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+2:00"));
        Time= (formatter.format(new Date()));//Abspeichern von der Zeit in der Variabel Time
        return Integer.parseInt(Time);// Rückgabewert und umwandeln von String nach int.

    }
    /**
     * Erneuert die Actuelle Zeit in der Liste jobs.
     * Danach kann die Liste mit deltaTimeSort() Sortiert werden.
     */
    public void ActualiseTime()
    {
    for(int i=0;i<=jobs.size();i++)//Durchlaufen aller Listen Plätze
    {
    jobs.set(i, this).actTime=timeAct();//Schreiben von aktueller Zeit in Liste
        System.out.println(""+i);
    }
    }
    
    @Override
    public String toString()
    {
        return "Job{" + "startTime=" + actTime + ", endTime=" + endTime + ", deltaTime=" + deltaTime + ", product=" + product + '}';
    }

    public int getStartTime()
    {
        return actTime;
    }

    public void setStartTime(int startTime)
    {
        this.actTime = startTime;
    }

    public int getEndTime()
    {
        return endTime;
    }

    public void setEndTime(int endTime)
    {
        this.endTime = endTime;
    }

    public int getDeltaTime()
    {
        return deltaTime;
    }

    public void setDeltaTime(int deltaTime)
    {
        this.deltaTime = deltaTime;
    }

    public int getProduct()
    {
        return product;
    }

    public void setProduct(int product)
    {
        this.product = product;
    }
    
    
    /**
     * Main
     * @param args 
     */
    public static void main(String[] args)
    {
        
    }

}
