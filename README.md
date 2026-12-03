# Thaumic Horizons (Thaumaturge port)

Thaumic Horizons 1.9.0 (Thaumcraft 4 addon, Forge 1.7.10) ported to NeoForge 1.21.1 on top of Thaumaturge, with a few
additions of our own. Mod id `thaumichorizons`, version 0.13.1, Minecraft 1.21.1, NeoForge.
**Beta**: the original is ported and passes the automated pack test, but most of it has not yet been played.
What maps to what, and every deliberate deviation: `docs/PORT_STATUS.md`.

## Requirements

- Required: NeoForge 21.1.265+, Minecraft 1.21.1, Thaumaturge 1.1.1 (1.1.x), Curios 9.5.1+ (replaces the original's
  Baubles), [Castle Lib](https://github.com/k1ngofpentacles/castle-lib) 0.7.4+ (draws the research tab background).
- Optional: Forbidden Magic (Thaumaturge) 2.0.3+, whose corpus aspect carries the original's Flesh.
- Optional: Gadomancy 0.12.0+: its Infusion Claw, set over a vat's matrix, starts the vat's creature infusion.

## From the original

- **Flesh alchemy:** the Vat (creature and self-infusion), species mobs and eggs, Meat Nugget and Unidentifiable Meat,
  Suicide Injection, Alchemite, Blood Infuser, Seroconverter.
- **Souls:** Soulforge, Soul Sieve, Soul Jar, Soul Beacon, lost souls, corpse effigy.
- **Tools and foci:** Crystal Wand, disposable casting, lenses (echo, kirlian, scholar, illumine, evanescent), Blast
  Phial, Injector, Light Orb, mirrored amulet (a Curios necklace), void putty, knowledge fragment.
- **Vis machines:** Vis/Essentia dynamo, Node Monitor, Inspiratron, Ethereal Shard.
- **Planar rifts and pocket planes:** Planar Conduit, Transduction Amplifier, Planar Vortex, Vortex Attenuator,
  Recombinator, Wisp Essence, the pocket plane dimension with its Boundary, Dust and Brain, keystones, receptacle and
  the 15 planar gateways.
- **Clouds and void-craft:** ten cloud kinds (mundane, plasma, thunder, acid, alloy, tumorous, vis, glyph, spore,
  animus) and their effects.
- **Small pieces:** Volt Slime and Med Slime, Voidling, animated golem, golem powder, Greatwood and Thaumium boats,
  chocolate and golden/tenebrous eggs, the Alternate Golem Bell config option.
- Not carried over exactly: the pocket plane generator, the Six Infused Stones and the primordial pearl plane creation
  were rebuilt or guessed because the original source for them was not found (see `docs/PORT_STATUS.md`).

## New in this port

- **Plane presence gate:** entering the pocket plane tests presence by aspect terms (data in `plane_gates` and
  `plane_terms`), with a Pocket Plane notes research page; plane size and availability are configurable.
- **Alternate Golem Bell:** research and recipe for the original's config option.
- **Weather as ventus:** weather uses the ventus aspect, with an aer fallback.
- **Gadomancy claw target:** the Infusion Claw can start a vat infusion.
- **Hungry rift:** a rift can be claimed or broken by an event.
- **Meat Nugget furnace bonus.**
- **Thaumium rune glyph** on the boats and the creed lines of the research text.
- Balanced Shard and Balanced Crystal Cluster as Thaumaturge-era substitutes for the original shard transmutation.

## Moved to Interstice

Since 0.13.0 these additions live in the separate content mod Interstice (install it to keep them). Interstice is not
public yet; it ships in a later release. Without it, Horizons runs on its own.

- The Second Tenancy (soul record, ranks), Signing, Conditioning, the Hints that read Tenancy, and the creed.
- The plane command (now `/interstice plane`).

The Volt and Med Slime behaviour, the Silverwood Heart taint cancel and the lightning rings stay here.

## Looks still owed

The mechanics work; these visual pieces are still being made:

- Animation Powder's walking blocks, rebuilt on Thaumaturge's golem body and movement with the block's own texture.
- Quieter soul particles on the Soul Workshop and Soul Sieve.
- Beam casts (Liquefaction, Disintegration): a visible build-up while held and a moment when the block gives; the
  Containment pull's catch.

## Download

The current pre-release is [0.13.1](https://github.com/k1ngofpentacles/thaumic-horizons/releases/tag/v0.13.1).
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
