# Combat Vitals, Research & Build Brief

A RuneLite Plugin Hub plugin. Standalone replacement for the stock **Opponent
Information** plugin, with a better overlay and overhead rendering, covering both
NPCs and PvP opponents.

Work through the phases in order. Phase 0 and Phase 0.5 gate everything else.
Report findings before writing plugin code.

---

## What this plugin is not

**It does not talk to questpath, or to any server, beyond the single hiscores
lookup described in Phase 0.**

This started as one idea, a RuneLite plugin for the questpath account, and was
split into two on purpose. Bundling an account-sync feature into a combat overlay
would be a bad trade in three separate ways:

- **Review surface.** This plugin's entire compliance argument is that it makes
  at most one hiscores request, in direct response to the user engaging one
  target. Adding an outbound data channel to a personal web app puts the whole
  plugin in a different review category.
- **Trust.** A combat overlay that also uploads your account state is the kind of
  thing users read the source of before installing, if they install it at all.
- **Audience.** A combat overlay is for everyone. An account-sync plugin is, for
  now, for one person.

The sync plugin lives in its own repo with its own brief. If you find yourself
adding an HTTP client here, stop: it belongs in the other one.

---

## Phase 0, Compliance research

Most of the binding constraints are already in this repo. **Read `AGENTS.md`
first**, the template ships RuneLite's own rules list, and it is more specific
than the wiki pages. The ones that decide this plugin's shape:

> - No level-based PvP player indicators (highlighting attackable players or
>   those within level range)
> - No opponent freeze duration indicators
> - No PvP target scouting information
> - No identifying an opponent's opponent
> - No player group summaries (attackable counts, prayer usage, etc.)
> - No attack counters *(listed under boss restrictions)*
> - No exposing player information over HTTP
> - No crowdsourcing data about other players

Then read, and summarise what is *new* relative to the above:

- `https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features`
- `https://oldschool.runescape.wiki/w/Update:Third_Party_Client_Guidelines`
- `https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted`
- `https://github.com/runelite/plugin-hub` (README + review guidelines)

### Out of scope: do not implement, do not propose workarounds

- Any highlighting, icon, or indicator based on combat level, wilderness level,
  or whether a player is attackable.
- Hiscores lookups for any player other than the single currently engaged
  opponent. Preemptive or vicinity-wide scanning violates Jagex's rule that each
  content request be in direct response to a user request.
- Opponent freeze timers; PK/skull warnings.
- Conditional menu entry removal or menu option changes on players.
- Any network transmission of other players' data.
- Reflection, JNI, subprocesses, or runtime-downloaded code. Java only, no
  Kotlin or Scala.

### In scope, with precedent

Hiscores HP-level lookup for the **single** actor set by `InteractingChanged`
where `event.getSource() == client.getLocalPlayer()`.

Precedent: `net.runelite.client.plugins.opponentinfo.OpponentInfoOverlay` in the
base client already does this for player opponents, resolving max HP from
`HiscoreSkill.HITPOINTS`. The lookup must be async and cached.

**Hard invariant:** exactly one hiscores lookup per engagement. If any design
would require a second concurrent lookup, stop and flag it rather than building
it. That single-target gate is the entire compliance basis for this feature.

### Phase 0 findings (completed 2026-08-26)

Sources read: RuneLite `Rejected-or-Rolled-Back-Features`; Jagex Third Party
Client Guidelines (via the OSRS Wiki mirror, `secure.runescape.com` returns
HTTP 403); `legal.jagex.com` macro-and-client-features rules; plugin-hub
README; RuneLite wiki `Plugin-Hub-Review` and
`Information-about-the-Plugin-Hub`; base-client `opponentinfo` and `hiscore`
sources.

- The clause this lookup rests on, from Jagex's rules: "each page/content
  request should only be in direct response to a user request each time",
  alongside a prohibition on "repeated page/content requests from our
  website". Not in `AGENTS.md`. It is the sentence a reviewer applies.
- The hiscores endpoint is `services.runescape.com` / `secure.runescape.com`, Jagex's own servers, not a third party. `AGENTS.md`'s mandatory warning
  string about "a 3rd-party server not controlled or verified by RuneLite
  developers" is therefore inaccurate for this feature. Do not paste it
  verbatim; write a warning that says what is actually sent.
- The base client already gates on
  `event.getSource() != client.getLocalPlayer()` in
  `OpponentInfoPlugin.onInteractingChanged`. This brief's gate matches
  precedent exactly.
- `HiscoreManager` is an `@Singleton` over a shared Guava cache
  (`maximumSize(128)`, `expireAfterWrite(1, HOURS)`, a `NONE` sentinel for
  unranked). The cache is shared with the stock plugin and the Hiscore
  plugin, so enabling both cannot double-request, and `lookupAsync` is safe
  to call per-frame. Unranked degrades to `null` cleanly, as required above.
- Jagex's list carries a catch-all: "Any features which act similarly to
  those described in the above list can also be considered unacceptable."
  Absence from the list is not permission.
- RuneLite rejects generic player highlighting, not only the level-based
  kind, citing harassment and private-message-mode privacy. Wider than the
  `AGENTS.md` wording implies.
- Plugin Hub review has explicit non-goals: it does not check functionality,
  performance, or the factual accuracy of displayed information. The "honest
  uncertainty" principle in this brief is a self-imposed quality bar, not a
  review requirement, and will not earn credit in review.
- Resources ship inside a jar. Use `Class.getResourceAsStream`, never
  `getResource`.
- Icon, if added: `icon.png` at the repository root, max 48x72 px.

Verdict: no part of Phase 2 requires a second concurrent lookup. The hard
invariant holds.

### Skilling vitals, compliance (added 2026-11-02)

The badge over a skilling NPC reads only the local player's own state and
sends nothing anywhere. Each element, the rule it lands nearest, and the
precedent that shows it is allowed:

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Own boosted level and `+N` per skill, from `Client.getBoostedSkillLevel` / `getRealSkillLevel` | None: own-account stat display | Base client `boosts` plugin shows exactly this, with `SkillIconManager` icons | Allowed |
| Seconds until the boost drops, Preserve-aware | None; not a boss mechanic, not PvP | Base client `BoostsPlugin.getChangeDownTicks` is the ported model | Allowed |
| Boost drop / expiry cue and optional notification | None | Base client `BoostsConfig.notifyOnBoost` notifies on the boost threshold | Allowed |
| Remaining special attack energy from `VarPlayerID.SA_ENERGY` | Interface Restrictions: "No unhiding hidden interface components (special attack bar)" | Nothing is unhidden; a number is drawn from a varp. Base client `statusbars` draws special attack energy as a bar, `specialcounter` reads `SA_ENERGY` | Allowed |
| Wielded tool identified from `InventoryID.WORN` | None | Base client `specialcounter` reads the weapon slot the same way | Allowed |
| Drink / Eat remembered from `MenuOptionClicked` | Menu Restrictions: adding or removing entries | The event is read, never modified or consumed; no entry is added | Allowed |
| Skill inferred from the NPC's menu options (`Net`, `Pickpocket`, …) | None | `NPCComposition.getActions()` is the same read the attackability gate uses | Allowed |
| Spot type from the spot's NPC id via `net.runelite.client.game.FishingSpot.findSpot` (v2, 2026-11-02) | None | Base client `fishing` plugin's overlay does exactly this, and `FishingSpot` is public API shipped for it | Allowed |
| Fish per method and level, a static table cited from the OSRS wiki ("Fishing", "Fishing spot") | None: own-account level display against public game data | Base client `fishing` plugin draws the spot's fish icon from the same table; many hub plugins (e.g. skill calculators) ship wiki level tables | Allowed |
| Menu option clicked on an NPC read from `MenuOptionClicked` (which method the spot is worked with) | Menu Restrictions: adding or removing entries | Read only, never modified or consumed; the same event the Drink/Eat read uses | Allowed |
| "You catch ..." read from `ChatMessage` (GAMEMESSAGE / SPAM) | None | Base client `fishing` plugin reads the same messages to drive its session timer | Allowed |
| Fish landing in the inventory read from `ItemContainerChanged` for `InventoryID.INV` | None | Base client `fishing` plugin and countless hub plugins read inventory changes this way; only the fish in the table are counted | Allowed |
| Item icons via `ItemManager.getImage` | None | Base client overlays everywhere | Allowed |
| Badge anchored on the local player (`Client.getLocalPlayer`), never the NPC | None | Same anchor as this plugin's own-health readout | Allowed |
| Object option clicked (`Chop down`, `Mine`, `Steal-from`, `Craft-rune`) read from `MenuOptionClicked`, with `Client.getObjectDefinition` for the name and footprint (task-fb282112, 2026-11-03) | Menu Restrictions: adding or removing entries | Read only, never modified or consumed; the same event and read this plugin already makes for NPC options and Drink/Eat. Base client `woodcutting` and `mining` plugins show session overlays for the same activity | Allowed |
| Own animation (`Player.getAnimation`) and own tile, read once per tick, to tell chopping from walking | None: own-player state | Base client `idlenotifier` reads the local player's animation to tell skilling from idle | Allowed |
| Pickpocket vs Attack on the same NPC decided by the clicked option (task-fb282112) | None | Same read-only `MenuOptionClicked` use as above | Allowed |

