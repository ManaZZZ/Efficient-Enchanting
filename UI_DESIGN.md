# Interface

The HUD uses the Jade-style design of Villager Trading Predictor; its `UI_DESIGN.md` explains the background. `EeUi` holds the shared colors and measurements, in Minecraft GUI coordinates.

| Measure | GUI pixels |
| --- | --- |
| Panel width | Up to 212, less where there is no room |
| Inner padding | 8 |
| Header | Icon at 7/5, title at 29/9, column icon 24 from the right |
| Row | 16 |
| Between panels, and to the screen edge | 6 |

- **Panels:** **Target** above **Anvil steps**, with the same frame, width and positions in the world and beside a container. Background #131313 with #383838 and #242424 edges; 70% opaque in the world, 88% beside a container.
- **Text:** white for names and values, gray for labels and for what is not due yet, amber for problems. All of it has a shadow.
- **Accent green:** the target and the current step, nothing else.
- **Books:** each has its own color and label, the same in the slot and in the steps. The colors leave out green, amber and red. Books made on the way are purple.
- **Steps:** one row each, read as a sum: `T + B1 = T`. A green bar marks the current one; finished ones fade to 40%. The experience bottle in the header labels the column of level costs.
- **Little room:** below 171 pixels, labels move onto the icons, like an item count. Beside containers with less than 112 pixels free, the panels shrink. Where not every step fits, the title says which ones are shown and the list follows the current step.
- **Hover**, beside a container: shortened text in full, and an explanation on the anvil and the experience bottles.
- **Visibility:** F1 and open screens hide the world HUD at once; it returns with a 150 ms fade. Containers show the same panels beside their slots instead.
