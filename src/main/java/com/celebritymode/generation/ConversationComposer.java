package com.celebritymode.generation;

import java.util.*;

/** Grammar fragments shared by overhead and inbox dialogue. No service or model calls. */
public final class ConversationComposer {
    private static final String[] OPENERS = {
        "hey", "yo", "hey there", "oh hey", "omg", "ngl", "quick question",
        "hey, quick question", "nice running into you", "good to see you", "hey again",
        "wait", "actually", "by the way", "btw", "while you're here", "before you head off",
        "yo real quick", "sorry to bother you", "random question", "ay", "oh snap",
        "fancy seeing you here", "hold up", "tbh"
    };
    private static final String[] ACTIVITIES = {
        "a few raids", "some toa", "a 300 toa", "a cox run", "some cm cox", "a tob run",
        "a nex trip", "a gwd trip", "a bandos trip", "duo slayer", "a boss trip",
        "some clues", "a master clue", "an herb run", "a birdhouse run", "a farm run",
        "a wildy trip", "a minigame", "some quests", "a diary step", "a collection log grind",
        "a pet grind", "an inferno attempt", "a colosseum run", "a vorkath trip", "some zulrah",
        "some cg", "some muspah", "a dt2 boss trip", "some perilous moons", "a barrows run",
        "some gotr", "some tempoross", "a chill skilling session", "a clan event",
        "some combat achievements", "a gear rebuild", "a new personal best", "a slayer task"
    };
    private static final String[] PVM_ACTIVITIES = {
        "toa", "300s at toa", "cox", "tob", "nex", "corrupted gauntlet", "inferno",
        "colosseum", "vorkath", "zulrah", "muspah", "vardorvis", "duke", "leviathan",
        "whisperer", "gwd", "bandos", "wildy bosses", "duo slayer", "hydra", "cerb",
        "corp", "nightmare", "perilous moons", "tormented demons", "demonic gorillas",
        "raids", "boss slayer"
    };
    private static final String[] TIMES = {
        "later", "this evening", "after this trip", "when you've got time", "this weekend",
        "next time you're on", "after the bank run", "once you're done here", "tomorrow",
        "on your next session", "at some point", "after work", "on a day off", "tonight",
        "after this task", "in a bit", "later tonight", "once i finish this herb run",
        "whenever you're free"
    };
    private static final String[] PLANS = {
        "thinking about", "planning", "trying to fit in", "getting ready for", "considering",
        "looking for a group for", "making time for", "saving supplies for", "working towards",
        "finally gearing up for", "mentally preparing for", "about to send"
    };
    private static final String[] MOTIVES = {
        "trying to learn the mechanics", "still sorting out my setup", "just came back from a break",
        "only have a couple of hours", "finally have the supplies", "working on my account",
        "taking a break from slayer", "burnt out on cg tbh", "looking for something different",
        "learning with a friend", "keeping it fairly casual", "playing after work",
        "playing on mobile right now", "trying to finish the elite diary", "not in a rush",
        "want to get a bit more consistent", "doing a bowfa rebuild", "usually play solo",
        "just finished song of the elves", "got a free evening", "saving up for rigour",
        "pushing for 2k total", "procrastinating agility", "trying to get out of midgame",
        "dry on drops all week", "just finished a big quest", "ironman supply struggle is real"
    };
    private static final String[] RESPONSES = {
        "no rush", "if you're around", "whenever works", "if you're up for it", "all good either way",
        "no worries if you're busy", "only if you've got a minute", "just curious", "would appreciate it",
        "totally get if you're recording", "no pressure at all", "even a quick tip helps",
        "figured it couldn't hurt to ask"
    };
    private static final String[] APPRECIATION = {
        "nice progress on", "respect the effort on", "really like", "been following",
        "good to see", "looking forward to more of", "enjoyed seeing", "caught a bit of",
        "been meaning to ask about", "wanted to hear more about", "was interested in",
        "ngl, really like", "still thinking about", "actually hyped for", "huge fan of"
    };
    private static final String[] TOPICS = {
        "your raids", "your setup", "your account progress", "your last stream", "your guides",
        "your boss trips", "your quest progress", "your collection log", "your rebuild",
        "your gear choices", "your skilling sessions", "your challenge runs", "your clue luck",
        "your last video", "your clan events", "your pet grind", "your combat achievements",
        "your inferno runs", "your fashionscape", "your iron progress"
    };
    private static final String[] WATCHABLES = {
        "your last video", "one of your guides", "your raid clip", "your rebuild series",
        "your stream vod", "your boss guide", "one of your challenge vids"
    };
    private static final String[] SOURCES = {
        "on a stream", "in a video", "in a guide", "in a clan screenshot", "on reddit",
        "in the cc", "in a raid clip", "in a progress post", "in a discord thread",
        "in a gear discussion", "on youtube", "in a highlight vid", "on the hiscores"
    };
    private static final String[] RECENT_WINS = {
        "finally got my fire cape", "just finished sote", "just finished ds2",
        "finally hit 2k total", "just got my quest cape", "finally finished my bowfa grind",
        "just hit base 80s", "finally got barrows gloves", "just cleared my first 150 toa",
        "just got my first purple"
    };

