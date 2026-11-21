package com.celebritymode.chat;

import com.celebritymode.generation.FanUtterance;
import net.runelite.api.Skill;
import java.util.Random;

/** One witnessed activity per visitor; no account history or offline assumptions. */
public final class FanVisitMemory {
    private String target = "", player = "";
    private Skill skill;
    private int observedTick, nextRecallTick, nextNoticeTick;

    void observe(FanChatContext context, int tick) {
        if (!player.equals(context.player)) clear();
        player = context.player;
        if (context.activity == FanChatContext.Activity.COMBAT && !context.target.isEmpty()) {
            target = context.target;
            skill = null;
            observedTick = tick;
        } else if (context.activity == FanChatContext.Activity.SKILLING && context.skill != null) {
            skill = context.skill;
            target = "";
            observedTick = tick;
        }
    }

    FanUtterance recall(FanChatContext context, int tick, Random random) {
        if (!player.equals(context.player) || context.activity != FanChatContext.Activity.IDLE
                || tick - observedTick < 20 || tick - observedTick > 500 || tick < nextRecallTick
                || target.isEmpty() && skill == null) return null;
        FanChatContext remembered = new FanChatContext(context.player, context.gear, target,
                context.activity, skill, 0, 0, false, false);
        return FanDialogueGenerator.observation(skill == null ? "recall_combat" : "recall_skill",
                remembered, random);
    }

    boolean canNotice(int tick) { return tick >= nextNoticeTick; }

    void noticed(int tick) { nextNoticeTick = tick + 80; }

    // Only an actually displayed callback consumes the cooldown, never candidate generation.
    void spoke(int tick) { nextRecallTick = tick + 150; }

    public void clear() {
        target = player = "";
        skill = null;
        observedTick = nextRecallTick = nextNoticeTick = 0;
    }
}
