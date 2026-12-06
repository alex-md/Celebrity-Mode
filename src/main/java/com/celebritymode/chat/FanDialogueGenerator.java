package com.celebritymode.chat;

import com.celebritymode.fan.FanPersonality;
import com.celebritymode.generation.ConversationComposer;
import com.celebritymode.generation.FanUtterance;
import com.celebritymode.generation.QuickChatComposer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Context-selected patterns composed with conversational fragments, rather than fixed quotes. */
public final class FanDialogueGenerator {
    private static final Map<String, List<String>> PATTERNS = load();
    private static final String[] GREETINGS = {
        "yo",
        "hey",
        "oh hey",
        "wait",
        "omg",
        "no way",
        "hold up",
        "hol up",
        "ay",
        "ayo",
        "whoa",
        "yooo",
        "wait a sec",
        "no shot",
        "oh snap",
        "look who it is",
        "well hello"
    };
    private static final Set<String> ARRIVAL_ONLY = new HashSet<>(Arrays.asList(
        "{greeting} it's {player}", "{player} i actually caught you online",
        "{player} the cc won't believe this", "{player} i've seen you around before",
        "{player} let me get my clan over here", "{player} the timing is perfect",
        "{player} found before i finished my farm run"
    ));
    private static final String[] FAMILIAR_GREETINGS = {
        "yo", "hey", "btw", "so", "anyway", "oh", "also", "hey again", "ngl", "tbh"
    };
    private static final String[] PRAISE = {
        "clean",
        "goated",
        "huge",
        "insane",
        "unreal",
        "actually sick",
        "looking good",
        "solid",
        "proper nice",
        "impressive",
        "a vibe",
        "next level",
        "cracked",
        "top tier",
        "elite"
    };
    private static final String[] REQUESTS = {
        "add me",
        "teach me your ways",
        "say hi to the cc",
        "raid with us",
        "join the clan",
        "share the secret",
        "give us a tip",
        "save me a spot",
        "show me your setup",
        "come on a boss trip",
        "bless my rng",
        "rate my gear",
        "sign my whip",
        "do a skillcape emote",
        "put me in the vid"
    };
    private static final String[] ACTIVITIES = {
        "toa",
        "tob",
        "cox",
        "a boss trip",
        "a duo",
        "a quest",
        "a chill slayer trip",
        "a minigame",
        "a clan event",
        "some pvm",
        "a wildy trip",
        "a gwd trip",
        "some cg",
        "a nex trip",
        "some clues",
        "a dt2 boss trip",
        "a vorkath trip",
        "some barrows"
    };
    private static final String[] GOALS = {
        "99",
        "pet",
        "gear upgrade",
        "diary",
        "collection log slot",
        "combat achievement",
        "quest",
        "skill milestone",
        "personal best",
        "cape",
        "purple",
        "infernal cape",
        "quiver",
        "max cape",
        "total level milestone"
    };
    private static final String[] SUPPLIES = {
        "staminas", "food", "teleports", "restores", "prayer pots", "runes", "bonds",
        "advice", "brews", "sharks", "house tabs", "super combats", "cannonballs"
    };
    private static final String[] ENDINGS = {
        " lol", " haha", " pls", " :)", " fr", " tbh", " ngl", " xd", "", "", "", "", ""
    };

    private FanDialogueGenerator() {}

    public static String generate(
            Random random, FanPersonality personality, String name, String gear) {
        return generate(random, personality, FanChatContext.idle(name, gear));
    }

    public static String generate(
            Random random, FanPersonality personality, FanChatContext context) {
        return generateUtterance(random, personality, context).text;
    }

    public static FanUtterance generateUtterance(
            Random random, FanPersonality personality, FanChatContext context) {
        return generateUtterance(random, personality, context, random.nextInt(100));
    }

    static FanUtterance generateUtterance(
            Random random, FanPersonality personality, FanChatContext context, int lengthRoll) {
        return generateUtterance(random, personality, context, lengthRoll, true);
    }

    static FanUtterance generateUtterance(Random random, FanPersonality personality,
            FanChatContext context, int lengthRoll, boolean newcomer) {
        return generateUtterance(random, personality, context, lengthRoll, newcomer, true);
    }

