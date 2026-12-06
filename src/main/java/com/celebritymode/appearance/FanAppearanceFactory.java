package com.celebritymode.appearance;

import java.util.*;

import javax.inject.*;

@Singleton
public final class FanAppearanceFactory {
    private final Random random;
    private final FanModelFactory models;
    private final EquipmentCatalog catalog;

    // Authentic OSRS packed HSL palettes: (hue << 10) | (sat << 7) | lum.
    // Cast unsigned values above 32767 to preserve their packed 16-bit representation.
    private static final short[] CLASSIC_BOB_COLORS = {6798, 8741, 25238, 4626, 4550};

    private static final short[] NATURAL_HAIR_COLORS = {
        6798, // dark brown
        16,   // jet black
        4634, // chestnut brown
        5799, // warm brown
        4797, // light brown
        7744, // ginger
        9022, // golden blonde
        10078,// bright blonde
        2983, // auburn
        56,   // grey
        107   // silver-white
    };

    private static final short[] DYED_HAIR_COLORS = {
        115,  // pure white
        937,  // crimson red
        (short) 38830,// royal blue
        (short) 33697,// turquoise
        (short) 54193,// purple
        22433,// emerald green
        (short) 59060 // magenta
    };

    private static final short[] TORSO_COLORS = {
        8741, 6798, 16, 107, 96, 4626, 25238, 22433, 937, 2983,
        (short) 38830, (short) 41890, (short) 33697, (short) 54193, 7744
    };

    private static final short[] LEGS_COLORS = {
        25238, 16, 4626, 6798, 56, 96, 107, (short) 41890, (short) 38830, 8741, 2983, (short) 54193
    };

    private static final short[] BOOTS_COLORS = {4626, 16, 6798, 56, 8741, 107};

    private static final short[] NATURAL_SKIN_COLORS = {
        4550, // classic fair
        4550, // weighted slightly higher like OSRS player distribution
        4574, // very fair
        4537, // light-medium
        5681, // warm tan
        5673, // olive tan
        5790, // medium brown
        4510, // rich brown
        6806  // deep brown
    };

    private static final short[] SPECIAL_SKIN_COLORS = {
        127,  // pure white
        10,   // obsidian black
        22449,// green zombie
        (short) 38830,// blue
        (short) 54185 // purple
    };

    private static final String[] FASHION_THEMES = {
        "red", "blue", "green", "white", "black", "gold", "purple"
    };

    @Inject
    public FanAppearanceFactory(Random random, FanModelFactory models) {
        this.random = random;
        this.models = models;
        catalog = new EquipmentCatalog(models);
    }

    public FanAppearance createAppearance(int index, FanGearTier requested) {
        FanGearTier tier = requested == FanGearTier.MIXED ? mixedTier() : requested;
        boolean defaultBob = tier == FanGearTier.DEFAULT_BOB;
        boolean canBeFemale = models.hasFemaleKits();
        boolean female =
                canBeFemale && (defaultBob ? random.nextInt(100) < 15 : random.nextInt(100) < 38);

        int[] kits = new int[7];
        for (int part = 0; part < 7; part++) {
            kits[part] = models.chooseKit(part, female, random, defaultBob);
        }
        short[] colors = chooseBodyColors(tier);

        // Warm up the catalog slightly faster while sparse so even early fans look authentic.
        catalog.advance(catalog.size() < 250 ? 1024 : 256);

        Map<Integer, EquipmentCatalog.Item> equipped = new LinkedHashMap<>();
        switch (tier) {
            case DEFAULT_BOB:
                buildDefaultBob(equipped);
                break;
            case BRONZE_NOOB:
                buildBronzeNoob(equipped);
                break;
            case F2P_WARRIOR:
                buildF2pWarrior(equipped);
                break;
            case MIDGAME_WARRIOR:
                buildMidgameWarrior(equipped);
                break;
            case MODERN_GEAR:
                buildModernGear(equipped);
                break;
            case RANDOM_FASHIONSCAPE:
                buildFashionscape(equipped);
                break;
            default:
                buildGenericCombat(equipped, tier, pickStyle(55, 25));
                break;
        }

        // Enforce 2H weapon / shield mutual exclusion.
        EquipmentCatalog.Item weapon = equipped.get(3);
        if (weapon != null && weapon.twoHanded) {
            equipped.remove(5);
        }

        int[] equipment = equipped.values().stream().mapToInt(item -> item.id).toArray();
        String weaponName = weapon == null ? "" : weapon.name;
        return new FanAppearance(kits, equipment, colors, tier, weaponName);
    }

