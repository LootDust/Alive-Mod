# Alive

**English** | [简体中文](docs/README-zh.md)

A hardcore survival framework for Minecraft 1.21.1 on NeoForge.

Alive extends the vanilla survival model — health, hunger, saturation and air — into a set of modular, data-driven systems: stamina, body temperature, thirst and hydration, nutrition, blood volume, body-part health, bleeding and infection, blood pressure and blood oxygen.

Every module can be toggled globally or per entity. Its numbers are defined by datapacks, its behaviour can be overridden from KubeJS at runtime, and Java/KJS APIs are exposed so other mods can feed in their own resources (mana, parkour stamina) or environment systems (Sable's sub-levels, high-altitude cold and low pressure).

Alive ships mechanisms, APIs and a conservative example datapack — not gameplay content. Balance and style are left to modpacks.

## Features

- **Modular** — every module is toggled independently and configured per entity.
- **Data-driven** — modules, presets, body-part layouts, environmental effects and damage rules are all defined by datapacks.
- **Expression engine** — numeric curves are composite expressions modelled on vanilla density functions, evaluated against per-tick snapshots and deterministic.
- **Overridable** — environment sampling, module evaluation and HUD all expose both Java and KubeJS paths.
- **Vitality model** — vanilla health is the overall vitality; modules affect it indirectly through vitality pressure, and death is still decided by vanilla.
- **Conservative by default** — core modules work out of the box; advanced systems are disabled and only ship as examples.

## Building

```bash
./gradlew build
```

Artifacts are written to `build/libs/`. Development requires JDK 21.

## Documentation

Design documents live in [`docs/`](docs/). Start with [`docs/README.md`](docs/README.md) (English index) or [`docs/README-zh.md`](docs/README-zh.md) (简体中文).

## License

- Project code: GNU General Public License v3.0, see [`LICENSE`](LICENSE).
- Parts derived from the NeoForged MDK template: MIT, see [`TEMPLATE_LICENSE.txt`](TEMPLATE_LICENSE.txt).
