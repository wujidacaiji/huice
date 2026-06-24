package com.huice.study.infrastructure.redis;

import com.huice.study.support.core.tenant.TenantContextHolder;
import org.redisson.Redisson;
import org.redisson.RedissonBatch;
import org.redisson.api.BatchOptions;
import org.redisson.api.BatchResult;
import org.redisson.api.ClusterNodesGroup;
import org.redisson.api.ExecutorOptions;
import org.redisson.api.LocalCachedMapOptions;
import org.redisson.api.LockOptions;
import org.redisson.api.MapOptions;
import org.redisson.api.Node;
import org.redisson.api.NodesGroup;
import org.redisson.api.RAtomicDouble;

/**
 * Redisson 客户端代理，实现多租户 Redis Key 隔离。（代理模式）
 */
import org.redisson.api.RAtomicDoubleAsync;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RAtomicLongAsync;
import org.redisson.api.RBatch;
import org.redisson.api.RBinaryStream;
import org.redisson.api.RBitSet;
import org.redisson.api.RBitSetAsync;
import org.redisson.api.RBlockingDeque;
import org.redisson.api.RBlockingDequeAsync;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RBlockingQueueAsync;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RBoundedBlockingQueue;
import org.redisson.api.RBucket;
import org.redisson.api.RBucketAsync;
import org.redisson.api.RBuckets;
import org.redisson.api.RCountDownLatch;
import org.redisson.api.RDelayedQueue;
import org.redisson.api.RDeque;
import org.redisson.api.RDequeAsync;
import org.redisson.api.RDoubleAdder;
import org.redisson.api.RFuture;
import org.redisson.api.RGeo;
import org.redisson.api.RGeoAsync;
import org.redisson.api.RHyperLogLog;
import org.redisson.api.RHyperLogLogAsync;
import org.redisson.api.RIdGenerator;
import org.redisson.api.RKeys;
import org.redisson.api.RKeysAsync;
import org.redisson.api.RLexSortedSet;
import org.redisson.api.RLexSortedSetAsync;
import org.redisson.api.RList;
import org.redisson.api.RListAsync;
import org.redisson.api.RListMultimap;
import org.redisson.api.RListMultimapCache;
import org.redisson.api.RLiveObjectService;
import org.redisson.api.RLocalCachedMap;
import org.redisson.api.RLock;
import org.redisson.api.RLongAdder;
import org.redisson.api.RMap;
import org.redisson.api.RMapAsync;
import org.redisson.api.RMapCache;
import org.redisson.api.RMapCacheAsync;
import org.redisson.api.RMultimapAsync;
import org.redisson.api.RMultimapCacheAsync;
import org.redisson.api.RPatternTopic;
import org.redisson.api.RPermitExpirableSemaphore;
import org.redisson.api.RPriorityBlockingDeque;
import org.redisson.api.RPriorityBlockingQueue;
import org.redisson.api.RPriorityDeque;
import org.redisson.api.RPriorityQueue;
import org.redisson.api.RQueue;
import org.redisson.api.RQueueAsync;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RReadWriteLock;
import org.redisson.api.RReliableTopic;
import org.redisson.api.RRemoteService;
import org.redisson.api.RRingBuffer;
import org.redisson.api.RScheduledExecutorService;
import org.redisson.api.RScoredSortedSet;
import org.redisson.api.RScoredSortedSetAsync;
import org.redisson.api.RScript;
import org.redisson.api.RScriptAsync;
import org.redisson.api.RSemaphore;
import org.redisson.api.RSet;
import org.redisson.api.RSetAsync;
import org.redisson.api.RSetCache;
import org.redisson.api.RSetCacheAsync;
import org.redisson.api.RSetMultimap;
import org.redisson.api.RSetMultimapCache;
import org.redisson.api.RSortedSet;
import org.redisson.api.RStream;
import org.redisson.api.RStreamAsync;
import org.redisson.api.RTimeSeries;
import org.redisson.api.RTopic;
import org.redisson.api.RTopicAsync;
import org.redisson.api.RTransaction;
import org.redisson.api.RTransferQueue;
import org.redisson.api.RedissonClient;
import org.redisson.api.RedissonReactiveClient;
import org.redisson.api.RedissonRxClient;
import org.redisson.api.TransactionOptions;
import org.redisson.api.redisnode.BaseRedisNodes;
import org.redisson.api.redisnode.RedisNodes;
import org.redisson.client.RedisException;
import org.redisson.client.codec.Codec;
import org.redisson.config.Config;

