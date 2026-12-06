# RainyNexus  (by Rainy)

Paper 26.3 / Java 25. One plugin, two modules.

## Crates
- Virtual keys (keys.yml), roulette animation, preview GUI (left-click block).
- Edit `plugins/RainyNexus/crates.yml`. `/crate reload` applies it.
- Only the crate with `allow-spawners: true` may give spawners. Any other crate, item, or
  command that mentions a spawner is skipped at load with a console warning.
- Commands: `/crate give <player> <crate> [n]`, `/crate set <crate>` (look at block),
  `/crate remove`, `/crate list`, `/crate preview <crate>`, `/crate reload`, `/keys`.

## Holograms
- Floating text above crate blocks. Set in config.yml (`holograms:`), per-crate override with `hologram:` in crates.yml.
- Not saved to the world. Rebuilt on start, reload, and chunk load.
- `mode: armor-stand` is Bedrock-safe. `text-display` looks better on Java.

## Rank editor (needs LuckPerms)
- `/rankeditor` opens the GUI. `/rankeditor setup` creates member..owner and links `default` to `member`.
- Edits go through the LuckPerms API. LuckPerms stays the permission engine.
- Node `*`, `luckperms.*`, `rainynexus.ranks.*` need `rainynexus.ranks.dangerous`.
- Every change is logged to console as `[RankEditor]`.

## Build
GitHub Actions: push, then download the `RainyNexus` artifact.
Local: `mvn package` with JDK 25. Bump `paper-api` in pom.xml for newer Paper builds.

## Permissions
rainynexus.crates.use (default true), rainynexus.crates.admin, rainynexus.ranks.editor, rainynexus.ranks.dangerous
