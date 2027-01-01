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

## Multiblock interaction (10.0.5.2222)

- Right-clicking any block on the shell of a formed structure opens its screen, including structural glass, reactor glass,
  the laser focus matrix, ports and evaporation blocks. The distance check uses the clicked block, not the controller.
- The particles shown when a structure forms appear again on the largest turbine and fission reactor.

## Backported from Mekanism 10 (10.0.5.2222)

Code, models, textures and sounds come from [Mekanism](https://github.com/mekanism/Mekanism) (MIT license), adapted to 1.12.2.

- Pigment extractor, pigment mixer, painting machine, the 16 pigments and the dye base, with JEI pages.
  - Lapis lazuli, bone meal, cocoa beans and ink sacs give 256 mB like any other dye, because they are the dyes in 1.12.
    The higher amounts of Mekanism 10 would multiply them for free.
  - Painting a carpet takes 256 mB as in current versions of Mekanism. Version 10.1 took 32 mB and gave 128 mB back.
- Missing crusher, enrichment chamber and combiner recipes for items that exist in 1.12.2. Existing recipes were not changed.
- The antiprotonic nucleosynthesizer uses the antimatter amounts and times of Mekanism 10, and has its other recipes for
  items that exist in 1.12.2. The recipes that only this mod has are still there.
- The polonium per antimatter and the energy of the SPS are now config options.

## Larger tanks of the Solar Neutron Activator (10.0.5.2236)

- The input tank holds 200,000 mB and the output tank 20,000 mB, both held 10,000 mB (the size in V10). Interfaces of AE2 only push a pattern when all of it fits, so one with 100,000 mB of nuclear waste for 10,000 mB of polonium was never sent, and a few mB left in the tank also stopped one with 10,000 mB.

## Turbine production as before (10.0.5.2235)

- The turbine makes 100 J per mB of steam again (new option `TurbineEnergyPerSteam`), and its steam flow is back to the values before 10.0.5.2231. The largest turbine makes 220.8 MRF per tick again, not 44.16 MRF. Config files changed by 10.0.5.2231 to 10.0.5.2234 are put back once, values changed by hand stay.
- This differs from Mekanism 10 on purpose. The boiler and the fission reactor keep the heat values of V10 (`MaxEnergyPerSteam=10`), so the same heat gives ten times the energy it gives in V10.
- A full energy buffer still does not stop the steam.

## Faster laser amplifiers (10.0.5.2234)

- A laser that points at a Laser Amplifier sends up to 2,500,000 J (1,000,000 FE) per tick more into it, as far as it has the power. Before, a laser only sent 5,000 J (2,000 FE) per tick, and 400,000,000 FE took one laser almost three hours. The energy is taken from the laser, nothing is free.
- Digging speed, damage and all other targets of a laser stay the same. The energy storage of the laser is larger, to keep up.
- Config option `LaserAmplifierCharging` in the usage category, 0 turns it off.

## Gas machines in the interface terminals of AE2 (10.0.5.2233)

- AE2 names an interface after the machine it faces, but only looks for item inventories. Interfaces (also dual, trio and other interfaces that use the AE2 code) at a side that only takes gas or fluid were listed as "Nothing". They now have the name of the machine in the Interface Terminal, the Wireless Interface Terminal and the Wireless Universal Terminal.
- Only the result for "no machine found" in `DualityInterface.getTermName` is changed, names that AE2 or other mods already found stay the same.
- ExtendedAE for 1.12.2 up to 1.6.1 hides the dual and trio interfaces from these terminals, this needs its 1.7.0.

## Turbine blades and boiler heat (10.0.5.2232)

- The blades of a turbine turn whenever steam flows. A flow below 0.1% of the maximum was not sent to the client, and slightly higher ones were too slow to see. The slowest rotation is now 2% of the full speed (V10 has no such minimum, it stops the turbine at low flow).
- The rotation belongs to the turbine that is drawn. Before, a shared map was cleared when a structure formed again or a world unloaded, and the blades stopped until the flow changed.
- Fixes the rotation of rotors that do not know their position yet (not a number), and one that restarted with every update.
- Config files made before July 2026 kept `SuperheatingHeatTransfer=10000` and `MaxEnergyPerSteam=100`, with which a superheating element boils 20 mB/t instead of the 320000 mB/t of V10. Both are updated once if they still have the old default.

## Outputs of multiblocks (10.0.5.2231)

- Import buses of AE2 and its addons sleep when a port offers nothing for a moment, for example while the structure is not formed, and only wake up when a neighbor changes. Ports of the fission reactor, boiler and SPS now tell their neighbors when the mode changes, and again (after 1 to 20 seconds) while nobody takes the output.
- A valve that touches a valve of another structure remembered that it accepts nothing, so a boiler never filled a turbine that formed after it. That a block of this mod accepts nothing is no longer remembered.
- Steam passes through a pipe network up to 4 (basic, advanced) or 16 times (elite, ultimate) per tick, which is what tubes of the same tier carry in V10. Other fluids and the capacity do not change.
- The turbine follows V10: twice the steam flow (config values that still have the old default are updated once), and a full energy buffer does not stop the steam.
- The Radioactive Waste Barrel can be emptied from the outside like in V10.
- Adds the missing texts of the boiler gauges and other screens.

## Contents of multiblocks with shaders and Entity Culling (10.0.5.2230)

- With shader packs on Demonica, steam, water and gases in the boiler, turbine, dynamic tank and thermal evaporation plant are
  translucent and use the light of the world. Before, they were opaque and as bright as a lamp.
- With the mod Entity Culling, the contents of a multiblock no longer disappear while the one casing that draws them is hidden
  behind other blocks. This also applies to the glowing fuel assemblies, the turbine blades and the plasma of the fusion reactor.
- The option `GazeCullingTracking` no longer hides the contents of fission reactors with reactor glass.

## Contents of the fission reactor (10.0.5.2229)

- A formed fission reactor shows its contents like in Mekanism V10: the fuel assemblies glow while fuel burns, the cold
  coolant rises with its fill level, and the hot coolant or steam fills the reactor and gets denser. It works with water,
  sodium and unstable dimensional gas. Before, nothing was drawn inside of the reactor.
- With shader packs that are loaded through the API of Iris (Demonica), the fuel assemblies shine and stay visible through
  the coolant. Tested with Complementary Unbound r5.10.1 with and without Euphoria Patches 1.11.8.
- The server sends the positions of the fuel assemblies to the clients, so both sides need this version.

## Both gases of the electrolytic separator through one side (10.0.5.2227)

- The gas side configuration of the electrolytic separator has a new option, Output, next to Output (1) and Output (2). A
  side set to it pushes both gases. Several sides can use any mix of the three.
- The tiered electrolytic separators of MekanismCeU-MoreMachine have the option too since 10.0.5.2228, without changes to
  that mod.
- Placed separators and new ones keep Output (1) and Output (2) as their default sides.
- A pressurized tube carries one gas at a time, so connect such a side to something that takes both, like a dual, trio or
  gas interface.

## Gas into dual interfaces (10.0.5.2226)

- The dual interface of AE2 Fluid Crafting, as a block or on a cable, now accepts gas when Mekanism Energistics is
  installed. Machines with a gas output side facing it, and pressurized tubes, push gas straight into the ME network.
- The network must be powered and have a gas storage cell with room. Nothing is lost when it is not: the gas stays in the
  machine.
- Gas can only go in. The trio interface and the gas interface keep their own behavior.

## Unstable dimensional gas as a coolant (10.0.5.2225)

- Fission reactors accept unstable dimensional gas like sodium and turn it into superheated unstable dimensional gas. The
  boiler turns that back into the normal gas, so the loop loses nothing.
- Each mB carries ten times the heat of sodium, in the reactor and in the boiler. `UnstableDimensionalThermalEnthalpy` in
  the config changes both at once.
- A reactor or boiler holds one gas coolant at a time. To change it, empty the tanks of the other one first.

## Backported from Mekanism 10 and later (10.0.5.2224)

- Using a configurator on a block of an unfinished multiblock tells what is wrong with it and where: dynamic tank, boiler,
  induction matrix, thermal evaporation plant, turbine, fission reactor, fusion reactor and SPS. It works on casings, ports,
  valves, controllers and glass, in every mode except rotate, and while not sneaking.
  - The texts are the ones of Mekanism 10, in its translations. Missing blocks, extra blocks that touch the structure and
    a wrong size have their own texts, as Mekanism 10 says nothing about them or calls them an invalid block.
  - The checks that decide whether a structure forms did not change.

## Backported from Mekanism 10 and later (10.0.5.2223)

- Block of fluorite and block of bio fuel. The bio fuel block counts as nine bio fuel in the metallurgic infuser and the
  bio generator, and burns in a furnace. Bio fuel itself burns in a furnace too.
- Personal barrel. It faces all six directions, opens with a block above it, and opens from the hand like the personal
  chest. The recipe uses wooden slabs, because 1.12 has no barrel.
- Soul surfer unit for the MekaSuit boots, up to three. Soul sand no longer slows the wearer down and is faster than other
  blocks. 1.12 has no Soul Speed enchantment, so the unit does the work of the enchantment itself.
- The Supercritical Phase Shifter multiblock works as in Mekanism 10 and is no longer marked as work in progress.
  - Antimatter is made from polonium in this multiblock only. The recipe of the single block shifter and the reaction chamber
    recipe with cosmic matter are off, `AlternativeAntimatter` in the config brings them back. Single blocks that were already
    placed keep working.
  - Output ports eject everything into the block in front of them and take no energy. Input ports store 1 GJ, which is also
    what they can hand over per tick (`SPSPortEnergyCapacity`). The output tank has its own option (`SPSOutputTankCapacity`).
  - Comparators next to a port show the polonium level, and computers can read a port and change its mode.
  - The core, the orbiting particles and the arcs are visible. They were drawn with the light inside of a solid block, so black.
  - A configurator used on an unfinished structure tells which block is wrong or that a coil has no port.
  - The current hurts everything between the coils, armour does not help. Pigs, villagers and creepers that survive are
    changed as if struck by lightning, with the three hidden advancements. The mooshroom one is missing, as 1.12 has no brown
    mooshroom.
  - JEI lists the SPS as the source of antimatter. The recipe was registered with antimatter as an input.
  - Connected textures work on the ports, and also on the input and output modes of the boiler valve.
- Robit skins, with the window to choose them in the main screen of the robit. The skin stays on the item. The allay costume
  is available from the start, because the advancement that unlocks it does not exist in 1.12.
  - The robit models are "Model by CyanideX" and "Model by CyanideX, Modified by agnor99". The credits are in the files under
    `assets/mekanism/models/robit`.

## Coolant gauges of the boiler (10.0.5.2237)

- The two coolant gauges of the boiler screen use the limits of the coolant tanks. They used the limits of the water and
  steam tanks, so the heated coolant looked full at 1/16 and the cooled coolant at 62.5% of the real limit. Only the
  screen was wrong, the tanks already accepted gas up to the real limit.

## Steam flow of the turbine and glass of the SPS (10.0.5.2238)

- The turbine takes and condenses as much steam as in Mekanism 10, twice as much as before. The energy did not change: the
  steam that made the maximum before still makes it, and steam above that only turns into water. The new option
  `TurbineSteamFlowMultiplier` (2) sets how much more steam it takes, 1 is the previous flow.
- The SPS accepts Reactor Glass as well as Structural Glass, like in Mekanism 10.
- The SPS notices by itself when a block in its middle was the last thing that kept it from forming.
- Placing or breaking Reactor Glass that only touches other glass updates the fission reactor and the SPS.

## Storage buses on the QIO dashboard (10.0.5.2239)

- The ME Storage Bus, the ME Fluid Storage Bus and the ME Gas Storage Bus (Mekanism Energistics) use the QIO frequency of a
  dashboard when they are placed on its back, like Applied Mekanistics does for Mekanism 10. Before, this needed
  MekanismCeu-AE-Upgrade, and without it an ME network did not see the QIO at all. The code comes from that mod, see
  [LICENSE.md](LICENSE.md). With both mods installed, the dashboard is still only counted once.
- A bus that was placed before the dashboard had a frequency works as soon as the frequency is chosen.
- The security of the dashboard and of the frequency applies to the owner of the ME network.

## Essentia storage bus on the QIO dashboard (10.0.5.2240)

- The Essentia Storage Bus of Thaumic Energistics uses the essentia drives of MekanismCeu-QIO-Storage in the same way. The
  bus itself has to look for other storages, which the fork of Thaumic Energistics by MatsuKari does since version 2.8.1.