import java.util.concurrent.TimeUnit;

public class TenantRedissonClientProxy implements RedissonClient {
    private final RedissonClient client;
    private final boolean tenant;

    public TenantRedissonClientProxy(RedissonClient client, boolean tenant) {
        this.client = client;
        this.tenant = tenant;
    }

    // tenantKey 是"代理模式"的核心 —— 在原始 key 之前加上租户前缀。
    // 原理：用户调用 getLock("warehouse") 时，实际在 Redis 中操作的 key 是 "tenantA:warehouse"。
    //
    // 逻辑分支：
    //   - this.tenant == false（全局模式）：返回 "@g:warehouse"，
    //     用于全局配置、系统级的 Redis 操作，不区分租户。
    //   - this.tenant == true（多租户模式）：从 TenantContextHolder 获取当前租户 ID，
    //     如 "tenantA"，组合成 "tenantA:warehouse"。
    //
    // TenantContextHolder 是一个 ThreadLocal 容器，在当前线程中存储了"当前请求属于哪个租户"。
    // 参考 ThreadLocal：https://docs.oracle.com/javase/8/docs/api/java/lang/ThreadLocal.html
    private String tenantKey(String name) {
        if (!this.tenant) {
            return "@g:" + name;
        }
        String tenantId = TenantContextHolder.ensure();
        return tenantId + ":" + name;
    }

    @Override
    public <V> RTimeSeries<V> getTimeSeries(String name) {
        return client.getTimeSeries(tenantKey(name));
    }

    @Override
    public <V> RTimeSeries<V> getTimeSeries(String name, Codec codec) {
        return client.getTimeSeries(tenantKey(name), codec);
    }

    @Override
    public <K, V> RStream<K, V> getStream(String name) {
        return client.getStream(tenantKey(name));
    }

    @Override
    public <K, V> RStream<K, V> getStream(String name, Codec codec) {
        return client.getStream(tenantKey(name), codec);
    }

    @Override
    public RRateLimiter getRateLimiter(String name) {
        return client.getRateLimiter(tenantKey(name));
    }

    @Override
    public RBinaryStream getBinaryStream(String name) {
        return client.getBinaryStream(tenantKey(name));
    }

    @Override
    public <V> RGeo<V> getGeo(String name) {
        return client.getGeo(tenantKey(name));
    }

    @Override
    public <V> RGeo<V> getGeo(String name, Codec codec) {
        return client.getGeo(tenantKey(name), codec);
    }

    @Override
    public <V> RSetCache<V> getSetCache(String name) {
        return client.getSetCache(tenantKey(name));
    }

    @Override
    public <V> RSetCache<V> getSetCache(String name, Codec codec) {
        return client.getSetCache(tenantKey(name), codec);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String name, Codec codec) {
        return client.getMapCache(tenantKey(name), codec);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String name, Codec codec, MapOptions<K, V> mapOptions) {
        return client.getMapCache(tenantKey(name), codec, mapOptions);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String name) {
        return client.getMapCache(tenantKey(name));
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String name, MapOptions<K, V> mapOptions) {
        return client.getMapCache(tenantKey(name), mapOptions);
    }

    @Override
    public <V> RBucket<V> getBucket(String name) {
        return client.getBucket(tenantKey(name));
    }

    @Override
    public <V> RBucket<V> getBucket(String name, Codec codec) {
        return client.getBucket(tenantKey(name), codec);
    }

    @Override
    public RBuckets getBuckets() {
        throw new UnsupportedOperationException();
    }

    @Override
    public RBuckets getBuckets(Codec codec) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <V> RHyperLogLog<V> getHyperLogLog(String name) {
        return client.getHyperLogLog(tenantKey(name));
    }

    @Override
    public <V> RHyperLogLog<V> getHyperLogLog(String name, Codec codec) {
        return client.getHyperLogLog(tenantKey(name), codec);
    }

    @Override
    public <V> RList<V> getList(String name) {
        return client.getList(tenantKey(name));
    }

    @Override
    public <V> RList<V> getList(String name, Codec codec) {
        return client.getList(tenantKey(name), codec);
    }

    @Override
    public <K, V> RListMultimap<K, V> getListMultimap(String name) {
        return client.getListMultimap(tenantKey(name));
    }

