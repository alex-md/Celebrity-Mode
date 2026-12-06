package com.celebritymode.appearance;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import javax.inject.*;

/** Discovers current wearable cache items incrementally; no preset wardrobe or external data. */
@Singleton
public final class EquipmentCatalog {
    public static final class Item {
        public final int id, slot;
        public final String name, family;
        public final boolean members, twoHanded;
        public final int progression;
        public final String style;
        public final String archetype;
        public final String setKey;
        public final String colorTheme;
        public final boolean skillcape;
        public final boolean iconic;
        final int[] recolorPairs;

        Item(int id, FanModelFactory.Definition d) {
            this.id = id;
            slot = d.slot;
            name = d.name;
            members = d.members;
            twoHanded = d.wear2 == 5 || d.wear3 == 5 || isTwoHandedByName(name);
            family = family(name);
            progression = progression(name);
            style = style(name);
            archetype = archetype(name, slot);
            setKey = setKey(name);
            colorTheme = colorTheme(name);
            skillcape = isSkillcape(name, slot);
            iconic = isIconic(name, slot);
            recolorPairs = encodeRecolors(d.recolors);
        }
    }

    private static final Pattern EXCLUDED_VARIANT =
            Pattern.compile(
                    ".*(\\((0|l|or|uncharged|p|p\\+|p\\+\\+|kp|unf|u|bh|em|deadman|lms|basic|attuned|perfected|normal|hard|nf|b|a)\\)|\\s(25|50|75|100|0)$|broken|inactive|damaged|blighted |corrupted helm|corrupted body|corrupted legs).*");

    private static final Pattern NOVELTY =
            Pattern.compile(
                    ".*(coffin|chicken|rubber|easter|halloween|reindeer|snowman|jester|clown|marionette|basket|sled|cabbage|banana|spook|pumpkin|bunny|\\bfrog\\b|flipper|lederhosen|zombie(?! axe)|skeleton|mime|camouflage|goblin|propeller|gnome scarf|giant boulder|sack of presents|snowball|egg whisk|wooden spoon|spork|spatula|frying pan|skewer|rolling pin|kitchen knife|meat tenderiser|cleaver|beekeep|cattleprod|butterfly net|secateurs|watering can|trowel|rake|spade|chinchompa|salamander|kebbit|impling|skis|candy cane|giant present|festive|nutcracker|\\bcow\\b|hornwood|faux|training |fake |toy |gas mask|fishbowl|diving apparatus|spiny helmet|earmuffs|nose peg|facemask|insulated boots|witchwood|ghostspeak|catspeak|camulet|glarial|greegree|blurite|wolfbane|silverlight|darklight|rod of ivandis|ivandis|fixed device|rat pole|ogre |bomber |builder's|doctor's|nurse |chef's|apron|sleeping cap|chompy|prison |slave |mourner|vyrewatch|naval |bug lantern|bullseye|oil lamp|mining helmet|candle|lit |unlit |broodoo|healer hat|collector|penance|trailblazer|shattered|league|cursed ).*");

    private static final Pattern TWO_HANDED_NAMES =
            Pattern.compile(
                    ".*(2h|godsword|shortbow|longbow|comp bow|twisted bow|bow of faerdhinen|bowfa|venator bow|dark bow|scorching bow|crystal bow|blowpipe|greataxe|scythe|elder maul|granite maul|halberd|bludgeon|tumeken|saradomin sword|soulreaper|spear|bulwark|claws|macuahuitl|atlatl|ballista|torag's hammers|dharok's|guthan's warspear|verac's flail|karil's crossbow|ahrim's staff).*");

    private static final Pattern TIER_5 =
            Pattern.compile(
                    ".*(torva|masori|ancestral|inquisitor|justiciar|virtus|oathplate|crystal (helm|body|legs|bow)|3rd age|twisted bow|twisted buckler|tumeken|scythe of|soulreaper|noxious halberd|elder maul|kodai|nightmare staff|eldritch|harmonised|volatile|voidwaker|ghrazi rapier|blade of saeldor|dragon hunter lance|dragon hunter crossbow|zaryte|venator|emberlight|scorching bow|purging staff|tonalztics|bow of faerdhinen|bowfa|sanguinesti|avernic|elidinis|elysian|arcane spirit|spectral spirit|max cape|infernal|dizana|ferocious|rancour|ultor|bellator|magus|aranea|echo boots|sunfire fanatic).*");

