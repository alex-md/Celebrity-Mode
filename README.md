# Fame Simulator

<img src="docs/images/celebrity-mode-icon.png" alt="Fame Simulator crown icon" width="96" height="96">

Feel famous in Gielinor. Even if you’re just killing chickens.

Fame Simulator gives your OSRS character an overenthusiastic fan club. Up to 100 simulated fans follow you around, comment on what you’re doing, cheer your levels, and have far too much to say about your gear. Turn on fan PMs for an inbox full of people asking whether it’s really you. It’s a little taste of RuneScape fame while you bank, skill, fight, or wander around.

The fans and their messages are cosmetic and visible only in your client. Other players won’t see them, and the plugin never sends messages to anyone.

## Your own fan club

- **Take an entourage everywhere.** Keep a few loyal followers or surround yourself with up to 100 fans. They arrive gradually and follow your route. After a longer pause, some find a viewing spot while most keep their place in the train.
- **Get hyped up for ordinary things.** Fans comment on banking, combat targets, your weapon, and recent skilling. They celebrate levels and react when you die. Apparently, your next bank trip is a big deal.
- **Experience the inbox chaos.** Optional simulated incoming fan PMs range from occasional messages to hundreds per minute in the native private-chat display.
- **Choose your kind of fame.** Pick outfits, formations, optional usernames, and chatter from occasional comments to everyone shouting over each other.
- **Give fans your own jokes.** Add catchphrases or running jokes, use only your custom lines, or mix them with built-in chatter.

Want a crowd that hypes up your Slayer trip or treats your bank organisation like a public event? That’s the idea. You can also use the fans for a fake celebrity encounter, an OSRS video bit, or a stream gag: recordings and streams that capture your RuneLite game view capture the crowd too.

## Get famous

Enable **Fame Simulator** in RuneLite, then click the gold **crown icon** in the sidebar.

1. In **Crowd**, choose a maximum of 1–100 fans, a formation, and an arrival pace—or try a crowd preset. Use **Show crowd** to hide or show your fan club without losing your settings.
2. In **Extras**, choose outfits, fan names, personal space, and travelling spread.
3. In **Dialogue**, choose how often fans talk. **Low** gives you individual comments, **Normal** makes a busy crowd, and **Spam** lets more people speak at once. Each fan still needs time to type. Built-in chatter works without writing any lines yourself.
4. For the full celebrity experience, enable **Fan PMs** in **Dialogue → Fan inbox** and choose a traffic intensity.

Crowd controls save as you change them. The regular RuneLite settings remain available and stay in sync with the sidebar.

## A crowd that settles and changes

Choose **Loose Crowd** for a clustered pack with some fans clicking alongside it, or **Trail** for a narrower breadcrumb-following train. Fans notice departures over several ticks, keep clicks briefly, and run to catch up at individual distances. Personal space keeps your tile clear and gives nearby open tiles a small preference. Followers can share tiles naturally. Maximum spread controls travelling width and the radius of idle gathering (1–8 tiles); fans following your path can stay farther behind. Changing these settings updates individual destinations.

When you stop, each fan notices at their own pace and chooses a nearby viewing spot. Some keep a comfortable spot they already occupy; others approach from behind or move alongside you. Fans keep separate start delays, slightly different walking paces, and their own destinations and pauses. Steps continue between game ticks, so a late or early tick does not make the whole crowd stop and restart together. After longer pauses, some fans join small groups and occasionally take a short walk. There is no shared quota or turn order for those walks. Quiet fans and screenshotters pause longer. Facing comes from movement, including turns and directional poses; idle chat and emotes preserve the last movement heading. Moving again brings fans back into following at different times. Collision checks and bounded detours keep ordinary catch-up on foot. Fans keep a chosen detour around an obstacle until it finishes, its goal changes, or new collision blocks it, rather than turning back toward the same wall after each step.

