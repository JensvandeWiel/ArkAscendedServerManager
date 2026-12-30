# Tables and Class Catalogs

The **Tables** tab provides structured editors for ARK: Survival Ascended INI table entries so you do not have to hand-write complex comma-separated or nested INI strings.

![Tables tab showing structured editors and catalog buttons](docs_server_tables.png)

## Searchable Class Catalogs

Where a table expects a creature, engram, item, or resource class name, you can open the built-in class picker to search the generated ASA catalog.

- Catalogs are generated from the ASA wiki and legacy game data, excluding `PrimitivePlus` and `PGM`.
- Entries are tagged with ASA availability (`asa=yes` or `asa=unknown`).
- **Free-text input is always allowed**, so you can enter modded or custom class names even if they are not listed in the catalog.

## What You Can Edit

Depending on the section inside the **Tables** tab, you can configure:

- **Creatures** (spawn weights, NPC replacements, class multipliers)
- **Engrams** (auto-unlocks and engram overrides)
- **Items & Stacks** (stack size overrides and item multipliers)
- **Resources & Misc** (resource multipliers, teleport entries, and other repeated struct settings)

> Table editors round-trip through **inisaur** alongside the rest of `Game.ini`, keeping your custom or mod-added lines intact.
{style="note"}