    @Override
    public <K, V> RListMultimap<K, V> getListMultimap(String name, Codec codec) {
        return client.getListMultimap(tenantKey(name), codec);
    }

    @Override
    public <K, V> RListMultimapCache<K, V> getListMultimapCache(String name) {
        return client.getListMultimapCache(tenantKey(name));
    }

    @Override
    public <K, V> RListMultimapCache<K, V> getListMultimapCache(String name, Codec codec) {
        return client.getListMultimapCache(tenantKey(name), codec);
    }

    @Override
    @Deprecated
    public <K, V> RLocalCachedMap<K, V> getLocalCachedMap(String name, LocalCachedMapOptions<K, V> options) {
        return client.getLocalCachedMap(tenantKey(name), options);
    }

    @Override
    @Deprecated
    public <K, V> RLocalCachedMap<K, V> getLocalCachedMap(String name, Codec codec, LocalCachedMapOptions<K, V> options) {
        return client.getLocalCachedMap(tenantKey(name), codec, options);
    }

    @Override
    public <K, V> RMap<K, V> getMap(String name) {
        return client.getMap(tenantKey(name));
    }

    @Override
    @Deprecated
    public <K, V> RMap<K, V> getMap(String name, MapOptions<K, V> options) {
        return client.getMap(tenantKey(name), options);
    }

    @Override
    public <K, V> RMap<K, V> getMap(String name, Codec codec) {
        return client.getMap(tenantKey(name), codec);
    }

    @Override
    @Deprecated
    public <K, V> RMap<K, V> getMap(String name, Codec codec, MapOptions<K, V> options) {
        return client.getMap(tenantKey(name), codec, options);
    }

    @Override
    public <K, V> RSetMultimap<K, V> getSetMultimap(String name) {
        return client.getSetMultimap(tenantKey(name));
    }

    @Override
    public <K, V> RSetMultimap<K, V> getSetMultimap(String name, Codec codec) {
        return client.getSetMultimap(tenantKey(name), codec);
    }

    @Override
    public <K, V> RSetMultimapCache<K, V> getSetMultimapCache(String name) {
        return client.getSetMultimapCache(tenantKey(name));
    }

    @Override
    public <K, V> RSetMultimapCache<K, V> getSetMultimapCache(String name, Codec codec) {
        return client.getSetMultimapCache(tenantKey(name), codec);
    }

    @Override
    public RSemaphore getSemaphore(String name) {
        return client.getSemaphore(tenantKey(name));
    }

    @Override
    public RPermitExpirableSemaphore getPermitExpirableSemaphore(String name) {
        return client.getPermitExpirableSemaphore(tenantKey(name));
    }

    // getLock / getFairLock / getReadWriteLock：Redisson 的分布式锁 API。
    // 每个锁的操作（lock/unlock）都会以 key 的形式发送到 Redis，
    // 所以 key 必须是"租户隔离"的，否则不同租户的锁会冲突。
    //
    // RLock 是 Redisson 的可重入分布式锁，类似 Java 的 ReentrantLock 但跨进程。
    // 常见用法：lock.lock(10, TimeUnit.SECONDS) —— 10秒后自动解锁（防死锁）。
    // 参考：https://redisson.org/docs/data-and-services/locks-and-synchronizers/
    @Override
    public RLock getLock(String name) {
        return client.getLock(tenantKey(name));
    }

    // getMultiLock：同时锁定多个 RLock，用于跨 Redis 实例的分布式事务。
    // 传入的 RLock 已经是被代理过的，所以不需要再次加前缀。
    @Override
    public RLock getMultiLock(RLock... locks) {
        return client.getMultiLock(locks);
    }

    // getRedLock：RedLock 算法，用于跨多个 Redis 主节点的强一致性锁。
    // 已经被官方标记为 @Deprecated，不再推荐使用。
    // 参考 RedLock 争议：https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html
    @Override
    @SuppressWarnings("deprecation")
    public RLock getRedLock(RLock... locks) {
        return client.getRedLock(locks);
    }

    @Override
    public RLock getFairLock(String name) {
        return client.getFairLock(tenantKey(name));
    }

    // RReadWriteLock：读写锁，允许"多个读"并发，但"写"是互斥的。
    // 适合读多写少的场景，比如缓存刷新。
    @Override
    public RReadWriteLock getReadWriteLock(String name) {
        return client.getReadWriteLock(tenantKey(name));
    }

