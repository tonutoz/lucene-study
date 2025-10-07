package com.tonutoz.lucene.performance;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.ByteBuffersDirectory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 캐싱 전략 예제
 * Query Cache, Filter Cache 활용
 */
public class CachingStrategyExample {

    private Directory directory;
    private DirectoryReader reader;
    private IndexSearcher searcher;

    public CachingStrategyExample() throws IOException {
        setupIndex();
    }

    /**
     * 테스트 색인 생성
     */
    private void setupIndex() throws IOException {
        directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            for (int i = 0; i < 10000; i++) {
                Document doc = new Document();
                doc.add(new TextField("id", String.valueOf(i), Field.Store.YES));
                doc.add(new TextField("content", "Document " + i + " programming java python", Field.Store.NO));
                doc.add(new StringField("category", "cat" + (i % 10), Field.Store.YES));
                doc.add(new IntPoint("number", i));
                doc.add(new StoredField("number", i));
                writer.addDocument(doc);
            }
            writer.commit();
        }

        reader = DirectoryReader.open(directory);
        searcher = new IndexSearcher(reader);
    }

    /**
     * 1. QueryCache 예제
     */
    public void queryCacheExample() throws IOException {
        System.out.println("=== QueryCache 예제 ===\n");

        Query query = new TermQuery(new Term("category", "cat5"));

        // 첫 번째 검색 (캐시 미스)
        long startTime = System.nanoTime();
        TopDocs topDocs1 = searcher.search(query, 10);
        long time1 = (System.nanoTime() - startTime) / 1_000_000;

        System.out.println("첫 번째 검색 (캐시 미스):");
        System.out.println("  시간: " + time1 + "ms");
        System.out.println("  결과: " + topDocs1.totalHits + "개");

        // 두 번째 검색 (캐시 히트 가능)
        startTime = System.nanoTime();
        TopDocs topDocs2 = searcher.search(query, 10);
        long time2 = (System.nanoTime() - startTime) / 1_000_000;

        System.out.println("\n두 번째 검색 (캐시 히트 가능):");
        System.out.println("  시간: " + time2 + "ms");
        System.out.println("  결과: " + topDocs2.totalHits + "개");

        if (time2 < time1) {
            System.out.println("\n캐시로 인한 성능 향상!");
        }
    }

    /**
     * 2. 캐시 비교: UsageTrackingQueryCachingPolicy
     */
    public void cachingPolicyComparison() throws IOException {
        System.out.println("\n=== 캐싱 정책 비교 ===\n");

        Query[] queries = new Query[5];
        queries[0] = new TermQuery(new Term("category", "cat1"));
        queries[1] = new TermQuery(new Term("category", "cat2"));
        queries[2] = new TermQuery(new Term("category", "cat3"));
        queries[3] = IntPoint.newRangeQuery("number", 1000, 2000);
        queries[4] = IntPoint.newRangeQuery("number", 3000, 4000);

        System.out.println("5개의 서로 다른 쿼리를 여러 번 실행...\n");

        // 각 쿼리를 10번씩 실행
        long totalTime = 0;
        for (int i = 0; i < 10; i++) {
            for (Query query : queries) {
                long start = System.nanoTime();
                searcher.search(query, 10);
                totalTime += (System.nanoTime() - start) / 1_000_000;
            }
        }

        System.out.println("총 실행 시간: " + totalTime + "ms");
        System.out.println("평균 쿼리 시간: " + (totalTime / 50) + "ms");
    }

    /**
     * 3. 필터 재사용 패턴
     */
    public void filterReusePattern() throws IOException {
        System.out.println("\n=== 필터 재사용 패턴 ===\n");

        // 자주 사용되는 필터
        Query categoryFilter = new TermQuery(new Term("category", "cat5"));

        System.out.println("카테고리 필터를 재사용하여 다양한 검색 수행\n");

        // 다양한 검색과 필터 조합
        Query[] baseQueries = {
            new TermQuery(new Term("content", "programming")),
            new TermQuery(new Term("content", "java")),
            new TermQuery(new Term("content", "python"))
        };

        for (int i = 0; i < baseQueries.length; i++) {
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(baseQueries[i], BooleanClause.Occur.MUST);
            builder.add(categoryFilter, BooleanClause.Occur.FILTER); // 필터로 사용

            Query combinedQuery = builder.build();

            long startTime = System.nanoTime();
            TopDocs topDocs = searcher.search(combinedQuery, 10);
            long time = (System.nanoTime() - startTime) / 1_000_000;

            System.out.println("쿼리 " + (i + 1) + ":");
            System.out.println("  검색 시간: " + time + "ms");
            System.out.println("  결과: " + topDocs.totalHits + "개");
        }

        System.out.println("\n필터가 캐시되어 반복 사용 시 성능 향상!");
    }

    /**
     * 4. 커스텀 결과 캐싱
     */
    public void customResultCaching() throws IOException {
        System.out.println("\n=== 커스텀 결과 캐싱 ===\n");

        // 간단한 결과 캐시
        ResultCache cache = new ResultCache(100); // 최대 100개 캐시

        Query query1 = new TermQuery(new Term("category", "cat1"));
        Query query2 = new TermQuery(new Term("category", "cat2"));

        // 첫 번째 쿼리 실행 및 캐싱
        System.out.println("쿼리 1 실행:");
        long time1 = executeWithCache(cache, query1, "query1");
        System.out.println("  첫 실행: " + time1 + "ms");

        time1 = executeWithCache(cache, query1, "query1");
        System.out.println("  캐시 사용: " + time1 + "ms (캐시에서 반환)");

        // 두 번째 쿼리
        System.out.println("\n쿼리 2 실행:");
        long time2 = executeWithCache(cache, query2, "query2");
        System.out.println("  첫 실행: " + time2 + "ms");

        time2 = executeWithCache(cache, query2, "query2");
        System.out.println("  캐시 사용: " + time2 + "ms (캐시에서 반환)");

        System.out.println("\n캐시 통계:");
        cache.printStats();
    }

    /**
     * 5. 메모리 효율적인 캐싱
     */
    public void memoryEfficientCaching() throws IOException {
        System.out.println("\n=== 메모리 효율적인 캐싱 ===\n");

        System.out.println("전략 1: 작은 결과만 캐싱");
        System.out.println("  상위 10개 결과만 캐시에 저장");
        System.out.println("  메모리 사용량 감소\n");

        System.out.println("전략 2: TTL (Time To Live) 적용");
        System.out.println("  일정 시간 후 캐시 무효화");
        System.out.println("  오래된 데이터 자동 제거\n");

        System.out.println("전략 3: LRU (Least Recently Used) 정책");
        System.out.println("  가장 오래 사용하지 않은 항목 제거");
        System.out.println("  캐시 크기 제한\n");

        // LRU 캐시 시뮬레이션
        LRUCache lruCache = new LRUCache(3); // 최대 3개

        System.out.println("LRU 캐시 테스트 (크기: 3):");
        lruCache.put("query1", "result1");
        System.out.println("  추가: query1");
        lruCache.put("query2", "result2");
        System.out.println("  추가: query2");
        lruCache.put("query3", "result3");
        System.out.println("  추가: query3");

        System.out.println("  현재 캐시: " + lruCache.getKeys());

        lruCache.put("query4", "result4");
        System.out.println("  추가: query4 (query1 제거됨)");
        System.out.println("  현재 캐시: " + lruCache.getKeys());

        lruCache.get("query2"); // query2 사용
        lruCache.put("query5", "result5");
        System.out.println("  추가: query5 (query3 제거됨, query2는 최근 사용)");
        System.out.println("  현재 캐시: " + lruCache.getKeys());
    }

    /**
     * 6. 캐싱 전략 비교
     */
    public void cachingStrategyComparison() throws IOException {
        System.out.println("\n=== 캐싱 전략 비교 ===\n");

        Query query = new TermQuery(new Term("category", "cat5"));
        int iterations = 100;

        // 캐싱 없이
        long noCacheTime = 0;
        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            searcher.search(query, 10);
            noCacheTime += (System.nanoTime() - start);
        }
        noCacheTime = noCacheTime / 1_000_000;

        System.out.println("캐싱 없이 " + iterations + "회 실행:");
        System.out.println("  총 시간: " + noCacheTime + "ms");
        System.out.println("  평균: " + (noCacheTime / iterations) + "ms");

        System.out.println("\n캐싱 있음 (Lucene 내장):");
        System.out.println("  자동으로 반복 쿼리 캐싱");
        System.out.println("  메모리와 성능 균형 유지");
    }

    /**
     * 캐시와 함께 실행
     */
    private long executeWithCache(ResultCache cache, Query query, String key) throws IOException {
        TopDocs cached = cache.get(key);
        if (cached != null) {
            return 0; // 캐시 히트
        }

        long startTime = System.nanoTime();
        TopDocs topDocs = searcher.search(query, 10);
        long time = (System.nanoTime() - startTime) / 1_000_000;

        cache.put(key, topDocs);
        return time;
    }

    /**
     * 간단한 결과 캐시
     */
    static class ResultCache {
        private final Map<String, TopDocs> cache;
        private final int maxSize;
        private int hits = 0;
        private int misses = 0;

        public ResultCache(int maxSize) {
            this.cache = new HashMap<>();
            this.maxSize = maxSize;
        }

        public void put(String key, TopDocs result) {
            if (cache.size() >= maxSize) {
                cache.remove(cache.keySet().iterator().next());
            }
            cache.put(key, result);
        }

        public TopDocs get(String key) {
            TopDocs result = cache.get(key);
            if (result != null) {
                hits++;
            } else {
                misses++;
            }
            return result;
        }

        public void printStats() {
            System.out.println("  캐시 크기: " + cache.size());
            System.out.println("  캐시 히트: " + hits);
            System.out.println("  캐시 미스: " + misses);
            if (hits + misses > 0) {
                System.out.println("  히트율: " + (hits * 100.0 / (hits + misses)) + "%");
            }
        }
    }

    /**
     * 간단한 LRU 캐시
     */
    static class LRUCache {
        private final java.util.LinkedHashMap<String, String> cache;

        public LRUCache(int maxSize) {
            this.cache = new java.util.LinkedHashMap<String, String>(maxSize, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > maxSize;
                }
            };
        }

        public void put(String key, String value) {
            cache.put(key, value);
        }

        public String get(String key) {
            return cache.get(key);
        }

        public String getKeys() {
            return cache.keySet().toString();
        }
    }

    public void close() throws IOException {
        if (reader != null) reader.close();
        if (directory != null) directory.close();
    }

    public static void main(String[] args) {
        try {
            CachingStrategyExample example = new CachingStrategyExample();

            example.queryCacheExample();
            System.out.println("\n" + "=".repeat(60));

            example.cachingPolicyComparison();
            System.out.println("\n" + "=".repeat(60));

            example.filterReusePattern();
            System.out.println("\n" + "=".repeat(60));

            example.customResultCaching();
            System.out.println("\n" + "=".repeat(60));

            example.memoryEfficientCaching();
            System.out.println("\n" + "=".repeat(60));

            example.cachingStrategyComparison();

            example.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