    static FanUtterance generateUtterance(Random random, FanPersonality personality,
            FanChatContext context, int lengthRoll, boolean newcomer, boolean notices) {
        String observation = null;
        if (notices && context.activity != FanChatContext.Activity.COMBAT) {
            int notice = random.nextInt(100);
            if (!context.examined.isEmpty() && notice < 35) observation = "examine";
            else if (!context.place.isEmpty() && notice < 15) observation = "place";
            else if (context.idleTicks >= 100 && notice < 25) observation = "long_idle";
        }
        if (observation != null) return observation(observation, context, random);
        FanUtterance keyboard = ChatTypingStyle.keyboard(random, personality);
        if (keyboard != null) return keyboard;
        String category;
        int roll = random.nextInt(100);
        if (context.lowHealth && roll < 20) category = "low_health";
        else if (context.gearChanged && roll < 30) category = "gear_change";
        else if (!context.gear.isEmpty() && roll >= 90) category = "gear";
        else if (roll < 65) {
            category = context.activity.name().toLowerCase(Locale.ENGLISH);
            if (context.activity == FanChatContext.Activity.SKILLING
                    && context.skill != null
                    && random.nextInt(3) != 0) {
                String specific = context.skill.name().toLowerCase(Locale.ENGLISH);
                if (PATTERNS.containsKey(specific)) category = specific;
            }
            if (context.activity == FanChatContext.Activity.COMBAT
                    && !context.target.isEmpty()
                    && random.nextInt(4) != 0) category = "combat_target";
        } else
            category =
                    random.nextBoolean()
                            ? "social"
                            : personality.name().toLowerCase(Locale.ENGLISH);
        FanUtterance line = lengthRoll >= 90 ? lineUtterance(category, context, random, true, newcomer)
                : QuickChatComposer.generate(random, personality.name(), context.player, category,
                context.gear.toLowerCase(Locale.ENGLISH), context.target,
                context.skill == null ? "" : context.skill.getName().toLowerCase(Locale.ENGLISH),
                lengthRoll < 80, newcomer);
        return ChatTypingStyle.apply(line, random, personality, context.player, context.target, context.gear,
                context.skill == null ? "" : context.skill.getName());
    }

    static FanUtterance observation(String category, FanChatContext context, Random random) {
        String specific = category + "_" + context.place;
        if (category.equals("place") && PATTERNS.containsKey(specific)) category = specific;
        FanUtterance line = lineUtterance(category, context, random, false, false);
        return new FanUtterance(line.text, (category.equals("long_idle") ? "observation:" : "") + category + ":" + line.structure);
    }

    public static String level(FanChatContext context, Random random) {
        if (PATTERNS.containsKey("level") && random.nextInt(5) == 0) {
            return line("level", context, random, false);
        }
        String skill = context.skill == null ? "skill" : context.skill.getName().toLowerCase(Locale.ENGLISH);
        int lvl = context.level;
        String body;

        if (lvl >= 99) {
            body = pick(new String[] {
                "GZZZZZ 99 " + skill + "!!",
                "99 " + skill + "!! cape time!!",
                "huge gz on 99 " + skill + ", well earned!",
                "welcome to the 99 " + skill + " club!",
                "massive gz on 99 " + skill + "!! drop party when?",
                "99 " + skill + " achieved, never have to train it again lol",
                "go grab that " + skill + " cape!! gz!",
                "trimmed or untrimmed " + skill + " cape? huge gz!",
                "gg 99 " + skill + ", actual legend"
            }, random);
        } else if (lvl == 98) {
            body = pick(new String[] {
                "gz on 98 " + skill + ", one more to go!!",
                "98 " + skill + "!! almost cape time",
                "home stretch now, gz on 98 " + skill + "!",
                "only one level left for 99 " + skill + ", gl!"
            }, random);
        } else if (lvl == 92) {
            body = pick(new String[] {
                "gz on 92 " + skill + ", officially halfway to 99!",
                "92 " + skill + "!! halfway there lol",
                "gz 92 " + skill + ", only 6.5m xp left",
                "halfway to 99 " + skill + ", huge gz!",
                "92 " + skill + " gz, don't look at the xp remaining"
            }, random);
        } else if (lvl > 0 && (lvl == 50 || lvl == 60 || lvl == 70 || lvl == 75
                || lvl == 80 || lvl == 85 || lvl == 90 || lvl == 95)) {
            body = pick(new String[] {
                "big gz on " + lvl + " " + skill + "!",
                "gz on " + lvl + " " + skill + ", clean milestone",
                "nice, " + lvl + " " + skill + " looking clean!",
                lvl + " " + skill + "!! solid milestone gz",
                "huge gz on " + lvl + " " + skill + ", keep it going"
            }, random);
        } else if (lvl > 0 && random.nextInt(5) == 0 && (skill.equals("agility")
                || skill.equals("runecraft") || skill.equals("mining"))) {
            body = pick(new String[] {
                "gz on " + lvl + " " + skill + ", respect for surviving that grind",
                "big gz on " + lvl + " " + skill + ", true endurance right there",
                lvl + " " + skill + " gz! i could never lol"
            }, random);
        } else if (lvl > 0) {
            body = pick(new String[] {
                "gz on ", "gzz on ", "nice, ", "congrats on ", "well played, ", "big gz on ", "clean, "
            }, random) + lvl + " " + skill + pick(new String[] {
                "", "!", ", well earned", ". good luck with the next goal",
                ". how long did that take?", ", nice milestone", ". another level done",
                ", keep it going", ". worth the time", ", solid session", "!! levels flying in"
            }, random);
        } else {
            body = pick(new String[] {
                "gz on the " + skill + " level!",
                "nice " + skill + " level, gz!",
                "gzz!! keep the gains coming"
            }, random);
        }

        String addressed = context.player.isEmpty() || random.nextInt(3) == 0
                ? body
                : context.player + ", " + body;
        return ConversationComposer.style(random, "", addressed, 100);
    }

