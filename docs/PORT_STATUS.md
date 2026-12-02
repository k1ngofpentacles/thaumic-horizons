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
| H7 | Planar (+ amplifier, recombinator, wisp propagation, crystal wand) | **H7-1 (rift core) done, 0.5.0; H7-2 (pocket plane) done, 0.6.0; H7-3a (plane features, blocks, effects, slimes) done, 0.7.0**, pack test run, not tested in game; H7-3b (the ten clouds, rain, drops, wand pick-up) done, 0.8.0, pack test run, not tested in game; H7-4 (gateways) done, 0.9.0; H7-5 (void-craft products) done, 0.10.1, pack test run, not tested in game; H7-6 (Teleological Recombinator) done, 0.11.0, pack test run, not tested in game: **H7 is complete** |

## Testing

In-game checks are QA quest chapters (FTB Quests): `QA: Horizons H1: the Vat`, `QA: Horizons H2: souls and
golems` (specs `tools/qa-quests/specs/horizons.json`, `horizons.json`). Pack test: every `Horizons*Tests` class.
Requires Thaumaturge and Curios.

## H7-1: the rift core (0.5.0)

Content: Planar Conduit, Transduction Amplifier, Planar Vortex (and a creative variant that never hungers or collapses), Vortex Attenuator,
the void-craft dispatcher (empty handler registry: the products arrive in H7-5, the pearl in H7-2), four research entries at the original cells
(Planar Theory 10,8; Transduction Amplifier 12,6; Vortex Attenuation 12,10; New Horizons 14,8, warp 3), two arcane recipes and the attenuator
infusion, the vortex hum, own art. Notes and deviations: `docs/agents/retro/h7-1-notes.md` (workspace).

Tests: `HorizonsRiftTests` (batch `horizons_h7_1`, 13 tests): rift numbers, amplifier boost and removal, fourth amplifier (compounds kept, the cube
eaten), growth/collapse timing (392 and 784 ticks), pull and contact damage, dispatcher claims only when stable, wand pop, attenuator holds and
restores a hungry node (several attenuators, unpower, removal, unload, host re-type), six attenuators, recipes and research. QA chapter spec
`tools/qa-quests/specs/horizons.json`; harness scenes `h7_rift_stable`, `h7_rift_hungry`, `h7_amplifier`.

Not yet in the module (later cycles): the pocket plane and the pearl, void-craft products, keystones and gateways, Crystalline Wand, Voidling,
Recombinator, Wisp Propagation, Void Putty. The rift stubs the hooks: `VoidCraft.register`, `RiftBlockEntity.createdDimension`, `POCKET`, `finishCollapse`.

Unverified (needs the user): the look and hum in a real client, the pull feel, a real energized node with real redstone, the real chunk-unload release
of a held node, multiplayer sync of the beam particles.

## H7-2: the pocket plane (0.6.0)

Content: dimension `thaumichorizons:pocket_plane` (type: no skylight, ambient 0.3, midnight, height 256; special effects with the original's indigo
fog), a custom `PlaneChunkGenerator` + `PlaneBiomeSource`, `PlaneRecord`/`PlaneData` (overworld saved data, ids 1-based, plane N at z = 256 (N-1)), the
datapack aspect weight table (`data/thaumichorizons/plane_terms/aspect_terms.json`, decision 1a: 18 original terms over the host's aspects by partial
weights), `PlanePlan` (pure: layers with surface dressing, caves, ore pockets, rings, shell, 5x5 arrival pad, exit vortex, creature points capped at
100) and `PlaneTransfer` (walk through a rift both ways, permanent exit with respawn fallback). A primordial pearl dropped into a stable rift is used
up whole (5a) and makes a plane (`PlaneCreation`, a `VoidCraft` handler). Blocks: Planar Boundary, Dust, Brain and the six primal Infused Stones (2a,
essentia crystal drops) with own art. Research Pocket Plane (18,8, warp 4). Names and colours are synced to clients by `PlaneNamesPayload`. Config
`thaumichorizons-plane.toml`: `enablePocketPlane`, `radiusScale` (default 0.65; measurement in `docs/agents/retro/h7-2-notes.md`). Operator command
`/thaumichorizons plane list|enter|preset|visit` (QA scaffolding).

Tests: `HorizonsPlaneTests` (batch `horizons_h7_2`, 12 tests): golden vectors, layer stacks of the three preview recipes, weight table, painting on
ProtoChunks (shell one block thick, pad, nothing outside the radius), determinism, creature cap, every placed block exists, record/saved-data codec,
transfer targets and safe exit, dimension JSON against the registries, QA presets, the pearl handler. QA spec `tools/qa-quests/specs/horizons.json`;
harness scenes `h7_infused_stones`, `h7_plane_blocks`, `h7_plane_storm`, `h7_plane_above`, `h7_plane_rim`.