    @Override
    public <V> RSet<V> getSet(String name) {
        return client.getSet(tenantKey(name));
    }

    @Override
    public <V> RSet<V> getSet(String name, Codec codec) {
        return client.getSet(tenantKey(name), codec);
    }

    @Override
    public <V> RSortedSet<V> getSortedSet(String name) {
        return client.getSortedSet(tenantKey(name));
    }

    @Override
    public <V> RSortedSet<V> getSortedSet(String name, Codec codec) {
        return client.getSortedSet(tenantKey(name), codec);
    }

    @Override
    public <V> RScoredSortedSet<V> getScoredSortedSet(String name) {
        return client.getScoredSortedSet(tenantKey(name));
    }

    @Override
    public <V> RScoredSortedSet<V> getScoredSortedSet(String name, Codec codec) {
        return client.getScoredSortedSet(tenantKey(name), codec);
    }

    @Override
    public RLexSortedSet getLexSortedSet(String name) {
        return client.getLexSortedSet(tenantKey(name));
    }

    @Override
    public RTopic getTopic(String name) {
        return client.getTopic(tenantKey(name));
    }

    @Override
    public RTopic getTopic(String name, Codec codec) {
        return client.getTopic(tenantKey(name), codec);
    }

    @Override
    public RPatternTopic getPatternTopic(String pattern) {
        throw new UnsupportedOperationException();
    }

    @Override
    public RPatternTopic getPatternTopic(String pattern, Codec codec) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <V> RQueue<V> getQueue(String name) {
        return client.getQueue(tenantKey(name));
    }

    @Override
    public <V> RTransferQueue<V> getTransferQueue(String name) {
        return client.getTransferQueue(tenantKey(name));
    }

    @Override
    public <V> RTransferQueue<V> getTransferQueue(String name, Codec codec) {
        return client.getTransferQueue(tenantKey(name), codec);
    }

    @Override
    @Deprecated
    public <V> RDelayedQueue<V> getDelayedQueue(RQueue<V> destinationQueue) {
        return client.getDelayedQueue(destinationQueue);
    }

    @Override
    public <V> RQueue<V> getQueue(String name, Codec codec) {
        return client.getQueue(tenantKey(name), codec);
    }

    @Override
    public <V> RRingBuffer<V> getRingBuffer(String name) {
        return client.getRingBuffer(tenantKey(name));
    }

    @Override
    public <V> RRingBuffer<V> getRingBuffer(String name, Codec codec) {
        return client.getRingBuffer(tenantKey(name), codec);
    }

    @Override
    public <V> RPriorityQueue<V> getPriorityQueue(String name) {
        return client.getPriorityQueue(tenantKey(name));
    }

    @Override
    public <V> RPriorityQueue<V> getPriorityQueue(String name, Codec codec) {
        return client.getPriorityQueue(tenantKey(name), codec);
    }

    @Override
    public <V> RPriorityBlockingQueue<V> getPriorityBlockingQueue(String name) {
        return client.getPriorityBlockingQueue(tenantKey(name));
    }

    @Override
    public <V> RPriorityBlockingQueue<V> getPriorityBlockingQueue(String name, Codec codec) {
        return client.getPriorityBlockingQueue(tenantKey(name), codec);
    }

    @Override
    public <V> RPriorityBlockingDeque<V> getPriorityBlockingDeque(String name) {
        return client.getPriorityBlockingDeque(tenantKey(name));
    }

    @Override
    public <V> RPriorityBlockingDeque<V> getPriorityBlockingDeque(String name, Codec codec) {
        return client.getPriorityBlockingDeque(tenantKey(name), codec);
    }

    @Override
    public <V> RPriorityDeque<V> getPriorityDeque(String name) {
        return client.getPriorityDeque(tenantKey(name));
    }

    @Override
    public <V> RPriorityDeque<V> getPriorityDeque(String name, Codec codec) {
        return client.getPriorityDeque(tenantKey(name), codec);
    }

    @Override
    public <V> RBlockingQueue<V> getBlockingQueue(String name) {
        return client.getBlockingQueue(tenantKey(name));
    }

    @Override
    public <V> RBlockingQueue<V> getBlockingQueue(String name, Codec codec) {
        return client.getBlockingQueue(tenantKey(name), codec);
    }

    @Override
    @Deprecated
    public <V> RBoundedBlockingQueue<V> getBoundedBlockingQueue(String name) {
        return client.getBoundedBlockingQueue(tenantKey(name));
    }