    private short[] chooseBodyColors(FanGearTier tier) {
        if (tier == FanGearTier.DEFAULT_BOB) {
            short[] bob = CLASSIC_BOB_COLORS.clone();
            // 70% exact iconic Bob; 30% slight classic skin/hair variation.
            if (random.nextInt(100) >= 70) {
                bob[0] = NATURAL_HAIR_COLORS[random.nextInt(5)];
                bob[4] = NATURAL_SKIN_COLORS[random.nextInt(NATURAL_SKIN_COLORS.length)];
            }
            return bob;
        }
        short[] colors = new short[5];
        boolean dyedHair =
                (tier == FanGearTier.RANDOM_FASHIONSCAPE && random.nextInt(100) < 35)
                        || (tier == FanGearTier.MODERN_GEAR && random.nextInt(100) < 20)
                        || (tier == FanGearTier.MIDGAME_WARRIOR && random.nextInt(100) < 10);
        colors[0] =
                dyedHair
                        ? DYED_HAIR_COLORS[random.nextInt(DYED_HAIR_COLORS.length)]
                        : NATURAL_HAIR_COLORS[random.nextInt(NATURAL_HAIR_COLORS.length)];
        colors[1] = TORSO_COLORS[random.nextInt(TORSO_COLORS.length)];
        colors[2] = LEGS_COLORS[random.nextInt(LEGS_COLORS.length)];
        colors[3] = BOOTS_COLORS[random.nextInt(BOOTS_COLORS.length)];
        boolean specialSkin =
                (tier == FanGearTier.RANDOM_FASHIONSCAPE || tier == FanGearTier.MODERN_GEAR)
                        && random.nextInt(100) < 3;
        colors[4] =
                specialSkin
                        ? SPECIAL_SKIN_COLORS[random.nextInt(SPECIAL_SKIN_COLORS.length)]
                        : NATURAL_SKIN_COLORS[random.nextInt(NATURAL_SKIN_COLORS.length)];
        return colors;
    }

    private void buildDefaultBob(Map<Integer, EquipmentCatalog.Item> equipped) {
        // 75% classic unequipped Bob; 25% holding a humble bronze/iron axe or pickaxe.
        if (random.nextInt(4) == 0) {
            EquipmentCatalog.Item tool =
                    catalog.chooseWeighted(
                            3,
                            item -> {
                                String n = item.name.toLowerCase(Locale.ENGLISH);
                                return (n.startsWith("bronze ") || n.startsWith("iron "))
                                        && (n.contains("axe") || n.contains("pickaxe"));
                            },
                            null,
                            false,
                            random);
            put(equipped, tool);
        }
    }

    private void buildBronzeNoob(Map<Integer, EquipmentCatalog.Item> equipped) {
        String style = pickStyle(65, 20);
        EquipmentCatalog.Item body =
                catalog.chooseWeighted(
                        4,
                        item ->
                                item.progression == 0
                                        && !"skilling".equals(item.archetype)
                                        && styleMatches(item, style),
                        null,
                        false,
                        random);
        if (body == null) {
            body = catalog.choose(4, FanGearTier.BRONZE_NOOB, null, random);
        }
        put(equipped, body);

        EquipmentCatalog.Item legs =
                catalog.chooseWeighted(
                        7,
                        item ->
                                item.progression == 0
                                        && !"skilling".equals(item.archetype)
                                        && styleMatches(item, style),
                        body,
                        false,
                        random);
        put(equipped, legs);

        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                item.progression == 0
                                        && !"skilling".equals(item.archetype)
                                        && styleMatches(item, style),
                        body,
                        false,
                        random);
        put(equipped, weapon);

