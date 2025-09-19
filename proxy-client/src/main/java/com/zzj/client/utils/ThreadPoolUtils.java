package com.zzj.client.utils;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolUtils {

    private static ThreadPoolExecutor threadPoolExecutor =
            new ThreadPoolExecutor(1, 2, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(10));

    public static void executeWork(Runnable work) {
        threadPoolExecutor.execute(work);
    }

    public static boolean executorRunning() {
        return threadPoolExecutor.getActiveCount() > 0;
    }

    public static void terminateExecutor() {
        if (!threadPoolExecutor.isTerminated()) {
            threadPoolExecutor.shutdownNow();
        }
    }
}