    public static String event(String event, FanChatContext context, Random random) {
        String key = event == null ? "" : event.toLowerCase(Locale.ENGLISH);
        if (PATTERNS.containsKey(event) && random.nextInt(5) == 0) {
            return line(event, context, random, false);
        }
        if (key.equals("recognition")) {
            String tone = pick(new String[] {"EXCITED", "HYPE", "SKEPTIC", "MEMER", "SCREENSHOTTER"}, random);
            String gear = context.gear == null ? "" : context.gear.toLowerCase(Locale.ENGLISH);
            return QuickChatComposer.generate(random, tone, context.player, "recognition",
                    gear, "", "", true, true).text;
        }
        String body;
        switch (key) {
            case "death":
                body = pick(new String[] {
                    "rip", "bro unlucky", "ah nooo", "rough one", "go again", "F",
                    "so close", "unlucky", "rip supplies", "noooo", "pleae",
                    "lumby express", "dc or lag?", "death's coffer eating good",
                    "ah man u had that", "o7", "pain", "f in chat",
                    "jagex fix servers", "tough break, run it back", "hate to see it"
                }, random);
                break;
            case "pet":
                body = pick(new String[] {
                    "PET?! GZZZZ!!", "NO WAY PET!!", "SPOONED LOL GZ", "HUGE GZ ON THE PET!!",
                    "insure it immediately lol gz!", "actual streamer rng, gz!!", "pet drop!! let's gooo"
                }, random);
                break;
            case "drop":
            case "loot":
                body = pick(new String[] {
                    "GZZZ huge drop!", "spooned!! gz", "split? jk gz!", "massive drop!!",
                    "content creator rng strikes again", "let's gooo!! gz", "we take those!!",
                    "clean drop, gz!"
                }, random);
                break;
            case "clue":
                body = pick(new String[] {
                    "3rd age when? gz!", "clean clue loot!", "gz on the casket!",
                    "always do your clues, gz!", "huge casket!"
                }, random);
                break;
            case "quest":
                body = pick(new String[] {
                    "gz on the quest!", "quest cape soon?", "nice, hate that quest lol gz",
                    "big gz on finishing it!", "one more quest off the list, gz"
                }, random);
                break;
            case "raid":
                body = pick(new String[] {
                    "purple?! gz!", "clean raid!!", "gz on the kc!", "run it back! gz",
                    "huge clear, well played!"
                }, random);
                break;
            case "collection_log":
            case "clog":
                body = pick(new String[] {
                    "collection log slot: completed! gz", "another clog in the bag, gz!",
                    "green log soon? gz!", "clean clog popup, gz!"
                }, random);
                break;
            case "combat_achievement":
            case "ca":
                body = pick(new String[] {
                    "clean ca!! gz", "zuk helm soon? gz!", "huge combat achievement, wp!",
                    "nice ca clear, gz!"
                }, random);
                break;
            default:
                body = pick(new String[] {
                    "gz", "gzzz", "huge", "let's go", "nice", "well played",
                    "big gz", "clean", "goated", "we take those", "let's gooo",
                    "massive!!", "deserved, gz", "content creator rng lol", "no way gz!"
                }, random);
                break;
        }
        if (random.nextBoolean() && !context.player.isEmpty()) {
            String result = random.nextBoolean() ? body + " " + context.player : context.player + " " + body;
            return truncate(result, 100);
        }
        return truncate(body, 100);
    }

