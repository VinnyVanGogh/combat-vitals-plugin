# Thieving parity: Pyramid Plunder, Rogues' Den, Timers & Buffs, House Thieving

Task RUNELITE-464. Goal: turn the original plugins off and lose nothing.
This file is the compliance verdict (Phase 0) and the feature map. Status is
honest: only rows marked **done** have code and tests in this branch.

## Compliance verdict

- All four are read-only overlays/timers driven by game state the client
  already shows. No input, no automation, no outside host. Precedents: the
  stock RuneLite Pyramid Plunder, Rogues' Den and Timers & Buffs plugins
  (BSD-2). Nothing here is on the Rejected-or-Rolled-Back list or in the
  Jagex third-party client rules.
- House Thieving (Varlamore) is the Plugin Hub plugin `varlamore-house-thieving`
  (Sololegends; source `github.com/sololegends/runelite-varlamore-house-thieving`,
  Hub commit `ed8c58e`). Licence checked 2026-11-29: **MIT**, "Copyright (c)
  2023 Benjamin Zeigler" (manifest, LICENSE and README fetched from
  raw.githubusercontent.com via a fetch agent; the report is model-relayed).
  MIT is permissive and compatible with this repo's BSD-2, but needs the
  copyright notice kept if any code is copied. Rule applied anyway: nothing is
  copied; behaviour is reimplemented, and the author is credited. Its README
  lists: highlights for doors, escape, citizens and house owners; highlight
  and hint arrow for distracted citizens and nearby locked doors; a tooltip
  for valuables in inventory showing trade-in value; a sound on a new
  distracted citizen; a notification when the chest runs out; a notification
  after a time-since-distraction threshold; an option to mute bonus item
  sounds; an option to highlight all thievable objects. The README has no
  timer or lockpick-state section, so the task text's "owner away/returning
  timer" and "lockpick state" have no match in the original.
- Reflection, subprocesses, outside HTTP: none used. Voice clips go through
  the existing alert system.

## Constants verified in runelite-api 1.13.6 (`net.runelite.api.gameval`)

`VarbitID.NTK_ROOM_NUMBER`, `NTK_CURRENT_ROOM_LEVEL`, `NTK_PLAYER_TIMER_COUNT`,
`NTK_THIEVING_REQUIRED`, `NTK_URN1_STATE`..`NTK_URN15_STATE`,
`NTK_SARCOPHAGUS_STATE`, `NTK_GOLDEN_CHEST_STATE`, `NTK_TRAP_ACTIVE`,
`NTK_DOOR1_STATE`..`4`, `InterfaceID.NtkOverlay`, `ObjectID.NTK_GOLDEN_CHEST_*`,
`NpcID.NTK_MUMMY_*`; `VarbitID.STAMINA_ACTIVE`, `STAMINA_DURATION`,
`ANTIFIRE_POTION`, `TELEBLOCK_CYCLES`, `VENGEANCE_TIMELIMIT`,
`NZONE_OVERLOAD_POTION_EFFECTS`. Their *meaning* (what each value encodes)
is **unverified** until read in game; the first wiring step logs them at
debug level for the Board to confirm.

## Feature map

