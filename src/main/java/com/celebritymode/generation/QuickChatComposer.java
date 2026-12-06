package com.celebritymode.generation;

import java.util.*;

/** Short chat grammar. Structure identities exclude slot values, names and typing decoration. */
public final class QuickChatComposer {
    private static final String[] SHOCK = {
        "omg", "no way", "wait", "nah", "hold up", "hol up", "what", "wtf", "wow", "oh wow",
        "wait what", "oh damn", "wait a sec", "no shot", "yooo", "oh", "damn", "wait fr",
        "huh", "nahhh", "omfg", "wait a minute", "ayo", "ooh", "bruhh", "okay wow", "sheesh",
        "aint no way", "noooo way"
    };
    private static final String[] HELLO = {
        "hi", "hey", "yo", "hello", "sup", "heyy", "hiya", "hey hey", "hii", "yoo", "hi hi",
        "heya", "what's up", "hello hello", "yo yo", "hey there", "evening", "hiya mate",
        "heyyy", "morning", "o/", "ay"
    };
    private static final String[] ADDRESS = {
        "bro", "dude", "mate", "man", "my guy", "boss", "bruh", "homie", "chief", "legend", "king", "fam"
    };
    private static final String[] REAL = {
        "real", "actually here", "really here", "online", "here for real", "the real one", "not a fake"
    };
    private static final String[] PRAISE = {
        "clean", "insane", "wild", "goated", "unreal", "huge", "sick", "so good", "nice",
        "solid", "elite", "cracked", "proper nice", "legit", "top tier"
    };
    private static final String[] REQUEST = {
        "add me", "say hi", "wave", "join the cc", "duo", "raid with us", "take a pic",
        "rate my gear", "carry me", "say hi to my clan", "show the bank", "show the setup",
        "1v1 me", "come raid", "sign my whip", "sign my rune scim", "say my name",
        "do an emote", "teach me toa", "send a raid", "come bossing", "duo nex",
        "do a drop party", "give a bank tour", "bless my rng", "put me in the vid"
    };
    // Plural or uncountable items only (safe after "spare ", "need ", "my ", "bringing ").
    private static final String[] ITEM = {
        "stams", "food", "runes", "gp", "prayer pots", "restores", "brews", "sharks",
        "karambwans", "tele tabs", "house tabs", "arrows", "cannonballs", "super combats", "supplies"
    };
    // Singular countable items without article (safe after "a ", "one ").
    private static final String[] SINGLE_ITEM = {
        "bond", "stam", "house tab", "ppot", "shark", "brew", "tele tab", "whip", "fang"
    };
    // Milestone / grind goals (safe after "gl on ", "here for ", "going for ").
    private static final String[] GOAL = {
        "99", "the pet", "the cape", "max cape", "a purple", "the diary", "a pb",
        "the log slot", "quest cape", "infernal cape", "quiver", "combat achievements",
        "the next level", "the rebuild", "green logging", "2k total", "base 90s", "the task"
    };
    // Buyable upgrades (safe after "saving for ", "worth buying ").
    private static final String[] UPGRADE = {
        "a tbow", "a shadow", "a scythe", "bowfa", "a fang", "torva", "masori", "ancestral",
        "voidwaker", "a dwh", "rigour", "full crystal", "a bond", "the next upgrade"
    };
    private static final String[] PLACE = {
        "the cc", "discord", "my clan", "the group", "the boys", "my friends", "the gc",
        "my duo", "my team", "the raid group", "the clan chat", "my gim group"
    };
    private static final String[] EXCUSE = {
        "my farm run", "my herb run", "my slayer task", "the quest", "my bank tabs",
        "my birdhouse run", "my clue", "my raid", "my dailies", "my cg grind",
        "my agility laps", "my vorkath trip", "my seaweed run", "my fishing spot",
        "my mahogany homes", "my bank cleanup", "my diary grind"
    };
    private static final String[] ACTION = {
        "bankstanding", "following", "lurking", "taking notes", "watching", "tagging along",
        "vibing", "waiting", "chilling", "hanging out", "spectating", "wandering", "catching up",
        "snacking", "people watching", "avoiding chores", "procrastinating", "listening to music",
        "passing through", "wasting xp", "soaking up the rng"
    };
    private static final String[] CERTAINTY = {
        "actually", "really", "legit", "seriously", "genuinely", "honestly"
    };
    private static final String[] CONTENT = {
        "toa", "tob", "cox", "nex", "zulrah", "vorkath", "slayer", "clues", "questing",
        "pvm", "barrows", "inferno", "colosseum", "cg", "duo raids", "wildy bosses",
        "gwd", "gotr", "tempoross", "skilling", "dt2 bosses", "muspah", "perilous moons",
        "hydra", "corp", "a farm run", "a clan event"
    };
    private static final String[] TOPIC = {
        "cape", "pet", "gear", "bank", "account", "setup", "weapon", "clog",
        "total level", "fashionscape", "stats", "loot", "kc", "pb", "clue luck",
        "last vid", "stream"
    };
    private static final String[] ROLE = {
        "duo", "tank", "third", "learner", "dps", "carry", "teammate"
    };
    private static final String[] KEEPSAKE = {
        "pic", "screenshot", "screenie", "group pic", "photo"
    };
    private static final String[] SNACK = {
        "toast", "biscuits", "crisps", "pizza", "sandwiches", "noodles", "popcorn",
        "leftovers", "ramen", "chips", "cookies"
    };
    private static final String[] DRINK = {
        "tea", "coffee", "water", "iced coffee", "hot chocolate", "energy drink"
    };
    private static final String[] PET = {
        "cat", "dog", "kitten", "puppy"
    };
    private static final String[] DISTRACTION = {
        "laundry", "the dishes", "homework", "a work email", "my phone", "a meeting",
        "tidying up", "dinner"
    };
    private static final String[] TOWN = {
        "lumbridge", "varrock", "catherby", "falador", "ardy", "yanille", "draynor",
        "seers", "canifis", "prif", "kourend", "ge"
    };
    private static final String[] BOSS_DRY = {
        "cg", "toa", "cox", "bandos", "zulrah", "vorkath", "hydra", "cerb", "nex", "barrows", "dt2"
    };

