package com.graduation.config;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Component
public class CacheHelper {

    private static final String STUDENT_DASHBOARD_CACHE = "studentDashboard";
    private static final String STUDENT_DASHBOARD_VERSION_PREFIX = "studentDashboard:version:";
    private static final long STUDENT_DASHBOARD_VERSION_TTL_DAYS = 365;

    private final CacheManager cacheManager;
    private final StringRedisTemplate redisTemplate;

    public CacheHelper(CacheManager cacheManager, StringRedisTemplate redisTemplate) {
        this.cacheManager = cacheManager;
        this.redisTemplate = redisTemplate;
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
     * 获取学生工作台缓存。缓存键包含学生、年级和全局时间节点的版本号，
     * 数据变更后只需递增对应版本，旧键即不会再被读取。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getStudentDashboard(Long studentId, String grade,
                                                     Supplier<Map<String, Object>> loader) {
        String cacheKey = buildStudentDashboardCacheKey(studentId, grade);
        Cache cache = cacheManager.getCache(STUDENT_DASHBOARD_CACHE);
        if (cache == null) {
            return loader.get();
        }
        Cache.ValueWrapper cached = cache.get(cacheKey);
        if (cached != null && cached.get() instanceof Map<?, ?>) {
            return (Map<String, Object>) cached.get();
        }
        Map<String, Object> dashboard = loader.get();
        Cache.ValueWrapper previous = cache.putIfAbsent(cacheKey, dashboard);
        if (previous != null && previous.get() instanceof Map<?, ?>) {
            return (Map<String, Object>) previous.get();
        }
        return dashboard;
    }

    /**
     * 仅使指定学生的工作台缓存失效；延迟到事务提交后，回滚时不会误删有效缓存。
     */
    public void bumpStudentDashboardVersionAfterCommit(Long studentId) {
        if (studentId != null) {
            afterCommit(() -> bumpStudentDashboardVersion("student:" + studentId));
        }
    }

    /**
     * 时间节点变更影响同一年级学生的工作台，不扫描或删除其他年级的缓存。
     * grade 为空时表示公共节点，使用全局版本使全部学生的时间安排缓存失效。
     */
    public void bumpStudentDashboardGradeVersionAfterCommit(String grade) {
        String scope = grade == null || grade.isBlank() ? "global" : "grade:" + grade;
        afterCommit(() -> bumpStudentDashboardVersion(scope));
    }

    private String buildStudentDashboardCacheKey(Long studentId, String grade) {
        String studentScope = "student:" + studentId;
        String gradeScope = grade == null || grade.isBlank() ? "grade:unknown" : "grade:" + grade;
        return studentScope + ":v:" + getStudentDashboardVersion(studentScope)
                + ":" + gradeScope + ":v:" + getStudentDashboardVersion(gradeScope)
                + ":global:v:" + getStudentDashboardVersion("global");
    }

    private long getStudentDashboardVersion(String scope) {
        String value = redisTemplate.opsForValue().get(STUDENT_DASHBOARD_VERSION_PREFIX + scope);
        if (value == null) return 0L;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private void bumpStudentDashboardVersion(String scope) {
        String key = STUDENT_DASHBOARD_VERSION_PREFIX + scope;
        redisTemplate.opsForValue().increment(key, 1L);
        redisTemplate.expire(key, STUDENT_DASHBOARD_VERSION_TTL_DAYS, TimeUnit.DAYS);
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
     * 清理一次志愿/录取操作涉及的所有缓存。
     * 该方法只在事务成功提交后执行，避免数据库回滚后缓存与数据库不一致。
     */
    public void evictStudentSelectionCachesAfterCommit(Long studentId,
                                                         Collection<Long> teacherIds,
                                                         boolean clearAssignmentStudentPage) {
        evictStudentSelectionCachesAfterCommit(
                studentId == null ? Collections.emptySet() : Collections.singleton(studentId),
                teacherIds, clearAssignmentStudentPage);
    }

    public void evictStudentSelectionCachesAfterCommit(Collection<Long> studentIds,
                                                         Collection<Long> teacherIds,
                                                         boolean clearAssignmentStudentPage) {
        Set<String> studentKeys = studentIds == null
                ? Collections.emptySet()
                : studentIds.stream()
                        .filter(Objects::nonNull)
                        .map(String::valueOf)
                        .collect(Collectors.toSet());
        Set<String> teacherKeys = teacherIds == null
                ? Collections.emptySet()
                : teacherIds.stream()
                        .filter(Objects::nonNull)
                        .map(String::valueOf)
                        .collect(Collectors.toSet());

        afterCommit(() -> {
            for (String studentKey : studentKeys) {
                evict("mySelections", studentKey);
                evict("myPhase", "current_" + studentKey);
                evict("myPhase", "can_" + studentKey);
                bumpStudentDashboardVersion("student:" + studentKey);
            }
            if (!teacherKeys.isEmpty()) {
                evict("candidates", teacherKeys);
            }
            clear("availableTopics");
            if (clearAssignmentStudentPage) {
                clear("assignmentStudentPage");
            }
        });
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