    private ConversationComposer() {}

    public static String activity(Random random) { return pick(ACTIVITIES, random); }
    public static String time(Random random) { return pick(TIMES, random); }
    public static String motive(Random random) { return pick(MOTIVES, random); }
    public static String response(Random random) { return pick(RESPONSES, random); }

    public static String social(Random random, String tone) {
        String key = tone == null ? "" : tone.toUpperCase(Locale.ENGLISH);
        String activity = activity(random);
        String pvm = pick(PVM_ACTIVITIES, random);
        String time = time(random);
        String motive = motive(random);
        String resp = response(random);
        switch (key) {
            case "BEGGAR":
            case "REQUEST":
                return pick(new String[] {
                    "any tips for " + pvm + "? " + motive,
                    "would you be up for " + activity + " " + time + "? " + resp,
                    "could use some advice on " + pvm + ", " + motive,
                    "any budget setup you'd recommend for " + pvm + "? " + motive,
                    "mind if i tag along for " + activity + " " + time + "? " + resp,
                    "would you ever take a learner to " + pvm + " " + time + "? " + resp,
                    "if you ever need a +1 for " + pvm + " " + time + ", lmk! " + resp,
                    "any chance of a quick gear check? " + motive,
                    "mind if i add you? just cool having you on the friends list, " + resp,
                    "any chance you could say hi to my clan? " + resp,
                    "not trying to beg or anything, but what's the best money maker rn? " + motive,
                    "my duo doesn't believe i ran into you, mind saying hi? " + resp
                }, random);
            case "SKEPTIC":
                String source = pick(SOURCES, random);
                return pick(new String[] {
                    "think i saw " + pick(TOPICS, random) + " " + source + ", was that you?",
                    "weren't you doing " + activity + " " + source + "?",
                    "are you the person who posted about " + pvm + "? " + motive,
                    "someone mentioned you " + source + ". are you doing " + activity + " " + time + "?",
                    "wait, is that an L or an i in your name? saw " + pick(TOPICS, random) + " " + source,
                    "looked you up on hiscores just to be sure lol, clean stats",
                    "thought you usually played on total worlds, what brings you to this one?",
                    "half the cc thinks you're a lookalike rn, are you actually doing " + activity + " " + time + "?",
                    "wait are you actually online or have i been grinding too long? saw you " + source
                }, random);
            case "HYPE":
            case "HYPEMAN":
            case "EXCITED":
                String praise = random.nextInt(3) == 0
                        ? pick(new String[] {"ngl, ", "honestly, ", "ok but ", "still thinking about "}, random)
                            + pick(TOPICS, random) + pick(new String[] {
                                ", actually wild", ", so clean", ". huge respect", ". unreal", ", elite stuff"}, random)
                        : pick(APPRECIATION, random) + " " + pick(TOPICS, random);
                return pick(new String[] {
                    praise + pick(new String[] {
                        ", " + motive,
                        ". got plans for " + activity + " " + time + "?",
                        ". i'm " + pick(PLANS, random) + " " + activity + " " + time,
                        ". any advice for " + pvm + "?",
                        ", hope the next trip goes well"
                    }, random),
                    "literally watching " + pick(WATCHABLES, random) + " on my second monitor and then you walk past",
                    "just wanted to say " + pick(TOPICS, random) + " got me back into osrs, " + motive,
                    "seeing you in-game just made my whole session, gl on " + activity + " " + time,
                    "been following the account for ages, gl on the drops " + time + "!",
                    "respect the grind on " + pick(TOPICS, random) + ", motivated me to finally try " + pvm
                }, random);
            case "MEMER":
                return pick(new String[] {
                    "logged in for " + activity + ", ended up " + pick(new String[] {
                        "in the fan club", "on crowd duty", "in a follow train", "taking screenshots",
                        "bankstanding with witnesses", "here instead", "at 0 xp/hr"}, random) + ". " + motive,
                    "calling this " + pick(new String[] {"a clan event", "a social xp grind",
                        "a break from being productive", "the scenic route", "group bankstanding",
                        "the real endgame"}, random) + ". " + activity + " " + time + " then",
                    "my plan was " + activity + " " + time + ". " + pick(new String[] {
                        "apparently we're doing this now", "the follow train had other plans",
                        "there goes my efficiency", "still counts as logging in", "close enough",
                        "my herb run is officially dead"}, random),
                    "i'm supposed to be training agility rn so honestly thank you for the distraction",
                    "did you talk to oziach for your rng or is it just content creator luck?",
                    "efficiency left the chat the second you logged in, " + motive,
                    "my clan is going to think i photoshopped this, gl on " + activity + " " + time
                }, random);
            case "SCREENSHOTTER":
                return pick(new String[] {
                    pick(new String[] {"mind if i grab a screenshot", "got a minute for a picture",
                        "can i get a quick screenshot", "would you be up for a photo with the cc"}, random)
                        + " " + time + "? " + resp,
                    "got 2 seconds for a pic? my clan won't believe me otherwise, " + resp,
                    "can you do a quick emote for a screenshot? " + resp,
                    "trying to get a clean screenie without everyone standing on your tile lol, " + resp,
                    "hold still for like 3 seconds so i can post this in discord, " + resp
                }, random);
            case "QUIET":
                return pick(new String[] {
                    "gl on the grind, won't bug you",
                    "nice seeing you around, hope rng is kind today",
                    "just saying hi, respect the account",
                    "gl on " + activity + " " + time + ", " + resp,
                    "clean setup, enjoy the session",
                    "been enjoying " + pick(TOPICS, random) + ", gl out there"
                }, random);
            default:
                return pick(new String[] {
                    "anyone up for " + activity + " " + time + "? " + motive,
                    "i'm " + pick(PLANS, random) + " " + activity + " " + time + ", " + motive,
                    "how do you usually prep for " + pvm + "? " + motive,
                    "might do " + activity + " " + time + ". " + motive,
                    "what would you recommend for " + pvm + "? " + motive,
                    "any plans for " + activity + " " + time + "? " + resp,
                    "what's the main grind looking like right now? " + motive,
                    "how's rng been treating you lately? " + motive,
                    pick(RECENT_WINS, random) + ", now i'm " + pick(PLANS, random) + " " + activity + " " + time,
                    "do you prefer solo or group for " + pvm + "? " + motive,
                    "trying to decide between " + pvm + " and skilling " + time + ", " + motive,
                    "what's been your favorite grind lately? " + motive
                }, random);
        }
    }