    // First-sighting short lines (never emitted when newcomer == false).
    private static final String[] SHORT_ARRIVAL = {
        "{shock}", "{shock} {hello}", "{player}??", "{shock} it's {player}", "it's {player}",
        "is that {player}?", "you're {real}?", "{address} you're {real}", "is this {certainty} you?",
        "{shock} you're here", "{player} is {real}", "{place} needs proof", "telling {place}",
        "{praise} timing", "{player} spotted", "{shock} same world", "{shock} not a lookalike",
        "{shock} {player}", "{address} no way", "wait is that really {player}?",
        "{shock} a celebrity", "right clicked just to be sure", "checked hiscores, it's u",
        "{hello} {player}!!", "no way i logged in to this", "{place} is gonna lose it",
        "am i on stream?", "hi youtube", "hi stream", "wait are u recording?",
        "is that an L or an i?", "just walked right past {player}"
    };

    // Ongoing / general short lines (always valid, even after hanging around).
    private static final String[] SHORT_ONGOING = {
        "{hello}", "{address} {hello}", "{hello} {player}", "{address}??", "{certainty}??",
        "{request}?", "{request} pls", "can you {request}?", "{address} {request}",
        "{player} {request}", "{praise} gear", "that setup is {praise}", "looking {praise}",
        "{praise} account", "gl on {goal}", "{goal} next?", "here for {goal}",
        "hi from {place}", "{place} sent me", "i'm just {action}", "back to {excuse}",
        "there goes {excuse}", "forgot about {excuse}", "{keepsake} pls", "{request} then i'll go",
        "{hello} again", "{address} look", "{player} hi hi", "{address} say something",
        "{shock} a whole crowd", "worth the xp loss", "one sec {place}", "{certainty} made my day",
        "{hello} from work", "{hello} from mobile", "{content} later?", "{content} next?",
        "{content} tips?", "{content} anyone?", "{praise} {topic}", "{topic} check",
        "{address} your {topic}", "{topic} goal?", "{shock} that {topic}", "need a {role}?",
        "i'll bring {item}", "who's on {content}?", "{content} with {place}?", "{request} for {place}",
        "{address} that {topic}", "{place} says {hello}", "one more {keepsake}", "{certainty} {action}",
        "{address} gl on {goal}", "{snack} break?", "anyone brought {snack}?", "{snack} acquired",
        "need more {snack}", "{snack} review: {praise}", "brb getting {snack}", "forgot my {drink}",
        "{drink} went cold", "{drink} check", "refilling my {drink}", "{drink} and {action}",
        "{pet} on the keyboard", "my {pet} wants attention", "{pet} is supervising",
        "{pet} stole my chair", "{distraction} can wait", "avoiding {distraction}",
        "back after {distraction}", "{distraction} interrupted me", "{town} later?",
        "i always get lost in {town}", "{town} nostalgia", "miss hanging out in {town}",
        "best music in {town}", "any {content} learners here?", "{content} after snacks",
        "{goal} eventually", "saving for {upgrade}", "{upgrade} worth it?", "still saving for {upgrade}",
        "{item} packed", "forgot my {item} again", "full inv of {item}", "i swear i packed {item}",
        "{topic} looking {praise}", "{topic} appreciation club", "{role} reporting in",
        "volunteer {role}", "i'm on {role} duty", "{keepsake} quality: {praise}",
        "{place} would love this", "{place} on tour", "the {action} continues",
        "professional {action}", "{action} with witnesses", "{action} pays zero gp",
        "brb, doorbell", "back, what did i miss?", "water break", "stretch break",
        "lost my train of thought", "wrong chat sorry", "wc", "missed a key there",
        "my mouse needs charging", "why is my inventory full", "excellent company here",
        "this beats solo grinding", "glad i tagged along", "who brought the snacks",
        "saving this tile for a friend", "anyone else avoiding chores", "music on, brain off",
        "comfortable little crowd", "need a bank cleanup", "one more trip, probably",
        "chair's making noises again", "checking the wiki again", "forgot why i logged in",
        "i live on this tile", "social xp incoming", "taking the scenic route",
        "how's everyone's day?", "50/50 either u get it or u dont", "did u talk to oziach?",
        "what plugin is that?", "dry at {boss_dry} send help", "spooned rng pls",
        "next vid when?", "loved the last vid", "content creator rng", "sleep is xp waste",
        "anyone got a spare {single_item}?", "my bank is a mess", "posture check everyone",
        "hydrate check", "this is the real endgame", "just get the drop lol",
        "92 is half of 99", "how's the grind treating u?", "any fun goals this week?"
    };