    private static final Pattern TIER_4 =
            Pattern.compile(
                    ".*(bandos (chestplate|tassets|boots|godsword)|armadyl (helmet|chestplate|chainskirt|crossbow|godsword)|ahrim|karil|guthan|torag|dharok|verac|blood moon|blue moon|eclipse moon|serpentine|tanzanite helm|magma helm|neitiznot faceguard|slayer helmet|elite void|bloodbark|swampbark|dagon.hai|hueycoatl|abyssal|bludgeon|osmumten|fang|trident|toxic|blowpipe|dragon crossbow|dragon warhammer|dragon claws|godsword|saradomin sword|staff of the dead|staff of light|ancient sceptre|zombie axe|dual macuahuitl|eclipse atlatl|webweaver|ursine|accursed|heavy ballista|dragonfire|dragon defender|odium ward|malediction ward|mage's book|ancient wyvern|primordial|pegasian|eternal|guardian boots|devout boots|brimstone boots|ranger boots|zenyte|torture|anguish|tormented|occult|blood fury|amulet of fury|barrows gloves|fire cape|ava's assembler|imbued saradomin|imbued guthix|imbued zamorak|mythical cape).*");

    private static final Pattern TIER_3 =
            Pattern.compile(
                    ".*(dragon |granite|obsidian|mystic|infinity|void knight|proselyte|blessed|saradomin d.hide|guthix d.hide|zamorak d.hide|armadyl d.hide|bandos d.hide|ancient d.hide|fighter torso|fighter hat|neitiznot|berserker|archer|seers|farseer|warrior helm|black mask|mixed hide|elder chaos|gilded|graceful|prospector|angler|lumberjack|pyromancer|raiments|rogue|zealot|carpenter|smiths|guild hunter|dark bow|magic shortbow|sunlight hunter|warped sceptre|iban|ancient staff|master wand|toktz|tzhaar|leaf-bladed|sulphur blades|glacial temotli|keris partisan|ava's|rune defender|tome of|unholy book|holy book|book of |regen bracelet|ardougne cloak|saradomin cape|guthix cape|zamorak cape|legends|skillcape).*");

    private static final Pattern TIER_2 =
            Pattern.compile(
                    ".*(rune |rune\\(|green d.hide|blue d.hide|red d.hide|black d.hide|splitbark|initiate|glory|combat bracelet|climbing boots|maple shortbow|yew shortbow|yew longbow|battlestaff|anti-dragon|monk's robe|zamorak robe|vestment|elegant|ghostly|cavalier|beret|boater|robin hood|ranger tunic|fancy boots|fighting boots|partyhat|santa hat|h'ween|halo|royal crown|vyre noble).*");

    private static final Pattern TIER_1 =
            Pattern.compile(
                    ".*(mithril|adamant|black (full helm|med helm|plate|chain|kite|sq |boots|gloves|sword|longsword|scimitar|dagger|2h|battleaxe|warhammer|mace|halberd|spear|defender)|white (full helm|med helm|plate|chain|kite|sq |boots|gloves|sword|scimitar|2h)|studded|snakeskin|xerician|wizard|willow |power|strength|magic amulet|amulet of (power|strength|magic|defence)|coif|hardleather|frog-leather).*");

    private static final Pattern TIER_0 =
            Pattern.compile(
                    ".*(bronze|iron |steel|leather|shortbow|longbow|oak |staff|wooden|cape|cloak|boots|gloves|amulet|cowl|med helm|sq shield|dagger|sword|mace|scimitar).*");

    private static final Pattern STYLE_NEUTRAL_OVERRIDE =
            Pattern.compile(
                    ".*(barrows gloves|dragon gloves|rune gloves|adamant gloves|mithril gloves|combat bracelet|regen bracelet|slayer helmet|black mask|amulet of fury|amulet of glory|amulet of power|obsidian cape|ardougne cloak|mythical cape|max cape|legends|void knight (top|robe|gloves)|elite void|aranea boots|devout boots|holy sandals|monk's robe|graceful|prospector|angler|lumberjack|pyromancer|raiments|rogue|carpenter|zealot|farmer|smiths|guild hunter|dramen staff|lunar staff).*");

    private static final Pattern STYLE_RANGED =
            Pattern.compile(
                    ".*(masori|armadyl (helmet|chestplate|chainskirt|crossbow|d.hide|bracers|coif|chaps|boots)|karil|crystal (helm|body|legs|bow)|d.hide|dragonhide|leather|studded|snakeskin|coif|cowl|shortbow|longbow|comp bow|dark bow|twisted bow|bow of faerdhinen|bowfa|venator bow|scorching bow|seercull|webweaver|crossbow|blowpipe|atlatl|ballista|javelin|dart|throwing|thrownaxe|knives|anguish|pegasian|ranger|archer|robin hood|eclipse moon|avas|ava's|dizana|quiver|twisted buckler|odium ward|dragonfire ward|book of law|zaryte|hueycoatl|mixed hide|void ranger|chaps|vambraces|vambs|spined).*");

