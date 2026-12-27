package lt.dirbtuvems.cutplan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import processing.core.PConstants;
import processing.core.PGraphics;

/**
 * Lays rectangular parts out on sheets of plywood, MDF or any other flat
 * material and draws the result. Every layout can be made with straight
 * edge-to-edge cuts, so it suits a table saw or a panel saw, and the width of
 * the blade is left between the parts. Use one unit for everything, for
 * example millimetres.
 */
public class CutPlan {

  private final float sheetWidth;
  private final float sheetHeight;
  private final float kerf;
  private final ArrayList<Part> parts = new ArrayList<>();
  private ArrayList<Piece> pieces = new ArrayList<>();
  private ArrayList<Piece> missing = new ArrayList<>();
  private int sheets;

  private static final class Part {
    final String name;
    final float w, h;
    final int color;
    final boolean canTurn;

    Part(String name, float w, float h, int color, boolean canTurn) {
      this.name = name;
      this.w = w;
      this.h = h;
      this.color = color;
      this.canTurn = canTurn;
    }
  }

  private static final class Space {
    final int sheet;
    final float x, y, w, h;

    Space(int sheet, float x, float y, float w, float h) {
      this.sheet = sheet;
      this.x = x;
      this.y = y;
      this.w = w;
      this.h = h;
    }
  }

  private static final class Layout {
    final ArrayList<Piece> pieces = new ArrayList<>();
    final ArrayList<Piece> missing = new ArrayList<>();
    int sheets;
    float largestOffcut;
  }

  /**
   * @param sheetWidth width of one sheet
   * @param sheetHeight height of one sheet
   * @param kerf width of the saw cut, 0 for a knife or a laser
   */
  public CutPlan(float sheetWidth, float sheetHeight, float kerf) {
    if (!(sheetWidth > 0) || !(sheetHeight > 0)) {
      throw new IllegalArgumentException("The sheet needs a width and a height above zero.");
    }
    if (!(kerf >= 0)) {
      throw new IllegalArgumentException("The kerf cannot be negative.");
    }
    this.sheetWidth = sheetWidth;
    this.sheetHeight = sheetHeight;
    this.kerf = kerf;
  }

  /** Adds parts that may be turned by 90 degrees. */
  public CutPlan add(String name, float width, float height, int count) {
    return add(name, width, height, count, true);
  }

  /**
   * Adds parts to cut.
   *
   * @param name label drawn on the part
   * @param width width of the part
   * @param height height of the part
   * @param count how many of them you need
   * @param canTurn false keeps the part upright, for example to follow the grain
   */
  public CutPlan add(String name, float width, float height, int count, boolean canTurn) {
    if (!(width > 0) || !(height > 0) || count < 1) {
      throw new IllegalArgumentException("A part needs a width, a height and a count above zero.");
    }
    int color = COLORS[colorIndex(name)];
    for (int i = 0; i < count; i++) {
      parts.add(new Part(name, width, height, color, canTurn));
    }
    return this;
  }

  private final ArrayList<String> names = new ArrayList<>();

  private int colorIndex(String name) {
    if (!names.contains(name)) {
      names.add(name);
    }
    return names.indexOf(name) % COLORS.length;
  }

  private static final int[] COLORS = {
    0xFFF2C078, 0xFF9CC5A1, 0xFF8FB8DE, 0xFFE8A09A, 0xFFC3B1E1, 0xFFD9D375, 0xFF9AD1D4, 0xFFE3B7A0
  };

  /**
   * Works out the layout. Several orders are tried and the one with the fewest
   * sheets wins, then the one that leaves the largest single offcut. It is a
   * good plan, not a proof that no better one exists.
   */
  public CutPlan solve() {
    ArrayList<Comparator<Part>> orders = new ArrayList<>();
    orders.add(Comparator.comparingDouble(p -> -p.w * p.h));
    orders.add(Comparator.comparingDouble(p -> -Math.max(p.w, p.h)));
    orders.add(Comparator.comparingDouble(p -> -Math.min(p.w, p.h)));
    orders.add(Comparator.comparingDouble(p -> -p.h));
    orders.add(Comparator.comparingDouble(p -> -p.w));
    Layout best = null;
    for (Comparator<Part> order : orders) {
      for (int split = 0; split < 3; split++) {
        Layout l = tryLayout(order, split);
        if (best == null
            || l.missing.size() < best.missing.size()
            || (l.missing.size() == best.missing.size()
                && (l.sheets < best.sheets
                    || (l.sheets == best.sheets && l.largestOffcut > best.largestOffcut)))) {
          best = l;
        }
      }
    }
    pieces = best.pieces;
    missing = best.missing;
    sheets = best.sheets;
    return this;
  }

  private Layout tryLayout(Comparator<Part> order, int split) {
    Layout out = new Layout();
    ArrayList<Part> todo = new ArrayList<>(parts);
    todo.sort(order);
    ArrayList<Space> spaces = new ArrayList<>();
    for (Part p : todo) {
      if (!fits(p.w, p.h, sheetWidth, sheetHeight)
          && !(p.canTurn && fits(p.h, p.w, sheetWidth, sheetHeight))) {
        out.missing.add(new Piece(p.name, -1, 0, 0, p.w, p.h, false, p.color));
        continue;
      }
      if (!place(p, spaces, split, out)) {
        spaces.add(new Space(out.sheets++, 0, 0, sheetWidth, sheetHeight));
        place(p, spaces, split, out);
      }
    }
    for (Space s : spaces) {
      out.largestOffcut = Math.max(out.largestOffcut, s.w * s.h);
    }
    return out;
  }

  private static boolean fits(float w, float h, float inW, float inH) {
    return w <= inW + 0.001f && h <= inH + 0.001f;
  }