    @Override
    @Deprecated
    public <V> RBoundedBlockingQueue<V> getBoundedBlockingQueue(String name, Codec codec) {
        return client.getBoundedBlockingQueue(tenantKey(name), codec);
    }

    @Override
    public <V> RDeque<V> getDeque(String name) {
        return client.getDeque(tenantKey(name));
    }

    @Override
    public <V> RDeque<V> getDeque(String name, Codec codec) {
        return client.getDeque(tenantKey(name), codec);
    }

    @Override
    public <V> RBlockingDeque<V> getBlockingDeque(String name) {
        return client.getBlockingDeque(tenantKey(name));
    }

    @Override
    public <V> RBlockingDeque<V> getBlockingDeque(String name, Codec codec) {
        return client.getBlockingDeque(tenantKey(name), codec);
    }

    @Override
    public RAtomicLong getAtomicLong(String name) {
        return client.getAtomicLong(tenantKey(name));
    }

    @Override
    public RAtomicDouble getAtomicDouble(String name) {
        return client.getAtomicDouble(tenantKey(name));
    }

    @Override
    public RLongAdder getLongAdder(String name) {
        return client.getLongAdder(tenantKey(name));
    }

    @Override
    public RDoubleAdder getDoubleAdder(String name) {
        return client.getDoubleAdder(tenantKey(name));
    }

    @Override
    public RCountDownLatch getCountDownLatch(String name) {
        return client.getCountDownLatch(tenantKey(name));
    }

    @Override
    public RBitSet getBitSet(String name) {
        return client.getBitSet(tenantKey(name));
    }

    @Override
    public <V> RBloomFilter<V> getBloomFilter(String name) {
        return client.getBloomFilter(tenantKey(name));
    }

    @Override
    public <V> RBloomFilter<V> getBloomFilter(String name, Codec codec) {
        return client.getBloomFilter(tenantKey(name), codec);
    }

    @Override
    public RScript getScript() {
        throw new UnsupportedOperationException();
    }

    @Override
    public RScript getScript(Codec codec) {
        throw new UnsupportedOperationException();
    }

    @Override
    public RScheduledExecutorService getExecutorService(String name) {
        return client.getExecutorService(name);
    }

    @Override
    @Deprecated
    public RScheduledExecutorService getExecutorService(String name, ExecutorOptions options) {
        return client.getExecutorService(name, options);
    }

    @Override
    public RScheduledExecutorService getExecutorService(String name, Codec codec) {
        return client.getExecutorService(name, codec);
    }

    @Override
    @Deprecated
    public RScheduledExecutorService getExecutorService(String name, Codec codec, ExecutorOptions options) {
        return client.getExecutorService(name, codec, options);
    }

    @Override
    @Deprecated
    public RRemoteService getRemoteService() {
        return client.getRemoteService();
    }

    @Override
    @Deprecated
    public RRemoteService getRemoteService(Codec codec) {
        return client.getRemoteService(codec);
    }

    @Override
    public RRemoteService getRemoteService(String name) {
        return client.getRemoteService(name);
    }

    @Override
    public RRemoteService getRemoteService(String name, Codec codec) {
        return client.getRemoteService(name, codec);
    }

    @Override
    public RTransaction createTransaction(TransactionOptions options) {
        return client.createTransaction(options);
    }

    @Override
    public RBatch createBatch(BatchOptions options) {
        return new RedissonBatchProxy(new RedissonBatch(((Redisson) client).getEvictionScheduler(), ((Redisson) client).getCommandExecutor(), options));
    }

    @Override
    public RBatch createBatch() {
        return new RedissonBatchProxy(new RedissonBatch(((Redisson) client).getEvictionScheduler(), ((Redisson) client).getCommandExecutor(), BatchOptions.defaults()));
    }

    @Override
    public RKeys getKeys() {
        throw new UnsupportedOperationException();
    }

    @Override
    public RLiveObjectService getLiveObjectService() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void shutdown() {
    }

    @Override
    public void shutdown(long quietPeriod, long timeout, TimeUnit unit) {
    }

    @Override
    public Config getConfig() {
        throw new UnsupportedOperationException();
    }

    @Override
    public <T extends BaseRedisNodes> T getRedisNodes(RedisNodes<T> nodes) {
        return client.getRedisNodes(nodes);
    }

