package _snippets.mqtt.serializedDemo;

import java.io.Serializable;

/**
 *
 * @author Alain Rohr
 */
public class Coord implements Serializable
{
  private final double x;
  private final double y;
  private final double phi;

  public Coord(double x, double y, double phi)
  {
    this.x = x;
    this.y = y;
    this.phi = phi;
  }

  @Override
  public String toString()
  {
    return "Data{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
  }
}