Your chosen crowd size is an approximate attendance target and an upper limit. Each visitor has an independent, randomized stay, with screenshotters generally leaving sooner and quieter fans or hypemen tending to linger. People walk away, leave a brief gap, and are replaced by new names, personalities, and outfits—even while you stand still. Departures are limited to roughly a tenth of the crowd at once; replacements arrive independently and use your arrival pace. A small crowd may briefly empty between visits. After an initial settling period of about six minutes, the attendance target can also drift within 20% below your limit, influenced by nearby real-player activity, local time, and randomness. Nearby activity is a local estimate, not a world population count.

Fans remember having acknowledged you during their visit. First-sighting lines are restricted to new visitors, and an established fan keeps that recognition through chat setting changes and scene reloads. Existing fans can still comment on activity, gear, goals, and talk to nearby companions.

Outfits are assembled from wearable items discovered in the game cache, rather than a short list of complete presets. Armour sets anchor the look; major matching pieces, weapons, and accessories are filtered by combat style and broad progression. Prestige capes require an appropriate outfit and weapon, novelty props such as coffins are excluded, and two-handed weapons suppress shields. Classification is based on item names, so unfamiliar future gear may need additional rules.

## Give your followers something to say

For your own jokes or creator bits, choose **My lines only** in **Dialogue**, or **Built-in + my lines** to keep the automatic commentary too. Paste one quote per line and click **Save lines**. Placeholder buttons insert character, gear, target, and skill references.

Quote edits stay as a draft until you save; **Revert** reloads the saved lines.

For example:

```text
{player} can we get a bank tour
all this gear just to forget a teleport
{player} brought the {gear}. we're saved
{target} can we get an autograph after this
i was here before the first 99
```

Quotes are chosen from your pool automatically. You can change the pool and other settings while the plugin is running, so swap in jokes whenever you like. Custom quotes aren't assigned to particular activities or triggered on cue.

| Placeholder | Replaced with |
| --- | --- |
| `{player}` | Your character’s current name |
| `{gear}` | Your equipped weapon’s name; `fit` when unavailable |
| `{target}` | Your current combat target; `opponent` when unavailable |
| `{skill}` | The recently observed skill; `skill` when unavailable |
| `{level}` | The level associated with the current skill context; `0` when unavailable |

Use one quote per line if your dialogue contains commas. A single line can also use commas to separate quotes. The plugin accepts up to 100 quotes, strips markup, and limits each displayed line to 100 characters, including substituted names.

## Reactions that follow what you’re doing

Built-in dialogue uses your character’s current activity to pick its subject. Open the bank and fans talk about supplies, gear setups, and bank tabs. Fight a monster and they can name the target. Switch weapons and someone may notice. Gain skill XP and the conversation can shift to that skill. Level reactions name the actual skill and level.

Most overhead chatter is brief: reactions like “omg”, greetings like “bro hi”, questions about whether it’s really you, quick requests, hype, and short jokes. Words, subjects, and typing styles combine across many different sentence structures. Activity comments still mention your current target, skill, or weapon when relevant, and occasional longer observations add variety. Nearby companions also occasionally talk to each other. There are 152 conversation topics, with exchanges lasting three to five messages and a third fan sometimes chiming in. Topics range from forgotten supplies and quest opinions to cold coffee, pets, friendly debates, and bank clutter. Some exchanges vary shared details like the town or boss being discussed. Conversation partners keep their movement heading rather than using a simulated look-at interaction. Recent topic memory keeps exchanges from immediately repeating; activity changes interrupt the conversation. Generated chatter also includes occasional letter slips, held keys, and keyboard reactions like `@@@@@`, `!!!`, or `asdfgh`. Loud personalities are more likely to get carried away; quiet fans stay restrained. These exchanges and typing variations use built-in or mixed dialogue mode. Custom lines keep your wording. The existing dialogue and jokes remain available.

