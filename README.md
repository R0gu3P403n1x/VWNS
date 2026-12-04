# Village Waystone Name Sync (`vwns`)

A NeoForge 1.21.1 mod for Minecraft that automatically names nearby Waystones to match the area/village name when a player enters an area tracked by **Areas** and **Random Village Names**.

## Features

* **Area-Driven Naming:** Listens to `AreaEnterEvent` from *Areas* and uses the resolved area name, anchor/sign coordinates, and radius.
* **Surface-Aware Waystone Selection:** Searches within the configured search radius (or the area's radius if larger) and prioritizes exposed/surface Waystones above ground before falling back to any matching Waystone in range.
* **Respects Player-Named Waystones:** Skips Waystones that already have a custom player-assigned name unless configured to overwrite existing names.
* **Persistent World State:** Tracks processed area origins in world `SavedData` (`vwns_state`) so re-entering an already synced village does not re-trigger unnecessary updates.

## Requirements & Compatibility

* **Minecraft:** `1.21.1`
* **Mod Loader:** NeoForge (`21.1+`)
* **Required Dependencies:**
  * **Areas** (`7.0+`)
  * **Waystones** (`21.1+`)
  * **Collective** (required by *Areas* / *Random Village Names*)

## Configuration

`VWNS` registers a common configuration (`vwns-common.toml`) supporting:

* **Waystone Search Radius:** Base radius around the area origin used to locate candidate Waystones.
* **Overwrite Existing Waystone Name:** Whether generated/non-generated named Waystones can be renamed when `overwriteExistingWaystoneName` is enabled.

## Author

* **Phoenix Alexander** — Rogue Phoenix Games