    public static String style(Random random, String player, String body, int limit) {
        if (body == null || body.isEmpty() || limit <= 0) return "";
        String address = player == null ? "" : player.trim();
        String result;
        switch (random.nextInt(6)) {
            case 0:
                result = pick(OPENERS, random) + (address.isEmpty() ? ", " : " " + address + ", ") + body;
                break;
            case 1:
                result = body;
                break;
            default:
                result = address.isEmpty() ? body : address + ", " + body;
        }
        // Ordinary chat mixes lowercase and sentence case, with occasional short abbreviations.
        if (random.nextInt(5) == 0) {
            result = result
                    .replace("you're ", "ur ")
                    .replace(" you ", " u ")
                    .replace(" your ", " ur ")
                    .replace("right now", "rn")
                    .replace("though", "tho")
                    .replace("probably", "prob");
            if (result.startsWith("you ")) result = "u " + result.substring(4);
            if (result.startsWith("your ")) result = "ur " + result.substring(5);
        }
        if (random.nextInt(4) == 0 && !result.isEmpty()) {
            result = Character.toUpperCase(result.charAt(0)) + result.substring(1);
        }
        if (result.length() > limit) {
            int boundary = result.lastIndexOf(' ', limit - 1);
            result = result.substring(0, boundary > limit / 2 ? boundary : limit);
        }
        return result;
    }

    private static String pick(String[] values, Random random) {
        return values[random.nextInt(values.length)];
    }
}
