package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Small delayed-task list run on the server thread. */
public final class Scheduler {

    private record Task(long due, Runnable runnable) {
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    private Scheduler() {
    }

    public static void later(int ticks, Runnable runnable) {
        TASKS.add(new Task(now + Math.max(1, ticks), runnable));
    }

    static void tick() {
        now++;
        if (TASKS.isEmpty()) {
            return;
        }
        List<Task> due = new ArrayList<>();
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            if (task.due() <= now) {
                due.add(task);
                it.remove();
            }
        }
        for (Task task : due) {
            try {
                task.runnable().run();
            } catch (Throwable t) {
                Paliers.LOGGER.error("[Paliers] Delayed task failed", t);
            }
        }
    }

    static void clear() {
        TASKS.clear();
        now = 0;
    }
}
