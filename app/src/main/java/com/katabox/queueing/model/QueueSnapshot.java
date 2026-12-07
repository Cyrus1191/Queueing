package com.katabox.queueing.model;

import java.util.Collections;
import java.util.List;

/**
 * Immutable UI snapshot so screens refresh without holding live lists.
 */
public final class QueueSnapshot {

    private final String nowServing;
    private final int servingCounter;
    private final List<String> waitingNumbers;
    private final List<String> recentCalled;
    private final int waitingCount;

    public QueueSnapshot(
            String nowServing,
            int servingCounter,
            List<String> waitingNumbers,
            List<String> recentCalled,
            int waitingCount
    ) {
        this.nowServing = nowServing;
        this.servingCounter = servingCounter;
        this.waitingNumbers = waitingNumbers;
        this.recentCalled = recentCalled;
        this.waitingCount = waitingCount;
    }

    public String getNowServing() {
        return nowServing;
    }

    public int getServingCounter() {
        return servingCounter;
    }

    public List<String> getWaitingNumbers() {
        return waitingNumbers;
    }

    public List<String> getRecentCalled() {
        return recentCalled;
    }

    public int getWaitingCount() {
        return waitingCount;
    }

    public static QueueSnapshot empty() {
        return new QueueSnapshot(
                "--",
                0,
                Collections.emptyList(),
                Collections.emptyList(),
                0
        );
    }
}
