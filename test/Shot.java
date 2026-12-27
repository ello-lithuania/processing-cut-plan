// Runs one example off screen and saves its first frame.
public class Shot extends Sketch {
  static String out;
  public void draw() {
    super.draw();
    save(out);
    exit();
  }
  public static void main(String[] a) {
    out = a[0];
    processing.core.PApplet.main("Shot");
  }
}