Fans remember both recent wording and sentence structures across the crowd and individually. Swapping a name, item, or activity into the same template does not count as a fresh structure. Repetition checks preserve the mix of short and longer lines, and discourage simultaneous long comments with the same template. Fans also leave your name out of many messages.

Fans speak on independent schedules, with randomized starting times and pauses, so messages appear throughout the crowd instead of in synchronized waves. Each fan has a consistent typing pace. Longer messages take longer before their next comment, and stay visible until you can finish reading them. Event reactions also arrive with small delays between speakers. **Spam** shortens the pauses while still respecting typing time.

Crowd names and PM senders use the same procedural name generator. It combines words, personal names, pronounceable syllables, separators, and optional numbers. Names fit the game’s 12-character limit; crowd names avoid duplicates and your character’s name.

Fans also notice the place you're visiting and the things you examine. Surface-area chatter covers Lumbridge, Varrock, the Grand Exchange, Falador, Edgeville, Draynor, Catherby, Seers' Village, and East and West Ardougne. These are broad region labels; unknown areas, instances, and upper floors stay unlabelled. Examine remarks use the name you actually clicked and expire after eight ticks. After roughly a minute with no movement, combat, banking, or recent XP, fans can settle into quieter waiting-room jokes. These observations stay out of combat and have an additional 80-tick pause per fan.

Each visitor can remember the last combat target or skill they witnessed and bring it up while you're idle, from 20 to 500 ticks later. A fan waits at least 150 ticks between displayed callbacks. New arrivals have their own memory; ordinary region loading and chat-setting edits retain it, while scene resets (including teleports, hopping, logout, and hiding the crowd) clear it. Combat callbacks describe watching a fight, without assuming a kill or drop. These additions use built-in or mixed dialogue; your custom-only pool still controls every line in that mode.

Bank chatter currently detects an open bank interface; it does not identify the bank’s location. Gear comments refer to your equipped weapon. You can write location-specific lines into your custom quote pool for your favourite bank.

## Fan inbox

In **Dialogue → Fan inbox**, enable **Fan PMs** to simulate an incoming flood of direct messages. Fictional senders hype you up, ask for GP, advice or a group spot, act like old friends, or wonder whether it’s really you. Familiar fan messages still appear occasionally alongside the generated conversations. Most PMs are short greetings, reactions, and requests too. Occasional longer conversations remain in the mix. Recent wording and structure memory helps keep different senders from echoing the same template.

| Traffic intensity | Target average |
| --- | --- |
| Relaxed | ~20 PMs/min |
| Streamer | ~80 PMs/min |
| Global Celebrity | ~180 PMs/min |
| Peak World Record | ~360 PMs/min |

Arrivals are randomized, with natural clumps and lulls. PMs run independently of **Show crowd**, overhead chat frequency, and your custom quote pool. They start only while logged in; turning the feature off stops traffic and discards pending messages.

Messages use native incoming private chat, so the client controls the split-chat display, private-chat tab, colours, timestamps, transparency, and filtering. The plugin leaves your client settings alone. Sender names are plain: randomized badges are omitted because there is no standard configuration toggle for them. Other plugins may handle these local PMs as normal chat, including chat notifications or history.

**Play native notification sound** is optional and defaults to off. It uses the native UI sound at most once every two seconds and respects sound-effect volume and mute settings. Under load, pending traffic is capped and stale messages are dropped rather than replayed in a huge catch-up burst.

## Screenshots

Even the chicken pen gets an audience:

![Fans chatting about your gear in a chicken pen](docs/images/fans-at-chickens.png)

A larger crowd, the fan club controls, and incoming fan PMs in split chat (shown under the earlier Celebrity Mode name):

![Fame Simulator in game with 33 fans, native fan PMs, and sidebar controls](docs/images/celebrity-mode-in-game.png)

## Your fan club controls

The sidebar keeps crowd setup, dialogue, and appearance in three tabs, with a summary of the configured crowd and chatter at the top. Quick crowd presets set fans, formation, and frequency while keeping your quotes and appearance choices.

