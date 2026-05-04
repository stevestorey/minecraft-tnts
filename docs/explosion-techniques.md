# Explosion techniques

Notes on how a custom `PrimedTnt.explode()` can implement effects, with
the tradeoffs we've already hit.

## Two paths

### 1. Use the vanilla algorithm

```java
this.level().explode(this,
    Explosion.getDefaultDamageSource(this.level(), this), null,
    x, y, z, power, false, Level.ExplosionInteraction.TNT);
```

- Casts a 16³ ray grid, walks each ray ~0.3 blocks at a time up to
  `~power × 1.3` blocks, subtracting per-block explosion resistance.
- Crater is irregular (looks "natural").
- Hurts entities, optionally sets fires, fires `ExplosionEvent.Detonate`
  (good hook for shape-based mutation of `affectedBlocks`).
- **Cost is roughly quadratic in `power`** — power 400 takes seconds,
  power 4000 risks freezing the game.

Use this when you want vanilla-feeling craters or want to participate
in the explosion event pipeline.

### 2. Skip the algorithm; do your own block sweep

This is what `PrimedMegaTnt` does. Iterate a bounding cube around the
entity, keep blocks inside a squared-distance sphere, write air directly:

```java
server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
```

Performance is **linear in volume** and ~100× faster than the vanilla
algorithm at large radii because:

- No raycasting; one squared-distance compare per block.
- `Block.UPDATE_CLIENTS` (flag `2`) skips neighbour-update cascades.
  Neighbour updates are what makes vanilla huge explosions slow —
  every removed block re-checks every redstone/falling/water neighbour.
- Pure flag-2 leaves no drops, no fire, no entity damage; bring those
  in deliberately if you want them.

## Filtering "unbreakable" blocks cheaply

For the sphere sweep we don't have an `Explosion` instance, so the
NeoForge-preferred `getExplosionResistance(state, level, pos, explosion)`
overload doesn't apply. The deprecated no-arg form is fine here as a
coarse threshold:

```java
@SuppressWarnings("deprecation")
if (state.getBlock().getExplosionResistance() >= 1200.0F) continue;
```

Reference resistances (vanilla):

| Block | Resistance |
|---|---|
| Stone, dirt, wood | < 10 |
| Obsidian | 1200 |
| Ancient debris | 1200 |
| Reinforced deepslate | 1200 |
| Bedrock, barrier, command block, end portal frame | very large / infinity |

So `>= 1200.0F` lets a "mega" explosion eat obsidian and ancient debris
but spares bedrock and the various unbreakables. Tune per variant.

## World bounds

Skip Y outside `server.getMinY()` … `server.getMaxY()` (inclusive). The
build height is dimension-specific (overworld is wider than the Nether),
so always read it off the level rather than hard-coding −64/319.

## Sound + particle

For server-driven detonation, both have to be sent explicitly:

```java
server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 1, 0, 0, 0, 0);
server.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
        4.0F, (1.0F + (server.random.nextFloat() - server.random.nextFloat()) * 0.2F) * 0.7F);
```

`SoundEvents.GENERIC_EXPLODE` is a `Holder<SoundEvent>` in 1.21.x;
`Level.playSound` accepts both holder and raw forms. The pitch
randomisation expression above is what vanilla uses for TNT —
keep it for sonic consistency.

## When you might want entity damage / knockback

Roughly:

```java
AABB box = new AABB(cx - r, cy - r, cz - r, cx + r, cy + r, cz + r);
for (Entity ent : server.getEntities(this, box)) {
    double d = ent.position().distanceToSqr(cx, cy, cz);
    if (d > r * r) continue;
    // hurt + push
}
```

Not done yet for Mega TNT — easy to layer on if a variant calls for it.

## What this rules out (for now)

- **`ExplosionEvent.Detonate` listeners**: bypassing the vanilla path
  means no event fires, so other mods listening for explosions won't
  see Mega TNT detonate. Acceptable for a singleplayer mod; revisit if
  we ever want compatibility with mods like Create's deployer dust or
  similar.
- **Drops / loot**: nothing is dropped. To restore drops we'd need to
  call `state.getDrops(...)` per block and spawn item entities — at
  113k blocks that defeats the speed advantage. A deliberate tradeoff.