Not done, deliberately: no highlighting or marking of any tree, rock or
object, and nothing drawn over one; the badge stays over the player. No
guessing a boost source: a rise with nothing recently drunk, eaten or spec'd
shows no source, and a Drink or Eat is labelled `likely`. No automation of
any kind, and no change to any menu.

### Inventory fill and activity alerts, compliance (added 2026-11-03)

Board, 2026-11-03: "the bar to go from green to red as your inventory fills
up, and notify you when it gets full or when you stop fishing", and the same
for thieving and similar. Everything below reads the local player's own state
and sends a notification through RuneLite's `Notifier`; nothing acts on the
game, nothing is sent off the machine, no sound is the plugin's own.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Inventory slots counted from `ItemContainerChanged` for `InventoryID.INV`, item definitions via `Client.getItemDefinition` | None | Base client `fishing` and countless hub plugins read the inventory this way | Allowed |
| Notification when you stop (no animation or experience for N ticks), make-X finished | Input Restrictions: nothing is clicked or queued; a notification only | Base client `idlenotifier` notifies on animation idle and interaction idle | Allowed |
| Inventory full notification | None | Inventory-full notifiers are common on the Plugin Hub; base `idlenotifier` covers the idle that follows | Allowed |
| Fishing spot moved, from `NpcDespawned` of the spot you are on | None | Base client `idlenotifier` "interaction idle" fires on the same moment, less specifically | Allowed |
| Low run energy | None | Base client `idlenotifier` `getLowEnergyThreshold` / "You have low run energy!" (read 2026-11-03 from runelite master) | Allowed |
| Dodgy necklace broke, from the game message | None | Base client `itemcharges` `DODGY_BREAK_PATTERN`, same regex (read 2026-11-03 from runelite master) | Allowed |
| Pickpocket stun from "You've been stunned!", coin pouch count from the inventory | None: own-account state, no automation | Hub thieving helpers notify on the same; unverified by name in this pass | Allowed |
| Bank opening read from `ItemContainerChanged` for `InventoryID.BANK`, your tile from `Player.getWorldLocation` | None | Read only; the same events the base client's bank and idle plugins read | Allowed |

Not done, deliberately: no sound of the plugin's own, no auto-anything, no
menu changes, no prompt to click. Woodcutting and mining alerts run on
experience drops, so they work before task-fb282112 brings the badge to trees
and rocks.

### Skilling badge round 3, compliance (added 2026-11-04)

Board's in-game test, 2026-11-04 (task-fe1a15fd): level locks as `Lv 15`,
an idle state, side pillars, and many more badge settings. All of it draws
the local player's own state; nothing acts on the game.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| `Lv 15` in red over a fish above your level, `Needs Fishing 15` on hover via `TooltipManager` | None | Base client `fishing` plugin shows spot contents; tooltips on overlays are standard (`OverlayUtil`, `TooltipManager`) | Allowed |
| "Not fishing" idle badge for N seconds or until another activity | None: a display of your own last activity | Base client `idlenotifier`, XP tracker's idle state | Allowed |
| Vertical bars beside the side panel, target health, XP to level, inventory fill | Interface Restrictions: nothing is hidden, moved, resized or made click-through; drawn over, like Status Bars | Base client `statusbars`, same placement (BSD-2, cited in `SidePillars`) | Allowed |
| Reading Status Bars' settings with `ConfigManager.getConfiguration("statusbars", ...)` and whether it is enabled with `PluginManager` | Reflection, cross-plugin access: no reflection, no plugin class touched; the config manager is the shared store | Config groups are readable by any plugin; Opponent Information check in this plugin already uses `PluginManager.isPluginEnabled` | Allowed |
| XP/hour, actions/hour and session count from `StatChanged` | None | Base client `xptracker` | Allowed |
| Badge over the spot, from the clicked NPC or object's tile | Boss & combat: not applicable, skilling objects only | Base client `fishing` and `woodcutting` draw over spots and trees | Allowed |
| `Needs: Fishing rod + bait` on a fishing click without the tool, bait or level (Board addition, 2026-11-04): own inventory and worn items, own Fishing level and Barbarian Training varbit `BRUT_FISHING_S`, read in `MenuOptionClicked` | Menu Restrictions: the event is read, never consumed or changed, so the click still reaches the game and the game's own dialog still shows | Same read-only `MenuOptionClicked` use as the rows above; base client `itemcharges`/`inventorytags` read own containers | Allowed |

### Path to next fishing spot, compliance (added 2026-11-04)

Board, 2026-11-04: "add shortest path as an option to give you the shortest
path to the next fishing spot that's active". Off by default.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Spot NPCs in the loaded scene read from `WorldView.npcs()` and typed with `FishingSpot.findSpot` | None: public game state any player can see | Base client `fishing` plugin enumerates and highlights every spot NPC in the scene the same way | Allowed |
| Next spot marked until you fish again: its tile outlined, a straight line from you to it, an arrow at the game view's edge while it is off screen (1.1.0; Shortest Path drops its own path within its `finishDistance`, 5 tiles by default) | None: a drawing over public scene state, no input | Base client `fishing` plugin outlines every fishing spot; `groundmarkers` outlines tiles; Shortest Path draws lines to targets and Quest Helper arrows to them (from memory, not re-checked this pass) | Allowed |
| Target sent to Shortest Path via `PluginMessage` (`shortestpath` / `path`, `clear`) | Plugin Hub: reflection or reaching into another plugin is rejected | `PluginMessage` is RuneLite's own public, sanctioned plugin-to-plugin channel, shipped in `runelite-client`; Shortest Path documents and handles it. Same bridge as QuestPath's | Allowed |
| `Path to next spot` added to the right-click menu, only over the badge | Menu Restrictions: adding or removing entries | A `RUNELITE` entry of the plugin's own, nothing removed, swapped or reordered; base client `groundmarkers` ("Mark tile") and `npchighlight` ("Tag") add their own entries the same way | Allowed |
| Bundled list of spot locations from the OSRS wiki | None: public data | Shortest Path itself and many hub plugins ship wiki location tables | Allowed |

Not done, deliberately: no walking, clicking or queuing of any kind; the path
is drawn by Shortest Path and walked by the player. No route into the
Wilderness: those locations are left out of the bundled list.

The spot moving is read from the spot NPC's own tile changing between ticks
(1.1.0): public scene state, the way the base client `fishing` plugin resets
a minnow spot when `npc.getWorldLocation()` changes.

### Hide game health bar, compliance (added 2026-11-04, for the 1.1.0 Hub PR)

To quote in the Plugin Hub PR:

> **Hide game health bar** (`hideGameHealthBar`, **off by default**). Method:
> transparent sprite overrides. The 22 standard health bar sprites
> (`StandardHealth30` to `StandardHealth160`, front and back) are replaced in
> `client.getSpriteOverrides()` with fully transparent sprites of the same
> size, then `client.resetHealthBarCaches()`. This is the same map and the
> same ids the base client's Interface Styles plugin uses for its "HD health
> bars" (`InterfaceStylesPlugin`, `HealthbarOverride`); Interface Styles'
> sprites are remembered and handed back when the option is turned off or the
> plugin stops. No hooks, no draw listeners, no reflection; hitsplats, head
> icons and overhead chat use other sprites and are untouched. Every bar the
> override hides is drawn back by the plugin: your target and you get the
> plugin's readout, and every other player and NPC the game reports a bar for
> (`Actor#getHealthRatio` / `getHealthScale`) gets a plain green and red bar
> in the game's own place. No bar disappears, and none appears that the game
> was not showing.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Blank sprites over the standard health bar ids, restored on toggle-off and shutdown | Interface Restrictions: nothing is moved, resized or made click-through; a cosmetic sprite swap of a non-interactive overlay | Base client Interface Styles overrides the same 22 ids for HD health bars; Entity Hider hides far more | Allowed |
| A plain bar redrawn for every other actor showing one, from its own ratio and scale, at the game's position | None: the same information the game shows at that moment, drawn in its place; nothing extra revealed | Interface Styles restyles these same bars for every actor; Opponent Information reads the same ratio and scale | Allowed |

