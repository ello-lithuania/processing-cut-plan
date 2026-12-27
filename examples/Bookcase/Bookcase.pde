// A small bookcase cut from 18 mm plywood sheets.
// Click to step through the sheets, press s to save the drawing.
import lt.dirbtuvems.cutplan.*;

CutPlan plan;
int sheet = 0;

void setup() {
  size(960, 560);
  // sheet 2440 x 1220 mm, saw blade 3 mm
  plan = new CutPlan(2440, 1220, 3);
  plan.add("Side", 1800, 300, 2);
  plan.add("Shelf", 764, 290, 5);
  plan.add("Top", 800, 300, 1);
  plan.add("Plinth", 764, 80, 2);
  plan.add("Drawer front", 380, 180, 2);
  plan.solve();
}

void draw() {
  background(255);
  fill(30);
  textSize(18);
  text("Sheet " + (sheet + 1) + " of " + plan.sheetCount()
    + ", offcuts " + round(plan.waste(sheet) * 100) + " %", 30, 40);
  plan.draw(g, sheet, 30, 65, width - 60);
}

void mousePressed() {
  sheet = (sheet + 1) % plan.sheetCount();
}

void keyPressed() {
  if (key == 's') save("sheet-" + (sheet + 1) + ".png");
}
