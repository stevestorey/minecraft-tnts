# Charlotte's TNT — Claude notes

A NeoForge mod adding TNT variants. Bootstrapped from the official MDK template
[`MDK-1.21.11-ModDevGradle`](https://github.com/NeoForgeMDKs/MDK-1.21.11-ModDevGradle).

## Stack

- **Minecraft:** 1.21.11
- **NeoForge:** 21.11.42
- **Java:** 21 (toolchain pinned in `build.gradle`)
- **Gradle plugin:** `net.neoforged.moddev` (ModDevGradle), not NeoGradle
- **Mod ID:** `charlottetnt`, group `dev.stevestorey.charlottetnt`
- **Singleplayer-focused** (dedicated server compatibility not a goal)

## Common commands

```
./gradlew runClient   # launches dev Minecraft client with the mod loaded
./gradlew build       # produces build/libs/charlottetnt-<version>.jar
./gradlew runServer   # dedicated dev server (we don't actively support this)
```

First `runClient` is slow (decompiles MC, sets up assets). Subsequent runs are fast.

## Project layout

```
src/main/java/dev/stevestorey/charlottetnt/
  CharlotteTnt.java               # main mod class — all DeferredRegister entries live here
  CharlotteTntClient.java         # @Mod(dist = CLIENT) — entity renderers etc
  block/                          # custom *TntBlock subclasses
  entity/                         # custom Primed*Tnt subclasses
src/main/resources/assets/charlottetnt/
  blockstates/<id>.json
  models/block/<id>.json
  items/<id>.json                 # NEW format (1.21.4+), see below
  lang/en_us.json
src/main/templates/META-INF/neoforge.mods.toml   # gets ${var} expanded by generateModMetadata task
```

## Non-obvious things specific to MC 1.21.11 / NeoForge 21.11

### Mojang names: `ResourceLocation` → `Identifier`

In de-obfuscated 1.21.11, `net.minecraft.resources.ResourceLocation` is
**`net.minecraft.resources.Identifier`**. Use `Identifier.fromNamespaceAndPath(...)`.
Older tutorials and StackOverflow answers will say `ResourceLocation` — translate.

### Block registration: `registerBlock`, not `register`

`DeferredRegister.Blocks` requires `Block.Properties` to have its registry ID
set. Use the helper that does this for you:

```java
BLOCKS.registerBlock("mega_tnt", MegaTntBlock::new,
    () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TNT));
```

The `Supplier<Properties>` form is the current non-deprecated overload (the
3-arg `(name, factory, Properties)` overload is `@Deprecated(forRemoval=true)`).

If you call the plain `BLOCKS.register("name", () -> new MyBlock(...))` instead,
the game *will compile and start*, then crash when the creative tab is
indexed with:

```
NullPointerException: Trying to access unbound value: ResourceKey[minecraft:block / charlottetnt:mega_tnt]
```

### Item models live in `assets/<ns>/items/<id>.json`

Since 1.21.4 the old `assets/<ns>/models/item/<id>.json` is gone. Format:

```json
{ "model": { "type": "minecraft:model", "model": "charlottetnt:block/mega_tnt" } }
```

The blockstate + block-model files still live where they always did.

### `PrimedTnt` is hostile to subclassing

- Its second constructor `(Level, x, y, z, owner)` hardcodes
  `EntityType.TNT`, so subclasses can't reuse it. Provide your own
  factory using the `(EntityType, Level)` super constructor and set fuse /
  position / motion manually.
- `explosionPower` is **private with no setter** — override `explode()`
  to call `level().explode(...)` with your own power, or skip vanilla
  entirely (see `docs/explosion-techniques.md`). Mega TNT now does the
  latter — its `explode()` is a custom block-sphere sweep, not a vanilla
  explosion.
- `owner` is also private with no setter, so subclasses lose kill credit
  unless you bring in reflection or an access transformer. We've punted
  on this for now.

### `TntBlock.codec()` returns concrete `MapCodec<TntBlock>`

It's not `MapCodec<? extends TntBlock>`, so Java generics block subclasses
from overriding with `MapCodec<MyTntBlock>`. Just **don't override `codec()`**
on TNT subclasses — vanilla's codec is fine for blocks registered via
`DeferredRegister`.

### Renderer registration

`event.registerEntityRenderer(MY_ENTITY_TYPE.get(), TntRenderer::new)` works
for any `PrimedTnt` subclass thanks to `EntityType<? extends T>` in the
event's signature. Reusing vanilla's `TntRenderer` is fine until we want
visually distinct primed entities.

## Adding a new TNT variant — pattern

1. New `FooTntBlock extends TntBlock` overriding `onCaughtFire` and
   `wasExploded` to spawn `PrimedFooTnt` instead of `PrimedTnt`.
2. New `PrimedFooTnt extends PrimedTnt` with custom `explode()` and a
   static `spawn(...)` factory.
3. In `CharlotteTnt`:
   - `BLOCKS.registerBlock("foo_tnt", FooTntBlock::new, () -> Properties.ofFullCopy(Blocks.TNT))`
   - `ITEMS.registerSimpleBlockItem(FOO_TNT)`
   - `ENTITY_TYPES.register("primed_foo_tnt", () -> EntityType.Builder.of(...).build(ResourceKey...))`
   - Add `FOO_TNT_ITEM.get()` to the creative tab `displayItems`.
4. In `CharlotteTntClient.onRegisterRenderers`, add a renderer line.
5. Resources: `blockstates/foo_tnt.json`, `models/block/foo_tnt.json`,
   `items/foo_tnt.json`, lang entries `block.charlottetnt.foo_tnt` and
   `entity.charlottetnt.primed_foo_tnt`.

If we end up with several variants the obvious refactor is a base
`AbstractCharlotteTntBlock` parameterised on a `Supplier<? extends PrimedTnt>`
factory — but premature so far.

## Where to look in NeoForge sources

The userdev artifact ships full sources. Useful when an API has changed:

```
build/moddev/artifacts/neoforge-21.11.42-sources.jar
```

`unzip -p ... net/minecraft/world/level/block/TntBlock.java` etc. Vanilla MC
client resources for reference (e.g. how vanilla TNT's blockstate/model JSONs
are structured):

```
~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.11_client.jar
```

## Deeper notes

- [`docs/explosion-techniques.md`](docs/explosion-techniques.md) —
  vanilla `level().explode(...)` vs. custom block-sphere sweeps,
  performance tradeoffs, the `Block.UPDATE_CLIENTS` trick, unbreakable
  filtering thresholds, and sound/particle conventions.

## Things deliberately not done yet

- **Custom textures** — Mega TNT currently reuses `minecraft:block/tnt_*`
  textures so it's visually identical to vanilla.
- **Data generators** — blockstate/model/item JSONs are hand-written. Fine
  at this scale.
- **Owner attribution on primed entity** — see `PrimedTnt` note above.
- **Model-explosion design** — deferred until we've shipped a couple of
  variants and the entity → `level().explode(...)` flow is concrete.