Accurate scope (Board's in-game test, 2026-11-06, which rejected the first
version): the client looks sprites up by id alone, so the override hides
**every** standard health bar on screen (`docs/native-hp-bar.md`, "Can a
plugin hide only the health bar?": not per actor). 1.1.0 therefore draws
every one of them back (`GameHealthBars`, `GameHealthBarOverlay`). Known
differences from the game's own: one bar per actor where the game can stack
two, the plain look rather than Interface Styles' HD one, and an NPC whose
definition sets its own bar height is drawn a few pixels off.

### Thieving: stuns and hits (added 2026-11-06)

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| A hit on you while pickpocketing or at a stall does not count as combat unless an attackable NPC or another player is interacting with you | None: reads public scene state (`Actor#getInteracting`) on a hitsplat on you | Base client Opponent Information and NPC Aggression Timer read `getInteracting` the same way | Allowed |
| Your own health shown above the badge for as long as you pickpocket | None: your own account's state | The plugin's own self readout | Allowed |

### Update notes in chat (added 2026-11-09, Board)

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Once per plugin version, on the first login after an update, a few `CONSOLE` lines in the game chat saying what is new; a fresh install gets one welcome line. `Show update notes in chat` (default on) turns it off | "No autotyping" / "No modifying outgoing chat messages": both are about the player's chatbox input and what they send. This posts only into the local chat history through `ChatMessageManager`, nothing is typed, sent or changed, and it carries no game information at all | Base client `Notifier`'s "Game message" notification queues a `CONSOLE` `QueuedMessage` through `ChatMessageManager` the same way (from memory of the client source; the jar check was gated on 2026-11-09, re-read `Notifier` before the Hub PR) | Allowed, with precedent |

### Skilling containers, compliance (added 2026-11-14, task-c4cedbb0)

Board, 2026-11-14: "Inv 27/28 free" ignores a log basket you carry. Show
each carried container's free space under the inventory line, and optionally
count it as free inventory.

**Correction to the task brief.** The brief names RuneLite's Item Charges
plugin as the precedent for the fish barrel, log basket, gem bag, coal bag
and herb sack. It is not: on runelite master
(`bb0fa42b3d9329ffe31115f1f20042c455def2e3`, read 2026-11-14)
`itemcharges/ItemChargeType.java` lists no such type, and the only
"basket" in `ItemWithCharge.java` (lines 97-106) is the fruit basket. The
precedents actually used are below.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Containers carried, by item name, from `ItemContainerChanged` for `InventoryID.INV` and `InventoryID.WORN` | None: own inventory | The plugin already reads both (Inventory fill, gear check) | Allowed |
| Essence pouch contents from varbits `SMALL/MEDIUM/LARGE/GIANT/COLOSSAL_ESSENCE_POUCH`, capacity from the degradation varps and the Runecraft level | None: own-account varbits | Base client `runecraft/EssencePouchOverlay.java` (runelite master `bb0fa42`, lines 46-103 for the table, 122 `maxAmount`, 166 `getAmount`) reads exactly these; the capacity table is ported from it (BSD-2) | Allowed |
| Log basket, fish barrel and coal bag contents from the game's own chat lines: Check ("The basket contains: 5 x Logs", "The barrel contains: ...", "The coal bag contains 12 coal"), emptied ("The basket is empty.", "You empty your basket into the bank.", "The coal bag is now empty."), full ("The barrel is full."), and one more per catch while the container is open ("You get some logs.", "You catch ...", "You manage to mine some coal.") | None: reads `ChatMessage`, sends nothing | Plugin Hub "GP Per Hour" (MosheBenZacharia/GP-Per-Hour @ `cce6706`, `itemcharges/items/U_LogBasket.java` 53-130, `U_FishBarrel.java` 56-190, `U_CoalBag.java` 50-101) tracks the same containers from the same lines. Chat wording is that plugin's, not re-captured in game here | Allowed |
| Fill and Empty clicked on a container read from `MenuOptionClicked`, the amount from the inventory change that follows | Menu Restrictions: adding or removing entries | Read only, never consumed or changed; GP Per Hour's `TriggerItemContainer(...).menuOption("Fill").addDifference()` does the same | Allowed |
| `Count containers as free` (off by default) adds known free container space to the inventory line and to the inventory-full alert | None: own state, a notification only | The existing Inventory full alert (2026-11-03 table above) | Allowed |

Not done, deliberately:

- **Never a guess.** A container not checked or emptied since login shows
  `?/28`, and counts as no space in the combined number, until you Check it.
  Nothing is stored between sessions.
- **Gem bag**: capacity is 60 *per gem type* and its check output is one
  line per gem; free space is not one number, and counting it as inventory
  would hide a full inventory once one gem type is full. Left for a
  follow-up.
- **Coal bag** is shown while mining but not counted as inventory: it takes
  coal only, so its space is not free space at any other rock.
- **Herb sack, seed box, plank sack**: Herblore, Farming and Construction
  have no skilling badge, so there is no line to put them under.

### Skilling badge for the XP-drop skills, compliance (added 2026-11-14, task-5328e2df)

Board, 2026-11-14, from a groupmate: "the skilling one doesn't show when I'm
doing herblore". The badge now also comes up for Herblore, Cooking,
Fletching, Crafting, Smithing, Firemaking, Prayer, Magic (skilling spells),
Agility, Construction and Sailing. Farming stays out: RuneLite's Time
Tracking covers it and it has no repeated AFK action to time.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Badge raised by an experience drop in the skill (`StatChanged`), held by further drops or any local-player animation, stopped after a per-skill gap (`XpSkilling`) | None: own-account stats and own animation | Base client XP Tracker (XP drops, rates, time to level) and Idle Notifier (own animation stopping); the plugin's own Activity alerts use the same XP + animation pair since 2026-11-03 | Allowed |
| Not raised during a fight or a tick with Hitpoints XP (combat spells, bonecrusher), nor over an NPC or object badge (infernal harpoon / axe / pickaxe) | None | Same | Allowed |
| "14 left, done in ~25s": what one action used up, from the own inventory's change between drops, divided into what is held; pace from the gap between drops | None: own inventory, nothing automated or suggested beyond a count | Base client XP Tracker's "actions left" and the Inventory fill line already here | Allowed |
| Agility: laps from the game's "Your <course> lap count is: N." line, last lap time, marks of grace picked up (own inventory `ItemID.GRACE`) | None: reads `ChatMessage` | Base client Chat Commands plugin parses the same lap-count line (`KILLCOUNT_PATTERN`); base Agility plugin counts laps and marks | Allowed |
| Per-skill switches (default on), new additive keys `skillingHerblore` … `skillingSailing` | Config keys freeze at publish | Appended to `published-config-keys.txt` | Allowed |

Detection research, gameval (`runelite-api` 1.13.6, read with javap
2026-11-14): `Skill.SAILING` exists, so Sailing is included through its XP
drops. Animation ids such as `AnimationID.HUMAN_HERBING_VIAL` (363),
`HUMAN_HERBING_GRIND` (364), `HUMAN_COOKING` (896),
`HUMAN_CASTHIGHLVLALCHEMY` (713) and `HUMAN_CASTSUPERHEATITEM` (725) exist,
but the badge does not list them: every one of these actions animates, and a
per-recipe id list would go stale; "any animation" is what Idle Notifier and
the plugin's own alerts already use. Not done: per-recipe output names, the
herb sack and plank sack contents, and anything for Farming.
### Alert sounds, repeat until you're back, voice lines (added 2026-11-14, Board)

Board, 2026-11-14, woodcutting AFK: the stopped alert should be able to keep
going, gently, until the player comes back and clicks, say what happened in
a voice ("You've stopped chopping yew logs."), and offer sound packs per
alert. This reverses the 2026-11-03 note "no sound of the plugin's own"; the
rows below are why that is allowed.

API facts, read 2026-11-14 from the `runelite-parent-1.13.6` tag on GitHub
(`runelite-client/src/main/java/...`): `net.runelite.client.audio.AudioPlayer`
is an injectable `@Singleton` with `play(File, float)`, `play(Class, String,
float)` and `play(InputStream, float)`, gain in dB, decoded by
`javax.sound.sampled.AudioSystem` (WAV, AIFF, AU; no MP3 or OGG). `Notifier`
plays through the same `AudioPlayer`, its gain `20 * log10(volume / 100)`,
and its custom sound is `~/.runelite/notification.wav` or a file named by
`Notification.soundName` in `RuneLite.NOTIFICATIONS_DIR`: one file per
notification at most, played once. `Notification` is a Lombok `@With` value,
so the plugin can send the same notification with `sound` OFF when it plays
its own.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| The plugin plays its own WAV clips, bundled in the jar under `com/vinnyvangogh/combatvitals/sounds/` and `.../voice/`, through RuneLite's `AudioPlayer` (`play(Class, String, float)`, or `play(InputStream, float)` for a voice line joined from parts in memory) | Plugin Hub: no subprocesses, no JNI, no runtime-downloaded code. Plain `javax.sound` via RuneLite's own player, no native code, no process started | Base client `Notifier` plays its bundled `notification.wav` the same way; Hub plugins Tick Beats Metronome and Clue Scroll Notifier ship and play their own sounds (from their Hub listings, found 2026-11-14; source not re-read) | Allowed |
| "My sounds": the user's own WAV per alert at a fixed name, `~/.runelite/combat-vitals/sounds/<alert>.wav`; a missing file falls back to RuneLite's sound with one chat hint per alert per session | None: reads a file the user put in the plugin's own folder; fixed names, no path from config, so nothing outside the folder is reachable | Hub plugins Sound Alerts Expanded and Clue Scroll Notifier read replacement WAVs from their own folder in `.runelite` (from their READMEs via search, 2026-11-14) | Allowed |
| "Repeat until I'm back": the alert's sound replays every N seconds (default 15) until a mouse press or key press in the client, the activity resuming, a logout or hop, or a maximum time (default 10 min). Off by default for every alert | Input Restrictions / automation: the plugin registers a `MouseListener` and `KeyListener` that only observe, return every event unchanged, and never consume, send, queue or synthesize input. It does not keep the player logged in or act on idleness; it only makes a noise | Base client `idlenotifier` notifies on idleness; `Notifier`'s own "Flash: until cancelled" keeps signalling until the player interacts with the client, the same stop condition | Allowed |
| Voice lines: pre-rendered clips in the jar, joined at play time ("You've stopped" + "chopping" + "yew logs"), the resource read from the item that last landed in the player's own inventory | None: own inventory, no game information beyond what the alert text already says | Same inventory reads as the 2026-11-03 rows; the alert text itself is already "You have stopped woodcutting" | Allowed |
| Clips generated **offline** by `tools/voice/generate_voice.py` with a redistributable TTS voice, committed as files | Hub: no subprocess or network at runtime. The generator is a developer tool in `tools/`, never in the jar; the plugin never calls `say`, an OS voice, or any service | n/a: build-time asset generation | Allowed |
| Hub content: the voice is warm and friendly, a synthetic voice imitating no real person, words limited to what happened ("You've stopped fishing lobsters") | Plugin Hub review rejects offensive or explicit content | n/a | Allowed as long as the word list stays plain; the generator reads a reviewed word list only |

Not done, deliberately, and why:

- **No runtime TTS** (`say`, SAPI, espeak): each needs a subprocess or JNI,
  both automatic rejections. Voice lines are pre-rendered only.
- **No downloaded or streamed audio**: nothing is fetched; everything plays
  from the jar or the user's own folder.
- **No ramp-up and no input of any kind**: the repeat is soft by design (40%
  default volume), never louder over time, and never clicks, types or
  moves anything to "keep you logged in".
- **macOS system voices are not used for the bundled clips**: Apple's licence
  for its system voices covers personal, non-commercial use, not
  redistribution in a published plugin (macOS SLA, "System Voices"; from
  memory, not re-read this pass), so the generator uses an Apache-2.0 model.

Bundle size: no Plugin Hub size limit was found in this pass (unverified,
the plugin-hub README was not re-read). The clips are 16 kHz mono 16-bit
WAV to keep the jar small; the PR states the jar size before and after.

### Skilling notifications: nests, Forestry, clues, pets, level-ups, randoms (added 2026-11-14, task-be51ad0f)

Board, 2026-11-14, woodcutting AFK: alert on the things worth coming back
for. Each is its own alert with on/off, sound, volume and Repeat, through the
same `Notifier` + `AlertSounds` + `AlertRepeat` path as the 2026-11-14 alert
sounds. Board's pre-run answers: nests, clues, pets and Forestry default on;
level-ups and random events default off. A clue nest goes to the Clue drop
alert with its tier, or to Bird nest when Clue drop is off. Level-up has a
filter: all skills, or the non-combat ones only.

Sources, read 2026-11-14 by disassembling the RuneLite client jar the build
compiles against (`net.runelite:client:1.13.6`, `javap -c -constants`):

- `plugins/woodcutting/WoodcuttingPlugin.onChatMessage` (GAMEMESSAGE, SPAM or
  MESBOX): `contains("A bird's nest falls out of the tree")` notifies "A bird
  nest has spawned!"; `onItemSpawned` records the clue nest tier
  (`ClueNestTier.getTierFromItem`) *before* the chat line, which the chat
  handler then reads. So the ground item comes first.
- `WoodcuttingPlugin.onGameObjectSpawned`: Rising Roots objects 47482, 47483;
  Struggling Sapling 47484, 47485, 47487, 47488, 47490, 47491.
  `onNpcSpawned`: Flowering Bush 12120, 12134, 12141, 12143, 12145, 12147,
  12149, 12151 (`isFloweringBush`); Leprechaun 12163; Poachers 12559, 12560;
  Pheasant Control (Freaky Forester) 12536; Bee Hive 12518; Enchantment
  Ritual 12519; Friendly Ent (entling) 12543. Each has its own
  `forestry*Notification` in `WoodcuttingConfig`. There is no chat line for a
  Forestry event starting; the spawn is the signal.
- `plugins/screenshot/ScreenshotPlugin`: pet lines "You have a funny feeling
  like you're being followed", "You feel something weird sneaking into your
  backpack", "You have a funny feeling like you would have been followed".
- `plugins/randomevents/RandomEventPlugin.onInteractingChanged`: notifies only
  when the source is an NPC in `EVENT_NPCS` (33 ids: 307, 314, 322, 326, 327,
  375, 376, 380, 390, 5426, 5429, 5436 to 5441, 5510, 6738, 6743, 6744, 6746
  to 6755, 12551, 12552), the target is the local player, and the local
  player is not already interacting with it; at most once per 150 ticks.
- Clue geodes, clue bottles and scroll boxes: no chat line in the client jar
  (searched the jar's strings for "clue geode", "clue bottle", "scroll box"),
  and the OSRS wiki pages "Clue geode", "Clue bottle", "Scroll box" (read
  2026-11-14) quote none. Item names per tier from those pages: "Clue geode
  (beginner|easy|medium|hard|elite)", "Clue bottle (...)", "Scroll box
  (beginner ... master)". So these are read from the player's own inventory
  gaining one while skilling.
- "Tree Spirit" from the brief is not a Forestry event in the base plugin's
  list (nine events above); the Enchantment Ritual is the one the brief did
  not name, and is covered.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Bird nest fell: the game's own chat line, kind read from the clue nest ground item that spawned with it | None: a notification of a chat line the game already shows | Base Woodcutting plugin "Bird nest notification" and "Clue nest notification" (above) | Allowed |
| Forestry event started near you, by object or NPC spawn id, within 15 tiles while you have had Woodcutting experience in the last minute; once per event | None: the events are visible on screen, and the plugin only notifies | Base Woodcutting plugin's per-event Forestry notifications and overlays, same ids | Allowed |
| Clue drop while skilling: a clue geode, bottle, nest or scroll box landing in your own inventory while a gathering/thieving activity is armed, bank closed | None: own inventory | Base Woodcutting clue nest notification; Loot Tracker reads the same inventory changes | Allowed |
| Pet: the game's chat line | None | Base Screenshot plugin's pet screenshot on the same three lines | Allowed |
| Level-up, from `StatChanged` real level rising from a baseline | None: the game shows a level-up dialogue | Base Screenshot plugin (level-up screenshots); Idle Notifier-style notification only | Allowed |
| Random event targeting you: only when the event NPC interacts with the local player, never another player's | Rejected-features list bans helpers that *solve* random events; this only notifies that one is talking to you, and does not touch menus | Base Random Events plugin, same condition and cooldown | Allowed, notify-only |

Not done, deliberately: no menu changes for random events (the base plugin
already offers "Remove others' menu options"); no hint arrows or highlights
for Forestry objects (the base Woodcutting plugin draws its own); nothing
here sends input, and Repeat still stops on a click or key press.

### Training methods: the Blast Furnace pump, compliance (added 2026-11-14, task-20b05b6b)

Board, 2026-11-14, training Strength at the Blast Furnace pump: the same
badge as skilling, a countdown to when you must click again and to the
pump's own stop, and an alert with a voice line a little before each.

Facts, read 2026-11-14: OSRS Wiki, Pump (Blast Furnace): object 9090,
option Operate, "Operating the pump yields 2 Strength experience every
tick", "The pump can be operated for up to 100 minutes before automatically
stopping. However, you are typically logged out after 5 minutes ... this can
be changed in the Settings menu." Gameval (`runelite-api` 1.13.6, javap):
`ObjectID.BLAST_FURNACE_PUMP = 9090`, `AnimationID.BLAST_FURNACE_HUMAN_AIR_PUMP
= 2432`. The game's idle setting goes from 5 to 25 minutes (third-party
guides, 2026; the Board's "~25-30 min" is this). The Board's "forced stop
every hour" is the wiki's 100 minutes. RuneLite's `IdleNotifierPlugin`
(`checkIdleLogout`, master, read 2026-11-14) reads the logout as
`min(getKeyboardIdleTicks(), getMouseIdleTicks())` against
`getIdleTimeout()`, all client ticks (`Constants.CLIENT_TICK_LENGTH`, 20 ms).

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Badge raised by the player's own Operate click on the pump plus animating beside it, held by Strength XP or animation; same rows as skilling (`TrainingMethod`, `ObjectSkilling`) | None: own click, own animation, own stats | The tree/rock object badge here since 2026-11-04; base Blast Furnace plugin highlights the same objects | Allowed |
| "Re-click in 4:12": time left on the client's idle logout from its own idle counters, and an alert a minute before | Must not keep a player logged in or act on idleness | Base client Idle Notifier's "Idle logout" warning reads exactly these counters and warns 20 s ahead; Logout Timer plugin sets the timeout itself. This only counts down and makes a sound; it never moves, clicks or types | Allowed |
| "Stops in 97:30": 100 minutes from the click, an alert a minute before | None: a fixed, published game rule and the player's own click time | Base client Timers plugin counts down known game durations (potions, teleblock) | Allowed |
| "You've stopped pumping": no animation or Strength XP for the stopped delay; not on walking away or a fight | None | Idle Notifier; the plugin's own stopped alerts since 2026-11-03 | Allowed |
| New additive keys for the three alerts, appended to `published-config-keys.txt` | Config keys freeze at publish | Same as every earlier row | Allowed |

Not done: no input of any kind to stay logged in, and nothing for the
coal/ore runs, Giants' Foundry or other methods yet (`TrainingMethod` is the
table they slot into).

### Pump checks: world, stoking, coke, compliance (added 2026-11-14, task-f45717a8)

Board, 2026-11-14, pumping: tell me when I am not on World 302 or another
pumping world, when nobody is coking the stove on this world, and how long
until the stove needs coke.

Facts, read 2026-11-14:

- OSRS Wiki, [Pump (Blast Furnace)](https://oldschool.runescape.wiki/w/Pump_(Blast_Furnace)):
  "In order to receive experience, the Blast Furnace must be filled with
  Coke. In the event that the Blast Furnace is empty, experience gains will
  be halted until it is filled with Coke." "Operating the pump yields 2
  Strength experience every tick." "The current unofficial world for this is
  302 ... Alternatively world 303 can be as active as world 302." Default
  list: `302, 303`; the user edits it (`pumpWorlds`).
- OSRS Wiki, [Stove (Blast Furnace)](https://oldschool.runescape.wiki/w/Stove_(Blast_Furnace)?action=raw),
  infobox: `id1 = 9085` "There's not much coke in the stove", `id2 = 9086`
  "a fair amount", `id3 = 9087` "lots"; "It takes 30 spades of coke to
  completely fill up the stove". Burn rate: not published.
- RuneLite gameval `VarbitID` (master, read 2026-11-14): Blast Furnace
  varbits are the bar/ore counts, the coffer, `BLAST_FURNACE_TEMPERATURE_READING`
  (937) and `BLAST_FURNACE_FUEL_LOW_READING` (939); no named varbit for the
  stove's coke. 937/939 are readings of the temperature gauge interface, so
  they are only current while the player reads the gauge; not used.
- RuneLite's own Blast Furnace plugin (`BlastFurnacePlugin`, master): coffer
  overlay, foreman timer, conveyor/dispenser clickboxes. No stove state; no
  gameval varbit or animation for it.
- No refuel animation is named in gameval `AnimationID` that could be
  confirmed offline, so other players' refuelling is not watched; the empty
  stove is read from the player's own missing experience instead.

Design: `PumpChecks`. Wrong world: `client.getWorld()` against the list.
Nobody stoking: the pumping animation for 8 ticks without Strength XP (the
wiki's own consequence of an empty stove). Coke: the stove's look by object
id (through its impostor if it is a multiloc); the ticks between two drops in
a row with no refuel between are one step, and from a drop the time left is
that step for each look left, the current one included. Nothing shows until
a step is timed. Assumed, unverified in game: the steps are even, the
stove's spawned object id is one of 9085 to 9087, and a full stove still
looks "Lots" until it drops.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| "World 420: not a pumping world" on the badge, one alert when you start pumping off the list | None: the player's own world number against their own list | World Hopper and the world list show the world; nothing about other players | Allowed |
| "Stove: no one stoking": your own Strength XP stopped while you animate | None: own stats and animation | Idle Notifier, the plugin's stopped alerts | Allowed |
| "Coke runs out in 1:30": the stove's visible look over time, an alert a little before | No crowdsourcing or other players' data; no input | The stove's look is what the player sees; base Blast Furnace plugin overlays the same room's state (coffer); Timers counts down durations | Allowed |
| Other players' refuel animations | "No player group summaries" is about players, not the stove | Not built: no confirmed id, and the own-XP signal is enough | Not done |
| New additive keys (`alertWrongWorld`, `alertNoStoking`, `alertCokeLow`, `pumpWorlds`, sound/volume/repeat each), appended to `published-config-keys.txt` | Config keys freeze at publish | Every earlier row | Allowed |

Nothing is sent anywhere, no input is made, and nothing reads another
player.

### Forestry events: highlight the correct target, compliance (added 2026-11-20, task-6d52c576)

Board, 2026-11-20: "highlight like the other plugins do, showing which object
is the correct one." Run through `runelite-compliance`. Forestry events are
gathering events, not bosses or wave minigames, so the Boss & Combat list does
not apply; the feature as information given to the player is "which of the
objects on screen the event wants you to use".

Sources, read 2026-11-20: base `WoodcuttingPlugin` disassembled from the
`net.runelite:client:1.13.6` jar (`solveCircles`: ritual circle NPC ids
12520 to 12535, shape = offset / 4, colour = offset % 4, XOR of
`(16 << shape) | (1 << colour)`, the circle whose bit survives; `activeFlowers`:
a player on `HUMAN_PICKUPTABLE` (832) beside a bush NPC; `saplingOrder`: the
chat line "The sapling seems to love X as the first/second/third ingredient");
OSRS Wiki [Forestry](https://oldschool.runescape.wiki/w/Forestry),
[Enchantment Ritual](https://oldschool.runescape.wiki/w/Enchantment_Ritual),
[Pheasant Control](https://oldschool.runescape.wiki/w/Pheasant_Control),
[Rising roots](https://oldschool.runescape.wiki/w/Rising_roots),
[Friendly Ent](https://oldschool.runescape.wiki/w/Friendly_Ent_(Forestry_event)),
[Struggling sapling](https://oldschool.runescape.wiki/w/Struggling_sapling_(Forestry_event)),
[Flowering Tree](https://oldschool.runescape.wiki/w/Flowering_Tree_(Forestry_event)),
[Poachers](https://oldschool.runescape.wiki/w/Poachers_(Forestry_event)),
[Beehive](https://oldschool.runescape.wiki/w/Beehive_(Forestry_event)),
[Woodcutting Leprechaun](https://oldschool.runescape.wiki/w/Woodcutting_Leprechaun_(Forestry_event)).
Gameval ids from `runelite-api:1.13.6` (`NpcID`, `ObjectID`, `ObjectID1`,
`AnimationID.HUMAN_PICKUPTABLE`). The Hub search found no Forestry plugin
with real solver code (two candidates are unmodified templates); the base
plugin is the only precedent.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Ritual circle to stand on, from the five circle NPC ids | "No automatic indicators showing where to stand" is under Boss & Combat (bosses, wave minigames); a Forestry event is neither | Base Woodcutting plugin computes and highlights the same circle (`solveCircles`) | Allowed, with precedent |
| Flowering bush pair, from animations beside the bush and the "no flowers" chat lines | None | Base Woodcutting plugin's `activeFlowers`, which reads other players' pick-up animations the same way; nothing is kept beyond the scene or sent anywhere | Allowed, with precedent |
| Sapling ingredient order, from the game's own chat lines | None | Base Woodcutting plugin's `saplingOrder` | Allowed, with precedent |
| Special Rising Root, fox traps, rainbow, beeboxes, entlings, Freaky Forester: highlighted by spawn id | None | Base Woodcutting plugin outlines the same objects (roots, rainbows, nests, NPCs) | Allowed, with precedent |
| Empty pheasant nest: a nest with no pheasant NPC within one tile | None: public scene state | The wiki's "retrieve a pheasant egg from an unoccupied nest" | Allowed; **rule unverified in game** |
| Entling's prune, from its overhead request text | None: reads `OverheadTextChanged`, changes nothing | Wiki Friendly Ent request table (Breezy at the back = back; A leafy mullet = top and sides; Short back and sides = back and sides; Short on top = top) | Allowed; **table unverified in game** |

Not done, deliberately: no clicking, no menu change, no prediction of which
nest the pheasant lands in next, no hint arrows. The flowering bush pair is
only shown once the game has shown it (someone tended both), and the
sapling order only as the game says it; neither is guessed. Redwood trees,
tree respawn timers and the leprechaun's luck remain with the base plugin.

### Splashing mode (AFK Magic), compliance (added 2026-11-18, task-56b61cd3)

Board idea, 2026-11-18: when you attack a monster with a combat spell, show
your hit chance against it from your Magic attack bonus and the monster's
Magic defence, warn when the bonus is too high to splash, and optionally
alert when the setup breaks. Run through `runelite-compliance` first.

The feature as information given to the player: "your own Magic attack bonus,
and how likely your own cast is to land on the monster you chose to attack".
Own-account gear maths against public wiki data; nothing about other players,
no input, no menu change, no network at runtime.

| Element | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Own Magic attack bonus: sum of `ItemEquipmentStats.getAmagic` over `InventoryID.WORN` | None: own equipment | Base client Equipment Inspector and Item Stats plugins show the same item stats; this plugin's gear check reads `WORN` | Allowed |
| Hit chance on the NPC you attack, from the wiki's accuracy formula and a bundled wiki table of NPC Magic level and defence | Boss & Combat: "no content simulation", "no next-attack prediction". Not a boss mechanic or a prediction: a probability from your own gear against a public stat, for any NPC | Plugin Hub `dps-calculator` (LlemonDuck/dps-calculator; `plugins/dps-calculator` read 2026-11-18, commit `5b9e18c`): a side-panel plugin showing "your current gear's damage per second against NPC targets", with NPC stats chosen from presets or by right-clicking an NPC. It is now marked `unavailable` ("Very outdated"), archived 2025-02-01 because an API change broke it, not for a rule: no rejection was found. The base client's `NPCManager` also ships NPC stats for Opponent Information | Allowed, with precedent (the Hub entry is retired for age, not for compliance; say so in the PR) |
| Warning when the bonus is above -64 or the chance above a threshold | None | Same | Allowed |
| Alert when gear, spell or target changes while casting, through `Notifier` | Input Restrictions: a notification only, nothing is changed back | Base client `idlenotifier` notifies on state changes; this plugin's other alerts | Allowed |
| Casting detected from varbits `AUTOCAST_SET` / `AUTOCAST_SPELL` and a read-only `MenuOptionClicked` of `WIDGET_TARGET_ON_NPC` | Menu Restrictions: the event is read, never consumed or changed | Same read-only use as the rows above | Allowed |
| Monster table bundled as a TSV, built offline from the wiki's `infobox_monster` bucket | Plugin Hub: no dynamic code, no runtime HTTP added | Bundled wiki tables are already used here (fishing spots, Forestry ids); `getResourceAsStream` only | Allowed |

PvP: the hit chance is shown only for an NPC. A player target gets nothing
(no Magic defence is read from another player, which would be PvP scouting).

Formula source: OSRS Wiki, Damage per second/Magic, steps two to five, and
Splashing (the -64 bonus); both read 2026-11-18, quoted in `docs/splashing.md`.

Not done, deliberately: no auto-recast, no gear swapping, no clicking, nothing
that keeps you logged in or casting; no hit chance against players.

### Pillar sources, split pillars and presets (RUNELITE-442)

Checked 2026-11-20 with the runelite-compliance skill, against the forbidden list in `AGENTS.md`.
The feature in terms of what the player learns: how much of their OWN supplies and stats they have
left (ammo, runes, casts, special attack, run energy, charges, food, potion doses, boost), plus the
health bar of the one target they are already fighting.

| Source | Rule it lands near | Precedent | Verdict |
| --- | --- | --- | --- |
| Hitpoints, Prayer, Run energy, Special attack | none: the player's own stats | base Status Bars (hitpoints, prayer, run energy, special attack bars) | Allowed |
| Ammo (arrows, bolts, darts, chinchompas, blowpipe darts and scales) | none: own inventory and equipment, read-only | base Ammo plugin (ammo count overlay) | Allowed |
| Runes, Casts left, Cannonballs | none: own inventory and rune pouch | base Runepouch plugin; Hub Remaining Casts (already the precedent for `SpellCasts`, #59) | Allowed |
| Charges (trident, Sanguinesti, Tumeken's shadow, blowpipe) | none: read from the game's own chat lines | base Item Charges plugin reads the same lines | Allowed. Unverified: the exact wording of each message; the regexes are tolerant and a weapon shows nothing until its charges were checked once |
| Food (count, total heal), Prayer and restore doses, Stamina doses | none: own inventory. No combat prayer recommendation: it counts doses, it never says what to pray | counts of the player's own items, as the base Inventory Tags and Item Charges plugins do; no named Hub precedent checked | Allowed, no exact precedent: expect to defend it in the PR |
| Stat boost | none: own skill levels, as the existing boost timer | this plugin's Boost timer and the base Boosts plugin | Allowed |
| Target health, NPC | Boss & Combat: shows the health the game's own bar already shows; no attack timing, no prediction | base Opponent Information | Allowed |
| Target health, player | PvP target scouting; no level-based indicators | base Opponent Information shows a player's health bar and name too | Restricted: HP and name only. `PillarSnapshot` has no field for anything else, and `PillarValuesTest.aTargetIsItsNameAndHealthAndNothingElse` pins it |
| Split pillars | Interface Restrictions: draws over the game view, moves no click zone | base Status Bars draws bars in the same place | Allowed |
| Presets, auto-switch by weapon or activity | Input Restrictions: writes this plugin's own config only, never sends input or changes menus | the existing sidebar Presets | Allowed. Off by default |
| Preset storage | Forbidden Language Features: no file I/O, no Java serialization | RuneLite config, JSON through the injected Gson | Allowed |

Not done, deliberately: no ammo or rune use per kill, no damage history, no anything about another
player but name and health, no prayer or gear suggestions from the supplies.

---

## Phase 0.5, Measure before building

On a PvP world, instrument and log `Actor.getHealthScale()` and
`Actor.getHealthRatio()` for player actors across a range of HP levels.

Determine whether `maxHealth <= healthScale` holds for typical PvP hitpoints
levels. The base client's recovery math is exact only under that condition;
above it, the result is an interval and the stock plugin silently returns the
midpoint.

Report the achievable precision before any overlay work. If the result is an
interval, the overlay must present a range or a percentage. It must never render
an estimated value formatted as an exact integer.

Note the testing rule in `AGENTS.md`: you cannot verify in-game behaviour
yourself, and must not try. This phase is instrumentation you write and the
**user** runs.

### Phase 0.5 findings (completed 2026-08-26)

Measured with HealthScaleProbe against live NPCs and the local player.
Raw data: `.runelite/combat-vitals/health-scale-probe.csv`.

**`healthScale` is 30 for every actor observed**. four distinct Guard ids, a
Man, and a level-105 player. It is a fixed health-bar resolution, not the
actor's max health. The condition for exact recovery therefore reduces to
`maxHealth <= 30`.

- **NPC targets: exact.** Guard (maxHealth 22, healthScale 30, ratio 20)
  recovers min 15 / max 15, a single value. `NPCManager.getHealth()` gives
  the max health, so the NPC readout can print an integer honestly. Bosses
  above 30 hitpoints are the exception and fall to the interval case.
- **Player targets: an interval, never exact.** Any account above 30
  hitpoints, which is all of them. Worked example at 99 hitpoints and
  ratio 15: min 48, max 51, a 4-wide band. The base client prints the
  midpoint, 50, formatted identically to a known value.

**Consequence for Phase 2, binding:** the player readout must render a range
or a percentage. It must never format a recovered player health as a bare
integer. The "honest uncertainty" line in this brief is the whole point of
the plugin, not a nicety, stock is actively misleading here and that is the
gap worth shipping into.

Confirmed against a live player opponent: a live opponent, combat 91, healthScale
30 across ratios 23, 20 and 19 during an actual fight. Every actor measured
(NPC, local player, and opposing player) reports scale 30, so nothing about
the verdict is left resting on inference.

Interval width is roughly `maxHealth / (healthScale - 1)`, so about 3 hitpoints
at 80 max and about 4 at 99. That is wide enough to matter: in PvP it is the
difference between a hit killing and not, which is exactly the judgement a
midpoint printed as an integer invites a user to make wrongly.

Observed live during the same fight. An existing plugin displayed `29/88`
for this opponent while the probe recorded `ratio=10`. The 88 is exact, it
is the hiscores Hitpoints level. The 29 is not: healths 28, 29 and 30 all
produce ratio 10, and 29 is merely the midpoint, rendered in the same
typeface as the number beside it that is genuinely known. At the same
fight's `ratio=5` sample the band is {13, 14, 15} and the display reads 14.

This is the plugin's reason to exist, stated concretely: not that stock
lacks a range, but that stock presents a guess as a measurement at exactly
the moment a player is deciding whether their next hit kills.

#### Cross-account validation, 2026-09-02

Two accounts, `VinnyWanGogh` (96 max) and `VinnyLanGogh` (99 max), fighting on
world 316 with a probe on each client. Each side records its own hitpoints from
the orb and the ratio it observes for the other, joined on wall clock. 386
scored pairs.

**The recovery is correct.** Not one reading in 386 fell below its recovered
range. The inverse behaves identically whether the actor being observed is
yourself or somebody else, which until now was assumed rather than tested.

**But quantisation is the smaller error.** 32 readings (8.3%) sat above their
range, every one of them because the observed health bar lags healing. Median
catch-up 1203ms, worst 2405ms, two game ticks typically, four at worst. The
worst single reading was 19 hitpoints stale.

The direction is the evidence: 32 above, 0 below. A stale-low bar produces
exactly that asymmetry; a broken inverse would scatter both ways.

So the readout carries two errors of very different size:

| Source | Magnitude | When |
|---|---|---|
| Ratio quantisation | ±1 to ±2 | always |
| Bar lag after healing | up to ~20 | for ~2 ticks after the target eats |

**Consequence for Phase 2.** The lag is invisible to any client, nothing in
the API says an opponent ate, so it cannot be detected, flagged, or corrected,
and the base client carries it identically. It cannot be designed away. What it
does settle is the honesty argument, which had been resting on ±1: the number
is most likely to be badly wrong precisely when an opponent is eating to
survive, which is the moment a player most wants to trust it. Whatever Phase 2
renders should not imply a precision the data cannot support at exactly that
moment.

The join script is under `docs/phase-0.5/`. The raw captures are gitignored
rather than committed: they name real accounts, including an opponent who
had no say in appearing in a public repository.

---

## Phase 1, Reference reading

**Base client** (`runelite/runelite`, BSD-licensed, reuse with credit):

- `plugins/opponentinfo/OpponentInfoPlugin.java`, `InteractingChanged`
  handling, the 5-second opponent timeout, boss HP HUD text override
- `plugins/opponentinfo/OpponentInfoOverlay.java`, the ratio-to-health
  recovery math, NPC max HP via `NPCManager`, player max HP via hiscores,
  `hasHpHud()` suppression
- `plugins/opponentinfo/PlayerComparisonOverlay.java`, how the stat comparison
  is gated behind a config flag
- `plugins/hiscore/HiscorePlugin.java`, how lookups are gated on user action
- `client/hiscore/HiscoreManager.java`, caching and async behavior

**Plugin Hub reference:**

- `devrat0/npc-health-text-plugin`, overhead HP text rendering, per-NPC
  position overrides, color gradient, whitelist/blacklist filtering

**API surface:** `Actor.getHealthRatio()`, `Actor.getHealthScale()`,
`NPCComposition`, `NPCManager.getHealth()`, `OverlayManager`, `OverlayPosition`.

### Phase 1 findings, completed 2026-08-26

**Reuse from the base client.**

- `hasHpHud()` is NPC-only, it returns false for players outright. It reads
  `VarbitID.HPBAR_HUD_BOSS_DISABLED` and `VarPlayerID.HPBAR_HUD_NPC` and
  compares against the NPC's composition id. There is no in-game HUD to
  suppress against for a player target, so the suppression rule in Phase 2
  applies to NPCs only.
- `HiscorePlugin` gates its lookup on an explicit "Lookup" menu entry added
  behind `config.playerOption()`. That is the cleanest available statement of
  "in direct response to a user request" and is worth citing in the PR.

**Reuse from `devrat0/npc-health-text-plugin`.**

- Overhead drawing is `OverlayPosition.DYNAMIC` + `OverlayLayer.UNDER_WIDGETS`.
- Vertical placement resolves off `Actor.getLogicalHeight()`: TOP is the full
  height, MIDDLE is half, BOTTOM is 0, plus a configurable pixel offset, fed
  to `getCanvasTextLocation()`.
- Per-target overrides are a single config string of comma-separated
  `pattern:top|middle|bottom` entries, matched with RuneLite's own
  `WildcardMatcher`. This satisfies the Phase 2 requirement with no new
  dependency, which matters because non-RuneLite dependencies need hash
  verification and slow review.

**Do not copy from it.** It is a useful reference, not a model.

- It reads the boss bar with `client.getWidget(303, 0)` and parses the text
  out of it. `AGENTS.md` forbids both the hardcoded interface id and the
  manual interface/component combination. The base client's varbit check is
  correct and cheaper; use that.
- It iterates every visible NPC every frame. `AGENTS.md` forbids scanning the
  scene per frame, and this plugin has no need to: we track exactly one
  opponent, already delivered by `InteractingChanged`.
- Its formatter builds a template then strips empty brackets and stray
  separators back out with a chain of regexes. If Phase 2 offers a format
  string, design the placeholders so that unset values do not need cleaning
  up afterwards.

**The gap is confirmed.** That plugin is NPC-only, it has no player rendering
at all. Overhead health for a player target is not something a hub plugin
currently does, which is the differentiator, and also why it was the one item
worth asking about rather than assuming.

---

## Phase 2, Scope

### The overlay

This is the core deliverable. Concrete improvements over stock Opponent
Information:

- **Overhead rendering option.** Stock is a fixed corner panel only. Support
  drawing at the actor, with per-target vertical position override
  (`Top` / `Middle` / `Bottom`) so text does not collide with the top-screen
  boss health bar on large NPCs.
- **Honest uncertainty.** Where the recovered health is an interval rather than
  an exact value, display it as such. Do not present the midpoint as exact.
- **Configurable display format.** Number, percentage, both, or a user-defined
  format string. Optional decimal precision on percentages.
- **Color gradient** keyed to remaining health fraction.
- **Configurable opponent timeout.** Stock hardcodes a 5-second `WAIT`.
- **Persist-after-timeout option**. keep the readout up until the target dies
  or despawns, rather than when the in-game bar expires.
- **Whitelist / blacklist** filtering by name.
- **Suppression when redundant.** Stand down when the in-game HP HUD is showing
  the same information, mirroring the existing `hasHpHud()` check. Also detect
  whether stock Opponent Information is enabled and avoid drawing a duplicate
  panel over it.

The config class is deliberately absent from the skeleton. It arrives here, once
the option list above survives Phase 0. Config group must be `combat-vitals`, 
specific, per `AGENTS.md`, and never renamed afterwards without a migration.

### NPC targets

Max HP from `NPCManager.getHealth()`. Exact recovery works here. No lookup, no
network, no compliance surface.

### Player targets (PvP)

- Percentage from the health ratio, no lookup required.
- Exact or interval HP via the single-opponent hiscores lookup described in
  Phase 0.
- Two config flags, matching the base client's actual shape:
  `showPlayerHitpoints` (the HP lookup) defaults **on**;
  `showStatComparison` (the stat table) defaults **off**. Decided 2026-08-26.

  Correction: an earlier draft of this brief said the HP lookup mirrors
  `lookupOnInteraction()`. It does not. In the base client the lookup in
  `OpponentInfoOverlay.render()` is ungated by any config item;
  `lookupOnInteraction` (default false) gates only `PlayerComparisonOverlay`.
  Default-on therefore *is* stock precedent. Give it an off switch anyway;
  stock has none, and having one is worth stating in the submission PR.
- Overhead rendering and name whitelist/blacklist apply to player targets,
  not NPC-only. Decided 2026-08-26, without a Discord ask. Build it behind an
  `overheadForPlayers` toggle so the conservative fallback is a default flip
  rather than surgery on the render path.
- Handle the unranked case: a player absent from the hiscores must degrade
  cleanly to percentage display, not to a wrong number or an error.
- Optional: a combat stat comparison panel from the same cached result.

### Cut

Cut 2026-08-26, cut, not deferred. These sit near the "impossible switches in
PvP" language in Jagex's 2022 statement, and near `AGENTS.md`'s "no attack
counters" and "no PvP target scouting information". Nothing in the overlay
needs them. Do not reintroduce without revisiting Phase 0.

- Time-to-kill or kill-threshold estimates against a player target
- Damage-dealt history or DPS tracking scoped to a PvP opponent

---

## Phase 3, Engineering quality bar

`AGENTS.md` carries RuneLite's own rules for logging, threading, HTTP, config
naming, and packaging, and they apply in full. What is specific to this plugin:

- RuneLite dependency stays pinned to an explicit version. Already done, 
  `build.gradle` pins `1.12.37`; bump deliberately, never to `latest.release`.
  Note (Phase 0): `runelite-plugin.properties` sets `build=standard`, and the
  plugin-hub packager replaces `build.gradle` and `settings.gradle` at
  submission. The pin governs local development only, it does not make the
  hub build reproducible. Keep it for local determinism; claim no more.
- No mutation of injected shared singletons. In particular, do not call
  `registerTypeAdapter` on an injected `GsonBuilder`, build any Gson instance
  once into a field.
- Thread safety: overlay and plugin state is touched from both the client thread
  and RuneLite's scheduler. Use appropriate synchronization or concurrent
  collections. Do not rely on defensive copies alone.
- `shutDown()` must fully reverse `startUp()`, every overlay removed, all
  cached state cleared, no residual markers or listeners.
- No `return` inside a `finally` block. No `Future.get()` without a timeout.
- Real unit tests for the ratio-to-health recovery math, including the
  interval case and the `healthScale == 1` edge case. This math is pure and
  needs no client, so there is no excuse for it being untested.

---

## Phase 4, Getting it installed

Adoption is downstream of the plugin being good, but these are the parts that
are cheap and get skipped:

- **The Plugin Hub listing is the whole shop window.** `displayName`,
  `description`, and `tags` in `runelite-plugin.properties` are what users
  search and read. Tags are a search index, not decoration.
- **A README with screenshots.** Overhead rendering versus the stock corner
  panel is a visual difference, and one image argues it better than a paragraph.
- **Say what it replaces.** "Opponent Information, but it can draw over the
  target and it doesn't lie about precision" is a clearer pitch than a feature
  list.
- **Ship useful defaults.** A plugin that does nothing until configured gets
  uninstalled before it gets configured. The default state should be the
  stock-equivalent readout, with the new behaviour discoverable.
- **Do not duplicate stock.** The suppression rules in Phase 2 are an adoption
  feature as much as a correctness one: a plugin that double-draws over
  Opponent Information reads as broken.

Submission, per the plugin-hub README: fork `runelite/plugin-hub`, add a file
under `plugins/` containing `repository=<https clone URL>` and
`commit=<full 40-char hash>`, and open a PR. Non-RuneLite dependencies need
Gradle dependency verification with cryptographic hashes; the cleanest way to
keep that painless is to add no non-RuneLite dependencies at all. A BSD 2-Clause
licence is required and is already in `LICENSE`.

### Replace-more bundle, compliance verdicts (added 2026-11-18, RUNELITE-363)

Board, 2026-11-18: "the more we can replace, the better." Four features, each
checked against `AGENTS.md` before any code. Precedent marked **unverified**
was named from the task text and not yet read from source; it must be read
(Hub repo, licence, what it actually does) before the feature is built.

| Feature | Nearest rule | Precedent | Verdict |
|---|---|---|---|
| Themed boss health bars (RUNELITE-337) | None: own target's HP, already shown | Base Opponent Information; this plugin's existing overlay | Allowed |
| Boss HP bar markers at **user-set** percentages (a line at 50%, a label) | "No additional indicators of a boss mechanic" and "no advance warning of future hazards" | Hub `boss-health-indicators` (**unverified**, named by Board) | **Restricted.** Only thresholds the player types in, identical for every NPC, no built-in per-boss phase table (a table of phase HP is the plugin telling you a mechanic is coming). Under that form it is a manual helper |
| Per-boss presets of phase thresholds | Same rule, plus "no new high-end PvM boss plugins" | None | **Forbidden** as built-in data. Cut |
| Prayer book markers (highlight / label chosen prayers, player-set) | "No resizing prayer book click zones"; "no combat prayer recommendations" | Hub `prayer-markers` (**unverified**), base Screen Markers | **Restricted.** Draw only over the player's own chosen prayers, overlay only, no click-zone change, no input |
| Per-boss prayer presets | "No combat prayer recommendations", "no prayer switching indicators" | None | **Forbidden.** Presets may be named by the player, never shipped per boss. Cut the built-in ones |
| Flick reminder | "No flinch timing helpers"; Jagex bans automation of prayer | None found | **Not allowed to build until a precedent is read.** A tick metronome tied to the player's own prayer state with no boss input is the only form worth checking, and the verdict is open |
| Screen markers | None | Base Screen Markers | Allowed, only if worth adding over the base plugin |
| Farm run timers: herb, tree, fruit, hops, birdhouse, contract; per-patch status; "run ready" alert | None: own-account varbits and own timers | Base Time Tracking and Farming plugins read the same patch varbits | Allowed |
| Farm run voice alert ("Herb run ready") through `AudioPlayer`, both mutes, follow-game-volume | None: this plugin's own alert system (see Alert sounds above) | Same | Allowed. This is what base Time Tracking lacks |
| Spellbook presets: hide / reorder spells per preset | "No resizing spellbook components", "no moving or resizing click zones for spellbook", "no menu removal tricks" | Hub `spellbook-presets` (**unverified**) | **Blocked.** Hiding or moving spell widgets is the thing the rules name. Build nothing until the precedent's source shows exactly which widget calls it makes and that review accepted them |

Not built, recorded so it is not re-proposed: built-in per-boss phase tables,
built-in per-boss prayer presets, any prayer-switch cue tied to a boss.

Token budget: not measured this turn (`tokens.py` run was held by the gate).
Measure before any code lands; the Hub skips review above 200k.

Build order once the gaps close: farm run timers first (clean verdict, the
Board's voice-alert comment), then themed boss bars and user-set markers, then
prayer markers. Spellbook presets last, and only after its precedent is read.

---

## Runecrafting suite and Kourend Library: compliance verdicts (RUNELITE-467)

Status: verdicts only, no code yet. Written from the task brief and the rules in
`AGENTS.md`. Hub-plugin licences and page contents were **not** fetched (no
network in this run) and are marked UNVERIFIED; check each before any code is
borrowed. Default for every Hub plugin: reimplement from the behaviour, do not
copy, unless its licence is confirmed BSD-compatible, and credit the source in
`NOTICE`.

Rule applied everywhere: information, highlight or alert only. Nothing sends
input, adds server-bound menu entries, or removes menu options.

| Source feature | Verdict | Shape in CV |
|---|---|---|
| Stock Runecraft: altar/rift highlights, Abyss obstacle highlights, pouch contents and degrade, essence counts | KEEP | Highlights and a Live-tab card. Stock code is BSD-2; `EssencePouch` already ports it with credit. |
| Stock Kourend Library: book locations, customer request, shelf highlight | KEEP | Highlight of the shelf holding the requested book. Information only. |
| GOTR progress bar, portal timer, points, elemental/catalytic balance | KEEP | Information only. Not a boss prediction: GOTR is a minigame, so keep to current state (no next-attack or hazard forecasting). |
| GOTR "which guardians to use next" | RESHAPE | Guidance from current points balance only. Must not predict future spawns or highlight where to stand. Needs a second compliance read before building. |
| GOTR equip alert (missing robe/talisman) | KEEP | Alert only. |
| GOTR pouch time-to-degrade | KEEP | Computed from pouch degradation counter. |
| GOTR Autopilot (gotr-autopilot) | DROP the automation, RESHAPE to guidance | Never acts for the player. Only the equip alert and pouch degrade time survive. |
| Runecrafting Utilities (easy-empty) | RESHAPE | Any menu change that swaps or reorders entries (easy-empty) is risky. Keep only a visual "pouches ready to empty" hint, no menu edits. |
| Dense runecrafting (zom-dense-essence): blocks, chunks, dark/blood/soul altar progress | KEEP | Progress counters and highlights of currently available blocks/chunks. |
| Lap tracker (laps, runes/hour, xp/hour, lap time) | KEEP | Pure stats. |
| ZMI helper: runes from ZMI | KEEP | Counter. |
| ZMI helper: optimal path | RESHAPE | Highlights for the current step only; no multi-step route that tells the player where to stand. UNVERIFIED against precedent. |
| Pneck reminder | KEEP | Charge count and alert. |
| Pouch usage: fill/empty counts, essence held | KEEP | Counters. |
| Immersive Skilling | UNVERIFIED | Page not read. Build only our own "focus mode" (hide clutter while skilling) after checking it does not unhide hidden interface components or alter click zones. |

Open items before code: fetch each Hub page and licence, run
`runelite-compliance` on the two RESHAPE guidance items, then build in this order:
Runecraft parity, Kourend Library parity, GOTR, lap/ZMI/dense/pneck/pouch,
focus mode. Each needs tests and a source-feature to CV-feature map in the PR.

---

## Reporting

At the end of Phase 0 and Phase 0.5, stop and report before continuing. If any
feature under consideration lands near a Phase 0 constraint, raise it rather
than building it and asking later.