| Original feature | Our equivalent | Status |
|---|---|---|
| Pyramid Plunder: room number, thieving level per room | `PyramidPlunder.roomText/levelForRoom/nextRoomOpen` | **wired** (room text on the Thieving badge via `Varbits.PYRAMID_PLUNDER_ROOM`; level per room not shown; unverified in game) |
| Pyramid Plunder: timer + urgent warning | `PyramidPlunder.timerText/urgent` | **wired** (`VarbitID.NTK_PLAYER_TIMER_COUNT`, read as game ticks elapsed of a 500-tick run, shown as `Room 3/8 · 4:32` on the Thieving badge; the varbit id is test-checked equal to the stock plugin's `Varbits.PYRAMID_PLUNDER_TIMER`, and the stock plugin's source reads the same varbit as ticks elapsed of a run it sizes at 501 ticks (ours: 500), so the reading is confirmed from its source but still **unverified in game**; the badge's bar fills with time used, green to red, solid red in the last 30 s (`PyramidPlunder.timerFill`); no sound alert wired) |
| Pyramid Plunder: per-room loot and xp | `PyramidPlunder.roomLoot/roomXp/roomItems` | **wired** (room xp shown on the Thieving badge as "Room 3/8 · 240 xp", from Thieving xp rises while in a room; loot is every inventory count rise while in a room, valued at `ItemManager.getItemPrice` (GE price) and shown as "· 12k gp", or "· 3 items" when nothing has a price; the tally resets on a new room; `PyramidPlunder.inventory`, unit-tested in `PyramidPlunderTest`; the plugin's inventory event wiring is not; items with no GE price count as 0 gp; unverified in game) |
| Pyramid Plunder: highlight tomb doors, spear traps, urns, chest, sarcophagus | `PyramidPlunderMarks` + `PyramidPlunderOverlay`; settings `plunder*` (Skilling badge, "Pyramid Plunder highlights") | **wired** (same object ids and rules as the stock plugin, read from its source: an unopened door, urn, chest or sarcophagus is outlined by its impostor's id; spear traps only while `NTK_TRAP_ACTIVE` is 1; urns, chest and sarcophagus from the chosen room and up, default 9 = never, as the stock plugin. Not verified in game. The stock plugin's own infobox and "hide the default timer" are not covered: our timer is on the Thieving badge) |
| Rogues' Den: obstacle highlights and overlays | scene overlay | **blocked** (no `roguesden` directory was found in `runelite/runelite` master's `plugins` listing, so there is no stock source to read; the listing was model-summarised past its first 40k characters, so this is not fully confirmed. A second check on 2026-11-29 fetched `.../plugins/roguesden/{RoguesDenPlugin,RoguesDenOverlay,RoguesDenMinimapOverlay,Obstacles}.java` from raw.githubusercontent.com master: all four returned 404, and a fresh directory listing again showed no Rogues' Den entry (both reports model-relayed). The stock plugin is very likely gone from master, so a user has nothing to turn off. Needs a Board decision: reimplement from the OSRS wiki, or drop it) |
| Timers & Buffs: stamina, antifire, antipoison/venom, divine, overload, prayer enhance, teleblock, freeze, vengeance, thralls, cannon, home/minigame teleport, imbued heart | `BuffTimer` (catalogue, lengths, families) + `BuffTimers` (running timers, tick, death, format); `BuffVarbits` (the stock `onVarbitChanged` rules, fed from the plugin's varbit event); `BuffChat` (the stock `onChatMessage` rules: cannon, pickpocket stun, prayer enhance, Staff of the Dead, freeze line, Arceuus spells, silk dressing, blessed crystal scarab, liquid adrenaline; fed from the plugin's chat event); `BuffTeleports` (home and minigame teleport cooldowns, worked out from the last-used-minute varps against the wall clock, read on login, on start and when `buffTimers` is switched); the plugin's `ActorDeath` handler ends the death-cleared timers; `BuffTimersOverlay` (corner panel, one line per running timer, red in the last 10 s, fed from a per-tick snapshot) behind one master setting `buffTimers` (default off); `BuffFreeze` (the stock freeze rules: the freeze line starts ice barrage, a spot animation on the same game tick downgrades it to ice rush/burst/blitz, bind/snare/entangle start from their spot animation, moving ends it, Vorkath's spawn despawning ends the barrage; fed from the plugin's chat, `GraphicChanged`, game tick and NPC despawn events); `BuffToggle` (30 per-timer switches under "Buff timers shown", one per stock `show...` setting that covers a timer we have, all default on behind the master switch; the stock key list and defaults were read from its config; a switch turned off ends that timer and stops it starting; smelling salts has no stock switch so it follows the master switch; the stock "vengeance active", Arceuus cooldown, Tzhaar, Abyssal Sire, curse of the moons, Colosseum doom, burn damage, Scurrius and Tormented Demon toggles have no timer here, so no switch) | **partly built** (catalogue, tracker and the varbit/varp and chat rules are built and unit-tested (`BuffTimersTest`, `BuffVarbitsTest`, `BuffChatTest`); the panel draws the varbit-fed timers when `buffTimers` is on, as text lines with no icons (the stock plugin uses infoboxes with icons); the per-timer switches are unit-tested in `BuffToggleTest` (each reads its own setting, every key is a real default-on setting, the master switch wins; the plugin's config-change handler that ends a hidden timer is not); freeze rules are unit-tested in `BuffFreezeTest` (the plugin's event wiring is not; the spot animation ids are checked against the API constants, and the API names the burst and blitz impact constants the other way round from the spells, as the stock plugin's pairing shows); the stock Staff of the Dead removal on a weapon change is wired (`BuffChat.weapon`, fed from the worn-equipment container event; the staff set, built from the item variation mapping, is unit-tested, the plugin event wiring is not); the teleport cooldown and death handling are unit-tested only through `BuffTeleportsTest` and `BuffTimersTest` (the `ActorDeath` subscriber and the clock read are not); the Abyssal Sire stun, TzHaar wave timer and Mark of Darkness cooldown chat timers are not in the catalogue; the pickpocket stun is 8 ticks (10 for heroes and elves) where the stock plugin uses 5 s and 6 s; the overlay itself has no unit test; not verified in game) |
| House Thieving: owner away/returning timer, lockpick/door state, valuables, alerts, voice clips | new tracker + `AlertSounds` | todo (licence cleared as MIT, see Compliance verdict; NPC/object ids for Varlamore houses are not yet verified against the API) |

## Which plugins can be turned off

None yet. Turn nothing off until a row above reads **done** end to end
(wired, configurable, verified in game) for the plugin in question.
