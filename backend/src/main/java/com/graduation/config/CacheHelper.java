package com.graduation.config;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;

@Component
public class CacheHelper {

    private final CacheManager cacheManager;

    public CacheHelper(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public void evict(String cacheName, String key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    public void evict(String cacheName, Collection<String> keys) {
        for (String key : keys) {
            evict(cacheName, key);
        }
    }

    public void clear(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    public void clearAll(Collection<String> cacheNames) {
        for (String name : cacheNames) {
            clear(name);
        }
    }

    public void clearAllKeys(String cacheName) {
        clear(cacheName);
    }

    /**
     * 在事务提交后清除指定缓存名的单个key
     * 避免事务内清除缓存后，其他线程在事务提交前读到旧数据并写入缓存
     */
    public void evictAfterCommit(String cacheName, String key) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict(cacheName, key);
                }
            });
        } else {
            evict(cacheName, key);
        }
    }

    /**
     * 在事务提交后清除指定缓存名的所有数据
     */
    public void clearAfterCommit(String cacheName) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    clear(cacheName);
                }
            });
        } else {
            clear(cacheName);
        }
    }

    /**
     * 在事务提交后清除多个缓存名
     */
    public void clearAllAfterCommit(Collection<String> cacheNames) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    clearAll(cacheNames);
                }
            });
        } else {
            clearAll(cacheNames);
        }
    }

    /**
     * 在事务提交后清除多个key
     */
    public void evictAllAfterCommit(String cacheName, Collection<String> keys) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict(cacheName, keys);
                }
            });
        } else {
            evict(cacheName, keys);
        }
    }

    /**
     * 在事务提交后执行非 Spring Cache 的缓存操作，例如直接操作 RedisTemplate。
     */
    public void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
