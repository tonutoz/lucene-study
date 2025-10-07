package com.tonutoz.lucene.performance;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.junit.jupiter.api.*;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 성능 테스트
 * 색인 및 검색 성능 검증
 */
class PerformanceTest {

    private Directory directory;
    private StandardAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        directory = new ByteBuffersDirectory();
        analyzer = new StandardAnalyzer();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (directory != null) directory.close();
        if (analyzer != null) analyzer.close();
    }

    @Test
    @DisplayName("대용량 문서 색인 성능 테스트")
    void testBulkIndexingPerformance() throws IOException {
        int numDocs = 10000;
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        long startTime = System.currentTimeMillis();

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("id", String.valueOf(i), Field.Store.YES));
                doc.add(new TextField("content", "test document " + i, Field.Store.NO));
                writer.addDocument(doc);
            }
            writer.commit();
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.println("색인 성능:");
        System.out.println("  문서 수: " + numDocs);
        System.out.println("  총 시간: " + duration + "ms");
        System.out.println("  초당 문서: " + (numDocs * 1000 / duration));

        // 성능 검증: 10000개 문서가 5초 이내에 색인되어야 함
        assertTrue(duration < 5000, "색인 시간이 5초를 초과했습니다: " + duration + "ms");
    }

    @Test
    @DisplayName("검색 응답 시간 테스트")
    void testSearchResponseTime() throws IOException {
        // 테스트 데이터 색인
        indexTestData(1000);

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("content", "test"));

            // 워밍업
            for (int i = 0; i < 100; i++) {
                searcher.search(query, 10);
            }

            // 성능 측정
            int iterations = 1000;
            long startTime = System.nanoTime();

            for (int i = 0; i < iterations; i++) {
                TopDocs topDocs = searcher.search(query, 10);
                assertNotNull(topDocs);
            }

            long endTime = System.nanoTime();
            double avgTime = (endTime - startTime) / 1_000_000.0 / iterations;

            System.out.println("검색 성능:");
            System.out.println("  반복 횟수: " + iterations);
            System.out.println("  평균 응답 시간: " + String.format("%.3f", avgTime) + "ms");

            // 성능 검증: 평균 응답 시간이 1ms 이하여야 함
            assertTrue(avgTime < 1.0, "평균 응답 시간이 1ms를 초과했습니다: " + avgTime + "ms");
        }
    }

    @Test
    @DisplayName("동시 검색 처리량 테스트")
    void testConcurrentSearchThroughput() throws IOException, InterruptedException {
        indexTestData(5000);

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("content", "test"));

            int numThreads = 4;
            int queriesPerThread = 250;
            Thread[] threads = new Thread[numThreads];

            long startTime = System.currentTimeMillis();

            for (int i = 0; i < numThreads; i++) {
                threads[i] = new Thread(() -> {
                    try {
                        for (int j = 0; j < queriesPerThread; j++) {
                            searcher.search(query, 10);
                        }
                    } catch (IOException e) {
                        fail("검색 실패: " + e.getMessage());
                    }
                });
                threads[i].start();
            }

            // 모든 스레드 완료 대기
            for (Thread thread : threads) {
                thread.join();
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            int totalQueries = numThreads * queriesPerThread;
            int qps = (int) (totalQueries * 1000.0 / duration);

            System.out.println("동시 검색 성능:");
            System.out.println("  스레드 수: " + numThreads);
            System.out.println("  총 쿼리 수: " + totalQueries);
            System.out.println("  총 시간: " + duration + "ms");
            System.out.println("  초당 쿼리 수 (QPS): " + qps);

            // 성능 검증: QPS가 500 이상이어야 함
            assertTrue(qps >= 500, "QPS가 500 미만입니다: " + qps);
        }
    }

    @Test
    @DisplayName("메모리 사용량 테스트")
    void testMemoryUsage() throws IOException {
        Runtime runtime = Runtime.getRuntime();

        // GC 실행
        System.gc();
        Thread.yield();

        long memBefore = runtime.totalMemory() - runtime.freeMemory();

        // 대량 문서 색인
        indexTestData(10000);

        long memAfter = runtime.totalMemory() - runtime.freeMemory();
        long memUsed = (memAfter - memBefore) / 1024 / 1024; // MB

        System.out.println("메모리 사용량:");
        System.out.println("  색인 전: " + (memBefore / 1024 / 1024) + "MB");
        System.out.println("  색인 후: " + (memAfter / 1024 / 1024) + "MB");
        System.out.println("  사용량: " + memUsed + "MB");

        // 메모리 검증: 100MB 이하 사용
        assertTrue(memUsed < 100, "메모리 사용량이 100MB를 초과했습니다: " + memUsed + "MB");
    }

    @Test
    @DisplayName("색인 vs 검색 속도 비교")
    void testIndexingVsSearchSpeed() throws IOException {
        int numDocs = 5000;

        // 색인 속도 측정
        long indexStartTime = System.currentTimeMillis();
        indexTestData(numDocs);
        long indexDuration = System.currentTimeMillis() - indexStartTime;

        // 검색 속도 측정
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("content", "test"));

            long searchStartTime = System.currentTimeMillis();
            for (int i = 0; i < 1000; i++) {
                searcher.search(query, 10);
            }
            long searchDuration = System.currentTimeMillis() - searchStartTime;

            System.out.println("속도 비교:");
            System.out.println("  색인: " + numDocs + "개 문서 - " + indexDuration + "ms");
            System.out.println("  검색: 1000회 - " + searchDuration + "ms");
            System.out.println("  비율: 검색이 " + (indexDuration / Math.max(searchDuration, 1)) + "배 빠름");

            // 검색이 색인보다 빨라야 함
            assertTrue(searchDuration < indexDuration, "검색이 색인보다 느립니다");
        }
    }

    @Test
    @DisplayName("최적화된 색인 설정 성능 테스트")
    void testOptimizedIndexingConfig() throws IOException {
        int numDocs = 5000;

        // 기본 설정
        IndexWriterConfig defaultConfig = new IndexWriterConfig(analyzer);
        long defaultTime = measureIndexingTime(numDocs, defaultConfig);

        // 최적화 설정
        IndexWriterConfig optimizedConfig = new IndexWriterConfig(analyzer);
        optimizedConfig.setRAMBufferSizeMB(256);
        long optimizedTime = measureIndexingTime(numDocs, optimizedConfig);

        System.out.println("설정 비교:");
        System.out.println("  기본 설정: " + defaultTime + "ms");
        System.out.println("  최적화 설정: " + optimizedTime + "ms");
        System.out.println("  개선율: " + ((defaultTime - optimizedTime) * 100 / defaultTime) + "%");

        // 최적화 설정이 더 빠르거나 비슷해야 함
        assertTrue(optimizedTime <= defaultTime * 1.1,
            "최적화 설정이 기본 설정보다 느립니다");
    }

    /**
     * 테스트 데이터 색인
     */
    private void indexTestData(int numDocs) throws IOException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("id", String.valueOf(i), Field.Store.YES));
                doc.add(new TextField("content", "test document content " + i, Field.Store.NO));
                writer.addDocument(doc);
            }
            writer.commit();
        }
    }

    /**
     * 색인 시간 측정
     */
    private long measureIndexingTime(int numDocs, IndexWriterConfig config) throws IOException {
        Directory tempDir = new ByteBuffersDirectory();

        long startTime = System.currentTimeMillis();

        try (IndexWriter writer = new IndexWriter(tempDir, config)) {
            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("content", "test " + i, Field.Store.NO));
                writer.addDocument(doc);
            }
            writer.commit();
        }

        long endTime = System.currentTimeMillis();
        tempDir.close();

        return endTime - startTime;
    }
}