  private boolean place(Part p, ArrayList<Space> spaces, int split, Layout out) {
    Space best = null;
    boolean turned = false;
    float bestScore = Float.MAX_VALUE;
    for (Space s : spaces) {
      for (int t = 0; t < (p.canTurn ? 2 : 1); t++) {
        float w = t == 0 ? p.w : p.h;
        float h = t == 0 ? p.h : p.w;
        if (!fits(w, h, s.w, s.h)) {
          continue;
        }
        // earlier sheets first, then the tightest gap
        float score = s.sheet * (sheetWidth + sheetHeight) + Math.min(s.w - w, s.h - h);
        if (score < bestScore) {
          bestScore = score;
          best = s;
          turned = t == 1;
        }
      }
    }
    if (best == null) {
      return false;
    }
    float w = turned ? p.h : p.w;
    float h = turned ? p.w : p.h;
    out.pieces.add(new Piece(p.name, best.sheet, best.x, best.y, w, h, turned, p.color));
    spaces.remove(best);
    float right = best.w - w - kerf;
    float below = best.h - h - kerf;
    boolean across = split == 0 ? right < below : split == 1;
    if (across) { // first cut runs across the full width
      addSpace(spaces, best.sheet, best.x + w + kerf, best.y, right, h);
      addSpace(spaces, best.sheet, best.x, best.y + h + kerf, best.w, below);
    } else { // first cut runs down the full height
      addSpace(spaces, best.sheet, best.x + w + kerf, best.y, right, best.h);
      addSpace(spaces, best.sheet, best.x, best.y + h + kerf, w, below);
    }
    return true;
  }

  private static void addSpace(List<Space> spaces, int sheet, float x, float y, float w, float h) {
    if (w > 0.001f && h > 0.001f) {
      spaces.add(new Space(sheet, x, y, w, h));
    }
  }

  /** Number of sheets the plan needs. */
  public int sheetCount() {
    return sheets;
  }

  /** All placed parts. */
  public List<Piece> pieces() {
    return Collections.unmodifiableList(pieces);
  }

  /** Placed parts of one sheet, counted from 0. */
  public List<Piece> pieces(int sheet) {
    ArrayList<Piece> out = new ArrayList<>();
    for (Piece p : pieces) {
      if (p.sheet == sheet) {
        out.add(p);
      }
    }
    return out;
  }

  /** Parts that are larger than a sheet and could not be placed. */
  public List<Piece> tooLarge() {
    return Collections.unmodifiableList(missing);
  }

  /** Share of one sheet that is not covered by parts, from 0 to 1. Saw cuts count as waste. */
  public float waste(int sheet) {
    float used = 0;
    for (Piece p : pieces(sheet)) {
      used += p.width * p.height;
    }
    return 1 - used / (sheetWidth * sheetHeight);
  }

  /** Height a drawing will have when it is drawn with this width. */
  public float drawnHeight(float width) {
    return width * sheetHeight / sheetWidth;
  }

  /**
   * Draws one sheet with its parts. In a sketch pass {@code g} as the first
   * argument, or any PGraphics you made yourself.
   *
   * @param g where to draw
   * @param sheet number of the sheet, counted from 0
   * @param x left edge of the drawing
   * @param y top edge of the drawing
   * @param width width of the drawing, the height follows from the sheet
   */
  public void draw(PGraphics g, int sheet, float x, float y, float width) {
    float k = width / sheetWidth;
    g.pushStyle();
    g.rectMode(PConstants.CORNER);
    g.textAlign(PConstants.CENTER, PConstants.CENTER);
    g.stroke(60);
    g.strokeWeight(1);
    g.fill(238);
    g.rect(x, y, width, sheetHeight * k);
    for (Piece p : pieces(sheet)) {
      float w = p.width * k;
      float h = p.height * k;
      g.fill(p.color);
      g.rect(x + p.x * k, y + p.y * k, w, h);
      label(g, p, x + (p.x + p.width / 2) * k, y + (p.y + p.height / 2) * k, w, h);
    }
    g.popStyle();
  }

  private static void label(PGraphics g, Piece p, float cx, float cy, float w, float h) {
    String size = number(p.width) + " x " + number(p.height);
    boolean upright = h > w;
    float room = (upright ? h : w) - 6;
    float tall = (upright ? w : h) - 4;
    g.textSize(12);
    float widest = Math.max(g.textWidth(p.name), g.textWidth(size));
    float text = Math.min(14, Math.min(12 * room / Math.max(widest, 1), tall / 2.6f));
    if (text < 6) {
      return; // too small to read
    }
    g.textSize(text);
    g.fill(30);
    g.pushMatrix();
    g.translate(cx, cy);
    if (upright) {
      g.rotate(-PConstants.HALF_PI);
    }
    g.text(p.name, 0, -text * 0.62f);
    g.text(size, 0, text * 0.62f);
    g.popMatrix();
  }

  private static String number(float v) {
    return v == Math.rint(v) ? Integer.toString(Math.round(v)) : Float.toString(Math.round(v * 10) / 10f);
  }

  /** One part with its place on a sheet. */
  public static final class Piece {
    /** Label given in {@code add}. */
    public final String name;
    /** Sheet number counted from 0, or -1 when the part did not fit. */
    public final int sheet;
    /** Place of the top left corner on the sheet. */
    public final float x, y;
    /** Size as it lies on the sheet. */
    public final float width, height;
    /** True when the part was turned by 90 degrees. */
    public final boolean turned;
    /** Fill colour used in the drawing. */
    public final int color;

    Piece(String name, int sheet, float x, float y, float w, float h, boolean turned, int color) {
      this.name = name;
      this.sheet = sheet;
      this.x = x;
      this.y = y;
      this.width = w;
      this.height = h;
      this.turned = turned;
      this.color = color;
    }
  }
}