    private static String line(
            String category, FanChatContext context, Random random, boolean decorate) {
        return lineUtterance(category, context, random, decorate).text;
    }

    private static FanUtterance lineUtterance(
            String category, FanChatContext context, Random random, boolean decorate) {
        return lineUtterance(category, context, random, decorate, true);
    }

    private static FanUtterance lineUtterance(String category, FanChatContext context,
            Random random, boolean decorate, boolean newcomer) {
        List<String> valid = new ArrayList<>();
        for (String pattern : PATTERNS.getOrDefault(category, PATTERNS.get("social"))) {
            if (!newcomer && ARRIVAL_ONLY.contains(pattern)) continue;
            if (pattern.contains("{level}") && context.level <= 0
                    || pattern.contains("{xp}") && context.gainedXp <= 0
                    || pattern.contains("{skill}") && context.skill == null) continue;
            valid.add(pattern);
        }
        if (valid.isEmpty()) valid = PATTERNS.get("social");
        String pattern = valid.get(random.nextInt(valid.size()));
        String result =
                pattern
                        .replace("{player}", context.player.isEmpty() ? "friend" : context.player)
                        .replace(
                                "{gear}",
                                context.gear.isEmpty()
                                        ? "fit"
                                        : context.gear.toLowerCase(Locale.ENGLISH))
                        .replace("{place}", context.place)
                        .replace("{examined}", context.examined)
                        .replace("{target}", context.target)
                        .replace(
                                "{skill}",
                                context.skill == null
                                        ? "skill"
                                        : context.skill.getName().toLowerCase(Locale.ENGLISH))
                        .replace("{level}", Integer.toString(context.level))
                        .replace("{xp}", Integer.toString(context.gainedXp))
                        .replace("{greeting}", pick(newcomer ? GREETINGS : FAMILIAR_GREETINGS, random))
                        .replace("{praise}", pick(PRAISE, random))
                        .replace("{request}", pick(REQUESTS, random))
                        .replace("{activity}", pick(ACTIVITIES, random))
                        .replace("{goal}", pick(GOALS, random))
                        .replace("{supply}", pick(SUPPLIES, random));
        if (decorate && random.nextInt(7) == 0) {
            result = pick(newcomer ? GREETINGS : FAMILIAR_GREETINGS, random) + ", " + result;
        }
        if (decorate && random.nextInt(5) == 0
                && !result.endsWith("?") && !result.endsWith("!")
                && !result.contains("lol") && !result.contains("haha")) {
            result += pick(ENDINGS, random);
        }
        if (decorate && random.nextInt(24) == 0) result = result.toUpperCase(Locale.ENGLISH);
        return new FanUtterance(truncate(result, 100), pattern);
    }

    private static String truncate(String text, int limit) {
        if (text.length() <= limit) return text;
        int boundary = text.lastIndexOf(' ', limit);
        return text.substring(0, boundary > limit / 2 ? boundary : limit);
    }

    private static String pick(String[] options, Random random) {
        return options[random.nextInt(options.length)];
    }

    private static Map<String, List<String>> load() {
        Map<String, List<String>> result = new HashMap<>();
        try (BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                Objects.requireNonNull(
                                        FanDialogueGenerator.class.getResourceAsStream(
                                                "dialogue.txt")),
                                StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] entry = line.split("\\|", 2);
                if (entry.length != 2) throw new IOException("Invalid dialogue pattern");
                result.computeIfAbsent(entry[0], key -> new ArrayList<>()).add(entry[1]);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load fan dialogue", ex);
        }
        return result;
    }
}
