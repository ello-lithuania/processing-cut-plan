# CutPlan

Lays rectangular parts out on sheets of plywood or any flat material and draws the cutting plan. A library for [Processing](https://processing.org/) 4.

![Bookcase example](docs/Bookcase.png)

Every layout can be made with straight edge-to-edge cuts and leaves room for the width of the saw blade. Parts can be turned, or kept upright to follow the grain. Works offline, with no other libraries.

## Install

Download [CutPlan.zip](https://github.com/ello-lithuania/processing-cut-plan/releases/latest/download/CutPlan.zip) and unpack it into the `libraries` folder of your sketchbook, then restart Processing. The examples are under File > Examples > Contributed Libraries.

## Use

```java
import lt.dirbtuvems.cutplan.*;

CutPlan plan = new CutPlan(2440, 1220, 3);  // sheet width, height, saw cut
plan.add("Side", 1800, 300, 2);             // name, width, height, how many
plan.add("Door", 390, 700, 2, false);       // false keeps the grain upright
plan.solve();
plan.draw(g, 0, 20, 20, 600);               // sheet number, x, y, drawn width
```

`g` is the drawing surface of the sketch. A `PGraphics` you made with `createGraphics()` works too.

| Method | What it does |
| --- | --- |
| `add(name, width, height, count, canTurn)` | parts to cut |
| `solve()` | works out the layout |
| `sheetCount()` | sheets needed |
| `pieces(sheet)` | every part with its place on the sheet |
| `tooLarge()` | parts that do not fit on a sheet |
| `waste(sheet)` | share of the sheet that is left over, 0 to 1 |
| `draw(g, sheet, x, y, width)` | draws one sheet |

The full reference is in the `reference` folder of the download.

The layout tries several orders and keeps the one with the fewest sheets. It is a good plan, not a proof that no better one exists, so check the sizes before you cut.

## Examples

- **Bookcase**: a bookcase over several sheets, click to step through them
- **TurnTheGrain**: the same doors with and without turning

## Tested

Every change is compiled with Java 17 against Processing core 4.3.1 on Linux, checked by the tests in `test`, and both examples are run. The library is plain Java and has no other dependencies.

Keywords: plywood, cut list, sheet layout, nesting, woodworking, fabrication. Last update: December 2026.

## Licence

MIT. Made by [Dirbtuvems.lt](https://dirbtuvems.lt/), a Lithuanian online shop for workshop tools.