## Settings at a glance

| Setting | Default | What it does |
| --- | --- | --- |
| Crowd size / Fan limit | 8 | Set a maximum of 1–100 fans; visitors come and go independently; attendance can drift below the limit |
| Show crowd | On | Hide or show the fans without losing settings |
| Arrival pace | Gradual | Gradual, Quick, or Instant; applies to new arrivals |
| Formation | Loose Crowd | Choose Loose Crowd or the narrower Trail; fans gradually form small groups when you stop |
| Personal space | On | Keep your tile clear and prefer nearby open tiles; allow natural tile sharing |
| Maximum spread | 2 | Limit gathering radius and travelling width from 1–8 tiles; trailing followers may stay farther behind |
| Gear theme | Mixed | Choose Bob, bronze, F2P, midgame, fashionscape, modern gear, or mixed outfits |
| Show fan names | Off | Show simulated usernames above fans |
| Chat frequency | Spam | Off, Low, Normal, or Spam |
| Custom quotes | Empty | Add your own overhead dialogue |
| Quote source | Mixed | Built-in dialogue, custom quotes, or both; an empty custom-only pool is silent |
| React to events | On | Enable recognition, level and death reactions, and occasional stationary emotes |
| Enable fan PMs | Off | Simulate incoming messages in native private chat |
| Traffic intensity | Relaxed | Approximately 20, 80, 180, or 360 PMs/min |
| Play native notification sound | Off | Native UI sound, throttled to once per two seconds |
| Debug overlay | Off | Show movement diagnostics for development |

**Chat frequency: Off** disables all overhead dialogue, including event reactions. **React to events** controls event reactions and emotes; activity-aware built-in chatter follows **Quote source** and **Chat frequency**. In `CUSTOM_ONLY` mode, event dialogue also comes from your custom pool. Names are controlled separately.

## Recent changes

- Simplified formations to Loose Crowd and Trail. Saved Entourage and Swarm selections become Loose Crowd.
- Replaced the personal-space exclusion ring with a preference for nearby open tiles and natural sharing.
- Added short idle walks, small groups of companions, varied pauses, and a limit on simultaneous wanderers.
- Moved overhead text to a later draw layer to prevent the local player covering fan messages.
- Corrected equipment coverage so open hats retain hair and beards, while helmets and masks hide only the body parts specified by the item.

## Installation

Open RuneLite’s **Plugin Hub**, search for **Fame Simulator**, and click **Install**. Existing users receive approved updates through the Hub.

To run it locally for development, use JDK 17 and the checked-in Gradle wrapper:

```sh
./gradlew clean test jar
./gradlew run
```

The developer launcher opens RuneLite with the plugin loaded. Log in and enable **Fame Simulator** in the plugin panel.

See [development notes](docs/development.md) for build details, implementation, test coverage, and the remaining checks in a logged-in client.

## What to expect

Larger crowds can overlap and cost more to render. Start small and increase the count to suit your taste and hardware.

Fans cannot interact with the game or control your character. The plugin makes no network requests and includes no telemetry. Outfits currently use male body kits. Valuable-drop reactions are not implemented.

The screenshots above show the plugin running in a logged-in client, including the sidebar and split-chat fan PMs. Full transition, rendering, and performance checks remain; see the [live-check checklist](docs/development.md#verification-and-remaining-live-checks).

## Inspiration and license

[MikeS's Follower Buddy](https://github.com/MikeSpatol/follower-buddy) inspired the place and examine observations, witnessed callbacks, unhurried idle moments, and committed routes. The dialogue is written for this fan club and uses Celebrity Mode's existing chat and movement systems. Attribution and the upstream BSD license are bundled in [FOLLOWER-BUDDY-NOTICE.txt](src/main/resources/com/celebritymode/FOLLOWER-BUDDY-NOTICE.txt).

MIT; see [LICENSE](LICENSE).