    private static final Pattern STYLE_MAGIC =
            Pattern.compile(
                    ".*(ancestral|virtus|ahrim|mystic|wizard|xerician|splitbark|swampbark|bloodbark|dagon.hai|infinity|elder chaos|ghostly|lunar|skeletal|robe|staff|sceptre|wand|trident|tumeken|sanguinesti|tome of|mage's book|book of darkness|unholy book|elidinis|arcane spirit|spectral spirit|malediction|ancient wyvern|occult|tormented|eternal|blue moon|mage|seers|farseer|imbued saradomin|imbued guthix|imbued zamorak|saradomin cape|guthix cape|zamorak cape|void mage|kodai|purging).*");

    private static final Pattern STYLE_MELEE =
            Pattern.compile(
                    ".*(godsword|blade of saeldor|crystal halberd|bronze|iron |steel|mithril|adamant|rune |dragon |black (full helm|med helm|plate|chain|kite|sq |boots|gloves|sword|longsword|scimitar|dagger|2h|battleaxe|warhammer|mace|halberd|spear|claws|defender)|white (full helm|med helm|plate|chain|kite|sq |boots|gloves|sword|scimitar|2h)|torva|bandos|inquisitor|justiciar|oathplate|guthan|torag|dharok|verac|granite|obsidian|proselyte|initiate|sunfire|platebody|platelegs|plateskirt|chainbody|full helm|med helm|kiteshield|sq shield|sword|scimitar|dagger|mace|halberd|spear|hasta|whip|tentacle|defender|maul|bludgeon|fang|rapier|scythe|warhammer|battleaxe|greataxe|zombie axe|soulreaper|macuahuitl|claws|emberlight|arclight|voidwaker|keris|cudgel|primordial|torture|rancour|blood fury|ferocious|berserker|warrior helm|fighter|neitiznot|serpentine|tanzanite helm|magma helm|blood moon|climbing boots|fire cape|infernal|dragonfire shield|toktz-ket-xil|dinh's|void melee|guardian boots|echo boots).*");

    private static final Pattern SKILLCAPE_PATTERN =
            Pattern.compile(
                    "^(attack|strength|defence|ranged|prayer|magic|runecraft|hitpoints|crafting|mining|smithing|fishing|cooking|firemaking|woodcutting|agility|herblore|thieving|fletching|slayer|farming|construction|hunter|sailing|quest point|achievement diary|music|max|fire max|infernal max|assembler max|imbued .* max|dizana's max) cape.*");

    private static final Pattern SKILLING_TOOL =
            Pattern.compile(
                    ".*(pickaxe|harpoon|fishing rod|oily rod|barbarian rod|bruma torch|(?<!great)(?<!battle)(?<!thrown)(?<!zombie )(?<!soulreaper )\\baxe\\b|crystal axe|dragon axe|infernal axe|rune axe|adamant axe|mithril axe|steel axe|iron axe|bronze axe|butterfly|net|saw).*");
                    
    private static final Pattern SKILLING_OUTFIT =
            Pattern.compile(
                    ".*(prospector|angler|lumberjack|forestry|pyromancer|raiments of the eye|hat of the eye|robe top of the eye|robe bottoms of the eye|boots of the eye|rogue |carpenter|farmer's|zealot|smiths |guild hunter).*");

    private static final Pattern FASHIONS_ITEMS =
            Pattern.compile(
                    ".*(elegant|3rd age|gilded|cavalier|beret|boater|top hat|partyhat|santa hat|h'ween|halo|royal |vyre noble|tuxedo|pirate|vestment|mitre|stole|crozier|katana|cane|ale of the gods|heavy casket|bouquet|flowers|briefcase|parasol|clueless scroll|cape of skulls|team-.*cape|team cape|golden tench|flared trousers|ghostly|darkness|ornate|decorative|desert |gnome |gnomeboots|robin hood|ranger tunic|wizard boots|tiara|\\(g\\)|\\(t\\)|\\(h[1-5]\\)).*");

