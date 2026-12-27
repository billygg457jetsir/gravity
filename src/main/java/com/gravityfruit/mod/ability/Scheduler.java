package com.gravityfruit.mod.ability;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny server-thread task queue for delayed and lingering effects. */
public final class Scheduler {
    private record Task(int runAt, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static int now;

    public static void later(int delay, Runnable action) {
        TASKS.add(new Task(now + Math.max(1, delay), action));
    }

    public static void tick() {
        now++;
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task task = it.next();
            if (task.runAt() <= now) {
                due.add(task.action());
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    public static void clear() {
        TASKS.clear();
    }

    private Scheduler() {}
}
