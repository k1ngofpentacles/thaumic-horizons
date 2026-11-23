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
| H3 | Species infusions and mobs | Part 1 in progress |
| H4 | Self-infusion | In progress |
| H5 | Injector, Blast Phials, Alchemite, foci, lenses, boats | Part 1 in progress |
| H6 | Balanced Shard (replaces the stand-ins) and the vis machines (Vis/Essentia Dynamo, Node Monitor, Ethereal Shard), five Horizons potions | **Part 1 done, 0.3.0**, pack test PASS, not tested in game (notes: docs/agents/retro/h6-1-notes.md) |
| H7 | Planar (+ amplifier, recombinator, wisp propagation, crystal wand) | Decisions recorded; not started |

## Testing

In-game checks are QA quest chapters (FTB Quests): `QA: Horizons H1: the Vat` and `QA: Horizons H2: souls and
golems` (specs `tools/qa-quests/specs/horizons_h1.json`, `horizons_h2.json`). Pack test: every `Horizons*Tests` class.
Requires Thaumaturge and Curios.