    @SuppressWarnings("deprecation")
    @Override
    public NodesGroup<Node> getNodesGroup() {
        return client.getNodesGroup();
    }

    @SuppressWarnings("deprecation")
    @Override
    public ClusterNodesGroup getClusterNodesGroup() {
        return client.getClusterNodesGroup();
    }

    @Override
    public boolean isShutdown() {
        return client.isShutdown();
    }

    @Override
    public boolean isShuttingDown() {
        return client.isShuttingDown();
    }

    @Override
    public String getId() {
        return client.getId();
    }

    @Override
    public RLock getSpinLock(String name) {
        return client.getSpinLock(tenantKey(name));
    }

    @Override
    public RLock getSpinLock(String name, LockOptions.BackOff backOff) {
        return client.getSpinLock(tenantKey(name), backOff);
    }

    @Override
    public RReliableTopic getReliableTopic(String name) {
        return client.getReliableTopic(tenantKey(name));
    }

    @Override
    public RReliableTopic getReliableTopic(String name, Codec codec) {
        return client.getReliableTopic(tenantKey(name), codec);
    }

    @Override
    public RIdGenerator getIdGenerator(String name) {
        return client.getIdGenerator(tenantKey(name));
    }

    @Override
    public RedissonRxClient rxJava() {
        throw new UnsupportedOperationException();
    }

    @Override
    public RedissonReactiveClient reactive() {
        throw new UnsupportedOperationException();
    }

    public class RedissonBatchProxy implements RBatch {
        private final RedissonBatch redissonBatch;

        public RedissonBatchProxy(RedissonBatch redissonBatch) {
            this.redissonBatch = redissonBatch;
        }

        @Override
        public <K, V> RStreamAsync<K, V> getStream(String name) {
            return redissonBatch.getStream(tenantKey(name));
        }

        @Override
        public <K, V> RStreamAsync<K, V> getStream(String name, Codec codec) {
            return redissonBatch.getStream(tenantKey(name), codec);
        }

        @Override
        public <V> RGeoAsync<V> getGeo(String name) {
            return redissonBatch.getGeo(tenantKey(name));
        }

