package com.celebritymode.appearance;

import net.runelite.api.*;
import net.runelite.api.kit.KitType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.*;

import javax.inject.*;

/**
 * Public cache access only. Decodes IDK (archive 3) and OBJ (archive 10) worn meshes for both male
 * and female models. Unknown opcodes fail closed, rather than rendering inventory meshes as people.
 * Cache definitions follow RuneLite's KitLoader / ItemLoader format.
 */
@Singleton
public final class FanModelFactory {
    private static final Logger log = LoggerFactory.getLogger(FanModelFactory.class);
    private static final short[] BODY_COLORS = {6798, 8741, 25238, 4626, 4550};
    private static final int CLEAN_SHAVEN_JAW_KIT = 14;
    private static final KitType[] BODY_SLOTS = {
        KitType.HAIR, KitType.JAW, KitType.TORSO, KitType.ARMS,
        KitType.HANDS, KitType.LEGS, KitType.BOOTS
    };
    private final Client client;
    private final Map<Integer, Definition> kits = new LinkedHashMap<>(), items = new HashMap<>();

    @Inject
    public FanModelFactory(Client client) {
        this.client = client;
    }

    public int chooseKit(int part, Random random, boolean defaultBob) {
        return chooseKit(part, false, random, defaultBob);
    }

    public int chooseKit(int part, boolean female, Random random, boolean defaultBob) {
        ensureKitsLoaded();
        if (female && part == 1) {
            // Female characters do not have facial hair kits in OSRS.
            return -1;
        }
        int targetPart = female ? part + 7 : part;
        List<Integer> candidates = candidatesForPart(targetPart);
        if (candidates.isEmpty() && female) {
            candidates = candidatesForPart(part);
        }
        if (candidates.isEmpty()) {
            kits.clear();
            throw new IllegalStateException("Body kits not available yet: " + part);
        }
        if (defaultBob) {
            return candidates.get(0);
        }
        // Real OSRS male populations are not ~90% bearded; give clean-shaven natural weight.
        if (!female && part == 1 && candidates.contains(CLEAN_SHAVEN_JAW_KIT) && random.nextInt(100) < 35) {
            return CLEAN_SHAVEN_JAW_KIT;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    public boolean hasFemaleKits() {
        ensureKitsLoaded();
        for (int part : new int[] {7, 9, 10, 11, 12, 13}) {
            if (candidatesForPart(part).isEmpty()) return false;
        }
        return true;
    }

    private void ensureKitsLoaded() {
        if (!kits.isEmpty()) return;
        int[] ids = client.getIndexConfig().getFileIds(3);
        if (ids == null) return;
        for (int id : ids) {
            byte[] data = client.getIndexConfig().loadData(3, id);
            if (data == null) continue;
            try {
                Definition d = decode(data, true);
                if (!d.hidden && d.part >= 0 && d.part < 14) kits.put(id, d);
            } catch (IllegalArgumentException ex) {
                log.debug("Skipping unsupported identity kit {}", id);
            }
        }
    }

    private List<Integer> candidatesForPart(int part) {
        List<Integer> candidates = new ArrayList<>();
        for (Map.Entry<Integer, Definition> e : kits.entrySet()) {
            if (e.getValue().part == part) candidates.add(e.getKey());
        }
        return candidates;
    }

    public Model createModel(FanAppearance appearance) {
        try {
            return assemble(appearance, true);
        } catch (RuntimeException ex) {
            if (ex instanceof CacheUnavailable) throw ex;
            log.debug(
                    "Could not assemble {} outfit, falling back to body kits", appearance.tier, ex);
            return assemble(appearance, false);
        }
    }

    private boolean isFemale(FanAppearance appearance) {
        if (appearance.kits == null) return false;
        for (int kitId : appearance.kits) {
            if (kitId < 0) continue;
            Definition kit = kits.get(kitId);
            if (kit != null && kit.part >= 7) return true;
        }
        return false;
    }

    private Model assemble(FanAppearance appearance, boolean equipped) {
        ensureKitsLoaded();
        boolean female = isFemale(appearance);
        short skinColor =
                appearance.colors != null && appearance.colors.length > 4
                        ? appearance.colors[4]
                        : BODY_COLORS[4];
        List<ModelData> equipment = new ArrayList<>();
        boolean[] hidden = new boolean[7];
        if (equipped && appearance.equipment != null) {
            for (int id : appearance.equipment) {
                Definition item = items.get(id);
                if (item == null) {
                    byte[] data = client.getIndexConfig().loadData(10, id);
                    if (data == null) throw new CacheUnavailable("Item unavailable: " + id);
                    item = decode(data, false);
                    items.put(id, item);
                }
                try {
                    equipment.add(mesh(item, female, skinColor, true));
                    // Only explicit coverage tags replace body kits. The head equipment slot
                    // itself does not cover hair or jaw: open hats still need those meshes.
                    for (int part = 0; part < BODY_SLOTS.length; part++) {
                        int slot = BODY_SLOTS[part].getIndex();
                        if (item.slot == slot || item.wear2 == slot || item.wear3 == slot)
                            hidden[part] = true;
                    }
                } catch (RuntimeException ex) {
                    if (ex instanceof CacheUnavailable) throw ex;
                    log.debug("Skipping unloadable equipment piece {}", id, ex);
                }
            }
        }
        List<ModelData> body = new ArrayList<>();
        for (int part = 0; part < 7; part++) {
            if (hidden[part]) continue;
            if (appearance.kits == null || part >= appearance.kits.length) continue;
            int kitId = appearance.kits[part];
            if (kitId < 0) continue;
            Definition kit = kits.get(kitId);
            if (kit == null) throw new IllegalStateException("Missing body kit " + kitId);
            body.add(mesh(kit, false, skinColor, false));
        }
        if (!body.isEmpty()) {
            ModelData skin = client.mergeModels(body.toArray(new ModelData[0])).cloneColors();
            recolorBody(skin.getFaceColors(), appearance.colors);
            equipment.add(skin);
        }
        if (equipment.isEmpty()) {
            throw new IllegalStateException("No model parts assembled");
        }
        return client.mergeModels(equipment.toArray(new ModelData[0]))
                .light(64, 850, -30, -50, -30);
    }

    private ModelData mesh(Definition def, boolean female, short skinColor, boolean recolorSkin) {
        boolean useFemale = female && def.femaleModels[0] >= 0;
        int[] modelIds = useFemale ? def.femaleModels : def.models;
        int offset = useFemale ? def.femaleOffset : def.offset;

        List<ModelData> parts = new ArrayList<>();
        for (int id : modelIds) {
            if (id >= 0) {
                ModelData data = client.loadModelData(id);
                if (data == null) throw new CacheUnavailable("Missing mesh " + id);
                parts.add(data);
            }
        }
        if (parts.isEmpty()) throw new IllegalStateException("No worn model");
        ModelData data = client.mergeModels(parts.toArray(new ModelData[0])).cloneColors();
        for (short[] pair : def.recolors) data.recolor(pair[0], pair[1]);
        // Match exposed skin polygons on sleeveless/open gear (e.g. Bandos, Fighter torso,
        // vambraces, sandals) to the fan's skin color.
        if (recolorSkin && skinColor != BODY_COLORS[4]) {
            data.recolor(BODY_COLORS[4], skinColor);
        }
        // Untextured meshes have a null face-texture array. RuneLite's cloneTextures()
        // clones that array directly, so only call it when textures actually exist.
        if (!def.retextures.isEmpty() && data.getFaceTextures() != null) {
            data.cloneTextures();
            for (short[] pair : def.retextures) data.retexture(pair[0], pair[1]);
        }
        if (offset != 0) {
            data.cloneVertices().translate(0, offset, 0);
        }
        return data;
    }

    static void recolorBody(short[] faces, short[] colors) {
        if (faces == null || colors == null) return;
        int count = Math.min(BODY_COLORS.length, colors.length);
        for (int face = 0; face < faces.length; face++) {
            for (int part = 0; part < count; part++) {
                if (faces[face] == BODY_COLORS[part]) {
                    faces[face] = colors[part];
                    break;
                }
            }
        }
    }

    private static final class CacheUnavailable extends IllegalStateException {
        private static final long serialVersionUID = 1L;

        CacheUnavailable(String message) {
            super(message);
        }
    }

    Definition readEquipment(int id) {
        byte[] data = client.getIndexConfig().loadData(10, id);
        return data == null ? null : decode(data, false);
    }

    int[] itemIds() {
        return client.getIndexConfig().getFileIds(10);
    }

    public void clear() {
        kits.clear();
        items.clear();
    }

    static final class Definition {
        int part = -1, slot = -1, wear2 = -1, wear3 = -1, offset, femaleOffset;
        boolean hidden, members, tradeable;
        int noteTemplate = -1, placeholderTemplate = -1;
        String name = "";
        String[] actions = new String[5];
        int[] models = new int[] {-1, -1, -1};
        int[] femaleModels = new int[] {-1, -1, -1};
        final List<short[]> recolors = new ArrayList<>(), retextures = new ArrayList<>();
    }

    static Definition decode(byte[] bytes, boolean kit) {
        try {
            ByteBuffer b = ByteBuffer.wrap(bytes);
            Definition d = new Definition();
            while (b.hasRemaining()) {
                int op = u8(b);
                if (op == 0) return d;
                if (kit) {
                    if (op == 1) d.part = u8(b);
                    else if (op == 2 || op == 5) {
                        d.models = new int[u8(b)];
                        for (int i = 0; i < d.models.length; i++)
                            d.models[i] = op == 2 ? u16(b) : b.getInt();
                    } else if (op == 3) d.hidden = true;
                    else if (op == 40 || op == 41) pairs(b, op == 40 ? d.recolors : d.retextures);
                    else if (op >= 60 && op < 70) u16(b);
                    else if (op >= 70 && op < 80) b.getInt();
                    else throw new IllegalArgumentException("Unknown kit opcode " + op);
                    continue;
                }
                if (op == 23 || op == 45) {
                    d.models[0] = op == 23 ? u16(b) : b.getInt();
                    d.offset = u8(b);
                } else if (op == 24 || op == 46) d.models[1] = op == 24 ? u16(b) : b.getInt();
                else if (op == 78 || op == 47) d.models[2] = op == 78 ? u16(b) : b.getInt();
                else if (op == 25 || op == 48) {
                    d.femaleModels[0] = op == 25 ? u16(b) : b.getInt();
                    d.femaleOffset = u8(b);
                } else if (op == 26 || op == 49) d.femaleModels[1] = op == 26 ? u16(b) : b.getInt();
                else if (op == 79 || op == 50) d.femaleModels[2] = op == 79 ? u16(b) : b.getInt();
                else if (op == 13) d.slot = u8(b);
                else if (op == 14) d.wear2 = u8(b);
                else if (op == 27) d.wear3 = u8(b);
                else if (op == 16) d.members = true;
                else if (op == 65) d.tradeable = true;
                else if (op == 98) d.noteTemplate = u16(b);
                else if (op == 149) d.placeholderTemplate = u16(b);
                else if (op == 2) d.name = string(b);
                else if (op >= 35 && op < 40) d.actions[op - 35] = string(b);
                else if (op == 40 || op == 41) pairs(b, op == 40 ? d.recolors : d.retextures);
                else if (op == 3 || op == 9 || (op >= 30 && op < 35)) string(b);
                else if (op == 43) {
                    u8(b);
                    while (u8(b) != 0) string(b);
                } else if (op == 12 || op == 44 || (op >= 51 && op <= 54)) b.getInt();
                else if (op == 1
                        || (op >= 4 && op <= 8)
                        || op == 75
                        || (op >= 90 && op <= 99)
                        || (op >= 110 && op <= 112)
                        || op == 139
                        || op == 140
                        || op == 148) u16(b);
                else if (op == 42 || op == 113 || op == 114 || op == 115) u8(b);
                else if (op >= 100 && op < 110) b.getInt();
                else if (op == 161) {
                    int count = u16(b);
                    for (int i = 0; i < count; i++) u16(b);
                } else if (op == 249) {
                    int count = u8(b);
                    for (int i = 0; i < count; i++) {
                        int type = u8(b);
                        u8(b);
                        u8(b);
                        u8(b);
                        if (type == 1) string(b);
                        else b.getInt();
                    }
                } else if (op != 11 && op != 15 && op != 160 && op != 251)
                    throw new IllegalArgumentException("Unknown item opcode " + op);
            }
            throw new IllegalArgumentException("Unterminated definition");
        } catch (java.nio.BufferUnderflowException ex) {
            throw new IllegalArgumentException("Truncated cache definition", ex);
        }
    }

    private static int u8(ByteBuffer b) {
        return b.get() & 255;
    }

    private static int u16(ByteBuffer b) {
        return b.getShort() & 65535;
    }

    private static String string(ByteBuffer b) {
        int start = b.position();
        while (b.get() != 0) {}
        return new String(
                b.array(),
                start,
                b.position() - start - 1,
                java.nio.charset.Charset.forName("windows-1252"));
    }

    private static void pairs(ByteBuffer b, List<short[]> pairs) {
        int count = u8(b);
        for (int i = 0; i < count; i++) pairs.add(new short[] {b.getShort(), b.getShort()});
    }
}
