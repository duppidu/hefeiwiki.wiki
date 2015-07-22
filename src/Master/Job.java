
package Master;

import java.io.Serializable;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/**
 * Verwaltet alle von der Refbox eintreffenden Jobs in einer Liste.
 * Sortiert alle Jobs nach Prioritäten. Einfache Jobs zuerst!
 * Listet Jobs mit abgelaufener Produktionszeit in eine andere Liste mit nidrigeren Priorität auf.
 * Aktuallisiert die aktuelle Zeit in der Liste mit der Systemzeit.
 * @author Felix
 */
public class Job implements Serializable
{

    private int actTime;// Aktuelle Systemzeit
    private int endTime;//Uhrzeit in der das Produkt spätestens abzugeben ist
    private int deltaTime;//Verfügbare Zeit in der das Produkt abgegeben werden muss
    private int product;//Herzustellende Produktnumer
    private int timeDownP1 = 100;//Time Down Product 1   Ab dieser Zeit wird die Priorität des Produktes zurükgestellt  
    private int timeDownP2 = 100;//Time Down Product 2   Ab dieser Zeit wird die Priorität des Produktes zurükgestellt 
    private int timeDownP3 = 100;//Time Down Product 3   Ab dieser Zeit wird die Priorität des Produktes zurükgestellt 
    private int timeDownP4 = 100;//Time Down Product 4   Ab dieser Zeit wird die Priorität des Produktes zurükgestellt 

    static List<Job> jobs = new ArrayList<>();//Liste mit allen Produkten
    static List<Job> jobsTimeDown = new ArrayList<>();//Liste mit gespeicherten Produkten dessen Zeit abgelaufen ist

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
        System.out.println("-------------------------------deltaTimeSort() Start!-------------------------------");
        Job temp;//Temporaire Variabel zum speichern der zu sortierenden Jobs
        ActualiseTime();//Aktualisieren der Zeit in der Liste
        for (int i = jobs.size(); --i >= 0;)
        {

            for (int j = 0; j < i; j++)
            {

                if (jobs.get(j).deltaTime > jobs.get(j + 1).deltaTime)
                {
                    System.out.println("change" + jobs.get(j) + " <<<<<with>>>>> " + jobs.get(j + 1));
                    temp = jobs.get(j);//Speichern von Jobs in temporairer Variabel
                    jobs.set(j, jobs.get(j + 1));//Wechseln der Positionen im Sort
                    jobs.set(j + 1, temp);//Wechseln der Positionen im Sort

                } else
                {
                    System.out.println("Product Nr:" + j + " >>> " + jobs.get(j).product + " NO CHANGE");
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
        DateFormat formatter = new SimpleDateFormat("HHmmss");//Format der Zeit kann hir festgelegt werden HH:mm:ss 
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+2:00"));//Einstellen der Zeitzone
        Time = (formatter.format(new Date()));//Abspeichern von der Zeit in der Variabel Time
        return Integer.parseInt(Time);// Rückgabewert und umwandeln von String nach int.

    }

    /**
     * Erneuert die Actuelle Zeit in der Liste jobs. Danach kann die Liste mit
     * deltaTimeSort() Sortiert werden.
     * Die Deltazeit ist die noch vorhandene Zeit bis zur Abgabe
     */
    public void ActualiseTime()
    {
        System.out.println("-------------------------------ActualiseTime() Systemzeit mit Produkten abgeglichen-------------------------------");

        for (int i = 0; i <= jobs.size() - 1; i++)//Durchlaufen aller Listen Plätze
        {

            int ta = timeAct();//Aktuelle System Zeit
            int et = jobs.get(i).endTime;//EndTime
            int dt = et - ta;//Delta Time
            int pr = jobs.get(i).product;//Produkt Nummer
            jobs.set(i, new Job(ta, et, pr, dt));//Erneuern der Liste mit aktueller Systemzeit und DeltaZeit

        }
    }

    public void jobTimeDownClearer()
    {
        System.out.println("-------------------------------jobTimeDownClearer() Start-------------------------------");
        int prodNr;//Produktenummer
        

        for (int i = 0; i <= (jobs.size() - 1); i++)
        {
            prodNr = jobs.get(i).product;//Produktenummer
            
            switch (prodNr)
            {

                case 0://Produkt 0
                    if ((jobs.get(i).deltaTime - timeDownP1) <= 0)
                    {
                        jobsTimeDown.add(jobs.get(i));//Hinzufügen des Jobs in schwächer Priorisierter Liste
                        jobs.remove(i);//Löschen des Jobs in Priorisierter Liste 1
                        i--;//Verlängern der Schlaufe um 1, da durch das removen die aktuelle Schlaufe um 1 gekürzt wird.

                    }
                    break;
                case 1://Produkt 1
                    if ((jobs.get(i).deltaTime - timeDownP2) <= 0)
                    {
                        jobsTimeDown.add(jobs.get(i));//Hinzufügen des Jobs in schwächer Priorisierter Liste
                        jobs.remove(i);//Löschen des Jobs in Priorisierter Liste 1
                        i--;//Verlängern der Schlaufe um 1, da durch das removen die aktuelle Schlaufe um 1 gekürzt wird.
                    }
                    break;
                case 2://Produkt 2
                    if ((jobs.get(i).deltaTime - timeDownP3) <= 0)
                    {
                        jobsTimeDown.add(jobs.get(i));//Hinzufügen des Jobs in schwächer Priorisierter Liste
                        jobs.remove(i);//Löschen des Jobs in Priorisierter Liste 1
                        i--;//Verlängern der Schlaufe um 1, da durch das removen die aktuelle Schlaufe um 1 gekürzt wird.

                    }
                    break;
                case 3://Produkt 3
                    if ((jobs.get(i).deltaTime - timeDownP4) <= 0)
                    {
                        jobsTimeDown.add(jobs.get(i));//Hinzufügen des Jobs in schwächer Priorisierter Liste
                        jobs.remove(i);//Löschen des Jobs in Priorisierter Liste 1
                        i--;//Verlängern der Schlaufe um 1, da durch das removen die aktuelle Schlaufe um 1 gekürzt wird.

                    }
                    break;
                default:
                    break;

            }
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

        j.saveJob(new Job(12, 2, 0, 401));//1
        j.saveJob(new Job(13, 232, 1, 24));//2         2letze Zahl = ProduktNummer
        j.saveJob(new Job(15, 32, 2, 84));//3           letzte zahl =DeltaTime 
        j.saveJob(new Job(51, 199999, 3, 94));//4          zweite Zahl =EndProdukt abgabe
        j.saveJob(new Job(81, 24, 3, 4));//5           erste Zahl = aktuelle System Zeit
        j.saveJob(new Job(81, 24, 3, 4));//6

        //j.ActualiseTime;
        j.deltaTimeSort();//Sortieren nach Zeit
        j.jobTimeDownClearer();//sortieren der Jobs dessen Zeit abgelaufen ist

        System.out.println("Jobs: " + jobs.size());
        System.out.println(jobs.toString());
        System.out.println("JobsTimeDown: " + jobsTimeDown.size());
        System.out.println(jobsTimeDown.toString());

    }

}
