package com.dwurdy.dungeonworld;

import java.util.List;
import java.util.function.Supplier;

/** The ways an expedition can end, with the share of the cooldown and the commands the config has for each. */
public enum Ending {
    EXTRACTED(DungeonSettings.EXTRACTION_COOLDOWN_PERCENT, DungeonSettings.ON_EXTRACT),
    DIED(DungeonSettings.DEATH_COOLDOWN_PERCENT, DungeonSettings.ON_DEATH),
    TIMED_OUT(DungeonSettings.TIMEOUT_COOLDOWN_PERCENT, DungeonSettings.ON_TIMEOUT),
    LEFT(DungeonSettings.LEAVE_COOLDOWN_PERCENT, DungeonSettings.ON_LEAVE),
    ENDED_BY_OPERATOR(() -> 100, List::of),
    DUNGEON_RESET(() -> 0, List::of);

    private final Supplier<Integer> cooldownPercent;
    private final Supplier<? extends List<? extends String>> commands;

    Ending(Supplier<Integer> cooldownPercent, Supplier<? extends List<? extends String>> commands) {
        this.cooldownPercent = cooldownPercent;
        this.commands = commands;
    }

    int cooldownPercent() {
        return cooldownPercent.get();
    }

    List<? extends String> commands() {
        return commands.get();
    }
}
