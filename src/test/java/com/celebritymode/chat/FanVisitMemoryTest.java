package com.celebritymode.chat;

import com.celebritymode.fan.*;
import com.celebritymode.TestScene;
import com.celebritymode.generation.FanUtterance;
import net.runelite.api.Skill;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class FanVisitMemoryTest {
    private FanChatContext skill() {
        return new FanChatContext("Hero", "", "", FanChatContext.Activity.SKILLING,
                Skill.MINING, 70, 30, false, false);
    }

    @Test
    public void callbacksRequireAWitnessExpireAndRespectDisplayedCooldowns() {
        FanVisitMemory witness = new FanVisitMemory(), newcomer = new FanVisitMemory();
        FanChatContext idle = FanChatContext.idle("Hero", "");
        Random random = new Random(5);
        witness.observe(skill(), 10);
        newcomer.observe(idle, 30);
        assertNull(newcomer.recall(idle, 40, random));
        assertNull(witness.recall(idle, 29, random));
        FanUtterance callback = witness.recall(idle, 30, random);
        assertNotNull(callback);
        assertTrue(callback.text, callback.text.contains("mining"));
        // Candidate generation does not spend a callback until someone actually speaks it.
        assertNotNull(witness.recall(idle, 31, random));
        witness.spoke(31);
        assertNull(witness.recall(idle, 180, random));
        assertNotNull(witness.recall(idle, 181, random));
        assertNull(witness.recall(skill(), 200, random));
        assertNull(witness.recall(idle, 511, random));
        assertNull(witness.recall(FanChatContext.idle("OtherAccount", ""), 200, random));
        witness.clear();
        assertNull(witness.recall(idle, 200, random));
    }

    @Test
    public void combatCallbacksDoNotClaimKillsOrDropsAndNewActivitiesReplaceOldOnes() {
        FanVisitMemory memory = new FanVisitMemory();
        memory.observe(new FanChatContext("Hero", "", "Goblin", FanChatContext.Activity.COMBAT,
                null, 0, 0, false, false), 10);
        FanChatContext idle = FanChatContext.idle("Hero", "");
        Random random = new Random(2);
        for (int i = 0; i < 100; i++) {
            String text = memory.recall(idle, 35, random).text;
            assertTrue(text, text.contains("Goblin"));
            assertFalse(text, text.contains("killed") || text.contains("drop") || text.contains("defeated"));
        }
        memory.observe(skill(), 40);
        assertTrue(memory.recall(idle, 60, random).text.contains("mining"));
        memory.observe(FanChatContext.idle("OtherAccount", ""), 61);
        assertNull(memory.recall(idle, 62, random));
    }

    @Test
    public void scheduledObservationsRespectTheExtraCooldownAndOffStaysSilent() {
        TestScene scene = new TestScene();
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        FanEntity fan = scene.manager.getFans().get(0);
        List<FanEntity> fans = Collections.singletonList(fan);
        FanChatManager chat = new FanChatManager(new Random(803));
        chat.configure(ChatFrequency.SPAM, CustomQuoteMode.BUILT_IN_ONLY, "", 0);
        chat.setContext(new FanChatContext("Hero", "", "", FanChatContext.Activity.IDLE,
                null, 0, 0, false, false, "Lumbridge", "Oak", 120));
        int lastNotice = -1000, notices = 0;
        for (int tick = 1; tick < 1200; tick++) {
            int expiry = fan.overheadExpiryTick;
            chat.tick(fans, tick);
            String structure = chat.visibleStructure(fan);
            if (fan.overheadExpiryTick != expiry && structure != null
                    && (structure.startsWith("examine:") || structure.startsWith("place_")
                        || structure.startsWith("observation:"))) {
                assertTrue("Observations do not dominate Spam mode", tick - lastNotice >= 80);
                lastNotice = tick;
                notices++;
            }
        }
        assertTrue("New observation lines actually reach overheads", notices >= 5);
        chat.clear(fans);
        chat.configure(ChatFrequency.OFF, CustomQuoteMode.BUILT_IN_ONLY, "", 1200);
        for (int tick = 1200; tick < 1300; tick++) {
            chat.tick(fans, tick);
            assertNull(fan.overheadText);
        }
        scene.manager.cleanup();
    }

    @Test
    public void witnessedCallbacksActuallyReachOverheadsAndConfigurationKeepsMemory() {
        TestScene scene = new TestScene();
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        FanEntity fan = scene.manager.getFans().get(0);
        List<FanEntity> fans = Collections.singletonList(fan);
        FanChatManager chat = new FanChatManager(new Random(78));
        chat.configure(ChatFrequency.SPAM, CustomQuoteMode.BUILT_IN_ONLY, "", 0);
        chat.setContext(skill());
        chat.tick(fans, 1);
        chat.configure(ChatFrequency.SPAM, CustomQuoteMode.BUILT_IN_ONLY, "", 2);
        chat.setContext(FanChatContext.idle("Hero", ""));
        boolean recalled = false;
        int lastRecall = -1000;
        for (int tick = 2; tick <= 510; tick++) {
            int expiry = fan.overheadExpiryTick;
            chat.tick(fans, tick);
            String structure = chat.visibleStructure(fan);
            if (fan.overheadExpiryTick != expiry && structure != null && structure.startsWith("recall_")) {
                assertTrue(fan.overheadText.contains("mining"));
                assertTrue(tick - lastRecall >= 150);
                lastRecall = tick;
                recalled = true;
            }
        }
        assertTrue("The memory branch is used by the real chatter scheduler", recalled);
        chat.configure(ChatFrequency.SPAM, CustomQuoteMode.CUSTOM_ONLY, "my own line", 511);
        for (int tick = 511; tick < 750; tick++) {
            chat.tick(fans, tick);
            if (fan.overheadText != null) assertEquals("my own line", fan.overheadText);
        }
        scene.manager.resetScene();
        assertNull(fan.memories.recall(FanChatContext.idle("Hero", ""), 200, new Random(1)));
        scene.manager.cleanup();
    }
}