        @Override
        public <V> RGeoAsync<V> getGeo(String name, Codec codec) {
            return redissonBatch.getGeo(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMultimapAsync<K, V> getSetMultimap(String name) {
            return redissonBatch.getSetMultimap(tenantKey(name));
        }

        @Override
        public <K, V> RMultimapAsync<K, V> getSetMultimap(String name, Codec codec) {
            return redissonBatch.getSetMultimap(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMultimapCacheAsync<K, V> getSetMultimapCache(String name) {
            return redissonBatch.getSetMultimapCache(tenantKey(name));
        }

        @Override
        public <K, V> RMultimapCacheAsync<K, V> getSetMultimapCache(String name, Codec codec) {
            return redissonBatch.getSetMultimapCache(tenantKey(name), codec);
        }

        @Override
        public <V> RSetCacheAsync<V> getSetCache(String name) {
            return redissonBatch.getSetCache(tenantKey(name));
        }

        @Override
        public <V> RSetCacheAsync<V> getSetCache(String name, Codec codec) {
            return redissonBatch.getSetCache(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMapCacheAsync<K, V> getMapCache(String name, Codec codec) {
            return redissonBatch.getMapCache(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMapCacheAsync<K, V> getMapCache(String name) {
            return redissonBatch.getMapCache(tenantKey(name));
        }

        @Override
        public <V> RBucketAsync<V> getBucket(String name) {
            return redissonBatch.getBucket(tenantKey(name));
        }

        @Override
        public <V> RBucketAsync<V> getBucket(String name, Codec codec) {
            return redissonBatch.getBucket(tenantKey(name));
        }

        @Override
        public <V> RHyperLogLogAsync<V> getHyperLogLog(String name) {
            return redissonBatch.getHyperLogLog(tenantKey(name));
        }

        @Override
        public <V> RHyperLogLogAsync<V> getHyperLogLog(String name, Codec codec) {
            return redissonBatch.getHyperLogLog(tenantKey(name), codec);
        }

        @Override
        public <V> RListAsync<V> getList(String name) {
            return redissonBatch.getList(tenantKey(name));
        }

        @Override
        public <V> RListAsync<V> getList(String name, Codec codec) {
            return redissonBatch.getList(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMultimapAsync<K, V> getListMultimap(String name) {
            return redissonBatch.getListMultimap(tenantKey(name));
        }

        @Override
        public <K, V> RMultimapAsync<K, V> getListMultimap(String name, Codec codec) {
            return redissonBatch.getListMultimap(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMultimapCacheAsync<K, V> getListMultimapCache(String name) {
            return redissonBatch.getListMultimapCache(tenantKey(name));
        }

        @Override
        public <K, V> RMultimapCacheAsync<K, V> getListMultimapCache(String name, Codec codec) {
            return redissonBatch.getListMultimapCache(tenantKey(name), codec);
        }

        @Override
        public <K, V> RMapAsync<K, V> getMap(String name) {
            return redissonBatch.getMap(tenantKey(name));
        }

        @Override
        public <K, V> RMapAsync<K, V> getMap(String name, Codec codec) {
            return redissonBatch.getMap(tenantKey(name), codec);
        }

        @Override
        public <V> RSetAsync<V> getSet(String name) {
            return redissonBatch.getSet(tenantKey(name));
        }

        @Override
        public <V> RSetAsync<V> getSet(String name, Codec codec) {
            return redissonBatch.getSet(tenantKey(name), codec);
        }

        @Override
        public RTopicAsync getTopic(String name) {
            return redissonBatch.getTopic(tenantKey(name));
        }

        @Override
        public RTopicAsync getTopic(String name, Codec codec) {
            return redissonBatch.getTopic(tenantKey(name), codec);
        }

        @Override
        public <V> RQueueAsync<V> getQueue(String name) {
            return redissonBatch.getQueue(tenantKey(name));
        }

        @Override
        public <V> RQueueAsync<V> getQueue(String name, Codec codec) {
            return redissonBatch.getQueue(tenantKey(name));
        }

        @Override
        public <V> RBlockingQueueAsync<V> getBlockingQueue(String name) {
            return redissonBatch.getBlockingQueue(tenantKey(name));
        }

        @Override
        public <V> RBlockingQueueAsync<V> getBlockingQueue(String name, Codec codec) {
            return redissonBatch.getBlockingQueue(tenantKey(name), codec);
        }

        @Override
        public <V> RDequeAsync<V> getDeque(String name) {
            return redissonBatch.getDeque(tenantKey(name));
        }

        @Override
        public <V> RDequeAsync<V> getDeque(String name, Codec codec) {
            return redissonBatch.getDeque(tenantKey(name), codec);
        }

        @Override
        public <V> RBlockingDequeAsync<V> getBlockingDeque(String name) {
            return redissonBatch.getBlockingDeque(tenantKey(name));
        }

        @Override
        public <V> RBlockingDequeAsync<V> getBlockingDeque(String name, Codec codec) {
            return redissonBatch.getBlockingDeque(tenantKey(name), codec);
        }

        @Override
        public RAtomicLongAsync getAtomicLong(String name) {
            return redissonBatch.getAtomicLong(tenantKey(name));
        }

        @Override
        public RAtomicDoubleAsync getAtomicDouble(String name) {
            return redissonBatch.getAtomicDouble(tenantKey(name));
        }

        @Override
        public <V> RScoredSortedSetAsync<V> getScoredSortedSet(String name) {
            return redissonBatch.getScoredSortedSet(tenantKey(name));
        }

        @Override
        public <V> RScoredSortedSetAsync<V> getScoredSortedSet(String name, Codec codec) {
            return redissonBatch.getScoredSortedSet(tenantKey(name), codec);
        }

        @Override
        public RLexSortedSetAsync getLexSortedSet(String name) {
            return redissonBatch.getLexSortedSet(tenantKey(name));
        }

        @Override
        public RBitSetAsync getBitSet(String name) {
            return redissonBatch.getBitSet(tenantKey(name));
        }

        @Override
        public RScriptAsync getScript() {
            throw new UnsupportedOperationException();
        }

        @Override
        public RScript getScript(Codec codec) {
            throw new UnsupportedOperationException();
        }

        @Override
        public RKeysAsync getKeys() {
            throw new UnsupportedOperationException();
        }

        @Override
        public BatchResult<?> execute() throws RedisException {
            return redissonBatch.execute();
        }

        @Override
        public RFuture<BatchResult<?>> executeAsync() {
            return redissonBatch.executeAsync();
        }

        @Override
        public void discard() {
            redissonBatch.discard();
        }

        @Override
        public RFuture<Void> discardAsync() {
            return redissonBatch.discardAsync();
        }
    }
}