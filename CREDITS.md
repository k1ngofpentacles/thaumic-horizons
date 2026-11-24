# Credits

- **Thaumic Horizons** by Kentington (LGPL): the design, content and art this mod ports. Maintained for GregTech: New
  Horizons by the GTNH maintainers (version 1.9.0 is the source of this port).
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on (compile-only, All Rights Reserved,
  never shipped here).
- **Curios** by TheIllusiveC4: replaces Baubles.
- Port code and adaptation: k1ngofpentacles.

Original art is LGPL and is reused under that licence; adapted parts are marked as altered.

- H7-3a reuses Thaumic Horizons' own `spike.obj` model and the `metalspike`, `woodenspike` and `toothspike` textures (LGPL, Kentington), altered: the OBJ is rescaled and moved to the floor mount, its texture coordinates shifted and the textures rolled by 11 pixels to fit the block atlas; the material file is rewritten. The Meat Slime uses the original `meatslime` entity texture (LGPL, Kentington) unaltered.
- H7-3b reuses Thaumic Horizons' cloud textures (`blocks/*cloud*.png` and their animation files, unaltered, renamed), the two rain textures `environment/rain.png` and `firerain.png` (unaltered) and the `meat.png` and `meatcooked.png` item art (unaltered) (LGPL, Kentington).
- Asset cleanup (0.10.2): the textures that were Thaumcraft-4-derived are our own redraws (`tools/gen_art_redraw.py`): Animated Golem, Golem Powder, Chocolate Bar, Nutrients, Planar Keystone, both Diamond Flesh icons and the Mercurial Slime skin, plus own liquid layers over the Thaumaturge phial and the vanilla bucket (referenced by resource location, never copied) for both Blast Phials and the Chocolate Bucket (the Golem Powder animation file is still the original's). Nothing of the old pixels remains.
- H7-4 reuses Thaumic Horizons' `models/receptacle.png` (the receptacle's 64x64 unwrap, laid out again as block-model elements) and the nine `gateway_*.png` frame textures (LGPL, Kentington), unaltered, renamed.
- H7-5 reuses Thaumic Horizons' `items/crystalwand.png`, `items/voidputty.png`, `models/crystalRod.png`, `models/crystalCap.png` (LGPL, Kentington), unaltered, renamed. The voidling skin `textures/entity/golem_void.png` is our own repaint (tools/gen_h7_voidling_skin.py) for the powder golem model, taking its colours and details from the original `models/golem_void.png` (LGPL, Kentington) (the cap's animation mcmeta is not copied: the cap is drawn as a plain texture).
- H7-6 reuses Thaumic Horizons' `models/recombinator.png` (LGPL, Kentington), unaltered, renamed `block/recombinator.png`; the block model is built from the boxes of the original `ModelRecombinator` class.
