# tf-mixins
An [Ignite](https://github.com/vectrix-space/ignite) mixin mod for the TotalFreedom server that targets oversized item and NBT data.

This project was first started in June 2026 to combat "crash items" that were being used to take down our server, TotalFreedom, which is a free-OP server on which every player is given the highest level of permissions.  Naturally, this allows for players to create items with [custom data](https://minecraft.wiki/w/Data_component_format/custom_data) that can sometimes result in "unexpected" server behvior, to say the least.

Since then, we have expanded to checking items as they arrive, so most bad items are refused before the server ever has to save them to disk. 
Most importantly, this allows us to enforce reasonable caps on item data at a low level without hindering custom items from being enjoyed by players on the server.

Thanks to [amyavi](https://github.com/amyavi/) and [kaboomserver](https://github.com/amyavi/) for their collection of server tweaks, [papermixins](https://github.com/kaboomserver/papermixins).  This server mod was designed to be used in conjunction with *papermixins*, which targets e.g. command and projectile exploits.

Thanks to our Developer [luke560](https://github.com/luke560) (shroomp) for patching this mod for Paper 26.3.

## Table of contents
1. [Compatibility](#compatibility)
2. [Download](#download)
3. [Compiling](#compiling)
4. [Configuration and usage](#configuration-and-usage)
   - [Startup flags (optional)](#startup-flags-optional)
   - [Default configuration](#default-configuration)
   - [Example log message](#example-log-message)
5. [List of mixins](#list-of-mixins)
   - [Disk I/O limits](#disk-io-limits-disk-feature-disk-limits)
   - [Count limits](#count-limits-count-always-on)
   - [Item size limits](#item-size-limits-item)
      - [Containers](#containers-always-on)
      - [Player data](#player-data-feature-player-guard)
      - [Entity data](#entity-data-feature-entity-save-guard)
      - [Save context](#save-context-always-on)
      - [Cached data](#cached-data-always-on)
    - [Decode limits](#decode-limits-codec-feature-decode-limits)
    - [Packet data limits](#packet-data-limits-network)
      - [Network data packets](#network-data-packets-feature-network-limits)
      - [Creative inventory packets](#creative-inventory-packets-feature-creative-guard)
    - [Log data limits](#log-data-limits-logging-feature-log-limits)
    - [Miscellaneous fixes](#miscellaneous-fixes-fix-feature-live-inventory-holder)
6. [Patched exploits/behaviors](#patched-exploitsbehaviors)
    - [Bad files on disk ("bricked" chunk data)](#log-and-error-message-bombs)
	- [Log and error message bombs](#bad-files-on-disk-bricked-chunk-data)
	- [Slow decoding](#slow-decoding)
	- [Oversized items](#oversized-items)
	- [Bad items from modded clients](#bad-items-from-modded-clients)
7. [Contributing](#contributing)
8. [Comments](#comments)

## Compatibility
As of current, tf-mixins is compatible with Paper 26.3 and Java 25 or newer. 
Forks of Paper may work, but they are untested. 
TotalFreedom uses version 1.2.1 of the Ignite mod loader (bundles Sponge Mixin 0.8.7).

**This mod will most definitely *not* work with newer versions of Minecraft unless compiled for it.** 
Every injection must find its target (`defaultRequire: 1`) so the server will fail at startup with a mixin error if a newer server software uses different methods. 
This mod may also conflict with other mixin mods that patch the same methods (e.g. `ContainerHelper.saveAllItems`, `TagValueOutput.store` or `ServerGamePacketListenerImpl.handleSetCreativeModeSlot`). 
Most mods, such as *papermixins*, do not patch any of the same methods, and so they should not conflict.

## Download
To download the tf-mixin mod, you may obtain a working binary file through [Releases](https://github.com/tfreedomorg/tf-mixins/releases).

## Compiling
The build uses Gradle with the Shadow plugin and compiles against a Mojang-mapped Paper server binary file ("jar"). 
The binary file is written to `build/libs/tf-mixins-1.0.0.jar`. 
By default, the build looks for the Paper jar in the `paperweight-userdev` cache.  To use a specific binary file instead:
```bash
gradle build -PpaperServerJar=/path/to/paper-server.jar
```

## Configuration and usage
After installing Ignite on the Paper server and placing the tf-mixins jar in the `mods/` folder of your server's root directory, you may start the server. 
On first start, the mod will create `config/tf-mixins.properties` and should log:
   ```
   tf-mixins: wrote default settings to config/tf-mixins.properties; all defaults
   ```
The config file holds a switch for each of the mixins and some of the numerical limits that they enforce. 
Settings are read once at startup, so you must restart the server for any config changes to take effect.

### Startup flags (optional)
In lieu of the config file, you may also use your server's startup flags to define config values. 
Each value comes from the first of these that is set:
1. A startup flag: `-Dtfm.feature.<name>=false` for a feature, `-Dtfm.nbt.<key>=N` for a limit
2. The config file value
3. The mod default value

On startup, one log line lists every setting that differs from its default and where it came from, for example:
```
tf-mixins: settings from config/tf-mixins.properties; changed: creative-guard=false (file), max-snbt-chars=2048 (-D)
```
Do note that values that are not valid (not a whole number or out of range) and unknown keys are logged as warnings and ignored.

### Default configuration

All features are on by default.  Setting one to `false` stops its mixins from being applied at all.  The container guard (the `count/` mixins and most of `item/`) can't be turned off.

```yaml
# tf-mixins settings.
#
# Note: A startup flag overrides this file: -Dtfm.feature.<name>=false, -Dtfm.nbt.<key>=N.
#
# ---
# FEATURES (boolean): controls whether certain mixins are applied.
# The core container-item guard (chests, shulkers, barrels, hoppers, ...) is always on.
# ---

# Limits NBT read from disk (player files, chunks, saved data) to prevent loading a bad file.
disk-limits=true

# Limits on registry sets (#tag lists such as can_break) and component maps while items
# are decoded (prevents item "time bombs").
decode-limits=true

# Caps on list and registry-set sizes in item data received from clients.
network-limits=true

# Encodes every item a creative-mode client sets in its inventory and refuses (and logs)
# the ones over the item limits before they reach the inventory.
creative-guard=true

# Per-item checks when player inventories and ender chests are saved: an oversized item
# is left out of the player file (and logged) instead of stalling the save.
player-guard=true

# Per-item checks for items saved by entities and single-item blocks (dropped items,
# item frames, armor stands, mob equipment, villager trades, jukeboxes, lecterns, ...).
entity-save-guard=true

# Truncates NBT text and decode-problem messages written to the log, so a bomb cannot
# hang the server while its error message is built.
log-limits=true

# Makes Inventory#getHolder() for block inventories return the live block instead of a
# snapshot, which re-saves the whole container on every call (plugins call it per click).
live-inventory-holder=true

# ---
# LIMITS (integer): the commented value is the default. Remove the # and change the number to
# override it. Every limit must be at least 1.
# ---
# Disk I/O limits
# ---

# Max uncompressed bytes in one NBT file read from disk. Default is vanilla's 100 MiB.
#disk-quota-bytes=104857600

# Max nesting depth of NBT read from disk. Vanilla allows 512.
#max-disk-depth=128

# Max entries in one NBT list read from disk.
#max-list-entries=32768

# Max keys in one NBT compound read from disk.
#max-compound-entries=8192

# Max total tags in one NBT tree written to disk. A normal player file has a few thousand.
#max-tags=5000000

# ---
# Item decode limits (registry sets also network-limits)
# ---

# Max entries in one registry set (#tag list) such as can_place_on or can_break.
#max-registry-set-entries=512

# Max keys in one component map (such as custom_data) while decoding.
#max-dfu-map-entries=1024

# ---
# Item saves (containers always; players with player-guard; entities with entity-save-guard)
# ---

# Max NBT tags in the items of one container (chest, shulker, ...), counted on load/save.
#max-container-nbt-tags=65536

# Max milliseconds to save one container item. Applies to container block entities only.
#max-container-encode-millis=50

# Max NBT tags one item may produce on its own when saved.
#max-item-nbt-tags=32768

# Max depth of items inside items (e.g. shulker in bundle in bundle ...).
#max-item-nesting-depth=24

# Max items inside one item, counting every level.
#max-nested-items=4096

# ---
# Network limits
# ---

# Max entries in one list or map in item data received from a client.
#max-network-collection=65536

# ---
# Log output limits
# ---

# Max characters of NBT text written to the log.
#max-snbt-chars=1024

# Max list or compound entries shown in NBT text written to the log.
#max-snbt-elements=64

# Max characters of one decode-problem message written to the log.
#max-problem-desc-chars=512
```

The defaults sit well above anything a legitimate item needs: a shulker box holding 27 full bundles is under 10,000 tags and 2,000 nested items.  Anarchy-style servers may want a lower `disk-quota-bytes`, such as 8 MiB (`8388608`).

### Example log message
When an item is refused, the mod tries to log as much data about its container placement. 
Log messages sent by the mod are rate limited in order to prevent flooding. 
```
tf-mixins: removed 1 oversized item(s) from <block and position>: slot 1 minecraft:firework_rocket (over 32768 tags by itself)
tf-mixins: left minecraft:firework_rocket ('Item') out of the save of <entity and position> (over 32768 tags by itself)
tf-mixins: refused a creative-inventory item from <player> for slot 7: minecraft:firework_rocket (over 32768 tags by itself)
```

## List of mixins
This mod has 33 mixins (grouped by folder under `mixin/`).  Each one is named after the class it patches, so `NbtIoMixin` patches `NbtIo`.

### Disk I/O limits (`disk/`, feature `disk-limits`)
Protects the server from reading bad files that are already on disk, which would otherwise "brick" chunks or player files so they can't be loaded without freezing the server or running it out of memory.

* **NbtIoMixin** - Limits NBT file reads by a size and depth budget.  Limits writes by size.
* **PlayerDataStorageMixin** - Limits player file reads, same as above.
* **SavedDataStorageMixin** - Limits saved data file reads (e.g. maps, raids, scoreboards).
* **RegionFileStorageMixin** - Limits reads of chunk data from region files.
* **ListTagTypeMixin** - Cancels an NBT list read from disk as soon as its length is over `max-list-entries`, before any of its entries are read.
* **CompoundTagTypeMixin** - Cancels an NBT compound read from disk once it has more than `max-compound-entries` keys.
* **MoonriseChunkIOTaskMixin** - A chunk that fails one of these limits is logged as one line instead of a stack trace (prevents log flooding).

### Count limits (`count/`, always on)
Counts the work done while an item is saved: every tag created or copied, plus a clock.  The save is stopped as soon as a limit is passed.  This measures the actual size of nested items as they're saved instead of guessing, and the item size limits below depend on it.

* **CompoundTagMixin** - Counts every `put` and copy on a compound while an item is saved, until a limit is passed.  Copies are counted by size, so raw NBT such as `custom_data` can't hide from the count.
* **ListTagMixin** - Counts every `add` and copy on a list (for catching "wide" or deeply nested lists).
* **GenericListCollectorMixin** - Each element merged while a list is encoded counts toward the time limit.
* **DelegateListBuilderMixin** - Also counts each element added while a list is being built (covers the other half of encoding).
* **NbtOpsMixin** - Counts the entries of lists built in one step while data is converted to NBT, which skips `add`.

### Item size limits (`item/`)
Protects the server from saving oversized items, whether it be in the form of a container, a player, an entity or a single-item block.  The save is run against the nesting and count limits, and leaves out or removes the bad item.

#### Containers (always on)
* **ContainerHelperMixin** - Checks each item in a container (chests, shulkers, barrels, hoppers, chest minecarts, ...).  On load, it counts the raw `Items` data and loads the container as empty if it's too big.  On save, it checks each item's nesting and saves under the limits.  An item that's too big is left out of the save, and if the item itself is the problem, it's also removed from the live container so the server only pays for it once.
* **TypedListWrapperAccessor** - Exposes the raw item list behind a container's loaded data, so the load check can count without decoding.

#### Player data (feature `player-guard`)
* **InventoryMixin** - Checks each item in a player's inventory when that player is saved, excluding any oversized items from the file.  (**Note:** Inventory saves can be called by plugins, therefore some servers may be saving each player every 3-5 seconds, so you may want to adjust the `player-guard` setting.)
* **PlayerEnderChestContainerMixin** - Checks each item in a player's ender chest container.

#### Entity data (feature `entity-save-guard`)
* **TagValueOutputMixin** - Checks single items, equipment sets, villager trades and decorated pot sherds saved by entities and single-item blocks (dropped items, item frames, armor stands, jukeboxes, lecterns, ...) and excludes oversized ones from the save.  Equipment keeps the slots that pass.
* **TagValueOutputListMixin** - Checks items saved in lists, such as villager and llama inventories.

#### Save context (always on)
* **BlockEntitySaveContextMixin** - Records which block entity is saving so that refusals can log the world/position.
* **EntitySaveContextMixin** - Records which entity is saving so that refusals can log the type/position, or the player's name.

#### Cached data (always on)
* **EncoderCacheMixin** - Wraps the game's cached item component codecs so that saves under the guard skip the cache.  This is to prevent a stopped save from throwing exceptions that get wrapped again at every nesting level (contributes to "crash loops").
* **EncoderCacheKeyMixin** - Inside a guarded save, cache keys are compared by identity.  Prevents save equality checks from reading the data of an oversized item (server crash).

### Decode limits (`codec/`, feature `decode-limits`)
Aims to prevent server lag resulting from slow item decoding that can stall the main thread, despite being under item size limits (e.g. huge `#tag` lists, wide component maps).

* **HolderSetCodecMixin** - Caps registry-set lists (e.g. `#tag`, `can_break`) at `max-registry-set-entries` when decoded.  Refuses oversized lists when encoded.
* **UnboundedMapCodecMixin** - Refuses a component map (e.g. `custom_data`) with more than `max-dfu-map-entries` before its slow decode starts.

### Packet data limits (`network/`)
This is the "front gate" which seeks to prevent new bad items from getting in at all by capping packets from clients as they arrive.  List sizes and creative inventory items are checked as the packets are decoded.

#### Network data packets (feature `network-limits`)
* **ByteBufCodecsMixin** - Caps any list or map size read from a packet at `max-network-collection` (prevents an oversized item from becoming live).
* **HolderSetDirectMixin** - Refuses a registry set built from network/creative data if it's over limits.

#### Creative inventory packets (feature `creative-guard`)
* **ItemStackCreativeCodecMixin** - Checks items in creative inventory packets as they're decoded on the network thread (before Paper's own check encodes them in full).
* **CreativeSlotGuardMixin** - Replaces a refused creative item with an empty slot and logs the player who sent it.

### Log data limits (`logging/`, feature `log-limits`)
When a bomb fails to decode, Minecraft tries to write the whole sum of its bad NBT data into the error message, and building that text can itself hang the server.  This will truncate the error text or leave the bad data out entirely.

* **ProblemReporterCollectorMixin** - Truncates decode error messages to `max-problem-desc-chars`, and only builds them when they're actually logged.
* **StringTagVisitorMixin** - Limits the length and entry count of an NBT text output (e.g. `Tag#toString`) so an error message containing nested data can't hang the server.
* **DecodeFromListFailedProblemMixin** - Excludes bad NBT from failed list decodes in error messages.
* **DecodeFromFieldFailedProblemMixin** - Excludes bad NBT from failed field decodes in error messages.

### Miscellaneous fixes (`fix/`, feature `live-inventory-holder`)
* **BlockEntityOwnerMixin** - `Inventory#getHolder()` returns the live block instead of a snapshot.  (Plugins that were calling it on every click would make the server re-save the whole container each time.)

## Patched exploits/behaviors
This mod was developed throughout the course of various attacks being unveiled on the server.

### Bad files on disk ("bricked" chunk data)
1. **Memory bombs**: a small compressed file expands into a much larger file containing NBT data when loaded, resulting in the server running out of memory.  This was fixed by applying a disk size budget to reads/writes.
2. **Chunk width bombs**: wide nested lists in chunk data stay under the size limit until most of the tree has been read.  A side effect of this trick is that *huge* stack traces would be dumped into the log.  This was fixed by 1) list, compound and depth limits, and 2) truncating chunk errors.

### Log and error message bombs
3. **Error message bombs**: block entity decode errors copy the entire sum of bad NBT data into the log as one gigantic line.  Fixed by `ProblemReporterCollectorMixin`.
4. **Error text freeze**: inventory clicks build NBT text for error messages, thus hanging the server (see above).  Fixed by leaving bad NBT out of decode errors.

### Slow decoding
5. **Registry set freeze**: a list (e.g. `can_break`) with hundreds of thousands of entries is small on disk but slow to decode, causing the server to hang whenever the container is opened.  Fixed by `HolderSetCodecMixin`.
6. **Wide component maps**: flat `custom_data` maps with thousands of keys stay under the tag limits but take several seconds to decode, causing the server to hang.  Fixed by `UnboundedMapCodecMixin`.

### Oversized items
7. **Container bombs**: a container full of oversized items is loaded and saved on every inventory event, stalling the server for seconds per click, eventually causing the server to run out of memory.  Fixed by enforcing a container tag count with limits in `ContainerHelperMixin`.
8. **Nested container freeze**: items nested ~70 levels deep made each stopped save unwind through dozens of wrapped exceptions, causing 10-45 second freezes on block breaks and chunk saves.  Fixed in `EncoderCacheMixin`.
9. **Shallow oversized items**: items that pass the limits for nested items but still caused ~200-500 ms lag spikes on every save until being unloaded.  Fixed by enforcing a "flat" max number of NBT tags.
10. **Entity held bombs**: items dropped on the ground, put in item frames or given to mobs saved at full size, allowing for entity chunks to reach as high as ~12 MB.  Fixed by `TagValueOutputMixin` and `TagValueOutputListMixin`.

### Bad items from modded clients
11. **Live registry set plant**: an excess registry set built from a packet is re-encoded on every inventory click.  Fixed by enforcing an encode check in `HolderSetCodecMixin` and `HolderSetDirectMixin`.
12. **Oversized lists from packets**: creative items with huge attribute or effect lists (e.g. `can_break`) can affect other players' latency.  Fixed by `ByteBufCodecsMixin`.
13. **Creative inventory ingress**: bomb items can evade Paper's creative item check, which only limits nesting depth.  Raw NBT `custom_data` also slipped past the tag count.  Fixed by checking creative inventory packets and counting copies by size.

## Contributing
If you are interested in contributing to this project, please make an effort to understand the scope of context as to how it is being used.  Unlike TotalFreedomMod, this plugin is licensed under the [GNU General Public License v3.0](../LICENSE).

You are also welcome to [join our Discord server](https://tfreedom.org/discord) for any discussion on TFM development and other TotalFreedom Organization projects.

## Comments
1. An item is only removed from a live container when the item itself is over a limit.  Container-wide limits (the total tag count and the time limit) only leave items out of that one save, because they can land on a legitimate item saved after heavy ones or during a lag spike.  Players and entities are never changed: an oversized item is only left out of their save.
2. A player file that fails to load is backed up by vanilla as `_corrupted_<timestamp>` and that player joins with an empty inventory.
3. A chunk that fails to load logs one line and may need manual cleanup.
