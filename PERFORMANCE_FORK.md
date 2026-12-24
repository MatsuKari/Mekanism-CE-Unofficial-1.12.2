# Performance fork by MatsuKari

Based on [Mekanism CE Unofficial 1.12.2](https://github.com/sddsd2332/Mekanism-CE-Unofficial-1.12.2) 10.0.5.222
(commit `824618403`). All licenses, authors and credits of the original project still apply, see [LICENSE.md](LICENSE.md).
No blocks, items, recipes or config options were removed, and worlds from 10.0.5.222 keep working.

## Multiblocks

- Casings of a formed structure that have nothing to do no longer run a full update every tick (boiler, turbine, dynamic
  tank, induction matrix). One casing per structure does the work.
- The structure is validated once per scan and not once per corner, and all casings share the result of a failed scan.
  Before, every casing repeated the whole scan while a part of the structure was in an unloaded chunk.
- Neighbor notifications that cannot change the structure (pipes, cables, redstone outside of it) do not trigger a scan.
- Contents are encoded to NBT when they are saved and not every tick.
- Inner blocks (coils, condensers, dispersers, cells, providers, fuel assemblies, control rods, superheating elements) have
  a minimal tick.
- Heat exchange skips sides without a neighbor or temperature difference.
- Large structures no longer miss their contents, blades or state on the client after joining: requests above the limit of
  512 per tick are answered in the next ticks and not dropped.

## QIO

- Fixed the server crash caused by QIO services that were left behind by a crashed or stopped server (#215).
- Reduced the memory used by the recipe catalog of the workbench.
- The dashboard caches sorting, names and search results (#205, #195).
- Item names that throw an exception no longer crash the dashboard (#211).
- Importers and exporters support redstone control, and the redstone adapter shows whether it emits a signal (#212).
- The redstone adapter only counts items again after the stored contents changed.

## Other fixes

- Works with old versions of Flux Networks again by falling back to Forge Energy (#216).
- Missing fluid and gas textures no longer crash the GUI (#202).