        // Early noobs often have bare head, no cape, or no amulet.
        if (random.nextInt(100) < 75) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            0,
                            item -> item.progression == 0 && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 70) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            10,
                            item -> item.progression == 0 && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 55) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            9,
                            item -> item.progression == 0 && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 40) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item -> item.progression == 0 && !item.skillcape,
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 45) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item -> item.progression <= 1 && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (weapon == null || !weapon.twoHanded) {
            if (random.nextInt(100) < 75) {
                put(
                        equipped,
                        catalog.chooseWeighted(
                                5,
                                item -> item.progression == 0 && styleMatches(item, style),
                                body,
                                false,
                                random));
            }
        }
    }

    private void buildF2pWarrior(Map<Integer, EquipmentCatalog.Item> equipped) {
        String style = pickStyle(55, 25);
        EquipmentCatalog.Item body =
                catalog.chooseWeighted(
                        4,
                        item ->
                                !item.members
                                        && item.progression >= 1
                                        && item.progression <= 2
                                        && !"skilling".equals(item.archetype)
                                        && styleMatches(item, style),
                        null,
                        false,
                        random);
        if (body == null) {
            buildGenericCombat(equipped, FanGearTier.F2P_WARRIOR, style);
            return;
        }
        put(equipped, body);
        int targetProg = body.progression;

        put(
                equipped,
                catalog.chooseWeighted(
                        7,
                        item ->
                                !item.members
                                        && item.progression <= targetProg
                                        && item.progression >= Math.max(0, targetProg - 1)
                                        && styleMatches(item, style),
                        body,
                        false,
                        random));
        if (random.nextInt(100) < 88) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    !item.members
                                            && item.progression <= targetProg
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                !item.members
                                        && item.progression <= targetProg
                                        && !"skilling".equals(item.archetype)
                                        && styleMatches(item, style),
                        body,
                        false,
                        random);
        put(equipped, weapon);

        put(
                equipped,
                catalog.chooseWeighted(
                        10,
                        item -> !item.members && item.progression <= 2 && styleMatches(item, style),
                        body,
                        false,
                        random));
        if (random.nextInt(100) < 80) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            9,
                            item ->
                                    !item.members
                                            && item.progression <= 2
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 85) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item ->
                                    !item.members
                                            && item.progression <= 2
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        if (random.nextInt(100) < 75) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item -> !item.members && !item.skillcape && item.progression <= 2,
                            body,
                            false,
                            random));
        }
        if (weapon == null || !weapon.twoHanded) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            5,
                            item ->
                                    !item.members
                                            && item.progression <= targetProg
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
    }

    private void buildMidgameWarrior(Map<Integer, EquipmentCatalog.Item> equipped) {
        int roll = random.nextInt(100);
        if (roll < 15 && tryBuildBarrowsPurist(equipped)) return;
        if (roll < 25 && tryBuildVoidKnight(equipped)) return;
        if (roll < 35 && tryBuildPrayerSlayer(equipped)) return;
        if (roll < 68) {
            buildSlayerMeleeChad(equipped);
            return;
        }
        if (roll < 86) {
            buildCombatArchetype(equipped, "ranged", 2, 4, false);
            return;
        }
        buildCombatArchetype(equipped, "magic", 2, 4, false);
    }

    private void buildModernGear(Map<Integer, EquipmentCatalog.Item> equipped) {
        int roll = random.nextInt(100);
        if (roll < 22 && tryBuildCrystalBowfa(equipped)) return;
        if (roll < 58) {
            buildCombatArchetype(equipped, "melee", 4, 5, true);
            return;
        }
        if (roll < 78) {
            buildCombatArchetype(equipped, "ranged", 4, 5, true);
            return;
        }
        buildCombatArchetype(equipped, "magic", 4, 5, true);
    }

    private void buildFashionscape(Map<Integer, EquipmentCatalog.Item> equipped) {
        int roll = random.nextInt(100);
        if (roll < 28 && tryBuildGracefulRunner(equipped)) return;
        if (roll < 50 && tryBuildSkillingOutfit(equipped)) return;
        if (roll < 65 && tryBuildPureOrClueFlex(equipped)) return;
        buildColorCoordinatedFashion(equipped);
    }

    private void buildSlayerMeleeChad(Map<Integer, EquipmentCatalog.Item> equipped) {
        // Iconic OSRS midgame melee look: Fighter torso/Obsidian/Barrows/Blood moon + Slayer/Neitiznot + Whip/Dscim + Defender.
        EquipmentCatalog.Item body =
                catalog.chooseWeighted(
                        4,
                        item ->
                                item.progression >= 2
                                        && item.progression <= 4
                                        && "combat".equals(item.archetype)
                                        && "melee".equals(item.style),
                        null,
                        false,
                        random);
        if (body == null) {
            buildGenericCombat(equipped, FanGearTier.MIDGAME_WARRIOR, "melee");
            return;
        }
        put(equipped, body);

        // Iconic Slayer helmet or Neitiznot/Berserker helm override ~50% of the time.
        EquipmentCatalog.Item helm = null;
        if (random.nextInt(100) < 50) {
            helm =
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    "slayer".equals(item.archetype)
                                            || item.name.toLowerCase(Locale.ENGLISH).contains("neitiznot")
                                            || item.name.toLowerCase(Locale.ENGLISH).contains("berserker"),
                            body,
                            false,
                            random);
        }
        if (helm == null && random.nextInt(100) < 90) {
            helm =
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    item.progression >= 2
                                            && item.progression <= 4
                                            && ("combat".equals(item.archetype)
                                                    || "slayer".equals(item.archetype))
                                            && styleMatches(item, "melee"),
                            body,
                            false,
                            random);
        }
        put(equipped, helm);

        put(
                equipped,
                catalog.chooseWeighted(
                        7,
                        item ->
                                item.progression >= 2
                                        && item.progression <= 4
                                        && "combat".equals(item.archetype)
                                        && styleMatches(item, "melee"),
                        body,
                        false,
                        random));

        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                item.progression >= 3
                                        && item.progression <= 4
                                        && "combat".equals(item.archetype)
                                        && "melee".equals(item.style),
                        body,
                        false,
                        random);
        put(equipped, weapon);

        equipCombatAccessories(equipped, body, weapon, "melee", 2, 4, false);
    }

    private boolean tryBuildBarrowsPurist(Map<Integer, EquipmentCatalog.Item> equipped) {
        List<String> brothers = catalog.availableSetKeys("barrows:", 3);
        if (brothers.isEmpty()) return false;
        String brother = brothers.get(random.nextInt(brothers.size()));

        EquipmentCatalog.Item body = catalog.chooseSetPiece(4, brother, null, null, random);
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, brother, body, null, random);
        EquipmentCatalog.Item helm = catalog.chooseSetPiece(0, brother, body, null, random);
        EquipmentCatalog.Item weapon = catalog.chooseSetPiece(3, brother, body, null, random);
        if (body == null || legs == null) return false;

        put(equipped, body);
        put(equipped, legs);
        put(equipped, helm);
        put(equipped, weapon);
        String style =
                "barrows:karil".equals(brother)
                        ? "ranged"
                        : "barrows:ahrim".equals(brother) ? "magic" : "melee";
        equipCombatAccessories(equipped, body, weapon, style, 3, 4, false);
        return true;
    }

    private boolean tryBuildVoidKnight(Map<Integer, EquipmentCatalog.Item> equipped) {
        EquipmentCatalog.Item body = catalog.chooseSetPiece(4, "void", null, null, random);
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, "void", body, null, random);
        EquipmentCatalog.Item gloves = catalog.chooseSetPiece(9, "void", body, null, random);
        if (body == null || legs == null || gloves == null) return false;

        String style = pickStyle(30, 50); // Void is most iconic on rangers!
        EquipmentCatalog.Item helm =
                catalog.chooseSetPiece(
                        0, "void", body, item -> style.equals(item.style), random);
        if (helm == null) {
            helm = catalog.chooseSetPiece(0, "void", body, null, random);
        }
        if (helm == null) return false;
        String resolvedStyle = "neutral".equals(helm.style) ? style : helm.style;

        put(equipped, helm);
        put(equipped, body);
        put(equipped, legs);
        put(equipped, gloves);

        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                item.progression >= 3
                                        && item.progression <= 4
                                        && "combat".equals(item.archetype)
                                        && resolvedStyle.equals(item.style),
                        null,
                        false,
                        random);
        put(equipped, weapon);
        equipCombatAccessories(equipped, body, weapon, resolvedStyle, 3, 4, false);
        return true;
    }

    private boolean tryBuildPrayerSlayer(Map<Integer, EquipmentCatalog.Item> equipped) {
        List<String> prayerSets = catalog.availableSetKeys("prayer:", 2);
        if (prayerSets.isEmpty()) return false;
        String set = prayerSets.get(random.nextInt(prayerSets.size()));
        EquipmentCatalog.Item body = catalog.chooseSetPiece(4, set, null, null, random);
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, set, body, null, random);
        if (body == null || legs == null) return false;

        put(equipped, body);
        put(equipped, legs);

        EquipmentCatalog.Item helm =
                catalog.chooseWeighted(
                        0,
                        item ->
                                "slayer".equals(item.archetype)
                                        || set.equals(item.setKey)
                                        || item.name.toLowerCase(Locale.ENGLISH).contains("neitiznot"),
                        body,
                        false,
                        random);
        put(equipped, helm);

        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                item.progression >= 3
                                        && item.progression <= 4
                                        && "combat".equals(item.archetype)
                                        && "melee".equals(item.style),
                        null,
                        false,
                        random);
        put(equipped, weapon);
        equipCombatAccessories(equipped, body, weapon, "melee", 2, 4, false);
        return true;
    }

    private boolean tryBuildCrystalBowfa(Map<Integer, EquipmentCatalog.Item> equipped) {
        EquipmentCatalog.Item body = catalog.chooseCompletePaletteBody("crystal", 3, random);
        if (body == null) return false;
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, "crystal", body, null, random);
        EquipmentCatalog.Item helm = catalog.chooseSetPiece(0, "crystal", body, null, random);
        if (legs == null || helm == null) return false;

        EquipmentCatalog.Item bowfa =
                catalog.chooseWeighted(
                        3,
                        item -> {
                            String n = item.name.toLowerCase(Locale.ENGLISH);
                            return n.contains("bow of faerdhinen") || n.contains("crystal bow");
                        },
                        body,
                        false,
                        random);
        if (bowfa == null) return false;

        put(equipped, helm);
        put(equipped, body);
        put(equipped, legs);
        put(equipped, bowfa);
        equipCombatAccessories(equipped, body, bowfa, "ranged", 4, 5, true);
        return true;
    }

    private void buildCombatArchetype(
            Map<Integer, EquipmentCatalog.Item> equipped,
            String style,
            int minProg,
            int maxProg,
            boolean endgame) {
        EquipmentCatalog.Item body =
                catalog.chooseWeighted(
                        4,
                        item ->
                                item.progression >= minProg
                                        && item.progression <= maxProg
                                        && "combat".equals(item.archetype)
                                        && style.equals(item.style),
                        null,
                        false,
                        random);
        if (body == null) {
            buildGenericCombat(
                    equipped,
                    endgame ? FanGearTier.MODERN_GEAR : FanGearTier.MIDGAME_WARRIOR,
                    style);
            return;
        }
        put(equipped, body);

        boolean strictPalette = EquipmentCatalog.needsStrictPalette(body);
        EquipmentCatalog.Item legs =
                !body.setKey.isEmpty()
                        ? catalog.chooseSetPiece(7, body.setKey, body, null, random)
                        : null;
        if (legs == null) {
            legs =
                    catalog.chooseWeighted(
                            7,
                            item ->
                                    item.progression >= minProg
                                            && item.progression <= maxProg
                                            && "combat".equals(item.archetype)
                                            && styleMatches(item, style),
                            body,
                            strictPalette,
                            random);
        }
        put(equipped, legs);

        // Occasional Slayer helm or Neitiznot faceguard override on endgame/midgame setups.
        EquipmentCatalog.Item helm = null;
        if (random.nextInt(100) < 24) {
            helm =
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    "slayer".equals(item.archetype)
                                            || ("melee".equals(style)
                                                    && item.name
                                                            .toLowerCase(Locale.ENGLISH)
                                                            .contains("faceguard")),
                            body,
                            false,
                            random);
        }
        if (helm == null && !body.setKey.isEmpty()) {
            helm = catalog.chooseSetPiece(0, body.setKey, body, null, random);
        }
        if (helm == null && random.nextInt(100) < 92) {
            helm =
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    item.progression >= minProg
                                            && item.progression <= maxProg
                                            && ("combat".equals(item.archetype)
                                                    || "slayer".equals(item.archetype))
                                            && styleMatches(item, style),
                            body,
                            strictPalette,
                            random);
        }
        put(equipped, helm);

        EquipmentCatalog.Item weapon =
                catalog.chooseWeighted(
                        3,
                        item ->
                                item.progression >= minProg
                                        && item.progression <= maxProg
                                        && "combat".equals(item.archetype)
                                        && style.equals(item.style),
                        body,
                        false,
                        random);
        put(equipped, weapon);

        equipCombatAccessories(equipped, body, weapon, style, minProg, maxProg, endgame);
    }

    private void equipCombatAccessories(
            Map<Integer, EquipmentCatalog.Item> equipped,
            EquipmentCatalog.Item body,
            EquipmentCatalog.Item weapon,
            String style,
            int minProg,
            int maxProg,
            boolean endgame) {
        int accMin = Math.max(2, minProg - 1);
        // Gloves (skip if already equipped, e.g. Void)
        if (!equipped.containsKey(9)) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            9,
                            item ->
                                    item.progression >= accMin
                                            && item.progression <= maxProg
                                            && !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype)
                                            && !"void".equals(item.archetype)
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        // Boots
        if (!equipped.containsKey(10)) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            10,
                            item ->
                                    item.progression >= accMin
                                            && item.progression <= maxProg
                                            && !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype)
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        // Amulet
        if (!equipped.containsKey(2)) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item ->
                                    item.progression >= accMin
                                            && item.progression <= maxProg
                                            && !"fashionscape".equals(item.archetype)
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        // Cape (allow prestige capes on endgame, occasional skillcape on midgame/endgame)
        if (!equipped.containsKey(1)) {
            boolean allowSkillcape = endgame ? random.nextInt(100) < 20 : random.nextInt(100) < 12;
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item ->
                                    item.progression >= accMin
                                            && item.progression <= maxProg
                                            && !"graceful".equals(item.archetype)
                                            && (endgame || !EquipmentCatalog.prestige(item.name))
                                            && (allowSkillcape || !item.skillcape)
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
        // Offhand / Shield if 1-handed weapon
        if (weapon == null || !weapon.twoHanded) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            5,
                            item ->
                                    item.progression >= accMin
                                            && item.progression <= maxProg
                                            && !"skilling".equals(item.archetype)
                                            && !"fashionscape".equals(item.archetype)
                                            && styleMatches(item, style),
                            body,
                            false,
                            random));
        }
    }

    private boolean tryBuildGracefulRunner(Map<Integer, EquipmentCatalog.Item> equipped) {
        EquipmentCatalog.Item body = catalog.chooseCompletePaletteBody("graceful", 4, random);
        if (body == null) return false;
        put(equipped, body);
        for (int slot : new int[] {0, 1, 7, 9, 10}) {
            // ~15% of graceful runners leave the hood off to show hair or wear a skillcape instead.
            if (slot == 0 && random.nextInt(100) < 15) continue;
            if (slot == 1 && random.nextInt(100) < 15) {
                EquipmentCatalog.Item skillcape =
                        catalog.chooseWeighted(1, item -> item.skillcape, body, false, random);
                if (skillcape != null) {
                    put(equipped, skillcape);
                    continue;
                }
            }
            put(equipped, catalog.chooseSetPiece(slot, "graceful", body, null, random));
        }
        // Optional glory/fury amulet
        if (random.nextInt(100) < 55) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item -> {
                                String n = item.name.toLowerCase(Locale.ENGLISH);
                                return n.contains("glory") || n.contains("fury");
                            },
                            null,
                            false,
                            random));
        }
        // 50% bare-handed, 50% holding Dramen/Lunar/Elemental staff or skilling tool
        if (random.nextInt(100) < 50) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            3,
                            item -> {
                                String n = item.name.toLowerCase(Locale.ENGLISH);
                                return n.contains("dramen staff")
                                        || n.contains("lunar staff")
                                        || n.contains("battlestaff")
                                        || n.contains("dragon axe")
                                        || n.contains("dragon pickaxe")
                                        || n.contains("crystal axe")
                                        || n.contains("crystal pickaxe");
                            },
                            null,
                            false,
                            random));
        }
        return true;
    }

   private boolean tryBuildSkillingOutfit(Map<Integer, EquipmentCatalog.Item> equipped) {
        List<String> sets = catalog.availableSetKeys("skill:", 2);
        if (sets.isEmpty()) return false;
        String set = sets.get(random.nextInt(sets.size()));
        EquipmentCatalog.Item body = catalog.chooseSetPiece(4, set, null, null, random);
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, set, body, null, random);
        if (body == null && legs == null) return false;
        put(equipped, body);
        put(equipped, legs);
        for (int slot : new int[] {0, 9, 10}) {
            if (slot == 0 && random.nextInt(100) < 15) continue;
            put(equipped, catalog.chooseSetPiece(slot, set, body, null, random));
        }

        // Optional matching skillcape or plain cape
        if (random.nextInt(100) < 55) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item -> item.skillcape || "graceful".equals(item.archetype),
                            body,
                            false,
                            random));
        }

        // Equip a matching skilling tool for the outfit when available
        EquipmentCatalog.Item tool =
                catalog.chooseWeighted(
                        3,
                        item -> {
                            String n = item.name.toLowerCase(Locale.ENGLISH);
                            switch (set) {
                                case "skill:prospector":
                                    return n.contains("pickaxe");
                                case "skill:lumberjack":
                                    return n.contains("axe")
                                            && !n.contains("battleaxe")
                                            && !n.contains("greataxe")
                                            && !n.contains("thrownaxe");
                                case "skill:angler":
                                case "skill:spirit_angler":
                                    return n.contains("harpoon") || n.contains("fishing rod");
                                case "skill:pyromancer":
                                    return n.contains("bruma torch") || n.contains("axe");
                                case "skill:raiments":
                                    return n.contains("staff") || n.contains("sceptre");
                                default:
                                    return "skilling".equals(item.archetype);
                            }
                        },
                        body,
                        false,
                        random);
        put(equipped, tool);

        // Pyromancers often carry Tome of fire offhand
        if ("skill:pyromancer".equals(set) && (tool == null || !tool.twoHanded)) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            5,
                            item -> item.name.toLowerCase(Locale.ENGLISH).contains("tome of fire"),
                            body,
                            false,
                            random));
        }
        return true;
    }

    private boolean tryBuildPureOrClueFlex(Map<Integer, EquipmentCatalog.Item> equipped) {
        String[] flexSets = {
            "fashion:gilded", "fashion:3rd_age", "fashion:ghostly", "prayer:monk", "fashion:vyre"
        };
        List<String> available = new ArrayList<>();
        for (String key : flexSets) {
            if (!catalog.availableSetKeys(key, 2).isEmpty()) available.add(key);
        }
        if (available.isEmpty()) return false;
        String chosenSet = available.get(random.nextInt(available.size()));

        EquipmentCatalog.Item body = catalog.chooseSetPiece(4, chosenSet, null, null, random);
        EquipmentCatalog.Item legs = catalog.chooseSetPiece(7, chosenSet, body, null, random);
        if (body == null || legs == null) return false;
        put(equipped, body);
        put(equipped, legs);

        // Stylish head flex: matching piece, halo, crown, partyhat, robin hood, or bare-headed
        if (random.nextInt(100) < 70) {
            EquipmentCatalog.Item helm = catalog.chooseSetPiece(0, chosenSet, body, null, random);
            if (helm == null || random.nextInt(100) < 45) {
                EquipmentCatalog.Item hat =
                        catalog.chooseWeighted(
                                0,
                                item -> {
                                    String n = item.name.toLowerCase(Locale.ENGLISH);
                                    return n.contains("halo")
                                            || n.contains("partyhat")
                                            || n.contains("crown")
                                            || n.contains("robin hood")
                                            || n.contains("cavalier")
                                            || n.contains("santa hat");
                                },
                                body,
                                false,
                                random);
                if (hat != null) helm = hat;
            }
            put(equipped, helm);
        }

        // Cape: skillcape, fire cape, god cape, cape of skulls, or team cape
        if (random.nextInt(100) < 85) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item ->
                                    item.skillcape
                                            || "fashionscape".equals(item.archetype)
                                            || item.iconic,
                            body,
                            false,
                            random));
        }
        put(
                equipped,
                catalog.chooseWeighted(
                        10,
                        item ->
                                chosenSet.equals(item.setKey)
                                        || "fashionscape".equals(item.archetype)
                                        || item.iconic,
                        body,
                        false,
                        random));
        if (random.nextInt(100) < 75) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item -> item.progression >= 2,
                            body,
                            false,
                            random));
        }
        // Weapon: matching set weapon, iconic pure weapon (whip/godsword/ancient staff), or bare-handed
        if (random.nextInt(100) < 65) {
            EquipmentCatalog.Item weapon = catalog.chooseSetPiece(3, chosenSet, body, null, random);
            if (weapon == null) {
                weapon =
                        catalog.chooseWeighted(
                                3,
                                item ->
                                        "fashionscape".equals(item.archetype)
                                                || (item.iconic && item.progression >= 3),
                                body,
                                false,
                                random);
            }
            put(equipped, weapon);
            if (weapon != null && !weapon.twoHanded && random.nextInt(100) < 45) {
                EquipmentCatalog.Item offhand =
                        catalog.chooseSetPiece(5, chosenSet, body, null, random);
                if (offhand == null) {
                    offhand =
                            catalog.chooseWeighted(
                                    5,
                                    item -> {
                                        String n = item.name.toLowerCase(Locale.ENGLISH);
                                        return n.contains("book")
                                                || n.contains("tome")
                                                || n.contains("gilded")
                                                || n.contains("3rd age");
                                    },
                                    body,
                                    false,
                                    random);
                }
                put(equipped, offhand);
            }
        }
        return true;
    }

    private void buildColorCoordinatedFashion(Map<Integer, EquipmentCatalog.Item> equipped) {
        String theme = FASHION_THEMES[random.nextInt(FASHION_THEMES.length)];

        // Prefer stylish fashionscape or trimmed/iconic pieces matching the color theme
        EquipmentCatalog.Item body =
                catalog.chooseWeighted(
                        4,
                        item ->
                                theme.equals(item.colorTheme)
                                        && !"skilling".equals(item.archetype)
                                        && !"graceful".equals(item.archetype)
                                        && !"void".equals(item.archetype)
                                        && ("fashionscape".equals(item.archetype)
                                                || item.progression >= 2),
                        null,
                        false,
                        random);
        if (body == null) {
            body =
                    catalog.chooseWeighted(
                            4,
                            item ->
                                    !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype),
                            null,
                            false,
                            random);
        }
        put(equipped, body);

        boolean strictPalette = body != null && EquipmentCatalog.needsStrictPalette(body);
        EquipmentCatalog.Item legs =
                body != null && !body.setKey.isEmpty()
                        ? catalog.chooseSetPiece(7, body.setKey, body, null, random)
                        : null;
        if (legs == null) {
            legs =
                    catalog.chooseWeighted(
                            7,
                            item ->
                                    (theme.equals(item.colorTheme)
                                                    || "neutral".equals(item.colorTheme))
                                            && !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype)
                                            && !"void".equals(item.archetype),
                            body,
                            strictPalette,
                            random);
        }
        put(equipped, legs);

        // ~35% of fashionscapers go bare-headed to show off their hairstyle
        if (random.nextInt(100) < 65) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            0,
                            item ->
                                    (theme.equals(item.colorTheme)
                                                    || "fashionscape".equals(item.archetype))
                                            && !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype)
                                            && !"void".equals(item.archetype),
                            body,
                            strictPalette,
                            random));
        }

        // Cape: strongly favor matching skillcapes, max capes, or themed capes
        if (random.nextInt(100) < 80) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            1,
                            item ->
                                    !"graceful".equals(item.archetype)
                                            && (item.skillcape
                                                    || theme.equals(item.colorTheme)
                                                    || "fashionscape".equals(item.archetype)),
                            body,
                            false,
                            random));
        }

        // Boots & Gloves
        put(
                equipped,
                catalog.chooseWeighted(
                        10,
                        item ->
                                (theme.equals(item.colorTheme)
                                                || "neutral".equals(item.colorTheme))
                                        && !"skilling".equals(item.archetype)
                                        && !"graceful".equals(item.archetype),
                        body,
                        false,
                        random));
        if (random.nextInt(100) < 65) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            9,
                            item ->
                                    (theme.equals(item.colorTheme)
                                                    || "neutral".equals(item.colorTheme))
                                            && !"skilling".equals(item.archetype)
                                            && !"graceful".equals(item.archetype)
                                            && !"void".equals(item.archetype),
                            body,
                            false,
                            random));
        }

        // Optional Amulet
        if (random.nextInt(100) < 70) {
            put(
                    equipped,
                    catalog.chooseWeighted(
                            2,
                            item ->
                                    theme.equals(item.colorTheme)
                                            || "fashionscape".equals(item.archetype)
                                            || item.progression >= 2,
                            body,
                            false,
                            random));
        }

        // ~40% bare-handed bankstanders; ~60% holding a stylish flex item or themed weapon
        if (random.nextInt(100) < 60) {
            EquipmentCatalog.Item weapon =
                    catalog.chooseWeighted(
                            3,
                            item ->
                                    !"skilling".equals(item.archetype)
                                            && ("fashionscape".equals(item.archetype)
                                                    || theme.equals(item.colorTheme)
                                                    || item.progression >= 4),
                            body,
                            false,
                            random);
            put(equipped, weapon);
            // Fashionscapers usually go without a clunky shield unless holding a book/themed offhand
            if (weapon != null && !weapon.twoHanded && random.nextInt(100) < 30) {
                put(
                        equipped,
                        catalog.chooseWeighted(
                                5,
                                item ->
                                        theme.equals(item.colorTheme)
                                                || "fashionscape".equals(item.archetype)
                                                || item.name
                                                        .toLowerCase(Locale.ENGLISH)
                                                        .contains("book"),
                                body,
                                false,
                                random));
            }
        }
    }

    private void buildGenericCombat(
            Map<Integer, EquipmentCatalog.Item> equipped, FanGearTier tier, String style) {
        EquipmentCatalog.Item body = catalog.choose(4, tier, null, random);
        put(equipped, body);
        EquipmentCatalog.Item weapon = catalog.chooseCompatible(3, tier, body, null, random);
        put(equipped, weapon);
        for (int slot : new int[] {0, 7, 10, 9, 1, 2}) {
            if ((slot == 2 || slot == 0 || slot == 1) && random.nextInt(5) == 0) continue;
            put(equipped, catalog.chooseCompatible(slot, tier, body, weapon, random));
        }
        if (weapon == null || !weapon.twoHanded) {
            put(equipped, catalog.chooseCompatible(5, tier, body, weapon, random));
        }
    }

    private String pickStyle(int meleePct, int rangedPct) {
        int roll = random.nextInt(100);
        if (roll < meleePct) return "melee";
        if (roll < meleePct + rangedPct) return "ranged";
        return "magic";
    }

    private static boolean styleMatches(EquipmentCatalog.Item item, String style) {
        return "neutral".equals(item.style) || style.equals(item.style);
    }

    private static void put(
            Map<Integer, EquipmentCatalog.Item> equipped, EquipmentCatalog.Item item) {
        if (item != null) equipped.put(item.slot, item);
    }

    private FanGearTier mixedTier() {
        int roll = random.nextInt(100);
        return roll < 5
                ? FanGearTier.DEFAULT_BOB
                : roll < 12
                        ? FanGearTier.BRONZE_NOOB
                        : roll < 25
                                ? FanGearTier.F2P_WARRIOR
                                : roll < 55
                                        ? FanGearTier.MIDGAME_WARRIOR
                                        : roll < 78
                                                ? FanGearTier.RANDOM_FASHIONSCAPE
                                                : FanGearTier.MODERN_GEAR;
    }

    public void advanceCatalog() {
        catalog.advance(256);
    }

    public EquipmentCatalog getCatalog() {
        return catalog;
    }

    public void clear() {
        catalog.clear();
    }
}
