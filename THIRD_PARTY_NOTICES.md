# Third-Party Notices

## Applied Construction Sticks
- Source: https://github.com/benbenlaw/Applied-Construction-Sticks
- Author: `benbenlaw`
- License: MIT
- Absorbed and adapted into `dev.leadandleylines.patches.appliedsticks` (and `tooltip.appliedsticks.*` language entries), keeping the AE2 wireless-link check before `Player.pick`, fixing the `lastSentPositions` disconnect leak, and scoping Shift tooltips strictly to `#constructionstick:construction_sticks`.

## Fluidium
- Source: https://github.com/MCTeamPotato/Fluidium
- Author: `MCTeamPotato` / `Kall`
- License: MIT
- Absorbed and adapted into `dev.leadandleylines.patches.fluid` and `FluidThrottleServerLevelMixin` using stock defaults (`HORIZONTAL_CHUNK_RADIUS = 2`, `VERTICAL_BLOCK_RANGE = 16`, `DELAY_CHANCE = 0.50F`) with event-based player anchor tracking and no `Duplicationless` dependency.

## CraftoriaCore
- Source: https://github.com/WhitePhant0m/craftoria-core
- Author: `WhitePhant0m` (Copyright (c) 2025 WhitePhant0m)
- License: MIT
- Adapted from `0.14.0` into `Ae2NotLoadedMixin`, `Ae2BlockEntityLookupMixin`, `ExtendedAeMatrixShapeUpdateMixin`, and `SourceCapTile`.

```text
MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
