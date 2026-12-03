package com.kami.exam.common;

/** 每个请求执行的 SQL 条数，用于“关键查询 SQL 条数”这类指标的可复现测量。 */
public final class SqlCounter {

    private static final ThreadLocal<Integer> COUNT = ThreadLocal.withInitial(() -> 0);

    private SqlCounter() {
    }

    public static void increment() {
        COUNT.set(COUNT.get() + 1);
    }

    public static void reset() {
        COUNT.set(0);
    }

    public static int get() {
        return COUNT.get();
    }
}
