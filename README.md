# Lead and Leylines Patches

A small, project-owned NeoForge mod containing narrowly scoped compatibility fixes for the [Lead and Leylines modpack](https://github.com/TinorNoah/Lead-and-Leylines). The patch JAR is distributed as an immutable prerelease asset; this repository is the source of truth for its code, build, release process, and regression ledger.

This is not a general-purpose mod or a place for speculative workarounds. Prefer an upstream fix, a supported configuration/datapack override, or an existing compatible addon. Keep a project-owned patch only when those options do not solve a reproduced pack issue.

## Current fixes

| Fix | Trigger and cause | Patch behavior | Sides | Compatibility boundary |
|---|---|---|---|---|
| Weapons of Miracles × Modern Industrialization drill enchantment lookup | Weapons of Miracles requests enchantment levels while Modern Industrialization constructs the synthetic enchantments for a steam drill or fueled diesel tool. MI still dereferences a null enchantment-registry lookup on that path (re-checked on 2.5.14: no null-guard; `getAllEnchantments` descriptor and body unchanged from 2.5.13). The reported client symptom is a crash while opening Creative Search on a connected dedicated server; the same unsafe code path exists for the diesel tool. | Before either MI `getAllEnchantments` method runs, preserve a non-null lookup. If it is null, use the active server registry on the logical server or the connected client level's registry on the client. If no world/server registry is available, leave it null rather than inventing a global registry or masking the absence of a game context. | Both | MI `2.5.14` is an exact required dependency in the mod metadata (`0.2.7`). Targets are `SteamDrillItem` and `DieselToolItem`; re-check their signatures before changing the pin. |
| Weapons of Miracles × Extended Industrialization tool enchantment lookup | Same Weapons of Miracles call path reaches Extended Industrialization, an MI addon, so the identical unsafe dereference exists there. EI still builds its mode-based synthetic enchantments from a `RegistryLookup<Enchantment>` argument it never null-checks (re-checked on `1.16.5-1.21.1`: `includeEnchantment` / `getAllEnchantments` unchanged from `1.16.2-1.21.1`). Reported as `ElectricToolItem.includeEnchantment` NPE (`"lookup" is null`) on `CreativeModeInventoryScreen`. | Same non-null-preserving fallback as the MI fix, applied before each EI `getAllEnchantments` method runs: active server registry on the logical server, connected client level's registry on the client, otherwise leave null. | Both | EI `1.16.5-1.21.1` is an exact required dependency in the mod metadata (`0.2.2`). Targets are `ElectricToolItem` and `SteamChainsawItem`; re-check both signatures before changing the pin. |
| Epic Fight: BK's Armaments default-item pass × early attribute listeners | BK's Armaments (`er_animations`, re-checked on `6.1.1-neoforge`) injects at the head of Epic Fight's `CommonItemCapabilityProvider.addDefaultItems` via `AssemblyAssignmentMixin` and reads every item's attribute modifiers (attack damage / speed) to auto-assign movesets. That pass runs during the initial datapack reload, before a server, world, or SERVER config exists, so other mods' `ItemAttributeModifierEvent` listeners crash: Just Dire Things reads an unloaded SERVER config (`Cannot get config value before config is loaded`), and Weapons of Miracles reaches the Extended Industrialization null enchantment lookup. The dedicated server stops with "Failed to load datapacks". | `@WrapMethod` on `addDefaultItems` marks the pass (thread-local). Only while it is marked, `@WrapMethod` on NeoForge `CommonHooks.computeModifiedAttributes` catches a `RuntimeException` from the listeners, logs a WARN with the item id, and returns that item's base modifiers, so Armaments classifies it by its own attack damage and speed. Since `0.2.4` the same marked-pass fallback also wraps `EventHooks.getAllEnchantmentLevels` and returns the stack's stored enchantments: on a client joining a server, Armaments' `ItemStack.forEachModifier` call reaches Apothic Enchanting's `clamp` listener before its enchantment data has synced (`Cannot access enchantment information before it has been loaded!`), the Epic Fight datapack packet fails, and the client is kicked with "Network Protocol Error". Outside the pass nothing changes. NeoForge's event bus still logs each listener exception before it propagates. | Both | Armaments `6.1.1-neoforge` is an exact required dependency in the mod metadata (`0.2.9`). Targets are Epic Fight `CommonItemCapabilityProvider.addDefaultItems()`, NeoForge `CommonHooks.computeModifiedAttributes(ItemStack, ItemAttributeModifiers)`, and NeoForge `EventHooks.getAllEnchantmentLevels(ItemEnchantments, ItemStack, RegistryLookup)`; re-check all three before changing the pin. |
| Applied Industrialization × Modern Industrialization Jade tooltips | Applied Industrialization 1.4.4 (`aeind`) ships a required Mixin, `aeind.mixin.MachineComponentFluidsProviderMixin`, with a `@ModifyArg` on MI `MachineComponentProvider$Fluids.getGroups` targeting `addFluids(ViewGroup, List)`. MI 2.5.14 only has `addFluids(Map, List)`, so the injection finds 0 targets, the class fails to transform, and Jade logs `Error loading plugin` for `MIJadeClientPlugin` and `MIJadeCommonPlugin`: MI machines show no Jade tooltips. `AeindMixinConfigPlugin` only checks that Jade is present and has no toggle. | A MixinSquared `MixinCanceller`, registered from `LeylinesMixinPlugin.onLoad`, cancels that one Mixin before it is applied, so MI's Jade plugins load with MI's default fluid display. Trade-off: Applied Industrialization's filter that hid empty fluid slots in MI Jade tooltips no longer applies. MixinSquared `mixinsquared-neoforge` `[0.3.9,)` is bundled with JarJar, so it dedupes with copies from other mods. | Both | Cancels only when the Mixin class name matches and the loaded `aeind` version is exactly `1.4.4` (no dependency declared on `aeind`); MI is already pinned to `2.5.14`. Re-check the Mixin's `addFluids` target and MI's `Fluids.getGroups` before moving either version. |
| Replication creative tab × configuration-phase tab rebuild | Create Connected 1.3.3 syncs its config as a NeoForge configuration task (`create_connected:sync_config`), and its `FeatureToggle.refreshItemVisibility` rebuilds every creative tab from `CreativeModeTabs.CACHED_PARAMETERS` (only non-null after an earlier tab build in the same session, e.g. a rejoin). Replication 1.2.8's tab listener `Replication.lambda$initModules$16` calls `ReplicationRegistry.registryAccess()` to save a Replicator Motor stack into a blueprint. With no integrated server, that reads NeoForge `LogicalSidedProvider.CLIENTWORLD`, whose client supplier is `Optional.of(Minecraft.level)`. During configuration `level` is null (and `getConnection()` is null, since there is no player), so `Optional.of` throws a message-less NPE, the payload task fails, and Create Connected's client feature toggles may not apply. | `@WrapOperation` on that one `registryAccess()` call in the lambda. If it throws a `RuntimeException`, use the tab build's own `ItemDisplayParameters.holders()` from the event when it is a `RegistryAccess`; otherwise rethrow. Nothing changes when a level or server exists. The client's synced registries do not exist until configuration finishes, so the provider the tab rebuild is already using is the only live source. | Client | Optional dependency `replication` `[1.21.1-1.2.8]` (`0.2.4`). The plugin skips the Mixin unless Replication is loaded. The target is a synthetic lambda name: re-check `lambda$initModules$16` and its `registryAccess()` call with `javap` before moving the range. |
| Sodium `0.8.14-beta.2` `VertexBufferWriter.push` rename × pre-rename callers/implementers | Sodium `0.8.14-beta.2+mc1.21.1` renamed `VertexBufferWriter.push(MemoryStack, long, int, VertexFormat)` to `sodium$push(...)`. Flerovium `1.2.1` updated to `sodium$push`, while GeckolibBetterFPS `1.0.2`, Create Better FPS `1.1.5`, and Iceberg `1.3.2` still call or implement `push(...)`, causing `NoSuchMethodError` during GeckoLib entity rendering (`SodiumCubeRenderer.createVerticesOfQuad`). | An empty client marker interface Mixin on `VertexBufferWriter` triggers `LeylinesMixinPlugin.preApply`: if `sodium$push` exists and `push` is absent, it adds a `default void push(...)` forwarding to `sodium$push`, and turns abstract `sodium$push(...)` into a `default` forwarding to `push(...)` so both `sodium$push` implementers (Sodium) and `push` implementers (Iceberg) work. | Client | Optional dependency `sodium` `[0.8,0.9)` (`0.2.5`). The plugin skips the Mixin unless Sodium is loaded, and `preApply` is a no-op if `push` already exists (Sodium `0.8.13` or restored upstream). |
| Applied Construction Sticks (absorbed from MIT upstream `benbenlaw/Applied-Construction-Sticks` `1.2.1`) | Standalone `appliedsticks` jar needed a separate `AppliedSticksPlayerPickMixin` to stop synchronous `Player.pick()` chunk-gen stalls on every server `PlayerTick`, leaked `lastSentPositions` on disconnect, and added Shift tooltips to non-stick items carrying `ae2:wireless_link_target`. | Absorbed directly into `dev.leadandleylines.patches.appliedsticks` (loaded only when `ae2` and `constructionstick` are present). Checks `#constructionstick:construction_sticks` and `ae2:wireless_link_target` before `Player.pick()`, clears `lastSentPositions` on logout/stop and sends empty highlight clears, uses `MEStorage.extract(..., SIMULATE)` instead of `getAvailableStacks()`, scopes Shift tooltips strictly to `#constructionstick:construction_sticks`, and keeps client code behind `FMLEnvironment.dist.isClient()`. Preserves `tooltip.appliedsticks.*` keys and `ae2:wireless_link_target` component ID. | Both | Optional runtime guard on `ae2` and `constructionstick` (`0.2.15`). |
| Fluidium distant fluid-tick throttling (absorbed from MIT upstream `MCTeamPotato/Fluidium` `1.4.0`, drops `duplicationless`) | Standalone `fluidium` required `duplicationless` (46 classes, 11 global mixins including `BlockMixin`, `ItemMixin`, `AttributeMixin`, `EntityMixin`, `ReloadCommandMixin`) plus extra mixins on `Entity`, `ServerPlayer`, and `Fluid`. | Absorbed directly into `dev.leadandleylines.patches.fluid` + `FluidThrottleServerLevelMixin` using stock defaults (`HORIZONTAL_CHUNK_RADIUS = 2`, `VERTICAL_BLOCK_RANGE = 16`, `DELAY_CHANCE = 0.50F`). Tracks player chunk/Y anchors on `LevelTickEvent.Pre` + login/logout/dim-change/unload/stop (zero `Entity`/`ServerPlayer`/`Fluid` mixins) and exempts force-loaded chunks and FTB Chunks claims (`FtbChunksClaimGuard`). | Both | Optional runtime guard on `ftbchunks` (`0.2.15`). |
| TaCZ Pack Upgrader dual-format `recipes/` + `recipe/` crash | Dual-format TaCZ gun packs (e.g., `WaT-Fifth-Gate.zip` from `[TaCZ] Weapons and Tactics`) ship both legacy `data/*/recipes/` and native 1.21.1 `data/*/recipe/`. `taczpackupgrader` `2.1.3` (`Upgrader.upgradeRecipes`) blindly calls `Files.move(recipes, recipe)` and crashes mod construction with `FileAlreadyExistsException`. | `@WrapOperation` on `Files.move(Path, Path, CopyOption[])` inside `Upgrader.upgradeRecipes(Path)`: when both source and target are directories, merge any missing files/subdirectories from `recipes/` into `recipe/` (preserving native 1.21.1 entries already in `recipe/`) and remove the legacy `recipes/` directory; otherwise delegate directly to `Files.move`. | Both | Optional dependency `taczpackupgrader` `[2.1.3]` (`0.2.10`). The plugin skips the Mixin unless `taczpackupgrader` is loaded. Re-check `Upgrader.upgradeRecipes` before bumping `taczpackupgrader`. |
| Oversized `blocks.png-atlas` sprite downscaling | A handful of mods (both open-licensed and ARR, including `CelesTech`, `Superb Warfare`, `Infinity Gauntlet Core`, `Patako's Bosses`, `Kryzenth`, `Create: Cola Factory`, and `Point Blank`) ship `256px`–`2560px` block/item frames, pinning `blocks.png-atlas` at the macOS / OpenGL 4.1 `16384×16384` hard ceiling (~1.33 GB shaders OFF / ~2.66 GB ON). Also `rep_ae2_bridge` cancels `SpriteLoader.loadAndStitch()` at `HEAD` and calls `SpriteResourceLoader.create()` directly, so `0.2.11`'s `loadAndStitch` wrap was bypassed. | Client-only `@ModifyVariable` on `SpriteLoader.stitch(List<SpriteContents>, int, Executor)` at `HEAD` for `TextureAtlas.LOCATION_BLOCKS` only (`0.2.12`+): any plain `SpriteContents` frame larger than `leylines.maxBlockAtlasSpriteSize` (default `128` as of `0.2.13`; `<= 0` disables) with `min(w, h) > 32` (preserving skinny fluid/blade strips such as `16×512` and `32×1024`) is downscaled by the smallest power-of-2 factor using alpha-weighted box averaging per frame (no dark halos, no cross-frame animation bleed) and original `SpriteContents` is closed immediately before stitching. Logs one summary line on `stitch` return. | Client | Minecraft / NeoForge `SpriteLoader.stitch`. No third-party PNGs are modified or redistributed. |
| Kryzenth `2.0.1` `DEDICATED_SERVER` `LocalPlayer` crash | Common item class `com.kryzenth.royal.RoyalArmorItem.appendHoverText` references `Minecraft.getInstance().player` (`LocalPlayer`), crashing `DEDICATED_SERVER` during `RegisterEvent`. | Server-only marker Mixin triggers `LeylinesMixinPlugin.preApply` to stub `appendHoverText` with a bare `RETURN` on dedicated servers. Client and singleplayer tooltips stay untouched. | Server | Optional dependency `kryzenth` `[2.0.1]` (`0.2.13`). |
| Kryzenth `2.0.1` client `f_115291_` SRG field lookup | `com.kryzenth.client.BackArmorCapeLayer.install(PlayerRenderer)` passes hardcoded Forge 1.20.1 SRG field name `"f_115291_"` to `ObfuscationReflectionHelper.getPrivateValue`, crashing `EntityRenderersEvent$AddLayers` on NeoForge 1.21.1. | Client-only `@ModifyArg` on `ObfuscationReflectionHelper.getPrivateValue` index `2` replaces `"f_115291_"` with Mojmap `"layers"`. | Client | Optional dependency `kryzenth` `[2.0.1]` (`0.2.13`). |
| MoreCulling × ModernFix eager shape-cache reload stall | MoreCulling `1.0.11` iterates `Block.BLOCK_STATE_REGISTRY` calling `moreculling$initShapeCache()` on every resource reload, defeating ModernFix `dynamic_resources` (`2,131` `BlockStateModelLoader` warnings, `~25–29 s` reload stall, and extra live heap). | Client-only Mixin on `BlockBehaviour$BlockStateBase` (`priority = 1500`) turns external `moreculling$initShapeCache()` calls into cheap invalidations (`leylines$cullShapeReady = false`) and lazily initializes on first `moreculling$getFaceCullingShape()` query under per-state `synchronized` double-checked locking. | Client | Optional (`moreculling` loaded, `0.2.14`). |
| Patako's Bosses `1.3.24` `patakos_bosses.toml` rewrite loop | `dev.alberto.patakos_bosses.DivineMap.<clinit>` passes `List.of("botin.fijo")` instead of `List.of("botin", "fijo")` to `ModConfigSpec.Builder.defineListAllowEmpty`, causing `ConfigTracker` to treat `patakos_bosses.toml` as invalid and rewrite it every ~2 s on `FileWatcher` (`87×` during a 4-min boot). | Common `@ModifyArg` on `DivineMap.<clinit>` replaces `List.of("botin.fijo")` with `List.of("botin", "fijo")`. | Both | Optional (`patakos_bosses` loaded, `0.2.14`). |
| TaCZ Tactical Breaching `1.0.7` unloaded weapon-heat config & gunshot log spam | `ClientWeaponHeatHandler.tick()` calls `ENABLE_WEAPON_HEAT.get()` before checking `SPEC.isLoaded()`, and `DistantGunshotHandler.handleGunEvent()` hardcodes `LOGGER.info` lines per shot regardless of `distantGunshotDebugLogging`. | Client `@WrapOperation` returns `Boolean.FALSE` if `BallisticBlockConfig.SPEC` is unloaded; common `@WrapOperation` gates all 3 `LOGGER.info` overloads inside `handleGunEvent` behind `DistantGunshotHandler.debugEnabled()`. | Client / Both | Optional (`tacz_tactical_breaching` loaded, `0.2.14`). |
| Iris `blocks.png-atlas` specular PBR atlas VRAM cost | Only `220` sprites across 4 mods ship `_s.png` specular maps, forcing Iris to allocate an entire second `16384×8192` `specularAtlas` (`~682 MiB` VRAM/unified RAM) whenever shaders are enabled. | Client `@WrapOperation` on `AtlasPBRLoader.createPBRSprite` skips `PBRType.SPECULAR` for `TextureAtlas.LOCATION_BLOCKS` (`-Dleylines.skipBlocksSpecularAtlas=false` restores specular maps). | Client | Optional (`iris` loaded, `0.2.14`). |
| Singulo Arsenal `0.4.2` JEI null recipe result crash | On `ClientTickEvent.Post` after joining a world with JEI loaded, `ArsenalJeiPlugin.makesRailgun` (`ArsenalJeiPlugin.java:101`) calls `Recipe.getResultItem(HolderLookup.Provider).is(...)` with no null check, crashing the client when any modded recipe returns `null`. | Client `@WrapOperation` on `Recipe.getResultItem` inside `ArsenalJeiPlugin.makesRailgun` returns `ItemStack.EMPTY` when `original.call(...)` is `null`. | Client | Optional dependency `singulo_arsenal` `[0.4.2]` (`0.2.16`). |
| Mana Sub Zero `1.0.1` × Iron's Lib `2.5.0` Terrible Warlock armor crash | Rendering any Terrible Warlock piece (worn, or in a Tooltip Overhaul armor stand preview) constructs `TerribleWarlockArmorRenderer`, which uses `TransmogArmorRenderer$CapeBone`. Iron's Lib `2.5.0` has no such class; its `CapeBone` is private to `IronsLibArmorRenderer`. The client crashes with `NoClassDefFoundError`. | Client `@Inject` at `HEAD` of `TerribleWarlockArmorItem.supplyRenderer` returns a `TransmogArmorRenderer` with the same model and the same cape bone (`"cape"`, `0.5, 0.5, 0.5`), added through the current `withCapeBone(String, Vec3)`. The broken renderer class is never loaded. | Client | Optional dependency `mana_sub_zero` `[1.0.1]` (`0.2.19`). Retire when Mana Sub Zero ships a build for the current Iron's Lib API. |
| Create `6.0.10` contraption collision `mf.axis is null` crash | `ContinuousOBBCollider$ContinuousSeparationManifold.reset()` sets `axis` and `normalAxis` to `null`, and `separate()` only assigns them when the centre distance is non-zero. An entity centred exactly on a contraption block leaves them `null`, so `collideMany` throws an NPE and crashes the game ([Create #10278](https://github.com/Creators-of-Create/Create/issues/10278); `6.0.9` is unaffected, `6.0.10` is the newest 1.21.1 build). | Common `@Inject` at `TAIL` of `reset()` seeds both axes with `Vec3.ZERO`, so that step applies no push. | Both | Optional dependency `create` `[6.0.10]` (`0.2.17`). Retire once Create ships its own fix. |
| Just Dire Things `1.5.7` machine inventory dupe | `BaseMachineBlock.getDrops` saves the whole block entity, inventory included, into the dropped item when settings are not default, while `onRemove` also spills that inventory. Paths that collect drops before removing the block (explosions, `Level.destroyBlock`, Create drills) yield both copies ([JustDireThings #427](https://github.com/Direwolf20-MC/JustDireThings/issues/427)). Normal player mining removes the block first and is unaffected. | Common `@WrapOperation` on `CustomData.of` inside `getDrops` removes the `machine_handler`, `generator_item_handler`, and `generator_fluid_item_handler` attachments from the saved tag. Settings, filters, energy, and fluids stay on the item; contents only spill. Inventory Holder has its own `getDrops` and keeps its contents. | Both | Optional dependency `justdirethings` `[1.5.7]` (`0.2.17`). |
| Just Dire Things `1.5.7` Creature Catcher mob dupe | `CreatureCatcherEntity.captureMob` saves the mob into the item on impact but removes it from the world a few ticks later. A second catcher that hits it in that window captures it again, giving two copies of one mob. | Common `@Inject` at `TAIL` of `captureMob` discards the mob as soon as it is saved. The shrink animation reads the saved item. | Both | Optional dependency `justdirethings` `[1.5.7]` (`0.2.18`). |
| Just Dire Things `1.5.7` sensors ignore item filters | `FilterableBE.isEntityValidFilter` only understands spawn eggs and creature catchers, so a dropped item never matches an item filter; `SensorT1BE.isValidEntity` has no check for `LIVING`, so "Target All Living" also fires on items, arrows, and boats ([JustDireThings #414](https://github.com/Direwolf20-MC/JustDireThings/issues/414), unmerged [PR #490](https://github.com/Direwolf20-MC/JustDireThings/pull/490)). | Common `@Inject`s at `HEAD`: dropped items go through the machine's normal item filter, and `LIVING` requires a `LivingEntity`. The filter fix is in the shared method, so Clicker T2 and Block Swapper T2 follow it too. | Both | Optional dependency `justdirethings` `[1.5.7]` (`0.2.18`). Retire once PR #490 or an equivalent ships. |
| AE2 `19.2.20` / ExtendedAE `2.2.44` chunk loads during chunk unload (server hang with C2ME) | AE2's `notLoaded()` guard uses `hasChunkAt`, a ticket check that passes for chunks that are not FULL, and `AEBaseEntityBlock.getBlockEntity` loads the chunk for shape and collision queries. ExtendedAE's Assembler Matrix shape-updates its neighbours on every power change. During an unload these wait on a chunk load; C2ME unloads inside other loads, so the server thread can wait on itself forever ([AE2 #9030](https://github.com/AppliedEnergistics/Applied-Energistics-2/issues/9030), open). | `notLoaded()` and `getBlockEntity` check `getChunkNow`, which never loads; the matrix power update adds `UPDATE_KNOWN_SHAPE`. Adapted from CraftoriaCore (MIT). **Partial:** #9030 lists other paths (redstone reads from a grid split, addon listeners) that this does not cover. | Both | No version pin (`0.2.18`): the guards hold for any version that keeps `AEBaseBlockEntity.notLoaded`, `AEBaseEntityBlock.getBlockEntity`, and `TileAssemblerMatrixBase.updateSubType`. Applied only when `ae2` / `extendedae` are present. Re-check when updating either; retire once AE2 fixes #9030. |
| Just Dire Things `1.5.7` clickers never sweep | The clicker's fake player is teleported and never ticked, so it always counts as airborne and vanilla skips the sword sweep; Sweeping Edge does nothing ([PR #530](https://github.com/Direwolf20-MC/JustDireThings/pull/530), unmerged). | Common `@WrapOperation` on `attack` in `FakePlayerUtil.processUseEntity` marks the fake player as grounded. Swords now also hit mobs beside the target. | Both | Optional dependency `justdirethings` `[1.5.7]` (`0.2.18`). Retire once PR #530 or an equivalent ships. |
| Kryzenth `2.0.1` JEI plugin crash | `KryzenthJeiPlugin.mobInfo` calls `SpawnEggItem.getType(null)`, which 1.21.1 dereferences. JEI logs `Caught an error from mod plugin` and no mob info page is added. | Common `@WrapOperation` on that call passes `ItemStack.EMPTY`, which returns the egg's default mob. Registered as common only so a dedicated server can test it; the class is loaded by JEI alone. | Client | Optional dependency `kryzenth` `[2.0.1]` (`0.2.18`). |
| Ars Nouveau `5.14.0` × Ars Energistique `2.1.1-beta` ME Source Jar | `SourceUtil.canTakeSource` / `canGiveSource` only accept `SourceJarTile`. The ME Source Jar is a block entity implementing `ISourceCap`, so no Ars machine can draw from or fill it. | Common `@WrapOperation` on the existing `getBlockEntity` scan also adds any block entity that is an `ISourceCap`, through the `SourceCapTile` adapter. No extra block scan. Adapter adapted from CraftoriaCore (MIT). | Both | No version pin (`0.2.18`). Applied only when `ars_nouveau` is present; re-check when updating either mod. |
| NeoForge fake players crash `hasChannel` | A `FakePlayer` connection has no netty channel, so `NetworkRegistry.hasChannel` throws. Village Standing `1.11.1` calls it while an iron golem or villager is hurt, so a machine hitting one throws out of the damage code. | Common `@Inject` at the head of `hasChannel` answers `false` when the connection has no channel. Covers every mod that asks. | Both | No optional dependency (`0.2.18`). Retire once NeoForge null-checks the channel. |
| WorldWeaver `21.0.37` startup race | Better End and Better Nether write to `NumericProviderRegistry` from their constructors, which run in parallel on plain `HashMap`s. Startup occasionally fails with `Better End has failed to load correctly` / `ConcurrentModificationException`. | Common `@WrapOperation` builds that registry with a synchronized `register`. Better Nether bypasses the helper method, so the lock is on the registry. | Both | No version pin (`0.2.18`). Applied only when `wover` is present. |
| Armageddon `3.3.0` tool locks on machines | Each tool tier (and enchanted tools) stays useless until the player earns a Keeper boss advancement. Fake players never earn advancements, so machines could never use those tools. | Common `@Inject` at the head of the 24 tool-lock procedures skips `FakePlayer`s. Real players and Armageddon's ore locks are unchanged. Pack decision (2026-12-24): players can use machines to get past the tool locks. | Both | No version pin (`0.2.18`). Applied only when `armageddon_mod` is present; re-check the class list when updating it. |

### Resolved / removed fixes

- **Singulo JEI plugin × recipes with a null result (retired in `0.2.5`, 2026-11-28):** Singulo `0.20.0`–`0.21.0` called `ItemStack.isEmpty()` on `Recipe.getResultItem(HolderLookup.Provider)` in `SinguloJeiPlugin.registerRecipes` without a null check. `javap -p -c` on `Singulo-0.23.2-1.21.1N.jar` confirmed Singulo `0.23.2` now guards the call upstream (`ifnull` before `ItemStack.isEmpty()`), so `SinguloJeiNullRecipeResultMixin` and the `[0.20.0,0.22)` `singulo` dependency pin were removed in `0.2.5`.
- **Sophisticated Tactical Backpacks × TaCZ gun HUD (retired in `0.2.7`, 2026-12-06):** Military Backpack `2.1.0` injected at `RETURN` of TaCZ `GunHudOverlay.handleInventoryAmmo(ItemStack, Inventory)` (removed in TaCZ `1.2.0`). `javap -p -v -c` confirmed `militarybackpack-2.2.0.jar` (`GunHudOverlayMixin`) now wraps `ClientAmmoCount.getCached` inside `handleCacheCount` directly via `@WrapOperation`, so `TaczBackpackAmmoHudMixin`, the ASM rewrite in `LeylinesMixinPlugin`, and the optional `tacz`/`militarybackpack` bounds were removed in `0.2.7`.
- **CelesTech Holotableta wiki × null-result recipes (retired in `0.2.9`, 2026-12-21):** `javap -p -c` on `celestech-0.1.14-alpha-1.21.1-neoforge.jar` confirmed `RecetasWiki.resultado(Recipe<?>)` now checks `if (res == null) return ItemStack.EMPTY;` and catches `RuntimeException`, so `CelestechWikiNullRecipeResultMixin` and the optional `celestech` dependency were removed in `0.2.9`.
- **Vic's Point Blank × OmniSequence: Transfinite hotbar `@Redirect` conflict (retired in `0.2.9`, 2026-12-21):** `javap -v -p` on `omnisequence-transfinite-21.3.1.3.jar` confirmed `LanternClientInventoryMixin$HotbarKeys.lantern$select` switched from Sponge `@Redirect` to MixinExtras `@WrapOperation` on `Inventory.selected:I` in `Minecraft.handleKeybinds`, so `PointBlankHotbarCanceller` and `ClientPointBlankHotbarCompatMixin` were removed in `0.2.9`.
- **Applied Construction Sticks `Player.pick()` Mixin (retired in `0.2.15`, 2026-12-22):** Removed `AppliedSticksPlayerPickMixin`, its `LeylinesMixinPlugin` guard, and the optional `appliedsticks` TOML dependency after absorbing Applied Construction Sticks directly into `dev.leadandleylines.patches.appliedsticks` with the held-item check placed before `Player.pick()`.

Implementation:

- `src/main/java/dev/leadandleylines/patches/mixin/ModernIndustrializationEnchantmentLookupMixin.java` — server/common registry fallback.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientModernIndustrializationEnchantmentLookupMixin.java` — connected-client registry fallback.
- `src/main/java/dev/leadandleylines/patches/mixin/ExtendedIndustrializationEnchantmentLookupMixin.java` — server/common registry fallback for EI tools.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientExtendedIndustrializationEnchantmentLookupMixin.java` — connected-client registry fallback for EI tools.
- `src/main/java/dev/leadandleylines/patches/DefaultItemsPass.java` — thread-local marker and WARN log for the Epic Fight default-item pass.
- `src/main/java/dev/leadandleylines/patches/mixin/EpicFightDefaultItemsPassMixin.java` — marks Epic Fight's `addDefaultItems` pass.
- `src/main/java/dev/leadandleylines/patches/mixin/DefaultItemsPassAttributeFallbackMixin.java` — base-modifier fallback for listener failures during that pass.
- `src/main/java/dev/leadandleylines/patches/mixin/DefaultItemsPassEnchantmentFallbackMixin.java` — stored-enchantment fallback for enchantment-level listener failures during that pass.
- `src/main/java/dev/leadandleylines/patches/LeylinesMixinPlugin.java` — Mixin config plugin; registers MixinSquared cancellers, checks optional targets, and bridges Sodium `VertexBufferWriter`.
- `src/main/java/dev/leadandleylines/patches/AppliedIndustrializationJadeCanceller.java` — MixinSquared canceller for Applied Industrialization's stale MI Jade fluids Mixin, registered by that plugin.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientReplicationCreativeTabRegistryMixin.java` — tab-build registry fallback for Replication's creative tab listener.
- `src/main/java/dev/leadandleylines/patches/mixin/SodiumVertexBufferWriterCompatMixin.java` — empty client marker interface Mixin triggering the `VertexBufferWriter.push` ↔ `sodium$push` bridge.
- `src/main/java/dev/leadandleylines/patches/appliedsticks/` — absorbed Applied Construction Sticks AE2 wireless-link handler (`AppliedSticksAE2`), packet (`StickJobPacket`), server tick/cleanup events (`AppliedSticksServerEvents`), isolated client tooltip/highlight events (`AppliedSticksClient*`), and `src/main/resources/assets/leylines_patches/lang/en_us.json` (`tooltip.appliedsticks.*`).
- `src/main/java/dev/leadandleylines/patches/fluid/` — event-based distant fluid-tick anchor tracker (`FluidThrottleTracker`, includes `java -ea` self-check `main`) and guarded FTB Chunks claim check (`FtbChunksClaimGuard` / `FtbChunksClaimChecker`).
- `src/main/java/dev/leadandleylines/patches/mixin/FluidThrottleServerLevelMixin.java` — `@Inject` on `ServerLevel.tickFluid` rescheduling distant unclaimed/unforced fluid ticks at `50%` chance.
- `THIRD_PARTY_NOTICES.md` — MIT attributions for absorbed Applied Construction Sticks and Fluidium code.
- `src/main/java/dev/leadandleylines/patches/mixin/TaczPackUpgraderRecipeDirMixin.java` — `@WrapOperation` merging legacy `recipes/` into existing native 1.21.1 `recipe/` directories in TaCZ Pack Upgrader `Upgrader.upgradeRecipes`.
- `src/main/java/dev/leadandleylines/patches/BlockAtlasSpriteDownscaler.java` — pure-JDK alpha-weighted box-filter downscaler and power-of-2 scale factor helper (includes `java -ea` self-check `main`).
- `src/main/java/dev/leadandleylines/patches/mixin/ClientBlockAtlasSpriteCapMixin.java` — client-only `SpriteLoader` Mixin capping `blocks.png-atlas` frames to `<= 128px` (narrow-strip guard `<= 32px`, configurable via `-Dleylines.maxBlockAtlasSpriteSize`) and logging stitched dimensions.
- `src/main/java/dev/leadandleylines/patches/mixin/ServerKryzenthRoyalArmorMixin.java` — server-only marker Mixin triggering `LeylinesMixinPlugin.preApply` to stub `RoyalArmorItem.appendHoverText`.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientKryzenthCapeLayerMixin.java` — client-only `@ModifyArg` translating Kryzenth's hardcoded `"f_115291_"` field lookup to `"layers"`.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientMoreCullingLazyShapeCacheMixin.java` — client-only lazy initialization wrapper for MoreCulling's `moreculling$initShapeCache()` / `moreculling$getFaceCullingShape()`.
- `src/main/java/dev/leadandleylines/patches/mixin/PatakosBossesConfigPathMixin.java` — common `@ModifyArg` splitting `"botin.fijo"` into `List.of("botin", "fijo")` in `DivineMap.<clinit>`.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientTacticalBreachingHeatGuardMixin.java` — client-only `BallisticBlockConfig.SPEC.isLoaded()` guard on `ClientWeaponHeatHandler.tick()`.
- `src/main/java/dev/leadandleylines/patches/mixin/TacticalBreachingGunshotLogMixin.java` — common `@WrapOperation` gating `DistantGunshotHandler.handleGunEvent` `LOGGER.info` calls behind `debugEnabled()`.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientIrisSkipBlocksSpecularMixin.java` — client-only `@WrapOperation` skipping `SPECULAR` PBR sprite creation on `blocks.png-atlas` (override with `-Dleylines.skipBlocksSpecularAtlas=false`).
- `src/main/java/dev/leadandleylines/patches/mixin/ClientSinguloArsenalJeiNullResultMixin.java` — client-only `@WrapOperation` turning null `Recipe.getResultItem(...)` returns into `ItemStack.EMPTY` inside Singulo Arsenal `0.4.2`'s `ArsenalJeiPlugin.makesRailgun`.
- `src/main/java/dev/leadandleylines/patches/mixin/ClientManaSubZeroArmorRendererMixin.java` — client-only `@Inject` replacing the renderer Mana Sub Zero `1.0.1` supplies for Terrible Warlock armor with one built on Iron's Lib `2.5.0`'s current cape API.
- `src/main/java/dev/leadandleylines/patches/mixin/CreateCollisionAxisMixin.java` — common `@Inject` seeding `Vec3.ZERO` collision axes in Create's `ContinuousSeparationManifold.reset()`.
- `src/main/java/dev/leadandleylines/patches/mixin/JustDireThingsMachineDropMixin.java` — common `@WrapOperation` removing spilled inventories from the item Just Dire Things' `BaseMachineBlock.getDrops` creates.
- `src/main/java/dev/leadandleylines/patches/mixin/JustDireThingsCreatureCatcherMixin.java` — common `@Inject` discarding a mob as soon as a Creature Catcher saves it.
- `src/main/java/dev/leadandleylines/patches/mixin/JustDireThingsItemFilterMixin.java` — common interface `@Inject` sending dropped items through `FilterableBE`'s item filter.
- `src/main/java/dev/leadandleylines/patches/mixin/JustDireThingsSensorLivingMixin.java` — common `@Inject` limiting the sensor's `LIVING` target to `LivingEntity`.
- `src/main/java/dev/leadandleylines/patches/mixin/Ae2NotLoadedMixin.java`, `Ae2BlockEntityLookupMixin.java` — common guards so AE2 block updates and shape queries never load a chunk.
- `src/main/java/dev/leadandleylines/patches/mixin/ExtendedAeMatrixShapeUpdateMixin.java` — common `@ModifyArg` skipping neighbour shape updates on Assembler Matrix power changes.
- `src/main/java/dev/leadandleylines/patches/mixin/JustDireThingsClickerSweepMixin.java` — common `@WrapOperation` grounding the clicker's fake player before it attacks.
- `src/main/java/dev/leadandleylines/patches/mixin/KryzenthJeiMobInfoMixin.java` — `@WrapOperation` replacing the null stack in Kryzenth's JEI mob pages.
- `src/main/java/dev/leadandleylines/patches/mixin/ArsNouveauSourceCapMixin.java`, `SourceCapTile.java` — common `@WrapOperation` letting Ars machines use `ISourceCap` block entities.
- `src/main/java/dev/leadandleylines/patches/mixin/FakePlayerHasChannelMixin.java` — common `@Inject` answering `false` for connections without a channel.
- `src/main/java/dev/leadandleylines/patches/mixin/WoverNumericProviderRaceMixin.java` — common `@WrapOperation` making WorldWeaver's numeric provider registry thread-safe.
- `src/main/java/dev/leadandleylines/patches/mixin/ArmageddonMachineToolLockMixin.java` — common `@Inject` exempting fake players from Armageddon's tool locks.
- `src/main/resources/leylines_patches.mixins.json` — common and client Mixin registration.
- `src/main/resources/META-INF/neoforge.mods.toml` — Minecraft, NeoForge, and exact MI and EI version requirements.

### Regression checks

A successful Gradle build or clean server boot proves neither that Mixin applied to both targets nor that Creative Search no longer crashes. Validate in layers:

1. Build with `python3 scripts/build_patches.py --pack-root <path-to-pack-repository>`. Inspect the output for Mixin/refmap or target errors.
2. Run `python3 scripts/smoke_test.py` from the pack repository (the default is its full benchmark with an 8 GiB server heap). Confirm the server loads the patch, MI, and EI without an injection error.
3. With a client and dedicated server using the identical patch JAR, join the server, open Creative Search, and search for each affected item. Confirm the client remains connected and the creative item list populates.
4. Exercise the server-side path with every affected tool. From the server console, spawn zombies holding the items (the item names below match the current MI and EI pins):

   ```text
   : summon minecraft:zombie 0 100 0 {HandItems:[{id:"modern_industrialization:steam_mining_drill",Count:1b},{}],PersistenceRequired:1b}
   : summon minecraft:zombie 4 100 0 {HandItems:[{id:"modern_industrialization:diesel_mining_drill",Count:1b},{}],PersistenceRequired:1b}
   : summon minecraft:zombie 8 100 0 {HandItems:[{id:"extended_industrialization:electric_mining_drill",Count:1b},{}],PersistenceRequired:1b}
   : summon minecraft:zombie 12 100 0 {HandItems:[{id:"extended_industrialization:electric_chainsaw",Count:1b},{}],PersistenceRequired:1b}
   : summon minecraft:zombie 16 100 0 {HandItems:[{id:"extended_industrialization:steam_chainsaw",Count:1b},{}],PersistenceRequired:1b}
   : summon minecraft:zombie 20 100 0 {HandItems:[{id:"extended_industrialization:ultimate_laser_drill",Count:1b},{}],PersistenceRequired:1b}
   ```

   Confirm no null lookup exception appears in the server log and all six entities remain alive.
5. Confirm the Mixin actually reached the intended bytecode rather than only loading cleanly. Boot the dedicated server once with `-Dmixin.debug.export=true`, then inspect `.mixin.out/class/` for `aztech/modern_industrialization/items/SteamDrillItem.class`, `aztech/modern_industrialization/items/diesel_tools/DieselToolItem.class`, `net/swedz/extended_industrialization/item/ElectricToolItem.class`, and `net/swedz/extended_industrialization/item/SteamChainsawItem.class`. Use `javap -p -c` to confirm each `getAllEnchantments` begins with the injected `leylines$useServerLookupWhenMissing` call. This proves the server/common path only; the client Mixins are registered under `client` and do not load on a dedicated server.
6. Record exact client/server mod versions and the result in the PR or a dated regression note. Do not describe the client Creative Search check as passed until it has been manually performed; a server smoke test is not a substitute.

### Validation status — 2026-09-30

- Gradle build passed and the generated JAR contains the mod and Mixin metadata.
- The default 8 GiB full pack smoke-test benchmark passed for the MI fix. A separate boot with Mixin debug export confirmed the dedicated-server `SteamDrillItem` and `DieselToolItem` classes were transformed; `javap` confirmed both injected server lookup calls.
- The zombie-held-item server regression probe passed for both `modern_industrialization:steam_mining_drill` and `modern_industrialization:diesel_mining_drill` on MI 2.5.8 / WOM 2.0.178.
- Creative Search has not yet been manually tested from a matching client connected to the dedicated server. That client behavior remains **unverified**; do not mark the user-reported MI crash fully resolved until it passes.

### Validation status — 2026-09-30 (Extended Industrialization fix, `0.2.0`)

- Gradle build passed; the JAR ships `ExtendedIndustrializationEnchantmentLookupMixin` and `ClientExtendedIndustrializationEnchantmentLookupMixin`, and `neoforge.mods.toml` pins `extended_industrialization` to `[1.16.2-1.21.1]`.
- A dedicated-server boot with Mixin debug export confirmed `ElectricToolItem` and `SteamChainsawItem` were transformed alongside the two MI targets, and `javap` confirmed all four `getAllEnchantments` methods begin with the injected server lookup call. No Mixin or injection errors were logged.
- The zombie-held-item server regression probe passed for all six items (four EI tools plus both MI drills): every summon succeeded and the run logged zero `"lookup" is null` exceptions. Post-boot exceptions in that run were unrelated (Quantified's Vulkan probe on a headless server, and an outbound HTTP connect timeout).
- **Unverified:** the client Mixins never load on a dedicated server, so this build has not been shown to fix the reported client crash. Creative Search has not been manually tested from a matching client connected to the dedicated server while searching for the EI tools. Do not mark the EI crash resolved until that passes.

### Validation status — 2026-11-05 (pin move, `0.2.1`)

- No Mixin code change. `javap -s` confirmed `getAllEnchantments` descriptors for `SteamDrillItem`, `DieselToolItem`, `ElectricToolItem`, and `SteamChainsawItem` are identical between MI 2.5.8→2.5.12 and EI 1.16.2→1.16.5; neither release added a null-guard.
- Exact dependency pins moved to MI `2.5.12` and EI `1.16.5-1.21.1` so the pack can take those builds (and Tesseract 1.12.20, which requires MI `[2.5.12-, 2.6)`).
- Server smoke / Mixin debug export / zombie probe / Creative Search on the new pins: record results after the pack bump; do not treat this pin-only release as a client Creative Search verification.

### Validation status — 2026-11-20 (pin move, `0.2.2`)

- No Mixin code change. `javap -p -c -s` confirmed `SteamDrillItem` and `DieselToolItem` `getAllEnchantments` descriptors and method bodies are identical between MI 2.5.12 and 2.5.13; neither added a null-guard. EI stays on `1.16.5-1.21.1`, which accepts MI `[2.5.12, 2.6)` and Tesseract `[1.12.20, 1.13)`.
- Exact MI pin moved to `2.5.13` so the pack can take MI 2.5.13 and Tesseract 1.12.21 (which accepts MI `[2.5.12, 2.6)`).
- New fix: Armaments default-item pass fallback (see **Current fixes**), added after BK's Armaments 5.0.0 stopped the 2026-11-20 pack smoke test at datapack load (first in Just Dire Things' `BaseToggleableTool.getAbilities`, then in Extended Industrialization via Weapons of Miracles). Armaments `5.0.0-neoforge` is pinned exactly.
- Pack smoke test (default 8 GiB benchmark) passed with this JAR on NeoForge 21.1.267. The fallback logged base modifiers for 47 items (42 Just Dire Things, 2 Extended Industrialization, 2 Mekanism, 1 Modern Industrialization). Stack frames show `CommonHooks` wrapped by `leylines$baseModifiersWhenListenerFails`, and the MI/EI Mixins applied. No separate `-Dmixin.debug.export` boot was run for this release.
- Server smoke / Mixin debug export / zombie probe / Creative Search on the new MI pin: record results after the pack bump; this release is not a client Creative Search verification.

### Validation status — 2026-11-20 (TaCZ backpack ammo HUD, `0.2.3`)

- Reproduced on a Prism client with TaCZ `1.2.0-hotfix` and Military Backpack `2.1.0` on NeoForge 21.1.267: FATAL `Critical injection failure` for `militarybackpack.mixins.json:compat.tacz.GunHudOverlayMixin`, crash before the main menu. `javap` showed `GunHudOverlay` bytecode is identical in TaCZ 1.2.0 and 1.2.0-hotfix, so pack 0.2.6 and 0.2.7 clients are affected too.
- With `0.2.3`, the same client reached the main menu with no Mixin errors for `GunHudOverlay`. Military Backpack's `defaultRequire: 1` injector would fail loudly if it still missed its target.
- **Unverified:** in-game HUD count with ammo in a backpack that has the Ammo Reload Upgrade. The smoke test never loads this client Mixin.

### Validation status — 2026-11-20 (Armaments enchantment fallback, `0.2.4`)

- Reproduced from a Prism client log (pack 0.2.8, patches 0.2.3, Apothic Enchanting 1.6.4, Epic Fight 21.17.3.1, NeoForge 21.1.267): the first join to the dedicated server failed in `EpicFightClientBoundPayloadHandler.handleDataPack` → Armaments `assignUnconfiguredMeleeWeapons` → `ItemStack.forEachModifier` → `EventHooks.getAllEnchantmentLevels` → `ApothEnchEvents.clamp`, then "Network Protocol Error". The Placebo `enchanting_stats` sync arrived 5 s later; an immediate rejoin succeeded. No earlier client log had this error.
- `javap` on NeoForge 21.1.267 confirmed the `getAllEnchantmentLevels` descriptor. Gradle build passed.
- Prism client with this JAR (2026-11-21): the first join to the dedicated server stayed connected. The fallback logged 10 `Enchantment level event failed` WARNs, and 499 advancements loaded.
- Dedicated server boot (`smoke_test.py` work dir with this JAR swapped in) reached `Done` in 98.6 s and stopped cleanly with no injection error.
- The same release adds three fixes from the same client log:
  - **Applied Industrialization Jade canceller:** `javap` confirmed the stale `addFluids(ViewGroup, List)` target against MI 2.5.13. Applied Industrialization's CurseForge project and source repository are gone, and [MI #1422](https://github.com/AztechMC/Modern-Industrialization/issues/1422) was closed as not planned, so no upstream fix is coming.
  - **Singulo JEI null guard:** `javap` showed the same unguarded `getResultItem(...).isEmpty()` in Singulo 0.20.0 and 0.21.0.
  - **Replication tab registry fallback:** `javap` on NeoForge 21.1.267 showed `LogicalSidedProvider.CLIENTWORLD` returns `Optional.of(Minecraft.level)`, which throws an NPE while the client is still in the configuration phase.
- Gradle build passed, and the JAR nests `mixinsquared-neoforge-0.3.9`.
- Same client session:
  - `Cancelled mixin aeind.mixin.MachineComponentFluidsProviderMixin` was logged on both the client and the server, and neither MI Jade plugin logged `Error loading plugin`. With 0.2.3, the server logged that error for `MIJadeCommonPlugin`.
  - `singulo:jei` registered recipes with no plugin error, on both the join and the rejoin.
  - A disconnect and rejoin logged no `ReplicationRegistry` NPE and 0 `Failed to process a synchronized task` lines.
- **Unverified in game:** MI Jade tooltips and Singulo recipes were checked only in the logs, not on screen.

### Validation status — 2026-11-28 (CelesTech wiki guard & Singulo retirement, `0.2.5`)

- Retired `SinguloJeiNullRecipeResultMixin` and its `[0.20.0,0.22)` `singulo` pin after confirming via `javap` that `Singulo-0.23.2-1.21.1N.jar` now checks `ifnull` before `ItemStack.isEmpty()` in `SinguloJeiPlugin.registerRecipes`.
- `javap -p -c` on `celestech-0.1.9-alpha-1.21.1-neoforge.jar` confirmed `RecetasWiki.resultado(Recipe<?>)` signature matches `CelestechWikiNullRecipeResultMixin`.
- **Unverified in game:** client UI check for CelesTech's Holotableta wiki remains to be confirmed manually on the Prism client.
- Added `SodiumVertexBufferWriterCompatMixin` + `LeylinesMixinPlugin` interface bridge for Sodium `0.8.14-beta.2` (`push` ↔ `sodium$push`). Bytecode scan across all 591 pack jars confirmed GeckolibBetterFPS `1.0.2`, Create Better FPS `1.1.5`, and Iceberg `1.3.2` use `push`, while Flerovium `1.2.1` uses `sodium$push`. Client entity rendering remains to be confirmed manually on Prism.

### Validation status — 2026-12-06 (Point Blank × OmniSequence hotbar redirect, `0.2.6`)

- Reproduced on Prism client (pack `0.3.3`, Point Blank `2.2.0`, OmniSequence: Transfinite `21.3.0.8`, NeoForge `21.1.267`): `@Redirect conflict` on `Minecraft.handleKeybinds` (`Inventory.selected`) between `MinecraftHotbarSelectionMixin` and `LanternClientInventoryMixin$HotbarKeys` caused `Critical injection failure` crash during startup.
- Added `PointBlankHotbarCanceller` + `ClientPointBlankHotbarCompatMixin` (`@TargetHandler` + `@WrapOperation`).
- **Unverified in game:** client Prism launch and in-game hotbar swap behavior (Point Blank gun swap deferral + OmniSequence inventory lock) remain to be confirmed manually after Prism sync; the dedicated server smoke test never loads client mixins.

### Validation status — 2026-12-06 (MI `2.5.14` pin move & Military Backpack retirement, `0.2.7`)

- `javap -p -c` confirmed MI `2.5.14` `SteamDrillItem.getAllEnchantments`, `DieselToolItem.getAllEnchantments`, and `MachineComponentProvider$Fluids.getGroups` / `addFluids(Map, List)` are unchanged from `2.5.13`; moved exact MI pin to `[2.5.14]` so the pack can take MI `2.5.14` and Tesseract `1.12.24`.
- `javap -p -v -c` confirmed `militarybackpack-2.2.0.jar` updated `GunHudOverlayMixin` to `@WrapOperation` on `ClientAmmoCount.getCached` inside `handleCacheCount`; retired `TaczBackpackAmmoHudMixin` and its ASM stub.
- Server smoke test passed with `leylines-patches-0.2.7.jar` on NeoForge `21.1.267`. Client launch and Creative Search remain to be confirmed manually on Prism.

### Validation status — 2026-12-19 (Applied Construction Sticks tick pick guard, `0.2.8`)

- `javap -p -c` on `appliedsticks-1.21.1-1.2.1.jar` confirmed `ServerEvents.updateStickJob(PlayerTickEvent$Pre)` called `Player.pick(DFZ)` before checking `AEComponents.WIRELESS_LINK_TARGET` and `constructionstick:construction_sticks`; returning `null` hits the existing `else` branch (`lastSentPositions.remove(player)`).
- Gradle build passed (`leylines-patches-0.2.8.jar`, SHA-256 `3363d2058c6bfeeffe2edc716209dc7bfdcd14354e30bd8aaea11bc1f5ac54a7`).
- Dedicated-server smoke test (`--skip-bench --keep`) passed on NeoForge `21.1.267` with `552` server jars (`Done (33.606s)!`, total boot ~118.9 s, 0 Mixin injection errors).
- With `-Dmixin.debug.export=true`, `javap -p -c` on `.mixin.out/class/com/benbenlaw/appliedsticks/event/ServerEvents.class` confirmed `updateStickJob` calls `wrapOperation$lgm000$leylines_patches$leylines$skipPickWithoutLinkedConstructionStick` instead of directly invoking `Player.pick`, while preserving `lastSentPositions.remove(player)` on the else path and forwarding to `Player.pick` when holding an AE2-linked construction stick.
- **Unverified in game:** client preview rendering while holding an AE2-linked Construction Stick remains to be confirmed manually on Prism.

### Validation status — 2026-12-21 (Armaments 6.1.1 pin, NeoForge 21.1.268, & upstream retirements, `0.2.9`)

- Re-checked `er_animations-6.1.1-neoforge.jar`: `AssemblyAssignmentMixin` still hooks `CommonItemCapabilityProvider.addDefaultItems`, so `er_animations` pin moved to `[6.1.1-neoforge]`.
- Retired `CelestechWikiNullRecipeResultMixin` (upstream null/exception guard in `celestech 0.1.14-alpha`) and `PointBlankHotbarCanceller` + `ClientPointBlankHotbarCompatMixin` (`@WrapOperation` in `omnisequence-transfinite 21.3.1.3`).
- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.9.jar`, SHA-256 `96dab20e023f0eab00a984b6164b1a9d60d57f06219ac49c61593b3aee1485db`).
- Dedicated-server smoke test (`--skip-bench --keep`) passed on NeoForge `21.1.268` with `553` server jars (`Done (23.706s)!`, total boot ~94.8 s, 0 Mixin injection errors).
- **Unverified in game:** client launch with Sodium `0.8.15`, `Iceberg 1.3.3`, `TaCZ 1.2.0-hotfix2`, `celestech 0.1.14-alpha`, and `omnisequence-transfinite 21.3.1.3` remains to be confirmed manually on Prism.

### Validation status — 2026-12-21 (TaCZ Pack Upgrader dual-format recipe dir, `0.2.10`)

- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.10.jar`, SHA-256 `ec3ba89bcf11a749c3494176087561aa8708ce61cacd1f940289df2f8ba24030`).
- Dedicated-server smoke test (`--skip-bench --keep`) passed on NeoForge `21.1.268` with `565` server jars (`Done (27.131s)!`, 0 `taczpackupgrader` errors).
- Verified `WaT-Fifth-Gate+1.21.1.zip` (`14M`), `Destiny_GunPack_v1.6.0+1.21.1.zip` (`15M`), `1.21.1NeoForge-TACZ1.2.0-Arcana1.4.2-CCRP_1.1.7_hotfix4+1.21.1.zip` (`78M`), and `csplus-1.3.1-hotfix2+1.21.1.zip` (`2.7M`) all upgraded cleanly without `FileAlreadyExistsException`.

### Validation status — 2026-12-21 (`blocks.png-atlas` runtime sprite cap, `0.2.11`)

- Pure-JDK self-check (`javac` + `java -ea dev.leadandleylines.patches.BlockAtlasSpriteDownscaler`) passed: `2048×2048 -> 256×256` (`scale=8`), non-POT `1542×822 -> 192×102`, 2-frame `512×1024` animated strip with zero cross-frame bleed, and alpha-weighted edge preservation (1 opaque white + 3 transparent black -> alpha `64`, pure white RGB).
- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.11.jar`, SHA-256 `db671921ab8c6a2afad29a2c36ef6faeee647a234ff5efa31787c286f2f592b3`). `javap` verified `ClientBlockAtlasSpriteCapMixin` parameter lists match `SpriteLoader`.
- Dedicated-server smoke test (`--skip-bench --keep`) passed on NeoForge `21.1.268` with `576` server jars (`Done (31.095s)!`); confirmed `ClientBlockAtlasSpriteCapMixin` does not load on a dedicated server.
- **Unverified in game:** client launch on Prism to confirm `[leylines_patches] blocks atlas stitched at ...` log output and visual rendering of downscaled sprites (e.g., `CelesTech`, `Superb Warfare`, `Infinity Gauntlet Core`, `Patako's Bosses`).

### Validation status — 2026-12-21 (`SpriteLoader.stitch` hook fix, `0.2.12`)

- **Reproduced `0.2.11` bypass on Prism client:** `rep_ae2_bridge`'s `SpriteLoaderMixin` cancels `SpriteLoader.loadAndStitch()` at `HEAD` and invokes `SpriteResourceLoader.create()` directly, so `0.2.11` never intercepted `celestech:block/plataforma_lanzamiento` (`2560×2560`), causing `StitcherException`.
- Moved hook in `ClientBlockAtlasSpriteCapMixin` to `@ModifyVariable` on `SpriteLoader.stitch(List<SpriteContents>, int, Executor)` at `HEAD` (where every sprite enters, regardless of upstream `loadAndStitch` overrides).
- **Verified on Prism client (`leylines-patches-0.2.12.jar`, SHA-256 `c75bc161cf9e65e5c6f743ea6333cc15ceadbc31af4deac67e204e77506c8964`):**
  - `[leylines_patches] blocks atlas stitched at 16384x8192 (downscaled 468 sprites > 256px, saved ~172.8M frame px)`
  - `Created: 16384x8192x4 minecraft:textures/atlas/blocks.png-atlas` (halved from `16384×16384`)
  - Reached main menu (`Game took 223.798 seconds to start`) with zero `MixinApplyError`, `InvalidInjectionException`, `StitcherException`, or `FATAL` errors.
- **Unverified visually in world:** inspect downscaled `CelesTech`, `Superb Warfare`, `Infinity Gauntlet Core`, and `Patako's Bosses` sprites on screen.

### Validation status — 2026-12-21 (`128px` atlas cap, narrow-strip guard, & Kryzenth fixes, `0.2.13`)

- Pure-JDK self-check (`java -ea dev.leadandleylines.patches.BlockAtlasSpriteDownscaler`) passed: `2048×2048 -> 128×128`, `256×256 -> 128×128`, non-POT `1542×822 -> 96×51`, narrow-strip guards (`32×1024 -> scale=1`, `16×512 -> scale=1`), animated strip zero-bleed, and alpha-weighted edge RGB preservation.
- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.13.jar`, SHA-256 `a6ad5300064ac3c088c5808a70978fd95289c500601a7e64dfc24e7d74397a32`).
- **Dedicated-server smoke test (`--skip-bench --keep`):** passed with `579` server jars (`Done (27.252s)!`), `0` `RuntimeDistCleaner` crashes, and `0` `RegistryDataLoader` errors (paired with 5 `kryzenth` 1.21.1 JSON overrides in pack `lead-leylines-load-fixes`).
- **Real Prism client boot test (`673` mods):**
  - `[leylines_patches] blocks atlas stitched at 16384x8192 (downscaled 2006 sprites > 128px, saved ~280.7M frame px)`
  - `Created: 16384x8192x4 minecraft:textures/atlas/blocks.png-atlas`
  - Reached main menu (`Game took 230.391 seconds to start`) with zero `StitcherException`, `UnableToFindFieldException`, `MixinApplyError`, or `FATAL` errors.
- **Unverified visually in world:** inspect downscaled sprites and Kryzenth cape rendering in-game.

### Validation status — 2026-12-21 (MoreCulling lazy cache, Patako's config path, Tactical Breaching guards, Iris specular skip, `0.2.14`)

- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.14.jar`, SHA-256 `0ba4328056dd1c898dee47d2fc3f6ffbea196b265cef278b1b21371eaf8f8328`).
- **Dedicated-server smoke test (`dist/_smoke-test`, `java21_g1gc`):** passed (`Done (13.096s)!`, wall `117.4s`), `0` `MixinApplyError`/`InvalidInjectionException`, `0` `FATAL`, `0` `patakos_bosses.toml is not correct` warnings (clean `[botin]` → `fijo` generated with zero `.bak` files).
- **Real Prism client title-screen boot (`673` mods, `8192 MiB`, `8M` G1GC):**
  - `Game took 202.278 seconds to start` (down from **`230.391 s`** on `0.2.13`, **`-28.1 s` faster**).
  - `BlockStateModelLoader` warnings: **`0`** (down from **`2,131`**).
  - `patakos_bosses.toml is not correct` warnings: **`0`** (down from **`87`**).
  - `MixinApplyError` / `InvalidInjectionException` / `FATAL`: **`0`**.
  - Live heap after `jcmd GC.run`: **`6,634,755K` (`~6.33 GiB`)**.
- **Real Prism client singleplayer load (`673` mods, `10240 MiB`, `java21_g1gc`):**
  - Eliminated the `8192 MiB` Full GC thrashing wall (`4` Full GCs vs `55–61` at `8192 MiB`; `Check Engine: using 8772 MB of 10240 MB after loading`).
  - Overworld pipeline, `ChunkBuilder` (4 workers), `flywheel` (4 workers), and player login completed with `0` Mixin errors, `0` `FATAL`, `0` `BlockStateModelLoader` warnings, and `0` `patakos_bosses.toml` warnings.
- **Unverified visually in game:** shaders-ON Iris run (to confirm `ClientIrisSkipBlocksSpecularMixin` skips `specularAtlas` cleanly with no visual regressions) and dense-base culling / gunshot log suppression during active combat remain open.

### Validation status — 2026-12-22 (Absorb Applied Construction Sticks & Fluidium, retire `AppliedSticksPlayerPickMixin`, `0.2.15`)

- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.15.jar`, SHA-256 `e7de40f98e70b7992d9f0e5c367241ddca37ee4eb35ec561a63479022c996462`; registers `onRenderBlockHighlight` at `EventPriority.HIGH` so the blue AE2 preview runs before `constructionstick`'s `NORMAL` `RenderBlockPreview`).
- `java -ea` self-check passed for `dev.leadandleylines.patches.fluid.FluidThrottleTracker` (chunk/Y radius bounds, overlapping player range merging, dirty rebuild threshold).
- `javap -p -c` confirmed `ServerLevel.tickFluid` invokes `FluidState.tick(Level, BlockPos)` matching `FluidThrottleServerLevelMixin`.
- **Full dedicated-server smoke benchmark (`docs/smoke-runs/2026-12-22T163321Z.md`, `574` server jars):** passed (`Boot 126.1s`, `Spawn 490 ms`, `Pregen 18.2s`, `289` chunks, `15.911` CPS, `Mid-gen 20.0 TPS / 21.4 MSPT`, `Post-gen 20.0 TPS / 5.5 MSPT`, `0` Can't keep up, `0` `MixinApplyError`/`InvalidInjectionException`/`FATAL`/`NoClassDefFoundError`/`[RL FIX]`). Confirmed `Lead and Leylines Patches 0.2.15 (leylines_patches)` loaded and `taczruntimecompat`, `infected_ore_info`, `appliedsticks`, `fluidium`, `duplicationless` are absent.
- **Unverified in game:** client Prism test for AE2-linked Construction Stick Shift tooltip & blue preview highlight, client-side `infected_ore_info` Jade disguise, and Armageddon resource reload without `taczruntimecompat` (before deciding whether to drop `lead-leylines-armageddon-models`).

### Validation status — 2026-12-23 (Create collision axis guard and Just Dire Things machine dupe, `0.2.17`)

- Reproduced both bugs on `0.2.16` and re-ran the same throwaway probe mod on `0.2.17`, on dedicated servers with Create, Just Dire Things, MI, EI, BK's Armaments, and their dependencies.
- **Create:** `collideMany` with an entity centred on a block threw `Cannot read field "x" because "mf.axis" is null` on `0.2.16` and returns a zero response on `0.2.17`. 20,000 seeded ordinary collisions gave identical results on both versions.
- **Just Dire Things:** Block Breaker T1, Clicker T1, and both generators, each broken by `Level.destroyBlock`, Create's `BlockHelper.destroyBlock`, and an explosion, yielded two copies of one stored item on `0.2.16` and one on `0.2.17`. Machine settings stay on the dropped block. Player-order removal and Inventory Holder contents are unchanged.
- Full pack smoke test (boot plus pregen benchmark) passed with the `0.2.17` JAR swapped in on NeoForge `21.1.268`; no Mixin apply or injection errors. The probe gave the same passing results inside the full pack.

### Validation status — 2026-12-24 (AE2 unload guards, Creature Catcher dupe, sensor filters, `0.2.18`)

- Ran one throwaway probe mod on `0.2.17` and `0.2.18`, on dedicated servers with AE2, ExtendedAE, C2ME, Just Dire Things, and the required mods. Every case below failed on `0.2.17` and passed on `0.2.18`.
- **AE2 / ExtendedAE:** `notLoaded()` returned false for a ticketed chunk that was not FULL, a shape lookup loaded pending and unloaded chunks, and an Assembler Matrix power change loaded the neighbouring chunk. None load on `0.2.18`; lookups in loaded chunks are unchanged. The full C2ME server hang itself was not reproduced, only the chunk loads that cause it.
- **Creature Catcher:** two catchers hitting one pig gave two filled catchers, now one. Single capture and release still return one mob with its name.
- **Sensors T1/T2:** item allowlist and denylist now match, and `LIVING` ignores items, arrows, and boats but still sees pigs and villagers. Spawn egg filters are unchanged.
- **Clickers:** a sword attack hit only the target on `0.2.17` and also the neighbour on `0.2.18`; an axe still hits only the target.
- **Armageddon tool locks:** all 24 blocked a fake player before the exemption and none do after. All 24 still block an ordinary player, and the diamond ore lock still blocks fake players.
- **Fake players:** hitting an iron golem in the full pack threw from Village Standing before the `hasChannel` guard and damages it normally with it.
- **WorldWeaver race:** seen once in a full pack boot. 16000 registrations from eight threads corrupted the registry on `0.2.17` and were all correct on `0.2.18`.
- **Kryzenth JEI:** `mobInfo` threw after 0 pages on `0.2.17` and adds 117 on `0.2.18` (called through a stub `IRecipeRegistration`, not a client).
- **ME Source Jar:** on a live AE2 network Ars Nouveau found no jar on `0.2.17`. On `0.2.18` taking, giving, splitting a cost with a normal jar, and refunding a failed take all move the exact amount.
- Full pack smoke test (boot plus pregen benchmark) passed with the `0.2.18` JAR on NeoForge `21.1.268`; no Mixin apply or injection errors. The probe gave the same passing results inside the full pack. No client launch was run.
- **Pending live verification:** a client session with a moving Create contraption, and TNT beside a configured Block Breaker.

### Validation status — 2026-12-23 (Singulo Arsenal JEI null-result guard, `0.2.16`)

- Reproduced on Prism client (`crash-2026-12-22_23.01.33-client.txt`, `Singulo-Arsenal-0.4.2-1.21.1N.jar`): `NullPointerException` in `ArsenalJeiPlugin.makesRailgun:101` during `ClientTickEvent.Post` / `reconcile`. Confirmed `0.4.2` is the latest 1.21.1 NeoForge release on CurseForge (`1793647`).
- Gradle build passed on NeoForge `21.1.268` (`leylines-patches-0.2.16.jar`, SHA-256 `2887921e4c7cd791b56661fab86583b258d6b931b67d67f940944dbb833a8052`).
- **Pending live verification:** real Prism client boot into `BenchWorld` past JEI load (to confirm `ClientSinguloArsenalJeiNullResultMixin` prevents the `ArsenalJeiPlugin` crash).

### Validation status — 2026-12-25 (Mana Sub Zero Terrible Warlock armor renderer, `0.2.19`)

- Reported on a Prism client (`crash-2026-12-25_03.50.25-client.txt`): `NoClassDefFoundError: TransmogArmorRenderer$CapeBone` while Tooltip Overhaul drew an armor stand preview over the JEI recipe screen. `1.0.1` is the newest Mana Sub Zero on CurseForge.
- A scan of every installed mod JAR found `TerribleWarlockArmorRenderer` as the only user of the missing class. The Abyssal Warlock renderer does not use it.
- Gradle build passed on NeoForge `21.1.268`, compiled against the pack's pinned Mana Sub Zero, Iron's Lib, Iron's Spells, Ace's Spell Utils, and GeckoLib files.
- **Pending live verification:** on a client, hover each Terrible Warlock piece in JEI, then wear the full set in third person and confirm the armor and cape render. No client or server launch was run.

## Adding a future fix

Before writing code:

1. Reproduce the issue on the current pack, or preserve a precise crash/log and minimal reproduction. Record the trigger, stack frame, affected side(s), and exact versions.
2. Check the affected mod's current release, issue tracker, configuration/data hooks, and available compatible fixes. Do not add a patch merely because two mods sound like likely suspects.
3. State why the patch belongs here, the behavior it changes, and the compatibility boundary. Ask for approval before broadening the module's role or introducing an invasive, behavior-changing workaround.
4. Decide whether it is client-only, server-only, or both. For gameplay behavior used in singleplayer and multiplayer, keep both sides in parity unless there is a tested reason not to.

Implementation rules:

- Prefer one small class/Mixin per independent issue, with a descriptive name. Avoid a central all-mods hook or generic interception framework.
- Guard optional mod targets with the appropriate optional-target pattern, and add explicit dependency/version metadata only when the code truly requires those classes or bytecode signatures. Pin narrowly when method semantics are version-specific.
- Use the live level/server registry or service that owns the data. Do not substitute static registries for data-driven registries, and do not silently swallow exceptions or change unrelated behavior.
- Keep client classes in client-only Mixins; dedicated-server loading must not resolve client-only classes.
- Explain non-obvious injection points and fallback semantics in code only where needed. Put diagnosis, alternatives, version matrix, and regression details here.
- Do not commit generated JAR files, Gradle caches, instance folders, or downloaded third-party JARs. `build/` and `.gradle/` are local build output.
- Add a row to **Current fixes** for every shipped tweak, documenting trigger, cause, exact target method/resource, behavior, side, and dependency/version boundary. Update regression steps and checks. Keep resolved/removed fixes in a dated history section rather than deleting the rationale.

## Build

Requirements: Java 21 and Gradle 8 or newer. The build needs the Minecraft and NeoForge versions from the pack's `pack/pack.toml`. When the pack repository is checked out beside this repository, the script can read it automatically; otherwise pass `--pack-root` explicitly. Alternatively, supply `--minecraft-version` and `--neoforge-version`.

From this repository's root:

```sh
python3 scripts/build_patches.py --pack-root ../Lead-and-Leylines
```

The script builds `build/libs/leylines-patches-X.Y.Z.jar` using `VERSION`, prints its SHA-256, and can also update the packwiz manifest if given `--pack-manifest`:

```sh
python3 scripts/build_patches.py \
  --pack-root ../Lead-and-Leylines \
  --pack-manifest ../Lead-and-Leylines/pack/mods/leylines-patches.pw.toml
```

After changing the manifest, run `packwiz refresh` from the pack repository's `pack/` directory. The manifest uses `side = "both"` so server and client/singleplayer installations use identical bytes. The manifest URL points at a versioned release asset, so it becomes downloadable only after that artifact has been published.

## Artifact publication

Patch artifacts use immutable prerelease tags `patches-vX.Y.Z`, separate from the pack's `vX.Y.Z` releases. After the patch change is merged to this repository's clean, up-to-date `main`, set `GH_TOKEN` in the environment (or a gitignored root `.env`) and run:

```sh
python3 scripts/publish_patches.py
```

The publisher requires a clean `main` that exactly matches GitHub, verifies the artifact against its version, and refuses to replace different bytes at an existing release tag. A pre-existing tag/release that does not match the immutable artifact is a hard error; increment `VERSION` for new bytes. Never publish an artifact from a feature branch. Keep mod-browser release channels limited to pack tags `vX.Y.Z`.