    // First-sighting medium lines (never emitted when newcomer == false).
    private static final String[] MEDIUM_ARRIVAL = {
        "{place} won't believe i found you",
        "{shock} i wasn't expecting to see {player}",
        "{place} is going to ask for proof",
        "{certainty} thought you were a lookalike",
        "{address} i logged in at the right time",
        "{shock}, {place} said you were here",
        "literally watching your vid on monitor 2 and u walk past",
        "had to right click twice to make sure it's really {player}",
        "wait is this actually {player} or a capital i trick?",
        "didn't expect to run into {player} on this world",
        "my {place} is going to think i photoshopped this",
        "been watching your stuff for ages, cool seeing u in game"
    };

    // Ongoing medium lines (always valid).
    private static final String[] MEDIUM_ONGOING = {
        "i was doing {excuse} before this",
        "can you {request} before you leave?",
        "{hello}, what's the next grind?",
        "gl on {goal}, i'll stay out of the way",
        "i'm meant to be doing {excuse}",
        "one {keepsake} and i'll get back to {excuse}",
        "{player}, got room for one more?",
        "still saving up for {upgrade}, slow progress",
        "{place} says {hello}",
        "{certainty} forgot what i logged in for",
        "my {excuse} has been waiting 20 mins because of this",
        "just finished a {boss_dry} dry streak, taking a break here",
        "xp per hour is officially zero and honestly no regrets",
        "your vids got me back into osrs, appreciate the content",
        "always tell myself one more trip and then it's 2am",
        "how do you keep your bank tabs organized? mine's chaos",
        "trying to learn {content} this week, wish me luck",
        "finally got my fire cape yesterday, felt huge",
        "im 300 dry at {boss_dry}, send some of that rng over",
        "if anyone asks, this counts as clan bonding",
        "i'm supposed to be working right now so shh",
        "entity hider was on and i wondered why chat was moving so fast",
        "doing clues to procrastinate my slayer task as usual",
        "hope rng treats you well today, {player}"
    };

    private QuickChatComposer() {}

