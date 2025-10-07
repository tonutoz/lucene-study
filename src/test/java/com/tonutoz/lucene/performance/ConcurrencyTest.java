package com.tonutoz.lucene.performance;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 동시성 테스트
 * 멀티스레드 환경에서의 안정성 및 성능 테스트
 */
class ConcurrencyTest {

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
    @DisplayName("동시 읽기 테스트")
    void testConcurrentReads() throws IOException, InterruptedException {
        // 테스트 데이터 색인
        indexTestData(1000);

        int numThreads = 10;
        int readsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        AtomicInteger errorCount = new AtomicInteger(0);

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("content", "test"));

            for (int i = 0; i < numThreads; i++) {
                executor.submit(() -> {
                    try {
                        for (int j = 0; j < readsPerThread; j++) {
                            TopDocs topDocs = searcher.search(query, 10);
                            assertNotNull(topDocs);
                            assertTrue(topDocs.totalHits.value > 0);
                        }
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            boolean completed = latch.await(10, TimeUnit.SECONDS);
            assertTrue(completed, "동시 읽기 테스트가 시간 내에 완료되지 않았습니다");
            assertEquals(0, errorCount.get(), "동시 읽기 중 오류가 발생했습니다");

            System.out.println("동시 읽기 테스트:");
            System.out.println("  스레드 수: " + numThreads);
            System.out.println("  총 읽기: " + (numThreads * readsPerThread));
            System.out.println("  결과: 성공");
        } finally {
            executor.shutdown();
        }
    }

    @Test
    @DisplayName("동시 쓰기 테스트 (NRT)")
    void testConcurrentWrites() throws IOException, InterruptedException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setRAMBufferSizeMB(256);

        int numThreads = 5;
        int docsPerThread = 200;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        AtomicInteger totalDocs = new AtomicInteger(0);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            SearcherManager searcherManager = new SearcherManager(writer, new SearcherFactory());

            for (int i = 0; i < numThreads; i++) {
                final int threadId = i;
                executor.submit(() -> {
                    try {
                        for (int j = 0; j < docsPerThread; j++) {
                            Document doc = new Document();
                            doc.add(new TextField("id", "thread" + threadId + "_doc" + j, Field.Store.YES));
                            doc.add(new TextField("content", "test content " + j, Field.Store.NO));
                            writer.addDocument(doc);
                            totalDocs.incrementAndGet();
                        }
                        writer.commit();
                    } catch (IOException e) {
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            boolean completed = latch.await(10, TimeUnit.SECONDS);
            assertTrue(completed, "동시 쓰기 테스트가 시간 내에 완료되지 않았습니다");

            writer.commit();
            searcherManager.maybeRefresh();

            // 검증
            IndexSearcher searcher = searcherManager.acquire();
            try {
                int expectedDocs = numThreads * docsPerThread;
                assertEquals(expectedDocs, searcher.getIndexReader().numDocs(),
                    "색인된 문서 수가 일치하지 않습니다");

                System.out.println("동시 쓰기 테스트:");
                System.out.println("  스레드 수: " + numThreads);
                System.out.println("  총 문서: " + totalDocs.get());
                System.out.println("  색인된 문서: " + searcher.getIndexReader().numDocs());
                System.out.println("  결과: 성공");
            } finally {
                searcherManager.release(searcher);
                searcherManager.close();
            }
        } finally {
            executor.shutdown();
        }
    }

    @Test
    @DisplayName("동시 읽기-쓰기 테스트")
    void testConcurrentReadWrite() throws IOException, InterruptedException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        int numReaders = 3;
        int numWriters = 2;
        int operations = 100;

        ExecutorService executor = Executors.newFixedThreadPool(numReaders + numWriters);
        CountDownLatch latch = new CountDownLatch(numReaders + numWriters);
        List<Exception> exceptions = new CopyOnWriteArrayList<>();

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            SearcherManager searcherManager = new SearcherManager(writer, new SearcherFactory());

            // 읽기 스레드
            for (int i = 0; i < numReaders; i++) {
                executor.submit(() -> {
                    try {
                        for (int j = 0; j < operations; j++) {
                            searcherManager.maybeRefresh();
                            IndexSearcher searcher = searcherManager.acquire();
                            try {
                                Query query = new MatchAllDocsQuery();
                                TopDocs topDocs = searcher.search(query, 10);
                                assertNotNull(topDocs);
                            } finally {
                                searcherManager.release(searcher);
                            }
                            Thread.sleep(1);
                        }
                    } catch (Exception e) {
                        exceptions.add(e);
                    } finally {
                        latch.countDown();
                    }
                });
            }

            // 쓰기 스레드
            for (int i = 0; i < numWriters; i++) {
                final int writerId = i;
                executor.submit(() -> {
                    try {
                        for (int j = 0; j < operations; j++) {
                            Document doc = new Document();
                            doc.add(new TextField("id", "writer" + writerId + "_" + j, Field.Store.YES));
                            doc.add(new TextField("content", "test", Field.Store.NO));
                            writer.addDocument(doc);

                            if (j % 20 == 0) {
                                writer.commit();
                            }
                            Thread.sleep(2);
                        }
                        writer.commit();
                    } catch (Exception e) {
                        exceptions.add(e);
                    } finally {
                        latch.countDown();
                    }
                });
            }

            boolean completed = latch.await(30, TimeUnit.SECONDS);
            assertTrue(completed, "동시 읽기-쓰기 테스트가 시간 내에 완료되지 않았습니다");
            assertTrue(exceptions.isEmpty(), "동시 읽기-쓰기 중 오류 발생: " +
                (exceptions.isEmpty() ? "" : exceptions.get(0).getMessage()));

            writer.commit();
            searcherManager.maybeRefresh();

            IndexSearcher searcher = searcherManager.acquire();
            try {
                int docCount = searcher.getIndexReader().numDocs();
                System.out.println("동시 읽기-쓰기 테스트:");
                System.out.println("  읽기 스레드: " + numReaders);
                System.out.println("  쓰기 스레드: " + numWriters);
                System.out.println("  색인된 문서: " + docCount);
                System.out.println("  예외 발생: " + exceptions.size());
                System.out.println("  결과: 성공");
            } finally {
                searcherManager.release(searcher);
                searcherManager.close();
            }
        } finally {
            executor.shutdown();
        }
    }

    @Test
    @DisplayName("SearcherManager 동시성 테스트")
    void testSearcherManagerConcurrency() throws IOException, InterruptedException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        indexTestData(100);

        try (IndexWriter writer = new IndexWriter(directory, config);
             SearcherManager searcherManager = new SearcherManager(writer, new SearcherFactory())) {

            int numThreads = 10;
            ExecutorService executor = Executors.newFixedThreadPool(numThreads);
            CountDownLatch latch = new CountDownLatch(numThreads);
            AtomicInteger successCount = new AtomicInteger(0);

            for (int i = 0; i < numThreads; i++) {
                executor.submit(() -> {
                    try {
                        for (int j = 0; j < 50; j++) {
                            searcherManager.maybeRefresh();
                            IndexSearcher searcher = searcherManager.acquire();
                            try {
                                Query query = new TermQuery(new Term("content", "test"));
                                TopDocs topDocs = searcher.search(query, 10);
                                if (topDocs.totalHits.value > 0) {
                                    successCount.incrementAndGet();
                                }
                            } finally {
                                searcherManager.release(searcher);
                            }
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            boolean completed = latch.await(10, TimeUnit.SECONDS);
            assertTrue(completed, "SearcherManager 동시성 테스트가 시간 내에 완료되지 않았습니다");
            assertTrue(successCount.get() > 0, "성공한 검색이 없습니다");

            System.out.println("SearcherManager 동시성 테스트:");
            System.out.println("  스레드 수: " + numThreads);
            System.out.println("  성공한 검색: " + successCount.get());
            System.out.println("  결과: 성공");

            executor.shutdown();
        }
    }

    @Test
    @DisplayName("스레드 안전성 테스트 (Stress Test)")
    void testThreadSafety() throws IOException, InterruptedException {
        indexTestData(500);

        int numThreads = 20;
        int iterations = 50;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        ConcurrentHashMap<String, AtomicInteger> results = new ConcurrentHashMap<>();

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            for (int i = 0; i < numThreads; i++) {
                final String threadName = "Thread-" + i;
                executor.submit(() -> {
                    results.put(threadName, new AtomicInteger(0));
                    try {
                        for (int j = 0; j < iterations; j++) {
                            Query query = new TermQuery(new Term("content", "test"));
                            TopDocs topDocs = searcher.search(query, 10);
                            results.get(threadName).addAndGet((int) topDocs.totalHits.value);
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            boolean completed = latch.await(15, TimeUnit.SECONDS);
            assertTrue(completed, "스레드 안전성 테스트가 시간 내에 완료되지 않았습니다");

            // 모든 스레드가 같은 결과를 얻어야 함
            long firstValue = results.values().iterator().next().get();
            for (AtomicInteger value : results.values()) {
                assertEquals(firstValue, value.get(), "스레드 간 결과가 일치하지 않습니다");
            }

            System.out.println("스레드 안전성 테스트:");
            System.out.println("  스레드 수: " + numThreads);
            System.out.println("  반복 횟수: " + iterations);
            System.out.println("  일관된 결과: " + (firstValue / iterations) + " hits/검색");
            System.out.println("  결과: 성공");
        } finally {
            executor.shutdown();
        }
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
                doc.add(new TextField("content", "test document " + i, Field.Store.NO));
                writer.addDocument(doc);
            }
            writer.commit();
        }
    }
}