    private static final Pattern ICONIC_META =
            Pattern.compile(
                    ".*(fighter torso|abyssal whip|abyssal tentacle|fire cape|infernal cape|max cape|dizana's quiver|ava's assembler|ava's accumulator|imbued (saradomin|guthix|zamorak) cape|barrows gloves|ferocious gloves|zaryte vambraces|tormented bracelet|dragon defender|avernic defender|amulet of (fury|torture|rancour|blood fury|glory|power)|necklace of anguish|occult necklace|slayer helmet|helm of neitiznot|neitiznot faceguard|berserker helm|serpentine helm|dragon boots|primordial boots|pegasian boots|eternal boots|aranea boots|ranger boots|climbing boots|bandos (chestplate|tassets)|torva |masori |ancestral |virtus |inquisitor|oathplate|justiciar|crystal (helm|body|legs)|bow of faerdhinen|twisted bow|tumeken|scythe of vitur|osmumten's fang|ghrazi rapier|blade of saeldor|soulreaper axe|noxious halberd|toxic blowpipe|dragon scimitar|rune scimitar|zombie axe|saradomin sword|dual macuahuitl|eclipse atlatl|trident of the|sanguinesti staff|kodai wand|dharok's|guthan's|verac's|torag's|karil's|ahrim's|blood moon|blue moon|eclipse moon|obsidian (platebody|platelegs|cape|helmet)|toktz-ket-xil|dragonfire shield|twisted buckler|elidinis' ward|arcane spirit shield|mage's book|tome of fire|proselyte|void knight|elite void|graceful|rune (full helm|platebody|platelegs|plateskirt|kiteshield|crossbow)|green d'hide|black d'hide|saradomin d'hide|guthix d'hide|zamorak d'hide|armadyl d'hide|ancient d'hide|mystic |ardougne cloak|mythical cape|combat bracelet|magic shortbow|dragon crossbow|armadyl crossbow|zaryte crossbow).*");

    private final FanModelFactory models;
    private final Map<Integer, List<Item>> bySlot = new HashMap<>();
    private final Set<String> seenKeys = new HashSet<>();
    private int[] ids;
    private int cursor, stride;

    @Inject
    public EquipmentCatalog(FanModelFactory models) {
        this.models = models;
    }

    public void advance(int budget) {
        if (ids == null) {
            ids = models.itemIds();
            stride = 7919;
            if (ids == null) return;
            while (ids.length > 0 && gcd(stride, ids.length) != 1) stride++;
        }
        for (int count = 0; cursor < ids.length && count < budget; count++, cursor++) {
            int id = ids[(int) ((long) cursor * stride % ids.length)];
            try {
                FanModelFactory.Definition d = models.readEquipment(id);
                if (d == null) {
                    ids = null;
                    return;
                } // Cache readiness retry without keeping an incomplete index.
                if (d.slot < 0
                        || d.models[0] < 0
                        || d.name.isEmpty()
                        || d.noteTemplate >= 0
                        || d.placeholderTemplate >= 0
                        || Arrays.stream(d.actions)
                                .noneMatch(
                                        action ->
                                                "Wear".equalsIgnoreCase(action)
                                                        || "Wield".equalsIgnoreCase(action)
                                                        || "Equip".equalsIgnoreCase(action)))
                    continue;
                String name = d.name.toLowerCase(Locale.ENGLISH);
                if (name.startsWith("null")
                        || EXCLUDED_VARIANT.matcher(name).matches()
                        || NOVELTY.matcher(name).matches()
                        || (d.slot == 1
                                && !name.contains("cape")
                                && !name.contains("cloak")
                                && !name.contains("quiver")
                                && !name.startsWith("ava's ")
                                && !name.contains("assembler")
                                && !name.contains("accumulator")
                                && !name.contains("attractor"))) continue;
                Item item = new Item(id, d);
                // Deduplicate identical cache clones (e.g. LMS/PvP Arena/quest duplicates)
                // while keeping distinct recolor variants (e.g. Graceful & Crystal colors).
                String dedupKey = d.slot + "|" + name + "|" + Arrays.hashCode(item.recolorPairs);
                if (!seenKeys.add(dedupKey)) continue;
                List<Item> pool = bySlot.computeIfAbsent(d.slot, k -> new ArrayList<>());
                pool.add(item);
            } catch (IllegalArgumentException ex) {
                /* Unknown future definition formats are excluded. */
            }
        }
    }

