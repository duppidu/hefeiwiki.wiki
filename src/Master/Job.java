/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Master;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Felix
 */
public class Job implements Serializable
{
 
 private int startTime;
 private int endTime;
 private int deltaTime;
 private int product;
 
    static List<Job> jobs = new ArrayList<>();//Liste mit allen Produkten
    
     public Job(int startTime, int endTime, int product, int deltaTime)
    {
        this.startTime = startTime;
        this.endTime = endTime;
        this.product = product;
        this.deltaTime=deltaTime;
    }

    Job()
    {
        
    }
    
    public void saveJob(Job job)
    {
    jobs.add(job);    
    }
    
    public void deltaTimeSort()
    {
    Job temp;
    for(int i=0; i<=jobs.size(); i++)
    {
        if(jobs.get(i).deltaTime<=jobs.get(i+1).deltaTime)
        {
            temp=jobs.get(i);
            
        }
    
    }
    
    
    
        
    }

  
    public int getStartTime()
    {
        return startTime;
    }

    public void setStartTime(int startTime)
    {
        this.startTime = startTime;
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
    
    
}
