# Vanilla Extras design rules

## Goal

Vanilla Extras adds features to Minecraft without breaking vanilla clients. A server running the mod must accept unmodded (vanilla) clients, and they must be able to join and play normally. Players who also install the mod on their client may get extra interaction or polish, but nothing may *require* the client mod.

One jar, `vanilla-extras-<version>.jar`, goes in either the server's or the client's `mods/` folder.

## Why one jar works

- `fabric.mod.json` declares `"environment": "*"`, so Fabric Loader loads the mod on both sides.
- Loom's `splitEnvironmentSourceSets()` keeps client-only code in `src/client`. Both source sets are packed into the same jar, but the `client` entrypoint and the client mixin config (`"environment": "client"`) only load on a client. A dedicated server never touches client classes, so nothing crashes there.

## Rules for features

A vanilla client only knows vanilla registries, packets, and assets. Anything the server sends must already be understood by a vanilla client.

| Do | Don't |
|---|---|
| Use vanilla blocks, items, entities, sounds, and particles | Register new blocks, items, entities, block entities, enchantments, or other synced registry entries |
| Use data components on vanilla items (custom name, lore, item model, custom data) to make "custom" items | Add new item or block types (Fabric registry sync kicks vanilla clients) |
| Use datapack-style content the server can define (recipes, loot tables, advancements, tags, functions) | Rely on a resource pack or custom textures being present (offer one as optional only) |
| Run game logic server-side with mixins/events under `src/main` | Send custom payload packets to a client that hasn't announced the mod |
| Use vanilla commands, chat, titles, boss bars, scoreboards, and display entities for UI | Open custom screens or GUIs on a vanilla client |
| Put client-only polish under `src/client`, gated on the server having the mod | Make the server depend on anything in `src/client` |

## Every feature has a config toggle

Each feature must be switchable on and off in `config/vanilla-extras.json`. The file is created on first launch and lists every feature under `"features"` with its current value:

```json
{
  "features": {
    "saturationBeacon": true,
    "pickaxeTorches": true
  }
}
```

Declare each feature once in `ModFeatures` (package `com.kevin2holt.vanillaextras.feature`) and check it with `ModFeatures.<FEATURE>.isEnabled()`. The config loads lazily, so it is safe to call from mixins that run during class initialization. Missing keys are written back with their default; a file that fails to parse is left untouched and defaults are used.