    public Item choose(int slot, FanGearTier tier, String affinity, Random random) {
        List<Item> pool = bySlot.getOrDefault(slot, Collections.emptyList());
        Item picked = null;
        boolean familyAvailable = false;
        if (affinity != null) {
            for (Item item : pool) {
                if (matches(item, tier) && item.family.equals(affinity)) {
                    familyAvailable = true;
                    break;
                }
            }
        }
        double best = -1;
        for (Item item : pool) {
            if (!matches(item, tier) || (familyAvailable && !item.family.equals(affinity))) continue;
            double weight = item.iconic ? 5.0 : 1.0;
            double score = Math.pow(Math.max(1e-9, random.nextDouble()), 1.0 / weight);
            if (score > best) {
                best = score;
                picked = item;
            }
        }
        return picked;
    }

    /** One account's progression and combat style, with family preference inside the compatible pool. */
    public Item chooseCompatible(int slot, FanGearTier tier, Item body, Item weapon, Random random) {
        List<Item> pool = bySlot.getOrDefault(slot, Collections.emptyList());
        Item picked = null;
        boolean strictPalette = body != null && needsStrictPalette(body);
        boolean matchingArmour =
                body != null
                        && (slot == 0 || slot == 7)
                        && pool.stream()
                                .anyMatch(
                                        item ->
                                                matches(item, tier)
                                                        && item.family.equals(body.family)
                                                        && (!strictPalette
                                                                || matchesPalette(body, item)));
        double best = -1;
        for (Item item : pool) {
            if (!matches(item, tier)) continue;
            if (matchingArmour && !item.family.equals(body.family)) continue;
            if (strictPalette && item.family.equals(body.family) && !matchesPalette(body, item))
                continue;
            if (body != null) {
                if (!item.style.equals("neutral")
                        && !body.style.equals("neutral")
                        && !item.style.equals(body.style)) continue;
                if (item.progression > body.progression + 1) continue;
                if ((slot == 3 || slot == 7 || slot == 0) && item.progression < body.progression - 1)
                    continue;
                if (prestige(item.name)
                        && (body.progression < 4 || weapon == null || weapon.progression < 4))
                    continue;
                if ("combat".equals(body.archetype)
                        && ("skilling".equals(item.archetype) || "graceful".equals(item.archetype)))
                    continue;
            } else if (prestige(item.name)) {
                continue;
            }
            double weight = 1.0;
            if (body != null && item.family.equals(body.family)) weight *= 8.0;
            if (body != null && !body.setKey.isEmpty() && body.setKey.equals(item.setKey))
                weight *= 4.0;
            if (item.iconic) weight *= 4.0;
            double score = Math.pow(Math.max(1e-9, random.nextDouble()), 1.0 / weight);
            if (score > best) {
                best = score;
                picked = item;
            }
        }
        return picked;
    }

    /** Weighted slot selection with custom predicate, optional anchor for family/set/palette affinity. */
    Item chooseWeighted(
            int slot,
            Predicate<Item> filter,
            Item anchor,
            boolean requirePalette,
            Random random) {
        List<Item> pool = bySlot.getOrDefault(slot, Collections.emptyList());
        Item picked = null;
        double best = -1;
        for (Item item : pool) {
            if (filter != null && !filter.test(item)) continue;
            if (requirePalette && anchor != null && !matchesPalette(anchor, item)) continue;
            double weight = item.iconic ? 5.0 : 1.0;
            if (anchor != null) {
                if (!anchor.setKey.isEmpty() && anchor.setKey.equals(item.setKey)) weight *= 10.0;
                else if (anchor.family.equals(item.family)) weight *= 5.0;
                if (!"neutral".equals(anchor.colorTheme)
                        && anchor.colorTheme.equals(item.colorTheme)) weight *= 2.5;
            }
            double score = Math.pow(Math.max(1e-9, random.nextDouble()), 1.0 / weight);
            if (score > best) {
                best = score;
                picked = item;
            }
        }
        return picked;
    }