Decided with the user (2026-11-23; details and every other deviation in `docs/agents/retro/h7-2-notes.md`):
- Flesh layer depth uses the Flesh share (original PPD:322 used Cloth's, a copy slip).
- Flesh comes from bestia and mortuus (TC4 Corpus = Mortuus + Bestia), not victus.
- Arrival crater: the Vessel's blast crater (Concilium `VesselCrater`) copied 1:1, radius 14, measured from the ground at the centre;
  the pad is its floor (original: pad at a fixed y 128 with 2 blocks of air).
- Terrain noise: vanilla Perlin octaves, as the original's `NoiseGeneratorOctaves`.
- Flesh layer = mycelium over dirt, with three growth stages: bare brain buds, brain domes wrapped in flesh with the top exposed, and flesh
  mounds with an enclosed brain core and a flesh halo. Post-port: Dynamic Trees growth and a multiblock mechanic (ledger backlog).
- `radiusScale` 0.65 (host totals are ~2.5x TC4's); the cap stays 127.

Stubs left for H7-3 (hooks noted in `PlanePlan.paintLater`): ravines, clouds, surface and underground features, fossils, applying the stored potion
effects, Meat and Mercurial Slime spawns (their points stay in the plan; `PlaneChunkGenerator.entityType` returns null for them). H7-4: keystones,
receptacles, gateways (the record already has the four portal slots). Unverified (needs the user): the look inside a plane, light and fog in a real
client, the lazy-generation hitch at radius 127, the rift walk-through feel, multiplayer.

## H7-1b: wisp essence and the H7-1 reverts (0.5.1)

- Item `thaumichorizons:wisp_essence` (component `thaumichorizons:wisp_aspect`, tag `c:wisp_essences`, own art tinted by aspect, one creative-tab stack per aspect, name "Ethereal Essence (Aspect)" as TC4). Thaumaturge wisps drop one of their aspect instead of the host crystal (`planar/WispDrops`, LivingDropsEvent: the crystal is hardcoded in the entity). Planar Conduit takes the tag; Ethereal Shard takes only wisp essence and drops it back.
- H7-1 deviations 3-5 reverted: the amplifier keeps the original +10 base and stock with no extra charge (the host's own refill draws chunk vis for the raised base); amplifiers are eaten by the rift cube at 50 ticks; the cube eats unbreakable blocks too.
- ~~Deviation kept: TC4 stored the aspect as a 2-point list; the component holds the aspect with amount 1.~~ Reverted in 0.12.4 (user, 2026-12-01): the essence holds 2 of its aspect again (see 0.12.4).
- Needs in-game testing: QA spec `horizons_h7_1` (checks `wisp_essence`, `amplifier`, `fourth_amplifier`).

## H7-3a: the plane's features, blocks, effects and slimes (0.7.0; 0.7.1: the slimes use the original textures)

Content: the finished generation passes as pure functions of the plan (`planar/plane/PlaneFeatures`, hooked from `PlanePlan.paintLater`): ravines (carved from the ground top, water or lava floor, trap spikes), surface features (eye clusters, bone piles, ribcages, spike patches and tooth maws, crystal spires, flesh lumps, dust drifts; on the lake floor of a water-topped plane), underground features (crystal geodes with Deep Crystal cores, bone beds, spiked caves, Deep Crystal stalagmites, cave eyes), Primordial Fossil fragments by chance (25% to 75%, raised by Eldritch/Void/Death), caps 16 geodes and 2 fragments. The cloud pass is an empty hook (`PlaneFeatures.paintClouds`, between ravines and the rest) for H7-3b. Blocks (`registry/THPlanarBlocks`, art and data from `tools/gen_h7_blocks.py`): Eye Cluster, Bone, Lump of Flesh (drops rotten flesh: the original dropped bones), Metal/Wooden Spike and Tooth (the original's spike.obj, any of six mounts, cactus damage), 16 dye Crystals, animated Deep Crystal (light 15), Primordial Fossil (smoke on exposed faces). Plane potion effects (`PlaneEffectsTicker`: every 100 ticks, only when a player is in the pocket dimension; 300 ticks, ambient, Speed II with Motion and Travel). Meat Slime and Mercurial Slime (`planar/entity`, vanilla slime model with own textures, spawn eggs; the plan's points spawn them). Lost research Primordial Fossils (`leviathan`, cell 20,10; `FossilPickup`).

Tests (`HorizonsPlaneFeatureTests`, batch `horizons_h7_3a`, 11): drivers, counts, pad keep-out, shell, fossil chance and bounds, ravines, lake floor, determinism, effects rule and timeout, block drops and spike/dust behaviour, slime split. QA spec `tools/qa-quests/specs/horizons.json`; harness scenes `tools/render-harness/scenes/make_horizons_h7_3a.py`. Notes: `docs/agents/retro/h7-3a-notes.md`.

Needs in-game testing: the QA chapter `Horizons H7-3a` (fossil look, crystal colours, toothed caves, feature density, lake-floor features, slimes, effects on entering and leaving), first-chunk generation time on a radius 127 plane (the feature index is built once per plan).

## H7-3b: the ten planar clouds (0.8.0; replaces 0.7.1)

Content (`planar/cloud/`, notes `docs/agents/retro/h7-3b-notes.md`): ten blocks (one per kind: `cloud`, `plasma_cloud`, `thundercloud`, `acid_cloud`, `alloy_cloud`, `tumorous_cloud`, `vis_cloud`, `glyph_cloud`, `spore_cloud`, `animus_cloud`; unbreakable, no collision, not opaque, light 15 for Plasma, Alloy, Vis, Glyph and Animus, aer 2), no block entity and no ticking block. `CloudControllers` keeps the clouds of each loaded chunk in a level attachment and works only while the overworld rains: every 10 ticks the column below (cached, synced), block effects per kind (plasma/alloy melt through the Liquefaction rules, acid, wet farmland, cauldron, extinguish, snow), every 5 ticks the creatures below (fire, dissolve, drowning, Spore cows to mooshrooms), drops on the original's timers (Thunder and Animus bolts, alloy nuggets, tumorous meats, Vis orbs, Glyph XP, spores). Rain state: one packet per overworld rain change (plus join, dimension change, respawn), kept as a level attachment. Rain renderer: `client/CloudRainRenderer` draws the original's four additive quads from the columns the server syncs per chunk (`CloudColumnsPayload`), no ray casts. Generation: `PlaneFeatures.cloudWeights` and `clouds(b)` (weights of the stub doc section 2, cap 24 bodies, two layers 5-9 across at 0.25-0.55 R above the centre, no pad exclusion, painted into air only). Wand pick-up (`CloudPickup`, 100 Aer, needs `planar_clouds`); lost research `planar_clouds` (20,6) unlocked by picking up any cloud item. New items: Unidentifiable Meat and Cooked Meat (the original `meatTH`). `CloudBolt` is the finite lightning bolt.

Tests (`HorizonsCloudTests`, batch `horizons_h7_3b`, 12). QA spec `tools/qa-quests/specs/horizons.json`; harness scenes `tools/render-harness/scenes/make_horizons_h7_3b.py`.

Needs in-game testing: the QA chapter `Horizons H7-3b` (clouds from the ground, rain look per kind, rain sync with the overworld, lightning, animus golems, pick-up and placing, the research trigger), frame rate with many clouds in view.

## H7-6: Teleological Recombinator (0.11.0; replaces 0.10.2) - closes H7

Content (`planar/recombinator/`, registry `THPlanar`, client `RecombinatorClient`, generator `tools/gen_h7_recombinator.py`, lang `tools/lang_h7_recombinator.py`, notes `docs/agents/retro/h7-6-notes.md`): the Teleological Recombinator block and block entity, its infusion (primordial pearl centre, ring of Vis Filter / Planar Conduit / Transducer / Stabilizer) and research `recombinator` (cell 12,8, parents Planar Theory and the primordial pearl). Powered (redstone, block state `powered`) and directly above a non-energized node it warms up for 50 ticks, then every `recombinatorInterval` ticks (planar config, default 20; the original tried every tick) looks at a random block near it and, for another node that is not locked, fuses one aspect (four candidate passes, primals first; own +1 compound, own -1 component, other -1 current, one time in three -1 base) with an arc bolt. Unpowered with a spent warm-up it does nothing. The body is a baked model from the original ModelRecombinator boxes (texture `models/recombinator.png`, LGPL, credited); the pearl bobs in a block entity renderer; sparks are vanilla electric sparks.

Tests (`HorizonsRecombinatorTests`, batch `horizons_h7_6`, 9): candidate passes, merge arithmetic, offsets, warm-up and interval, idle cases (unpowered, energized, no node), merge with lock and unlock, research and recipe. QA spec `tools/qa-quests/specs/horizons.json`; harness scenes `tools/render-harness/scenes/make_horizons_h7_6.py`.

Needs in-game testing: the QA chapter `Horizons H7-6` (look, warm-up and merge rate feel, bolts and sparks, locked neighbour, research).

## H7-5: void-craft products (0.10.1; replaces 0.9.0)

Content (`planar/craft/`, registry `THCraft` + `THRecipes`, generator `tools/gen_h7_craft.py`, lang `tools/lang_h7_craft.py`, notes `docs/agents/retro/h7-5-notes.md`): four `VoidCraft` handlers registered after the pearl's (count now 5): Void metal ingots to Void Putty (one stored stack of the stack size, popped by a wand click); Salis Mundus to 1-4 host wisps per grain, aspect random from the rift's list (host picks when empty); Inert Crystal Wand to a Crystalline Wand (host wand with our `crystal` rod and cap, capacity 250, decrease-only `IWandVisStorage`, 250 of every primal); Golem Animation Powder to a Voidling per powder (`EntityPowderGolem` type VOID, owner by UUID, a powder with no known thrower is left alone). The voidling never expires, takes no seals, follows its owner; its counter (every 10 ticks, 1 in 500, saved) warns the owner three times then bursts into an Eldritch Guardian with a 32-block home. Void Putty repair: special crafting recipe `void_putty_repair`. Inert Crystal Wand: arcane recipe `__B / _C_ / B__`, 25 vis each primal, centre tag `mixed_crystal_clusters` (the six host primal clusters). Research `wisp_spawn`, `crystal_wand`, `void_putty`, `void_golem` (warp 1) at the original cells. Original Horizons art reused (CREDITS.md). The voidling skin is our own repaint of the original golem_void.png for the powder golem model (black void face, no eyes). 0.10.1: voidlings follow from 16 blocks and are ignored by hungry rifts; Salis Mundus is one grain per item per scan and pauses at `wispCap` (default 32) wisps within 32 blocks.

Tests (`HorizonsCraftTests`, batch `horizons_h7_5`, 14). QA spec `tools/qa-quests/specs/horizons.json`; harness scenes `tools/render-harness/scenes/make_horizons_h7_5.py` (the `voidling_pair` action in `HorizonsHooks`).

Needs in-game testing: the QA chapter `Horizons H7-5` (putty and repair, wisp swarm, crystal wand use and no recharge at a node, voidling follow/warnings, guardian turn, research).

## H7-4: keystones, receptacle, gateways (0.9.0; replaces 0.8.0)

Content (`planar/gate/`, registry `THPlanarGate`, generator `tools/gen_h7_gate.py`, lang `tools/lang_h7_gate.py`, notes `docs/agents/retro/h7-4-notes.md`): Blank / Planar Keystone (one item, data component `plane_key {plane, name, colour}`, 1-based, tint and tooltip from the component so multiplayer clients see them; imprint by using a blank one on a plane's exit vortex); Keystone Receptacle (block + block entity, no ticking, original model rebuilt as block-model elements with a tinted keystone cube); Planar Gateway frame blocks (15 parts x 2 axes, original textures per face), portal pane (vanilla portal look, contact only) and the plane-side boundary portals (3x3 at y 126 to 128 on the matching side, boundary behind). Wand click (RightClickBlock) opens: ban (pocket plane and Outer Lands), free slot, frame check X then Z, 250 vis of every primal through `WandVisHelper.payCosts`; keystone out, receptacle broken or any frame block broken closes (frame restored, plane slot freed, plane side sealed, craft-fail sound). Travel both ways by `DimensionTransition`; a stale slot is freed on use. Research `planar_keystone` (20,8, warp 5) with the gateway construct page, the keystone and receptacle infusions; the blank keystone infusion page is also on `pocket_plane`.

User decision (2026-11-24): keep the arrival alcove. The original arrived at y 128 with the head in the plane shell
(`PocketPlaneData.makePortal` :1441); here arrival is y 126 and a small alcove is cleared inward when the plane-side
portal is built, and it stays after closing.

Tests (`HorizonsGateTests`, batch `horizons_h7_4`, 14; fixtures `gateway_frame_x` and `gateway_frame_z`). QA spec `tools/qa-quests/specs/horizons.json`; harness scenes `tools/render-harness/scenes/make_horizons_h7_4.py`.

Needs in-game testing: the QA chapter `Horizons H7-4` (imprint, frame, open cost, walk-through both ways, four gateways, closing, the ban, multiplayer tint, portal look), the arrival alcove in a real plane.

## Corpus (0.11.1)

Every TC4 `Aspect.FLESH` of the original (21 uses in 3 files) now uses `forbiddenmagic:corpus` (Forbidden Magic 0.2.0): the meat-growth and flesh-leather notes, Enderheart, Runic Hide and Warped Tumor infusions and its research note, Unidentifiable Meat (raw, cooked), Lump of Flesh, Brain, the syringe affinity row (FLESH now its own Corpus row, victus is Life alone) and the pocket-plane weight table (`corpus` = Flesh). Horizons does not require Forbidden Magic: without it the built-in pack `packs/corpus_fallback` (`THCorpusFallback`) defines the aspect. Generators: `CORPUS` in `tools/genlib.py`. Untested in game. See `docs/agents/retro/corpus-notes.md` in the workspace.

## Thaumaturge 1.1.1 (0.11.4; replaces 0.11.2)

Thaumaturge 1.1.1 wraps golem navigation (`GolemSpaceNavigation`, only when Sable is present), so adding vanilla's
`OpenDoorGoal` to a powder golem threw "Unsupported mob type for DoorInteractGoal": every powder golem and voidling failed
in 0.11.2 (14 GameTests). Powder golems now keep the host's ship-deck pathfinding **and** open doors (user decision,
2026-11-26): after each host rebuild `EntityPowderGolem` builds the wrapper again around a ground navigation that may open
doors, and `GolemDoorGoal` replaces the vanilla goal. This uses a host internal class, so the minimum is now Thaumaturge
1.1.1. (0.11.3, the plain-navigation fix without deck pathfinding, was never installed.)

Checked on 1.1.1: every Horizons batch, 230 of 230 selected tests pass, including two new ones in `HorizonsGolemTests`
(batch `horizons_h2_golem`): a golem opens the only door on its way, walks through and leaves it closed; a golem crosses
6 blocks of a Sable deck on a host deck route (the ship pinned to the world). The door goal holds the door for 20 ticks,
as vanilla's and the original's. Deployed to the pack 2026-11-27 (0.11.2 archived).

- The original's golem also opened fence gates (TC4 `AIOpenDoor`); the port opens wooden doors only, as before.
- Doors on a ship deck are not opened: the host's deck routes never lead through a closed door (host golems likewise).
  The same holds for world terrain close to a ship.
- Host behaviour changes that reach our golems: melee approach speed 1.15 -> 1.0; the follow teleport, restored in
  0.11.5 below (`docs/thaumaturge-api.md`, "Changes in 1.1.1").
- Needs in-game testing: golem and door in ordinary play; golems on a moving ship.

## Follow-owner teleport restored (0.11.5; replaces 0.11.4)

User decision, 2026-11-27. Coreless golems (temporary, and voidlings) follow with our `GolemFollowOwnerGoal`, after the
original `EntityAIFollowPlayer`: set off at 2 blocks from the owner (8 for a golem about to explode) and close to that
distance; when no path gets them closer to an owner 12 or more blocks off, appear on the rim of the 5 x 5 square around
the owner. Voidlings keep their 16-block start and walk to within 2. Permanent golems told to follow keep the host's goal
(no teleport).

- Differences from the original: it nominally walked to within 12 blocks only, restarting every 3 ticks until within 2
  (8); the port walks straight to that distance. No teleport while the host is still searching a ship route, or onto a
  ship's deck (the floor is looked for in the world).
- Test: `coreless_golem_teleports_to_an_owner_it_cannot_reach` (batch `horizons_h2_golem`). Full pack test
  2026-11-27: 620 of 620 pass. Deployed to the pack 2026-11-27 (0.11.4 archived).
- Needs in-game testing: a following golem and a voidling keeping up with their owner, teleport after a cliff or a wall,
  a golem following onto a ship.

## Release prep (0.11.2)

Dependency minimums set to the tested set (NeoForge 21.1.265, Thaumaturge [1.1.0,1.2), Curios 9.5.1); Forbidden Magic declared optional (>= 0.2.0, for corpus). Fix: the `charnel` plane preset still drew its Flesh from bestia and mortuus, which no longer carry it since the weight shares were removed; it now uses corpus (bestia 36, mortuus 27, corpus 21, the same Flesh as before). First public beta release.

## H3 look pass (0.11.6; replaces 0.11.5)

Ships the art-pass redraws and the H3/H5 look pass, checked as harness pairs against the original (reference harness,
`--with ThaumicHorizons`): the Guardian Panther wears the vanilla ocelot skin by reference; Taintfeeder, Lunar Wolf,
Endersteed and Nightmare glows are blended as the original's (glow masks on the 1.21 horse layout: Nightmare ember mane,
tail and hooves, Endersteed eyes; the Lunar Wolf glow now shows at night on clients); the Familiar's sparkle is small
and pink; the evanescent block is the original's flat green and no longer darkens what is seen through it; the boats
draw vanilla's spruce and cherry boat textures with a tint (the drawn textures are gone), and the Thaumium boat draws
its deck over lava. Deployed 2026-11-27 (0.11.5 archived). Open for the user: the Thaumium boat's rune and the
panther skin (`docs/design/h3-look-decisions.md` in the workspace). Needs in-game testing: QA chapter `Thaumic Horizons`
(species, boats, lenses checks).

## Boat runes, panther skins, Balanced Crystal Cluster (0.11.7; replaces 0.11.6)

User decisions on the look pass (workspace `docs/design/h3-look-decisions.md`): the Thaumium boat carries our own blue
rune glyph over its tinted hull (D1); the Guardian Panther keeps the skin of the cat it was made from, and one not made
from a cat (spawn egg, summon) wears the ocelot skin, as the original's untamed skin (D2, saved `OcelotSkin` flag).
New block `balanced_crystal_cluster` (cross-lane decision with Gadomancy, `g1-balanced-cluster-decisions.md`): tags
`c:balanced_crystal_clusters`, host-style infusion on a Balanced Shard gated by `crystal_farmer` and shown on the
Crystal Wand entry, light 7, primal sparks, drops one essentia crystal of each primal, crafted only. The Inert Crystal
Wand now takes it (as the original's mixed cluster). Full pack run 668/668. Deployed 2026-11-27 (0.11.6 archived).
Needs in-game testing: QA checks `panther_gravekeeper`, `boats`, `balanced_crystal_cluster`, `crystal_wand`.

## Host assets (0.11.8; replaces 0.11.7)

Brief `docs/agents/briefs/h-host-assets.md` (workspace), user decision 2026-11-27 (`docs/design/host-assets-decisions.md`): Thaumaturge assets by resource location first.
- Soul jar block and item models: parent `thaumaturge:block/jar_normal` (our glass and lid PNGs deleted). `SoulJarRenderer` still draws the creature or wisp inside.
- Lightning ring (host `textures/effect/lightning_ring.png`, 16 frames by V, `TTRenderTypes.entityAdditiveEmissive`) via `client/LightningRing`: four rings at the Soulforge top corners while forging (half-size 0.2), one on the Recombinator while active and warmed up: half-size `RING_HALF` 0.75 at the block centre, bobbing 0.1 (look pass: the original's 1.5 quad was drawn inside the block translate, so players saw it at twice the distance, 1.5 blocks across). The vanilla spark particles at both are gone; the Recombinator keeps its node-beam sparks.
- Brine: Inspiratron uses the host `jarbrine.png`, the Soulforge the original Horizons `jarbrine2.png` (`textures/model/soulforge_brine.png`), both `entityTranslucentNoDepthWrite`. Brain: the host `BrainModel` with `brain2.png` by reference (look pass: kept; `SoulModels.HOST_BRAIN`); our `brain.png` and mesh are unused and go in the close-out.
- Blast phials: layer1 is the host animated `phial_overlay` (potion tint on the Blast Phial, a fixed blood-red tint `0xEC4A50` on the Blood Phial); our two liquid PNGs deleted.
- Vat matrix: cubes use the host `arcane_stone_1`; `matrix_glow.png` is a separate purple glow, kept.
- Voidling: drawn on the host `CopperGolemRig` (GOLEM layer) with `GolemProperties.createDefault()` and the host animation; skin is the host copper golem recoloured to the original palette with the host eye pixels painted black (user, 2026-11-27: "Just make the voidlings eyes black"); no eyes layer, no glow. Size is the host golem's (drawn at 0.6, the same 0.4 x 0.9 hitbox as a host golem): a deviation, smaller than the original's Voidling, by the uniform-type rule (user, 2026-11-27: keep host size). Powder golems keep their block-built size. The old cuboid renderer and 64x72 sheet are removed. The voidling no longer shows the crack overlay. Powder golems unchanged.
- Test class `HorizonsHostAssetTests` (batch `horizons_host_assets`).

Needs in-game testing: the look of all of the above (shots only so far).

## Claw target and brain cleanup (0.11.9)

Brief `docs/agents/briefs/h-claw-vat.md`. With Gadomancy 0.10.0+ loaded, `compat/gadomancy/VatClawTarget` (registered from `GadomancyCompat.init()` in common setup, guarded by `ModList.isLoaded`) lets an Infusion Claw start a vat infusion (vis-costing; working while the vat is neither curative nor standing by; instability `ceil(x * 0.5)` added uncapped). Deviation (user, 2026-11-27): the ritual's starter is the claw's owner, so a claw-made Instilled Loyalty creature obeys them; the original used the fake player (it obeyed nobody). `VatBlockEntity.startInfusion(level, player, starter)` is the new overload. Cleanup: our unused brain mesh, `BRAIN_TEX`, `HOST_BRAIN` and `textures/model/brain.png` are removed (the host brain stays; the `brain` block and item stay).

## Claw owner through the Gadomancy API (0.11.10; replaces 0.11.9)

`VatClawTarget.click` reads the claw owner from `dev.movingcastle.gadomancy.api.ClawTargets.clawOwner(level, pos)` (Gadomancy 0.12.0) instead of the non-API `claw.InfusionClawEntity`; behaviour unchanged (claw-started Instilled Loyalty binds to the owner, else the fake player). Optional dependency range now `[0.12.0,)` (an older Gadomancy lacks the method); compile jar in `libs/` is the deployed 0.12.0. No player-facing change, no QA check.

## Weather as ventus (0.11.11; replaces 0.11.10)

TC4 WEATHER now maps to Thaumic Additions CE's `thaumadditions:ventus` (user, 2026-11-27); without Thaumic Additions the host's aer stands in at x1.5, rounded up (BUILDER_START rule 8). **Deviation** (both branches differ from the old aer-for-weather mapping; the fallback is dearer than the original): Shock Skin infusion ventus 4 / aer 6 (`creature_infusion/shockskin.json` and `infusion/display_shockskin.json` load with the add-on, the `_no_thaumadditions` twins without it; the research page lists both display ids); the ten planar clouds' item aspects ventus 2 (per-item data-map entries with a `mod_loaded` condition) / aer 3 (one entry on the new item tag `thaumichorizons:planar_clouds`, condition not loaded: a data map holds one entry per key). Generators: `genlib.addon_fallback`, `add_conditional_item_aspects`; `gen_h1_ritual.py`, `gen_h7_clouds.py`. Test `HorizonsVentusTests` checks whichever branch is loaded. The Shock Skin crystal component stays an aer crystal.

## Launch audit fixes (0.11.12; replaces 0.11.11)

**Deviation (user, 2026-11-28, audit D3):** the hungry rift respects claims. Each bite (the opening 5x5x5 "ate devices" and every ray bite) posts a block-break event for a `[Hungry Rift]` fake player, so claim and protection mods can veto it, and the opening bite no longer takes unbreakable blocks. Server config `unrestrictedRiftEating` (`serverconfig/thaumichorizons-server.toml`, default false) restores the original. The ray no longer force-loads chunks. Lows: lens-change string capped at 64 chars; Vis Dynamo menu closes when the dynamo is removed; a corrupt saved dimension string falls back to the respawn path instead of crashing the tick; a vat with an offline occupant stops recomputing demand every tick (seat kept, as the original). Soul beacon (audit B1): the beacon chunk load at a bound death is kept on purpose (the original loaded it, and the player is teleported there). Tests `HorizonsRiftClaimTests`; QA check `rift_claims`. Needs in-game testing: a hungry rift beside a claimed chunk (FTB Chunks or OPAC) and the switch.

## Audio pass (0.11.13; replaces 0.11.12)

Launch sweep step 3 (user A1: host sound by reference, then vanilla, then generated). Cactus golem thorns: vanilla `THORNS_HIT` on the attacker. Gateway portal: host `evilportal` ambient (client, `animateTick`). Seroconverter aspect add/remove and Vis Dynamo cells: host `hhoff` click (client). Vortex Attenuator wand click: host `tool` (was an amethyst step). No new sound events. Choices per moment, with the rows that needed nothing: `docs/lanes/horizons.md` (workspace). Tests `HorizonsSoundTests` (batch `horizons_sound`, 3). Needs in-game testing: QA check `sounds` ("Horizons sounds").

## Key-packet log limit (0.11.14; replaces 0.11.13)

Launch audit A4: a self-infusion key packet from a player without the infusion (a modified client) is still refused, but its WARN is logged at most once a minute per player (later ones at debug; cleared on logout and server stop), so it cannot flood the server log. Test `forged_self_keys_are_refused_and_the_warning_is_rate_limited` (`HorizonsSelfTests`). Nothing to test in game.

## H8: finishing the port (0.12.0; replaces 0.11.15)

Scope P3 of `../../docs/design/port-finish-decisions.md`; decisions `../../docs/design/h8-decisions.md` (S1-S4), facts `h8-original-facts.md`.
- **Volt Slime** and **Med Slime** (`planar/entity/VoltSlime`, `MedSlime`; spawn eggs only, no natural or plane spawn, as the original): Volt zaps its last attacker every 2 ticks (0.5 magic, arc, zap) while the attacker counts; Med heals a hurt player who touches it by size + 1 and pops (harmless blast, slime attack sound). Original textures (LGPL). Entity aspects chosen by us (S4; the original had none). Supersedes the old "Med Slime left out with Volt" note.
- **Meat Nugget** (food 1 / 0.1, corpus 1): Infernal Furnace bonus from Unidentifiable Meat (chance 0.33), in `thaumaturge:meat_chunks` so the host's Triple Meat Treat takes it (S1).
- **Suicide Injection** (creative only, as the original: no recipe): 1000 armour-bypassing damage of type `thaumichorizons:suicide`, stack kept (S2).
- **Alternate Golem Bell** research (-2,0, open from the start) with an arcane recipe for the host bell (Ordo 5) (S3).
- Already ported earlier, recorded here: the lightning-animated golem (H7-3b, Animus Cloud bolts) and the Disposable Wand Casting (H7-5, the Crystalline Wand).
- Tests: `HorizonsSlimeTests` (`horizons_h8_slimes`), `HorizonsSmallItemTests` (`horizons_h8_small`), four `PlaneTransfer` touch tests in `HorizonsPlaneTests` (`touch()`'s choice split into `PlaneTransfer.choose`, behaviour unchanged).
- Needs in-game testing: the QA checks for the five features above.

## 0.12.1 research background

- The Thaumonomicon Horizons tab background was quilted (host wraps the 512 texture past its edge). `mixin/client/HorizonsResearchBackgroundMixin` drew one clamped copy (replaced in 0.12.2, see below). Needs an in-game look.

## 0.12.2 research background moved to Castle Lib

- The background is now drawn by Castle Lib (`castlelib` [0.2.0,), required) from `assets/thaumichorizons/castlelib/research_backgrounds.json`. The module's own mixin, `ResearchBackdrop` and `thaumichorizons.client.mixins.json` are deleted; no behaviour change. Test: `research_background_registered_with_castlelib` in `HorizonsHostAssetTests`.

## 0.12.3 research text pass (2026-12-01)

- Our own research text (the stage_1 notes below each original page) brought through the text-style lint (`tools/text-style/`): 19 FAIL to 0 (British spellings, hotbar/Curios, UI openers, spec lines), WARN 40 to 16. Carried-over original sentences untouched. Text checked against the code: the vis of the three spell parts comes from wands on the hotbar ("a wand you keep ready at hand"); wisp entry now says a slain wisp leaves Ethereal Essence; boat speeds in words (0.45/0.35 and 0.50/0.35). Facts: `../../docs/agents/retro/horizons-text-pass-facts.md`. No behaviour change.

## 0.12.4 drops back to the original (2026-12-01, user)

- Lump of Flesh drops 3-5 bones (+ fortune), as the original BlockFlesh (the rotten flesh was a copy slip). Test `block_drops_and_the_flesh_fix` now expects bones.
- Wisp essence holds 2 of its aspect again: component amount 2, and the stack reads as its aspect 2 + auram 2 (auram 4 for an auram essence), as TC4 (container list + fixed auram tag). Done through the host capability `EssentiaCapabilities.CONTAINER` (`item/WispEssenceAspects`, read-only); base data map is auram 2 only (was auram, volatus, spiritus 2). Shard and conduit still count items, as the original. Facts: `../../docs/agents/retro/horizons-wisp-essence-facts.md`.
- Deviation kept on purpose (user, 2026-12-01, "Keep B"): the lens wheel key is B, not V (V is the bracelet cast key in Thaumic Bases; the original left its key unbound and its text says V). The carried-over research page still says V; our note below it says B.

## 0.12.8 presence gate per term (2026-12-01, user PW-1..PW-4, q-96)

- Deviation on the user's word: the original tested a term's presence by amount (> 0). Now a split's extra term (weather, slime, cloth, travel, heal, tree, crop, harvest, greed, mine; derived from the table: never weight 1, never an entry's largest) counts for binary features (strata, effects, biome keys, mobs) only from its threshold: 0.05 by default, cloth 0.02 (data: `data/thaumichorizons/plane_gates/term_gates.json`, `planar/plane/TermGates`). Main terms and 1:1 terms keep > 0. Continuous reads (colour, radius, noise, ore weights) use the raw share.
- aer is air 0.9 + weather 0.1, aqua water 0.9 + slime 0.1 (were 0.8/0.2; PW-3). Aspects with no term still dilute (PW-4, original).
- The pocket-plane notes page lists each aspect's terms and the gate (PW-1).
- Saved planes keep their profile, but the gate is read at has(), so not-yet-generated chunks of an existing plane follow it (accepted pre-launch: no save migration).
- Tests: `HorizonsPlaneGateTests` (`horizons_pw_gate`): fabrico 10 % gives wool (cloth 0.02), 3 % does not, 30 % does; motus 1 % gives Speed once (motion), 30 % twice; aqua-only slimes stay; taint at 0.01 still counts; a datapack gate override works.
