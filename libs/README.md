Put the jars this mod compiles against here. They are compile-only and gitignored; never commit them.

Required:
- `thaumaturge-1.21.1-NeoForge-1.1.1.jar` (All Rights Reserved)
- `curios-neoforge-9.5.1+1.21.1.jar` (Baubles replacement; declared optional for now, needed from the phase that ports the lens case and bauble items)
- `gadomancy-0.12.0-neoforge-1.21.1-0.12.0.jar` (our own mod, LGPL-3.0; compile-only, for `compat/gadomancy`, needs 0.12.0+ for `ClawTargets.clawOwner`; copy the newest `mods/gadomancy/build/libs/gadomancy-*.jar`, not `-sources`)

Later phases may add compile-only jars (for example Thaumaturge Tinker, Forbidden Magic); list them here when they do.

All of them are already in the moving castle pack's `mods` folder: copy them across.