    /** Finds all distinct setKeys matching prefix that currently have at least minSlots populated. */
    List<String> availableSetKeys(String prefix, int minSlots) {
        Map<String, Set<Integer>> slotsByKey = new HashMap<>();
        for (Map.Entry<Integer, List<Item>> entry : bySlot.entrySet()) {
            int slot = entry.getKey();
            for (Item item : entry.getValue()) {
                if (item.setKey.startsWith(prefix)) {
                    slotsByKey.computeIfAbsent(item.setKey, k -> new HashSet<>()).add(slot);
                }
            }
        }
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, Set<Integer>> e : slotsByKey.entrySet()) {
            if (e.getValue().size() >= minSlots) result.add(e.getKey());
        }
        return result;
    }

    /** Picks a matching piece for an exact setKey (respecting color palette for Graceful/Crystal). */
    Item chooseSetPiece(
            int slot,
            String setKey,
            Item paletteAnchor,
            Predicate<Item> extraFilter,
            Random random) {
        boolean strict = paletteAnchor != null && needsStrictPalette(paletteAnchor);
        return chooseWeighted(
                slot,
                item ->
                        setKey.equals(item.setKey)
                                && (extraFilter == null || extraFilter.test(item)),
                paletteAnchor,
                strict,
                random);
    }

    /** Picks a Graceful/Crystal anchor body that has at least minMatchingSlots of the SAME palette. */
    Item chooseCompletePaletteBody(String setKey, int minMatchingSlots, Random random) {
        List<Item> bodies = bySlot.getOrDefault(4, Collections.emptyList());
        List<Item> eligible = new ArrayList<>();
        for (Item body : bodies) {
            if (!setKey.equals(body.setKey)) continue;
            int matchingSlots = 0;
            for (int slot : new int[] {0, 1, 4, 7, 9, 10}) {
                List<Item> pool = bySlot.getOrDefault(slot, Collections.emptyList());
                for (Item piece : pool) {
                    if (setKey.equals(piece.setKey) && matchesPalette(body, piece)) {
                        matchingSlots++;
                        break;
                    }
                }
            }
            if (matchingSlots >= minMatchingSlots) eligible.add(body);
        }
        if (eligible.isEmpty()) return null;
        return eligible.get(random.nextInt(eligible.size()));
    }

    static boolean needsStrictPalette(Item item) {
        return "graceful".equals(item.setKey) || "crystal".equals(item.setKey);
    }

    static boolean matchesPalette(Item a, Item b) {
        if (a == null || b == null) return true;
        int[] pa = a.recolorPairs;
        int[] pb = b.recolorPairs;
        if (pa.length == 0 && pb.length == 0) return true;
        if (pa.length == 0 || pb.length == 0) return false;
        boolean shared = false;
        for (int ea : pa) {
            int srcA = ea >>> 16;
            for (int eb : pb) {
                int srcB = eb >>> 16;
                if (srcA == srcB) {
                    if (ea != eb) return false;
                    shared = true;
                }
            }
        }
        return shared;
    }

    static boolean matches(Item item, FanGearTier tier) {
        switch (tier) {
            case DEFAULT_BOB:
                return false;
            case BRONZE_NOOB:
                String lower = item.name.toLowerCase(Locale.ENGLISH);
                return (lower.startsWith("bronze ") || lower.startsWith("iron "))
                        || (item.style.equals("neutral") && item.progression == 0 && !"skilling".equals(item.archetype))
                        || ((item.slot == 9 || item.slot == 10 || item.slot == 4 || item.slot == 7)
                                && lower.startsWith("leather "));
            case F2P_WARRIOR:
                return !item.members
                        && item.progression <= 2
                        && !"skilling".equals(item.archetype)
                        && !"fashionscape".equals(item.archetype);
            case MODERN_GEAR:
                return (item.progression >= 3 || (item.progression == 2 && item.id >= 20000))
                        && !"skilling".equals(item.archetype);
            case MIDGAME_WARRIOR:
                return item.progression >= 1
                        && item.progression <= 4
                        && !item.skillcape
                        && !"skilling".equals(item.archetype)
                        && !"fashionscape".equals(item.archetype);
            default:
                return true;
        }
    }

    static boolean prestige(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        return n.contains("max cape") || n.contains("infernal") || n.contains("dizana");
    }

    static int progression(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        if (TIER_5.matcher(n).matches()) return 5;
        if (TIER_4.matcher(n).matches()) return 4;
        if (TIER_3.matcher(n).matches()) return 3;
        if (TIER_2.matcher(n).matches()) return 2;
        if (TIER_1.matcher(n).matches()) return 1;
        if (TIER_0.matcher(n).matches()) return 0;
        return 2; // Unclassified future armour remains usable without treating its ID as wealth.
    }

    static String style(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        if (STYLE_NEUTRAL_OVERRIDE.matcher(n).matches()) return "neutral";
        if (STYLE_RANGED.matcher(n).matches()) return "ranged";
        if (STYLE_MAGIC.matcher(n).matches()) return "magic";
        if (STYLE_MELEE.matcher(n).matches()) return "melee";
        return "neutral";
    }

    static String family(String name) {
        String clean = name.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9 ]", "").trim();
        String[] words = clean.split(" +");
        if (words.length >= 2) {
            if (words[1].equals("moon")) return words[0] + " moon";
            if (words[0].equals("elite") && words[1].equals("void")) return "void";
            if (words[0].equals("void") && words[1].equals("knight")) return "void";
            if (words[0].equals("3rd") && words[1].equals("age")) return "3rd age";
            if (words[0].equals("elder") && words[1].equals("chaos")) return "elder chaos";
            if (words[0].equals("sunfire") && words[1].equals("fanatic")) return "sunfire";
            if (words[0].equals("mixed") && words[1].equals("hide")) return "mixed hide";
            if (words[1].equals("dhide") || words[1].equals("mystic")) return words[0] + " " + words[1];
            if (words[0].equals("mystic") && words.length >= 3 && (words[2].equals("dark") || words[2].equals("light") || words[2].equals("dusk"))) {
                return "mystic " + words[2];
            }
        }
        return words.length > 0 ? words[0] : "";
    }

    private static String archetype(String name, int slot) {
        String n = name.toLowerCase(Locale.ENGLISH);
        if (n.contains("graceful")) return "graceful";
        if (n.contains("void knight") || n.contains("elite void") || n.startsWith("void ")) return "void";
        if (n.contains("slayer helmet") || n.contains("black mask")) return "slayer";
        if (SKILLING_OUTFIT.matcher(n).matches() || (slot == 3 && SKILLING_TOOL.matcher(n).matches()))
            return "skilling";
        if (n.contains("proselyte") || n.contains("initiate") || n.contains("monk's robe") || n.contains("sunfire fanatic"))
            return "prayer";
        if (isSkillcape(name, slot) || FASHIONS_ITEMS.matcher(n).matches()) return "fashionscape";
        return "combat";
    }

    private static String setKey(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        if (n.contains("graceful")) return "graceful";
        if (n.contains("void knight") || n.contains("elite void") || n.startsWith("void ")) return "void";
        if (n.startsWith("crystal ") && (n.contains("helm") || n.contains("body") || n.contains("legs")))
            return "crystal";
        // Barrows brothers
        if (n.contains("dharok")) return "barrows:dharok";
        if (n.contains("guthan")) return "barrows:guthan";
        if (n.contains("verac")) return "barrows:verac";
        if (n.contains("torag")) return "barrows:torag";
        if (n.contains("karil")) return "barrows:karil";
        if (n.contains("ahrim")) return "barrows:ahrim";
        // Moons of Peril
        if (n.contains("blood moon")) return "moons:blood";
        if (n.contains("blue moon")) return "moons:blue";
        if (n.contains("eclipse moon")) return "moons:eclipse";
        // Skilling outfits
        if (n.contains("prospector") || n.contains("golden prospector")) return "skill:prospector";
        if (n.contains("spirit angler")) return "skill:spirit_angler";
        if (n.contains("angler")) return "skill:angler";
        if (n.contains("lumberjack") || n.contains("forestry")) return "skill:lumberjack";
        if (n.contains("pyromancer")) return "skill:pyromancer";
        if (n.contains("of the eye")) return "skill:raiments";
        if (n.contains("rogue ")) return "skill:rogue";
        if (n.contains("carpenter")) return "skill:carpenter";
        if (n.contains("farmer's")) return "skill:farmer";
        if (n.contains("zealot")) return "skill:zealot";
        if (n.contains("smiths ")) return "skill:smiths";
        if (n.contains("guild hunter")) return "skill:guild_hunter";
        // Mystic color variants
        if (n.contains("mystic") && n.contains("dark")) return "mystic:dark";
        if (n.contains("mystic") && n.contains("light")) return "mystic:light";
        if (n.contains("mystic") && n.contains("dusk")) return "mystic:dusk";
        if (n.contains("mystic")) return "mystic:blue";
        // Blessed god d'hide
        if (n.contains("d'hide")) {
            if (n.contains("saradomin")) return "god_dhide:saradomin";
            if (n.contains("guthix")) return "god_dhide:guthix";
            if (n.contains("zamorak")) return "god_dhide:zamorak";
            if (n.contains("armadyl")) return "god_dhide:armadyl";
            if (n.contains("bandos")) return "god_dhide:bandos";
            if (n.contains("ancient")) return "god_dhide:ancient";
            if (n.contains("black")) return "dhide:black";
            if (n.contains("red")) return "dhide:red";
            if (n.contains("blue")) return "dhide:blue";
            if (n.contains("green")) return "dhide:green";
        }
        // Endgame & classic combat sets
        if (n.startsWith("torva ")) return "set:torva";
        if (n.startsWith("bandos ") && !n.contains("godsword")) return "set:bandos";
        if (n.startsWith("inquisitor")) return "set:inquisitor";
        if (n.startsWith("justiciar")) return "set:justiciar";
        if (n.startsWith("oathplate")) return "set:oathplate";
        if (n.startsWith("masori")) return "set:masori";
        if (n.startsWith("armadyl ") && !n.contains("godsword") && !n.contains("crossbow")) return "set:armadyl";
        if (n.startsWith("ancestral")) return "set:ancestral";
        if (n.startsWith("virtus")) return "set:virtus";
        if (n.startsWith("obsidian ") && !n.contains("cape")) return "set:obsidian";
        if (n.startsWith("proselyte")) return "prayer:proselyte";
        if (n.startsWith("initiate")) return "prayer:initiate";
        if (n.startsWith("sunfire fanatic")) return "prayer:sunfire";
        if (n.startsWith("monk's robe")) return "prayer:monk";
        if (n.startsWith("bloodbark")) return "set:bloodbark";
        if (n.startsWith("swampbark")) return "set:swampbark";
        if (n.startsWith("infinity ")) return "set:infinity";
        if (n.contains("dagon'hai")) return "set:dagonhai";
        if (n.contains("elder chaos")) return "set:elder_chaos";
        if (n.contains("hueycoatl")) return "set:hueycoatl";
        if (n.contains("mixed hide")) return "set:mixed_hide";
        if (n.contains("ghostly")) return "fashion:ghostly";
        if (n.contains("gilded")) return "fashion:gilded";
        if (n.contains("3rd age")) return "fashion:3rd_age";
        if (n.contains("vyre noble")) return "fashion:vyre";
        if (n.contains("elegant")) return "fashion:elegant:" + colorTheme(name);
        return "";
    }

    private static String colorTheme(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        if (n.matches(".*(red|crimson|zamorak|dragon|blood|fire |infernal|primordial|pyromancer|ruby|santa|shayzien|scarlet|sanguine).*"))
            return "red";
        if (n.matches(".*(blue|sapphire|saradomin|mystic|rune |crystal|eternal|ice|cyan|aqua|ocean|water|piscarilius|virtus|ancestral).*"))
            return "blue";
        if (n.matches(".*(green|emerald|guthix|ranger|robin|pegasian|adamant|swamp|hosidius|nature|farming|woodcutting|herblore|venom|serpentine).*"))
            return "green";
        if (n.matches(".*(white|3rd age|proselyte|initiate|armadyl|holy|ghostly|ivory|snow|prayer|quest|silver|light mystic).*"))
            return "white";
        if (n.matches(".*(black|dark|obsidian|torva|inquisitor|abyssal|void|vyre|shadow|slayer|rogue|skulls|dagon.hai|elder chaos).*"))
            return "black";
        if (n.matches(".*(gold|gilded|yellow|sunfire|masori|bandos|\\(g\\)|crown|brass|amber|lovakengj|construction|smithing).*"))
            return "gold";
        if (n.matches(".*(purple|ancient|arceuus|ardougne|thieving|cooking|violet|magenta|pink|infinity).*"))
            return "purple";
        return "neutral";
    }

    private static boolean isSkillcape(String name, int slot) {
        return slot == 1 && SKILLCAPE_PATTERN.matcher(name.toLowerCase(Locale.ENGLISH)).matches();
    }

    private static boolean isIconic(String name, int slot) {
        return ICONIC_META.matcher(name.toLowerCase(Locale.ENGLISH)).matches();
    }

    private static boolean isTwoHandedByName(String name) {
        return TWO_HANDED_NAMES.matcher(name.toLowerCase(Locale.ENGLISH)).matches();
    }

    private static int[] encodeRecolors(List<short[]> recolors) {
        if (recolors == null || recolors.isEmpty()) return new int[0];
        int[] encoded = new int[recolors.size()];
        for (int i = 0; i < recolors.size(); i++) {
            short[] pair = recolors.get(i);
            encoded[i] = ((pair[0] & 0xFFFF) << 16) | (pair[1] & 0xFFFF);
        }
        Arrays.sort(encoded);
        return encoded;
    }

    public int size() {
        int size = 0;
        for (List<Item> items : bySlot.values()) size += items.size();
        return size;
    }

    public boolean complete() {
        return ids != null && cursor >= ids.length;
    }

    public void clear() {
        ids = null;
        cursor = 0;
        bySlot.clear();
        seenKeys.clear();
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int next = a % b;
            a = b;
            b = next;
        }
        return a;
    }
}