    public static FanUtterance generate(Random random, String tone, String player,
            String category, String gear, String target, String skill, boolean compact) {
        return generate(random, tone, player, category, gear, target, skill, compact, true);
    }

    public static FanUtterance generate(Random random, String tone, String player,
            String category, String gear, String target, String skill, boolean compact, boolean newcomer) {
        String safeTone = tone == null ? "" : tone.toUpperCase(Locale.ENGLISH);
        String safePlayer = player == null ? "" : player;
        String safeCategory = category == null ? "" : category.toLowerCase(Locale.ENGLISH);
        String safeGear = gear == null ? "" : gear;
        String safeTarget = target == null ? "" : target;
        String safeSkill = skill == null ? "" : skill.toLowerCase(Locale.ENGLISH);

        List<String> situational = new ArrayList<>();
        List<String> situationalMedium = new ArrayList<>();
        boolean urgentCategory = false;

        switch (safeCategory) {
            case "recognition":
                urgentCategory = true;
                Collections.addAll(situational,
                        "{shock} it's {player}", "is that {player}?", "{player}??",
                        "{shock} {player}!!", "no way, {player}?", "wait is that the real {player}?",
                        "{address} it's {player}", "{player} spotted", "{shock} same world as {player}",
                        "{place} won't believe i found {player}", "right clicked twice, that's {player}",
                        "hi youtube!!", "wait am i on stream?", "no shot it's actually {player}",
                        "{hello} {player}, huge fan");
                break;
            case "low_health":
                urgentCategory = true;
                Collections.addAll(situational,
                        "food check", "{address} eat", "watch your hp", "hp??", "got food?",
                        "{shock} your hp", "eat pls", "don't risk it", "heal first",
                        "{address} food check", "pleae", "safe up!!", "1 tick from lumby",
                        "brew up!!", "chancing it for content?", "ring of life check",
                        "eat a shark pls", "lumby express incoming", "{address} ur hp is low");
                Collections.addAll(situationalMedium,
                        "{address} eat before u end up in lumbridge",
                        "chancing that hp for content is actually wild",
                        "watch your hp {player}, don't risk the supplies");
                break;
            case "gear":
            case "gear_change":
                if (!safeGear.isEmpty()) {
                    Collections.addAll(situational,
                            "{praise} {gear}", "{gear}??", "{shock} the {gear}",
                            "{gear} worth it?", "nice upgrade", "that {gear} is {praise}",
                            "{address} that {gear}", "flexing the {gear}", "casual {gear} switch",
                            "gearing up with {gear}?", "one day i'll afford {gear}",
                            "clean {gear} drip", "fashionscape on point", "let me see the setup");
                    Collections.addAll(situationalMedium,
                            "how long did it take you to get the {gear}?",
                            "casual {gear} flex right in front of us",
                            "is the {gear} actually worth upgrading to first?");
                }
                break;
            case "combat_target":
                if (!safeTarget.isEmpty()) {
                    Collections.addAll(situational,
                            "gl at {target}", "{target} kc?", "{target} loot?",
                            "{address} get that {target}", "{target} pet soon?",
                            "{target} again?", "how's {target}?", "{target} tips?",
                            "dry at {target}?", "{target} pb?", "{target} task?",
                            "manifesting a {target} drop", "hope {target} pays out");
                    Collections.addAll(situationalMedium,
                            "how many kc are you at for {target} now?",
                            "manifesting a {target} pet on this trip for you",
                            "any tips for learning {target}? still dying there");
                }
                break;
            case "combat":
                Collections.addAll(situational,
                        "gl on the kill", "got supplies?", "drop soon", "{praise} hit",
                        "one more kc", "send it", "pet this kill", "loot check",
                        "clean pray flicks", "big spec", "50/50 this kill",
                        "clog popup incoming", "rng bless this kill");
                Collections.addAll(situationalMedium,
                        "how many kills per trip are you getting here?",
                        "calling a collection log popup on this next kill");
                break;
            case "banking":
                Collections.addAll(situational,
                        "bank tour?", "{praise} bank", "supplies check", "gearing for what?",
                        "show the tab", "bankstanding gang", "buying what?",
                        "{address} how much gp", "bank value?", "back for supplies?",
                        "forgot something?", "regearing?", "whats the next trip?",
                        "messy bank tab club", "classic bankstand");
                Collections.addAll(situationalMedium,
                        "what are you gearing up for next, {player}?",
                        "forgot a teleport at the bank? happens to all of us",
                        "we need a bank tab reveal one of these days");
                break;
            case "walking":
            case "running":
                Collections.addAll(situational,
                        "where we going?", "{address} wait", "coming with", "wait for me",
                        "run energy??", "{place} incoming", "slow down pls", "following you",
                        "follow train!", "got stams?", "my run energy is cooked",
                        "graceful check", "on a mission", "dont leave us behind",
                        "where's the adventure?");
                Collections.addAll(situationalMedium,
                        "wait up my agility level can't keep up with this",
                        "we've got a whole follow train going now lol");
                break;
            case "idle":
                if (!newcomer) {
                    Collections.addAll(situational,
                            "afk?", "chill break?", "bankstanding meta", "what's the next move?",
                            "waiting on someone?", "planning the next grind?", "taking a breather?",
                            "checking the wiki?", "gearing up soon?", "brain afk?");
                }
                break;
            default:
                if (!safeSkill.isEmpty()
                        && !safeCategory.equals("social")
                        && !safeCategory.equals(safeTone.toLowerCase(Locale.ENGLISH))) {
                    Collections.addAll(situational,
                            "{skill} goal?", "gl on {skill}", "{skill} xp?", "{skill} level?",
                            "{skill} grind", "{address} {skill} tips?", "{skill} cape soon?",
                            "{skill} lvls?", "going for 99 {skill}?", "{skill} pet yet?");
                    addSkillSituational(situational, situationalMedium, safeSkill);
                }
                break;
        }

        List<String> personality = new ArrayList<>();
        switch (safeTone) {
            case "REQUEST":
            case "BEGGAR":
                if (newcomer) {
                    Collections.addAll(personality,
                            "{player} pls add me", "notice me {player}", "can i get a quick add?");
                }
                Collections.addAll(personality,
                        "spare {item}?", "{item} pls", "spare a {single_item}?",
                        "{address} i'm broke", "{request} pls", "budget setup?",
                        "need {item}", "{player} {item}?", "{certainty} need a carry",
                        "one {single_item}?", "rate my midgame gear?", "any gp tips?",
                        "carry me thru toa?", "clan invite pls?");
                break;
            case "SKEPTIC":
                if (newcomer) {
                    Collections.addAll(personality,
                            "is this {certainty} you?", "you're {real}?", "real {player}?",
                            "not a lookalike?", "{player} or a fake?", "{address} prove it",
                            "wait the real one?", "{certainty} your account?", "{shock} is it you",
                            "capital i or lowercase L?", "paid actor?");
                }
                Collections.addAll(personality,
                        "alright maybe u are real", "checked hiscores, checks out",
                        "still not 100% convinced tbh", "suspiciously good rng",
                        "bet u have an alt funding this", "u play like the real one at least",
                        "alright u passed the vibe check", "say something only {player} would say",
                        "definitely paid jagex for that luck", "hmm checks out so far");
                break;
            case "SCREENSHOTTER":
                if (newcomer) {
                    Collections.addAll(personality,
                            "{certainty} need proof", "{place} needs a pic", "wait let me screenshot");
                }
                Collections.addAll(personality,
                        "pic pls", "{keepsake}?", "{keepsake} for {place}?", "hold still pls",
                        "{address} one pic", "{player} wave", "say hi to {place}",
                        "face south for the pic", "do a skillcape emote pls",
                        "one more, someone photobombed", "wait my entity hider was on",
                        "crop me in pls", "stand still 2 secs");
                break;
            case "MEMER":
                if (newcomer) {
                    Collections.addAll(personality,
                            "{shock} paparazzi", "mom get the camera", "hi youtube!!", "put me in the vid");
                }
                Collections.addAll(personality,
                        "rip {excuse}", "{action} simulator", "{place} takeover",
                        "{address} the xp waste", "{excuse} can wait", "{place} side quest",
                        "unplanned {action}", "{certainty} no xp today", "efficiency left the chat",
                        "socializing lvl 99", "bankstanding meta", "xp waste convention",
                        "we are all npcs now", "follow train to varrock?", "buying gf 10k (jk)");
                break;
            case "QUIET":
                if (newcomer) {
                    Collections.addAll(personality, "hey, big fan", "nice seeing you online");
                }
                Collections.addAll(personality,
                        "gl", "{hello}", "just {action}", "{praise} setup",
                        "gl on {goal}", "nice seeing you", "don't mind me",
                        "{hello} from {place}", "respect the grind", "hope rng treats u well",
                        "enjoy the session", "chill vibes here");
                break;
            default:
                if (newcomer) {
                    Collections.addAll(personality,
                            "{shock} {player}", "{address} no way", "{address} you're {real}",
                            "{shock} i'm here", "the legend himself", "actual goat spotted");
                }
                Collections.addAll(personality,
                        "{praise} account", "{certainty} a fan", "huge fan",
                        "{player} let's go", "{praise} session", "{place} is hyped",
                        "your last vid was {praise}", "manifesting drops for u",
                        "gl legend", "u got me into {content}", "actual goat");
                break;
        }

        List<String> shortPool = new ArrayList<>(Arrays.asList(SHORT_ONGOING));
        if (newcomer) shortPool.addAll(Arrays.asList(SHORT_ARRIVAL));

        List<String> mediumPool = new ArrayList<>(Arrays.asList(MEDIUM_ONGOING));
        if (newcomer) mediumPool.addAll(Arrays.asList(MEDIUM_ARRIVAL));

        List<String> pool;
        if (urgentCategory && !situational.isEmpty()) {
            pool = !compact && !situationalMedium.isEmpty() && random.nextBoolean()
                    ? situationalMedium : situational;
        } else if (!compact) {
            pool = !situationalMedium.isEmpty() && random.nextInt(100) < 45
                    ? situationalMedium : mediumPool;
        } else {
            int roll = random.nextInt(100);
            int sitThreshold = safeCategory.equals("idle") ? 25 : 65;
            pool = roll < sitThreshold && !situational.isEmpty() ? situational
                    : roll < 85 ? personality : shortPool;
            // A substantial shared pool keeps personalities from becoming a small repeated script.
            if (random.nextInt(3) == 0) pool = shortPool;
        }

        if (pool.isEmpty()) pool = Arrays.asList("gl on {goal}", "{content} later?", "{praise} setup");
        String pattern = pool.get(random.nextInt(pool.size()));

        Map<String, String> slots = new LinkedHashMap<>();
        slots.put("player", safePlayer.isEmpty() ? "you" : safePlayer);
        slots.put("shock", pick(SHOCK, random));
        slots.put("hello", pick(HELLO, random));
        slots.put("address", pick(ADDRESS, random));
        slots.put("real", pick(REAL, random));
        slots.put("praise", pick(PRAISE, random));
        slots.put("request", pick(REQUEST, random));
        slots.put("item", pick(ITEM, random));
        slots.put("single_item", pick(SINGLE_ITEM, random));
        slots.put("goal", pick(GOAL, random));
        slots.put("upgrade", pick(UPGRADE, random));
        slots.put("place", pick(PLACE, random));
        slots.put("excuse", pick(EXCUSE, random));
        slots.put("action", pick(ACTION, random));
        slots.put("certainty", pick(CERTAINTY, random));
        slots.put("content", pick(CONTENT, random));
        slots.put("topic", pick(TOPIC, random));
        slots.put("role", pick(ROLE, random));
        slots.put("keepsake", pick(KEEPSAKE, random));
        slots.put("snack", pick(SNACK, random));
        slots.put("drink", pick(DRINK, random));
        slots.put("pet", pick(PET, random));
        slots.put("distraction", pick(DISTRACTION, random));
        slots.put("town", pick(TOWN, random));
        slots.put("boss_dry", pick(BOSS_DRY, random));
        slots.put("gear", safeGear);
        slots.put("target", safeTarget);
        slots.put("skill", safeSkill);

        String body = pattern;
        for (Map.Entry<String, String> slot : slots.entrySet()) {
            body = body.replace("{" + slot.getKey() + "}", slot.getValue());
        }

        boolean quiet = safeTone.equals("QUIET");
        // Optional brief address, never an automatic follow-up sentence.
        if (compact && !quiet && body.length() < 24 && !pattern.contains("{address}")
                && !pattern.contains("{player}") && !pattern.contains("{hello}")
                && random.nextInt(4) == 0) {
            body = pick(ADDRESS, random) + " " + body;
        }
        // Occasional natural player mention without forcing it on every short line.
        if (!pattern.contains("{player}") && !safePlayer.isEmpty() && random.nextInt(5) == 0) {
            body = random.nextBoolean() ? safePlayer + " " + body : body + " " + safePlayer;
        }

        int style = random.nextInt(20);
        if (style == 0 && !quiet) {
            body = body.toUpperCase(Locale.ENGLISH);
        } else if (style < 4 && !body.isEmpty()) {
            body = Character.toUpperCase(body.charAt(0)) + body.substring(1);
        } else if (style < 7) {
            body = body
                    .replace("you're ", "ur ")
                    .replace(" you ", " u ")
                    .replace(" your ", " ur ")
                    .replace("you?", "u?")
                    .replace("right now", "rn")
                    .replace("though", "tho")
                    .replace("probably", "prob");
            if (body.startsWith("you ")) body = "u " + body.substring(4);
            if (body.startsWith("your ")) body = "ur " + body.substring(5);
        }

        if (!quiet && random.nextInt(12) == 0
                && !body.endsWith("?") && !body.endsWith("!")
                && !body.contains("lol") && !body.contains("haha")) {
            body += random.nextBoolean() ? "!" : " lol";
        }

        // Rare unusually long actor/item names still fit the overhead limit at a word boundary.
        if (body.length() > 100) {
            int boundary = body.lastIndexOf(' ', 100);
            body = body.substring(0, boundary > 0 ? boundary : 100);
        }
        return new FanUtterance(body, pattern);
    }

