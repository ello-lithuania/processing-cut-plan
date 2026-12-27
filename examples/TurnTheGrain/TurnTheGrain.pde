// The same doors with the grain kept upright and with turning allowed.
import lt.dirbtuvems.cutplan.*;

void setup() {
  size(900, 520);
  background(255);
  drawPlan(false, 30, "Grain kept upright");
  drawPlan(true, 465, "Turning allowed");
}

void drawPlan(boolean canTurn, float x, String title) {
  CutPlan plan = new CutPlan(1250, 1250, 3);
  plan.add("Door", 390, 700, 3, canTurn);
  plan.add("Panel", 300, 520, 2, canTurn);
  plan.add("Rail", 90, 600, 3, canTurn);
  plan.solve();
  fill(30);
  textSize(18);
  text(title + ": " + plan.sheetCount() + (plan.sheetCount() == 1 ? " sheet" : " sheets"), x, 40);
  plan.draw(g, 0, x, 60, 405);
}
