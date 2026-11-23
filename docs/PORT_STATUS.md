# Thaumic Horizons port status

Scope: `../../../docs/design/horizons-port-scope.md`. Phasing by the user (2026-11-23): Concilium's needs first.
Designs: `docs/design/h1-design.md`, `h2-design.md`, `h3-h4-decisions.md`, `h5-h7-decisions.md` (workspace).
Build notes per cycle: `docs/agents/retro/h1-*-notes.md`, `h2-*-notes.md` (workspace).

| Phase | Content | State |
|---|---|---|
| Skeleton | Build setup, registries, research tab, lang, docs | Done (0.1.0) |
| H1 | Vat (formation, curative, incarnation), creature infusion ritual and ten traits, Blood Alchemy (syringes, injections, Seroconverter), shard transmutation, critter/soul jar, Containment focus, crop/meat/flesh alchemy, incubated egg, nutrients, look pass | **Done, 0.2.0**, not tested in game |
| H2 | Soul Sieve, Inspiratron, Soulforge, Knowledge Fragment, soul jars, Corpse Effigy (vat mode 3), self-infusion standby (mode 4), Soul Beacon, Mirrored Amulet (Curios necklace), Lost Soul, Animation Powder golem, Animation focus, `ThaumicHorizonsApi` (ban list, creature infusion recipes) | **Done, 0.2.0**, not tested in game |
| (Concilium) | Assistant core and Golem Bydlo, before the rest of Horizons | Design started |
| H3 | Species infusions and mobs (22 species recipes, 16 mob species) | **Done, 0.4.0**, pack test PASS, not tested in game (QA chapter `Horizons H3`; look fixes queued in `docs/design/h3-h4-decisions.md`) |
| H4 | Self-infusion (vat ritual, standby, rebirth rule, keys M/C/X bound by default, Morphic Fingers) | **Done, 0.4.0**, pack test PASS, not tested in game (QA chapter `Horizons H4`) |
| H5 | Injector, Blast Phials, Alchemite, the three foci (H5-1), five arcane lenses, Lens Case, Evanescent block, Greatwood and Thaumium boats (H5-2) | **Done, 0.4.0**, pack test PASS, harness shots read, not tested in game (QA chapter `Horizons H5`; notes `docs/agents/retro/h5-2-notes.md`) |
| H6 | Balanced Shard (replaces the stand-ins) and the vis machines (Vis/Essentia Dynamo, Node Monitor, Ethereal Shard), five Horizons potions | **Part 1 done, 0.3.0**, pack test PASS, not tested in game (notes: docs/agents/retro/h6-1-notes.md) |
| H7 | Planar (+ amplifier, recombinator, wisp propagation, crystal wand) | Decisions recorded; not started |

## Testing

In-game checks are QA quest chapters (FTB Quests): `QA: Horizons H1: the Vat`, `QA: Horizons H2: souls and
golems` (specs `tools/qa-quests/specs/horizons_h1.json`, `horizons_h2.json`). Pack test: every `Horizons*Tests` class.
Requires Thaumaturge and Curios.