    private static void addSkillSituational(List<String> situational, List<String> medium, String skill) {
        switch (skill) {
            case "agility":
                Collections.addAll(situational,
                        "rooftops are pure pain gl", "marks of grace grind?", "seers or ardy?",
                        "how do u stay awake training agility", "gl on squirrel pet");
                Collections.addAll(medium,
                        "respect to anyone willingly training agility right now");
                break;
            case "runecraft":
            case "runecrafting":
                Collections.addAll(situational,
                        "who hurt u to train rc", "gotr or bloods?", "respect the rc grind",
                        "rc xp per hr is criminal", "gl on rift guardian");
                Collections.addAll(medium,
                        "training runecrafting on purpose takes real mental strength");
                break;
            case "woodcutting":
                Collections.addAll(situational,
                        "wc lvls?", "chop chop", "beaver pet soon?", "peak afk content", "redwoods soon?");
                break;
            case "fishing":
                Collections.addAll(situational,
                        "fishing lvls?", "nice", "heron pet incoming", "karambwans or barb?", "peak afk");
                break;
            case "mining":
                Collections.addAll(situational,
                        "mlm or stars?", "mining is rough gl", "rock golem soon?", "my wrist hurts watching");
                break;
            case "slayer":
                Collections.addAll(situational,
                        "what task u on?", "boss task?", "gl on imbued heart", "xp or gp tasks?",
                        "slayer best skill tbh");
                Collections.addAll(medium,
                        "what slayer task are you on? hoping for a boss task myself");
                break;
            case "farming":
                Collections.addAll(situational,
                        "herb run?", "tangleroot yet?", "don't forget ultracompost",
                        "always forget my secateurs", "best passive gp");
                break;
            case "construction":
                Collections.addAll(situational,
                        "rip cash stack", "rip wrists", "mahogany homes or tables?", "house party when?");
                break;
            case "thieving":
                Collections.addAll(situational,
                        "rip mouse button", "knights or elves?", "dodgy necklace check", "rocky pet soon?");
                break;
            case "cooking":
            case "firemaking":
                Collections.addAll(situational,
                        "don't burn it", "classic bankstand skill", "wintertodt trauma?", "clean xp per hr");
                break;
            case "herblore":
            case "crafting":
            case "fletching":
            case "smithing":
                Collections.addAll(situational,
                        "rip gp", "bankstanding gains", "how much did that cost lol", "fast xp though");
                break;
            case "hunter":
                Collections.addAll(situational,
                        "birdhouse run?", "rumours or chins?", "herbiboar?", "gl on pet");
                break;
            case "prayer":
            case "magic":
                Collections.addAll(situational,
                        "chaos altar or gilded?", "clean mage xp", "alching?", "bursting later?");
                break;
            default:
                break;
        }
    }

    private static String pick(String[] words, Random random) {
        return words[random.nextInt(words.length)];
    }
}
