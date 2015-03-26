/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package _snippets.robot;

import rec.robotino.api2.Odometry;

class MyOdometry extends Odometry
{
  public MyOdometry(int x, int y, int phi)
  {
    set(x,y,phi,false);
  }

  @Override
  public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
  {
    System.out.println("x:"+x+"/y:"+y+"/phi:"+phi+"/vx:"+vx+"/vy:"+vy+"/om:"+omega+"/seq:"+sequence);
  }
}
