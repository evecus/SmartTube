package com.eclipsesource.v8;

import java.util.concurrent.locks.ReentrantLock;

/**
 * J2V8 兼容层：V8.getLocker() 返回的锁。
 * 业务代码用 acquire()/release() 保证脚本执行串行化。
 */
public class Locker {
    private final ReentrantLock lock = new ReentrantLock();

    public void acquire() {
        lock.lock();
    }

    public void release() {
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    public boolean hasLock() {
        return lock.isHeldByCurrentThread();
    }
}
