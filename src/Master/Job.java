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
     *
     * @param job
     */
    public void saveJob(Job job)
    {
        jobs.add(job);
    }

    /**
     * Sortiert die Liste jobs nach der Delta Zeit. Die Delta Zeit, ist die
     * Differenz von der aktuellen Zeit zu der abzugebender Zeit.
     *
     */
    public void deltaTimeSort()
    {

        Job temp;
        ActualiseTime();//Aktualisieren der Zeit in der Liste
        for (int i = jobs.size(); --i >= 0;)
        {
            System.out.println("i: " + i);
            for (int j = 0; j < i; j++)
            {
                System.out.println("j: " + j);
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
     * Auslesen der aktuellen Systemzeit. Rückgabe von aktueller Systemzeit als
     * int HHmmss Bsp: 141202
     *
     * @return
     */
    static public Integer timeAct()
    {
        String Time;
        DateFormat formatter = new SimpleDateFormat("HHmmss");
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+2:00"));
        Time = (formatter.format(new Date()));//Abspeichern von der Zeit in der Variabel Time
        return Integer.parseInt(Time);// Rückgabewert und umwandeln von String nach int.

    }

    /**
     * Erneuert die Actuelle Zeit in der Liste jobs. Danach kann die Liste mit
     * deltaTimeSort() Sortiert werden.
     */
    public void ActualiseTime()
    {
        System.out.println("Job Size: "+jobs.size());        
        
        
        for (int i = 0; i <= jobs.size() -1; i++)//Durchlaufen aller Listen Plätze
        {
            
            int ta=timeAct();
            int et=jobs.get(i).endTime;
            int dt=et-ta;
            int pr=jobs.get(i).product;
           
            
            System.out.println("timeAct in Sort: " + ta);
            System.out.println("deltaTime in Sort: "+ dt);
            jobs.set(i, new Job(ta, dt, pr, dt));
            System.out.println("Aktuelle Schlauffe: "+i);
           
           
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
     *
     * @param args
     */
    public static void main(String[] args)
    {
        Job j = new Job();
        j.saveJob(new Job(12, 2, 73, 41));
        j.saveJob(new Job(13,232,83,24));//2 letze Zahl = Abgabezeit
        j.saveJob(new Job(15,32,3,84));//3
        j.saveJob(new Job(51,22,30,94));//4
        j.saveJob(new Job(81,24,23,4));//5
        j.saveJob(new Job(81,24,23,4));//6
        
        System.out.println("ActTime vor Sort: " + j.jobs.get(0).actTime);//1
        System.out.println("Prodact: "+j.jobs.get(0).product);
        System.out.println("End Time: "+j.jobs.get(0).endTime);
        System.out.println(timeAct());
        j.ActualiseTime();

        System.out.println("ActTime nach Sort: " + j.jobs.get(0).actTime);//1
        System.out.println("DeltaTime: "+j.jobs.get(0).deltaTime);
       // System.out.println("Prodact: "+j.jobs.get(0).product);
       // System.out.println("End Time: "+j.jobs.get(0).endTime);
        System.out.println("ActTime nach Sort: " + j.jobs.get(1).actTime);//2
        System.out.println(jobs.size());
    }

}
