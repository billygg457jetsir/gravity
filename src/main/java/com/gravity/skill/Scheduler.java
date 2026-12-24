package com.gravity.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** Tác vụ theo tick trên server. Tác vụ trả về false thì bị xóa. */
public final class Scheduler {
    private static final class Task {
        final IntPredicate body;
        int age;
        Task(IntPredicate body) { this.body = body; }
    }

    private static final List<Task> tasks = new ArrayList<>();
    private static final List<Task> pending = new ArrayList<>();

    public static void add(IntPredicate body) {
        pending.add(new Task(body));
    }

    public static void tick() {
        tasks.addAll(pending);
        pending.clear();
        tasks.removeIf(t -> !t.body.test(t.age++));
    }

    public static void clear() {
        tasks.clear();
        pending.clear();
    }
}
