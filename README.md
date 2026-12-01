# Thaumic Horizons (Thaumaturge port)

Thaumic Horizons 1.9.0 (Thaumcraft 4 addon, Forge 1.7.10) ported to NeoForge 1.21.1 on top of Thaumaturge.
Mod id `thaumichorizons`, version 0.12.4 (**beta**: the whole original is ported and passes the automated pack test,
but most of it has not yet been played). What maps to what: `docs/PORT_STATUS.md`.

- Flesh alchemy and the Vat (creature and self-infusion, species mobs), souls, alchemy tools, foci and lenses, vis
  machines, planar rifts, pocket planes, gateways, clouds and void-craft, and the small pieces (Volt and Med Slimes,
  Meat Nugget, Alternate Golem Bell).
- Requires NeoForge 21.1.265+, Thaumaturge 1.1.1+ (1.1.x), Curios 9.5.1+ (Curios replaces the original's Baubles) and
  [Castle Lib](https://github.com/k1ngofpentacles/castle-lib) 0.2.0+ (draws the research tab background).
- Optional: Forbidden Magic (Thaumaturge) 2.0.3+, whose corpus aspect carries the original's Flesh.
- Optional: Gadomancy 0.12.0+: its Infusion Claw, set over a vat's matrix, starts the vat's creature infusion (as the
  original's Gadomancy integration).
- Deliberate deviations from the original are listed in `docs/PORT_STATUS.md` (for example, the lens wheel opens on B,
  since V is the bracelet cast key in Thaumic Bases).

## Download

Take the newest build from this repository's [Releases](../../releases) page. Builds marked **pre-release** have
passed the automated tests but not yet the in-game test sweep. The `main` branch is development and may be ahead of
any release.

## Tests

The GameTest suite that checks this mod in a full pack, and its runner, live in
[moving-castle-kit](https://github.com/k1ngofpentacles/moving-castle-kit). The manual checks are the FTB Quests
chapter **QA: Thaumic Horizons** (`qa_horizons`) from the same kit.

## Credits

Original mod by Kentington, maintained for GregTech: New Horizons by its contributors. This port is by k1ngofpentacles.
Not affiliated with or endorsed by the original authors or the Thaumaturge team. See `CREDITS.md`.

## Licence

LGPL-3.0-or-later, as the original (`LICENSE` is the LGPL 3.0, `COPYING` the GPL 3.0 it builds on). The art from the
original is LGPL and is reused here.