Mark a feature `isRestartRequired` (4th `Feature` argument) when it is wired up once at startup (e.g. a value baked into a vanilla class's static initializer). Its `isEnabled()` keeps the value it had on first read, so the game never runs half-switched; `isEnabledInConfig()` returns the saved value. Other features are live: check `isEnabled()` at the point of use and a change takes effect immediately. Hand-editing the file while the game runs is not picked up; use the in-game menu or restart.

Feature options (sliders, extra switches) go under `"settings"`, keyed by feature, through `IntSetting` and `BooleanSetting` in `com.kevin2holt.vanillaextras.config`. Their `get()` reads memory, so it is cheap enough to call every tick.

```json
{
  "features": { "saturationBeacon": true, "pickaxeTorches": true, "autoRefill": true },
  "settings": {
    "settingsMenu": { "showOptionsScreenButton": true },
    "autoRefill": { "triggerCount": 8, "refillAmount": 64, "fromContainers": true },
    "pickaxeTorches": { "fromContainers": true }
  }
}
```

## In-game settings menu

Client-only, under `src/client/.../client/settings`. It opens from Mod Menu's configure button (optional dependency) or, while `settings.settingsMenu.showOptionsScreenButton` is `true` (the default), from an "Extras" button on the vanilla Options screen. The root screen lists "Feature Toggles" first, split into features that apply right away and features that need a restart, then one button per registered page.

A feature with options registers its page once from `onInitializeClient`:

```java
SettingsMenu.registerPage(Component.literal("Auto-Refill"), page -> {
	page.addSlider(AutoRefillSettings.TRIGGER_COUNT, Component.literal("Refill below"));
	page.addToggle(AutoRefillSettings.FROM_CONTAINERS, Component.literal("Use containers"));
});
```

Feature names on the toggles screen come from the lang key `vanilla-extras.feature.<configKey>`, falling back to the config key split into words. Toggling a feature from the menu saves the file and, for client-synced features, re-sends the enabled list to modded players on the running integrated server. On a remote server the toggles still edit the client's own file, and the screen says so.

The server's config decides. When a feature changes what a modded client shows (like a new beacon button), mark it `isSyncedToClient` in `ModFeatures`; the server sends its enabled synced features to modded clients on join, and the client only shows the extra option when the server has it on. When the option depends on the specific block or screen (like the saturation beacon, which depends on the pyramid), send a small payload to modded clients as that screen opens instead. A modded client's own toggle only matters in singleplayer and LAN hosting.

## Saturation Beacon

A full four-layer beacon's healing option depends on what the pyramid is made of. The server works it out live, for beacons already set up too, and tells modded clients which one to show.

| Base | Healing option |
|---|---|
| All netherite blocks | Saturation |
| Diamond blocks, or diamond and netherite mixed | Regeneration II |
| Anything else | Regeneration (vanilla) |

## Auto-refill

Toggle `features.autoRefill` (live, synced to modded clients). Player preferences live under `settings.autoRefill`: `triggerCount` (0-63, default 8), `refillAmount` (1-64, default 64), `fromContainers` (default true), and `showRemaining` (default true).

Only players with the mod on their client get refills; vanilla clients never send a request, so nothing changes for them. The client watches the main-hand and off-hand stacks and, when one is used down to the trigger, sends a `vanilla-extras:refill_request` with the item and its settings. The server moves the items, because only it can see inside shulker boxes, bundles, and the ender chest. Items are only ever moved within the requesting player's own inventory, so a forged request cannot create anything.

| Rule | Behavior |
|---|---|
| Trigger | Refill once the stack is at or below `triggerCount`. A trigger at or above the item's max stack size refills on every use, back to a full stack. |
| Amount above trigger | Refill back to `refillAmount`, capped at the max stack size. |
| Amount at or below trigger | Add `refillAmount` items each time it triggers. |
| Matching | Stackables need the same item and components. Damageable items (tools, weapons) match by item, so a fresh tool replaces a broken one. |
| Search order | See "Pulling items from containers" below. |
| Skipped | Creative and spectator mode, and any change while a screen is open (that is the player rearranging items). |

Remaining count: `RemainingCount` draws "S+I" to the right of the hotbar for the main hand (or the off hand, when the main hand holds nothing that stacks): S full stacks of that item's own stack size, and I left over. It adds up the hand and every source `CarriedItemSearch` would refill that hand from, with the same matching. It's hidden in Creative and Spectator. It also works on servers without the mod, minus the ender chest: only the server knows its contents, and sends them (`EnderChestContentsPayload`, shared with Quick Container Access) to players who have the count on.

Other refill mods: the client stands down when another mod's refill is on. It checks Tweakeroo (`tweakHandRestock`) and Inventory Profiles Next (`enable_auto_refill`), first through the running mod (so in-game hotkey toggles count) and then through their config files. Installed with refill off means ours runs. As a second guard, the client waits two ticks after a stack drops before asking, and the server rechecks the stack, so if anything else refilled it first, nothing happens.

## Pulling items from containers

Auto-refill and pickaxe torches share one search, `CarriedItemSearch` (package `com.kevin2holt.vanillaextras.inventory`), so both pull in the same order:

1. Hotbar
2. Main inventory
3. Shulker boxes carried in the inventory
4. Bundles carried in the inventory
5. The ender chest, if the player carries an ender chest item
6. "Refill" shulker boxes inside that ender chest

Containers are opened one layer deep. Step 6 is the one exception: a shulker box in the ender chest is searched when its name starts with "Refill" or "Auto-Refill". Matching ignores case and treats spaces, underscores, and hyphens alike, and anything may follow, so "auto_refill", "AutoRefill", and "Refill - Torches" all count. Nothing inside those shulker boxes is opened, and no other container in the ender chest is.

## Pickaxe torches from containers

Setting `settings.pickaxeTorches.fromContainers` (default true, the server's value decides). When the player has no loose torch, the server takes one from the search above (steps 3-6). It places a one-torch copy and removes the real torch from its container only if the copy was used, so a failed placement or creative mode leaves the container alone. Vanilla clients get this too, since the server does all of it.

A modded client can't see the ender chest, so it never predicts these placements. When the server reports the setting on and the client sees a torch in a carried shulker box or bundle, or an ender chest item, it claims the click (arm swing, no off-hand use) and lets the server place the torch and send the sound. The setting reaches modded clients with the enabled-feature list as `pickaxeTorches.fromContainers` (see `FeatureSync.SYNCED_SETTINGS`).

## Auto-Collect

Toggle `features.autoCollect` (live, needs the server). Only players whose modded client has it on are affected. When such a player picks up an item, the server first fills matching shulker boxes in their inventory (hotbar, main inventory, off hand), then vanilla picks up the rest as usual. Boxes are tried in this order:

| Priority | Box | Accepts |
|---|---|---|
| 1 | Named "Collect" or "Auto-Collect" (matched like refill names) | Any item type already in the box |
| 2 | Named like a refill box ("Refill", "Auto-Refill") | Any item type already in the box |
| 3 | Unnamed, holding exactly one item type | That item type |

An empty named box accepts nothing. Bundles and the ender chest are never used.

## Tool Saver

Toggle `features.toolSaver` (live, synced to modded clients). A damageable item the player chose to save, with 1 durability left, is "saved": the player's equipment lookup (`LivingEntity.getItemBySlot`) reports that slot as empty while the item stays in the inventory. That hook, plus one in the player's mining checks (which read the selected item straight from the inventory), covers every effect:

- Tools act like an empty hand (mining speed, attack damage, right-click use).
- Armor gives no protection and no enchantment effects, and takes no damage.
- The item isn't drawn on the player, for other players too, because equipment sync reads the same lookup.

Guards: anything that would write over a saved slot (equipping armor over it, an allay handing its item over) is redirected into the inventory instead. Mending (`ExperienceOrb.repairPlayerItems`) and the swap-hands key see the real item, so XP can repair a saved item back out of the saved state.

Which items count is each player's choice (`settings.toolSaver`: one `tier.<material>` and one `type.<kind>` switch each, plus `namedOnly`, on by default, and `enchantedOnly`, off by default; with both on, an item needs a name and an enchantment), sent to the server with the other player options. The client runs the same check on its own player, but only when the server has Tool Saver, so both sides agree.

Warnings are client-only and work on any server. A ding and an action-bar message fire when a chosen item drops past the threshold (`warningMode` percent or flat; defaults 1% and 10). Another fires when the item reaches 1 durability, with the item break sound if `breakSound` is on. Pressing attack or use with a saved tool repeats the message, at most every 3 seconds. Tooltips show durability while the feature is on (`showDurability`), except when advanced tooltips already do.

## Quick Container Access

Toggle `features.quickShulkerAccess` (the key predates the name and stays, so saved settings keep working). Clicking items in and out works on shulker boxes, ender chest items, and bundles. Any other block item that carries contents only gets the preview.

- Right-click puts in or takes out; left-click is a normal click. For bundles this is translated to vanilla's own bundle clicks, so it works on any server.
- Right-drag with a container on the cursor: the first slot decides. Starting on an item puts in every stack crossed; starting on an empty slot takes one stack out per empty slot crossed. It takes priority over Mouse Tweaks.

## Mouse Tweaks

Client-only. Every action is made of clicks a vanilla player could make, so it works on any server.

| Input | Result |
|---|---|
| Wheel up / down | One item into the open container / into the player's inventory, whichever side is hovered. With no container open: main inventory / hotbar. |
| Left-drag with items | Spreads them, topping up matching stacks |
| Shift + left-drag | Moves every stack crossed to the other side |
| Shift + right-drag | Gathers matching items onto the cursor, up to a full stack |
| Right-drag | One item per slot |
| Shift + double-click with an item | Moves all of the clicked type to the other inventory |

In Creative, these work on the player's own slots. The item grid keeps vanilla clicks and scrolling.

Recipe book (own switch): the wheel flips pages, left-click places one craft (missing parts shown as ghosts), Shift + left-click places as many as fit, right-click crafts one onto the cursor or opens the variant picker, and Shift + right-click crafts a stack. Furnaces only get the wheel.

## Auto-Run

It only walks. With Sprint set to Toggle, vanilla's toggle decides; set to Hold, the sprint key works as a toggle until the run stops. `settings.autoRun.autoJump` (default true) turns Auto-Jump on for the run. The borrowed value is never written to `options.txt`, and turning Auto-Jump off mid-run sticks.

## Alternate keyboard layouts

Minecraft stores bindings as key positions named after QWERTY. Every default, vanilla's or ours, stays on its QWERTY position, except the keys in `KeyboardLayout.LETTER_KEYS`: the command key ("/") and Zoom ("Z"). For those, `KeyboardLayout` asks the system which position types the letter or symbol, and uses that. Rules:

- Only add a key to `LETTER_KEYS` when Kevin asks for it.
- A letter key can land on another default's key (AZERTY's Z is forward's key). Controls marks that as a conflict.
- A key the player picks stays exactly where it was pressed.
- A symbol that needs Shift on the current layout only moves to a key no other default uses.
- `options.txt` keeps vanilla's format. Bindings are converted once when the fix is turned on or off. Bindings saved by 0.2.3, which moved nearly every key, are put back once.

The layout is checked every second, so switching layouts mid-game works.

## Stacked Stat Bars icons

`StatIcons` makes the icon for each layer. Hearts and armor are the loaded vanilla (or resource pack) textures in other colors, and the toughness shield is a 9x9 mask in the class.

| Layers | Look |
|---|---|
| Health | Red, orange, yellow, green, cyan, blue, purple, pink, white |
| Absorption | Gold, then pale orange through pink |
| Armor and toughness | Iron, diamond, netherite, red, orange, yellow, green, cyan, blue, purple, pink |
| Next pass | The same colors with a gold outline |
| After that | Both passes again with a colored dot in the middle, one dot color per repeat |

Poisoned and withered hearts are vanilla's own patterns tinted per layer. Frozen hearts keep vanilla's look. Empty armor and toughness icons aren't drawn, so the mod replaces the armor bar even below 20 armor.

## Feature audit

Every feature, where it runs, and whether Anticheat Safe-Mode forces it off. "Server-required" features are switched off automatically on servers without the mod. "Partial" features keep working there, and only the part that needs the server stops.

| Feature | Runs on | Server part | Safe-Mode forces off |
|---|---|---|---|
| Saturation Beacon | Server (+ beacon screen button on modded clients) | All | No |
| Pickaxe Torches | Server (+ client prediction) | All | No |
| Auto-Refill | Client asks, server moves items | Required | No |
| Auto-Collect | Server | Required | No |
| Tool Saver | Both | Partial: saving needs the server, warnings don't | No |
| Mouse Tweaks | Client | None | Yes (rapid clicks) |
| GUI Fixes | Client | Partial, per fix (below) | No |
| Quick Fixes: Auto Sprint | Client | None | Yes |
| Quick Fixes: Keep Toggle Sprint After Respawn | Client | None | No |
| Quick Fixes: Alternate Keyboard Layouts | Client | None | No |
| Data Command Tools | Client | None | No |
| Accurate Block Placement | Client | None | Yes |
| Fast Block Breaking (part of ABP) | Client | None | Yes |
| Account Re-Login | Client | None | No |
| Quick Container Access | Both | Partial: previews of carried containers and all bundle clicks work anywhere; clicking items in and out of shulker boxes, and the ender chest, need the server | No |
| Sound Muffler | Client | None | No |
| Allow Menus in Portals | Client | None | Yes |
| Zoom | Client | None | No |
| Move in Menus | Client | None | Yes |
| Auto-Run | Client | None | Yes |
| Larger Packet Limit | Both (restart required) | Each side raises its own limit | No |

GUI Fixes parts that use the server: Food Stats Preview (exact saturation and exhaustion; an approximate saturation option covers other servers), Improved Statistics Screen (Share button and `/statistics`), and Accurate Arrow Tips (other players' loaded arrows; your own work anywhere). Every other GUI fix is client-only.

A dedicated server never loads client code. Everything under `src/client` loads only through the `client` entrypoint and the client mixin config. Server-side ticking (food stat sync, loaded-arrow sync, ender chest sync) only sends to players whose modded client asked for it.

## Optional client features

When both sides have the mod, they can exchange custom packets. Use Fabric Networking API payloads and check `ServerPlayNetworking.canSend(player, TYPE)` before sending anything custom, so a vanilla client never receives a packet it can't decode.

## Testing checklist

- Dedicated server with the mod, plus a vanilla 26.4.1 client: joins, plays, and uses every feature without errors or disconnects.
- Same server with a modded client: optional extras work.
- Singleplayer with the mod: works (the integrated server plus a modded client).
