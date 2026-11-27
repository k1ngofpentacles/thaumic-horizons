# Credits

- **Thaumic Horizons** by Kentington (LGPL): the design, content and art this mod ports. Maintained for GregTech: New
  Horizons by the GTNH maintainers (version 1.9.0 is the source of this port).
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on. Some textures are from Thaumaturge, used with the author's permission. Altered: `textures/entity/golem_void.png` (host `entity/golem/copper_golem.png` recoloured to the voidling's palette). Others are referenced at runtime and not bundled (the soul jar's model, the jar brine, the brain, the lightning ring, the blast phial and its overlay, the arcane stone of the matrix cubes). Thaumaturge's code is not included.
- **Curios** by TheIllusiveC4: replaces Baubles.
- Port code and adaptation: k1ngofpentacles.

Original art is LGPL and is reused under that licence; adapted parts are marked as altered.

- H7-3a reuses Thaumic Horizons' own `spike.obj` model and the `metalspike`, `woodenspike` and `toothspike` textures (LGPL, Kentington), altered: the OBJ is rescaled and moved to the floor mount, its texture coordinates shifted and the textures rolled by 11 pixels to fit the block atlas; the material file is rewritten. The Meat Slime uses the original `meatslime` entity texture (LGPL, Kentington) unaltered.
- H7-3b reuses Thaumic Horizons' cloud textures (`blocks/*cloud*.png` and their animation files, unaltered, renamed), the two rain textures `environment/rain.png` and `firerain.png` (unaltered) and the `meat.png` and `meatcooked.png` item art (unaltered) (LGPL, Kentington).
- Asset cleanup (0.10.2): the textures that were Thaumcraft-4-derived are our own redraws (`tools/gen_art_redraw.py`): Animated Golem, Golem Powder, Chocolate Bar, Nutrients, Planar Keystone, both Diamond Flesh icons and the Mercurial Slime skin, plus an own liquid layer over the vanilla bucket (referenced by resource location, never copied) for the Chocolate Bucket (the Blast Phials use the host phial and its animated overlay since 0.11.8) (the Golem Powder animation file is still the original's). Nothing of the old pixels remains.
- H7-4 reuses Thaumic Horizons' `models/receptacle.png` (the receptacle's 64x64 unwrap, laid out again as block-model elements) and the nine `gateway_*.png` frame textures (LGPL, Kentington), unaltered, renamed.
- H7-5 reuses Thaumic Horizons' `items/crystalwand.png`, `items/voidputty.png`, `models/crystalRod.png`, `models/crystalCap.png` (LGPL, Kentington), unaltered, renamed. Since 0.11.8 the voidling is drawn on the host golem rig with the host copper golem skin recoloured to the voidling palette (`textures/entity/golem_void.png`, tools/gen_h7_voidling_skin.py; altered Thaumaturge art, see above), the palette taken from the original `models/golem_void.png` (LGPL, Kentington) (the cap's animation mcmeta is not copied: the cap is drawn as a plain texture).
- H7-6 reuses Thaumic Horizons' `models/recombinator.png` (LGPL, Kentington), unaltered, renamed `block/recombinator.png`; the block model is built from the boxes of the original `ModelRecombinator` class.
- 0.11.8: the Soulforge brine `textures/model/soulforge_brine.png` is the original Horizons `models/jarbrine2.png` (LGPL, Kentington), unaltered, renamed.
