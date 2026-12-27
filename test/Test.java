import java.util.List;
import lt.dirbtuvems.cutplan.CutPlan;

public class Test {
  static int n;

  static void check(boolean ok, String what) {
    n++;
    if (!ok) throw new AssertionError(what);
  }

  static void valid(CutPlan c, float W, float H, float kerf) {
    for (int s = 0; s < c.sheetCount(); s++) {
      List<CutPlan.Piece> l = c.pieces(s);
      check(!l.isEmpty(), "empty sheet");
      for (int i = 0; i < l.size(); i++) {
        CutPlan.Piece a = l.get(i);
        check(a.x >= 0 && a.y >= 0 && a.x + a.width <= W + .01f && a.y + a.height <= H + .01f, "outside");
        for (int j = i + 1; j < l.size(); j++) {
          CutPlan.Piece b = l.get(j);
          boolean apart = a.x + a.width + kerf <= b.x + .01f || b.x + b.width + kerf <= a.x + .01f
              || a.y + a.height + kerf <= b.y + .01f || b.y + b.height + kerf <= a.y + .01f;
          check(apart, a.name + " overlaps " + b.name);
        }
      }
      check(c.waste(s) >= -1e-4 && c.waste(s) < 1, "waste");
    }
  }

  public static void main(String[] args) {
    CutPlan c = new CutPlan(100, 100, 0).add("a", 50, 50, 4).solve();
    check(c.sheetCount() == 1 && Math.abs(c.waste(0)) < 1e-5, "four quarters fill a sheet");
    c = new CutPlan(100, 100, 3).add("a", 50, 50, 4).solve();
    check(c.sheetCount() == 4, "the kerf leaves one quarter per sheet, got " + c.sheetCount());
    c = new CutPlan(100, 50, 0).add("a", 50, 100, 1).solve();
    check(c.pieces().get(0).turned, "turned to fit");
    c = new CutPlan(100, 50, 0).add("a", 50, 100, 1, false).solve();
    check(c.tooLarge().size() == 1 && c.sheetCount() == 0, "grain kept, so it does not fit");
    java.util.Random r = new java.util.Random(7);
    for (int t = 0; t < 400; t++) {
      float kerf = r.nextInt(5);
      c = new CutPlan(2440, 1220, kerf);
      int want = 0;
      for (int i = 0; i < 12; i++) {
        int k = 1 + r.nextInt(4);
        want += k;
        c.add("p" + i, 40 + r.nextInt(1100), 40 + r.nextInt(1100), k, r.nextBoolean());
      }
      c.solve();
      check(c.pieces().size() + c.tooLarge().size() == want, "every part is accounted for");
      check(c.tooLarge().isEmpty(), "all of these fit");
      valid(c, 2440, 1220, kerf);
    }
    boolean thrown = false;
    try { new CutPlan(0, 10, 0); } catch (IllegalArgumentException e) { thrown = true; }
    check(thrown, "bad sheet refused");
    System.out.println("CutPlan: " + n + " checks passed");
  }
}
