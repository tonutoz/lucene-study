package com.tonutoz.lucene.performance;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/**
 * IndexWriter 성능 최적화 예제
 * RAM Buffer, Merge Policy, Commit Strategy 튜닝
 */
public class IndexWriterOptimization {

    /**
     * 1. 기본 설정 vs 최적화 설정 비교
     */
    public void compareDefaultVsOptimized() throws IOException {
        System.out.println("=== 기본 설정 vs 최적화 설정 비교 ===\n");

        int numDocs = 10000;

        // 기본 설정
        long defaultTime = testIndexing("default-index", createDefaultConfig(), numDocs);

        // 최적화 설정
        long optimizedTime = testIndexing("optimized-index", createOptimizedConfig(), numDocs);

        System.out.println("\n결과:");
        System.out.println("  기본 설정: " + defaultTime + "ms");
        System.out.println("  최적화 설정: " + optimizedTime + "ms");
        System.out.println("  개선율: " + String.format("%.1f", (1 - (double) optimizedTime / defaultTime) * 100) + "%");
    }

    /**
     * 2. RAM Buffer 크기 조정
     */
    public void ramBufferSizeTuning() throws IOException {
        System.out.println("\n=== RAM Buffer 크기 조정 ===\n");

        int numDocs = 5000;
        double[] ramSizes = {16, 64, 256, 512}; // MB

        System.out.println("RAM Buffer 크기별 색인 속도:");
        for (double ramSize : ramSizes) {
            IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
            config.setRAMBufferSizeMB(ramSize);

            long time = testIndexing("ram-test-" + ramSize, config, numDocs);
            System.out.println("  " + ramSize + "MB: " + time + "ms");
        }
    }

    /**
     * 3. Merge Policy 비교
     */
    public void mergePolicyComparison() throws IOException {
        System.out.println("\n=== Merge Policy 비교 ===\n");

        int numDocs = 5000;

        // 1. TieredMergePolicy (기본)
        System.out.println("1. TieredMergePolicy (기본):");
        IndexWriterConfig config1 = new IndexWriterConfig(new StandardAnalyzer());
        TieredMergePolicy tieredPolicy = new TieredMergePolicy();
        config1.setMergePolicy(tieredPolicy);
        long time1 = testIndexing("tiered-merge", config1, numDocs);
        System.out.println("   시간: " + time1 + "ms\n");

        // 2. LogByteSizeMergePolicy
        System.out.println("2. LogByteSizeMergePolicy:");
        IndexWriterConfig config2 = new IndexWriterConfig(new StandardAnalyzer());
        LogByteSizeMergePolicy logPolicy = new LogByteSizeMergePolicy();
        logPolicy.setMergeFactor(10); // 한번에 병합할 세그먼트 수
        config2.setMergePolicy(logPolicy);
        long time2 = testIndexing("log-merge", config2, numDocs);
        System.out.println("   시간: " + time2 + "ms\n");

        // 3. NoMergePolicy (병합 안 함 - 가장 빠름, 검색은 느림)
        System.out.println("3. NoMergePolicy (병합 안 함):");
        IndexWriterConfig config3 = new IndexWriterConfig(new StandardAnalyzer());
        config3.setMergePolicy(NoMergePolicy.INSTANCE);
        long time3 = testIndexing("no-merge", config3, numDocs);
        System.out.println("   시간: " + time3 + "ms");
        System.out.println("   주의: 검색 성능이 떨어질 수 있음\n");
    }

    /**
     * 4. Commit Strategy 비교
     */
    public void commitStrategyComparison() throws IOException {
        System.out.println("\n=== Commit Strategy 비교 ===\n");

        int totalDocs = 10000;

        // 1. 매번 커밋
        System.out.println("1. 매번 커밋 (느림, 안전함):");
        long time1 = testIndexingWithCommit("commit-every", totalDocs, 1);
        System.out.println("   시간: " + time1 + "ms\n");

        // 2. 1000개마다 커밋
        System.out.println("2. 1000개마다 커밋 (균형):");
        long time2 = testIndexingWithCommit("commit-1000", totalDocs, 1000);
        System.out.println("   시간: " + time2 + "ms\n");

        // 3. 마지막에만 커밋
        System.out.println("3. 마지막에만 커밋 (빠름, 위험):");
        long time3 = testIndexingWithCommit("commit-end", totalDocs, totalDocs);
        System.out.println("   시간: " + time3 + "ms\n");
    }

    /**
     * 5. 최적화된 대용량 색인 예제
     */
    public void optimizedBulkIndexing() throws IOException {
        System.out.println("\n=== 최적화된 대용량 색인 ===\n");

        Path indexPath = Path.of("bulk-optimized-index");
        int numDocs = 50000;

        // 최적화 설정
        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());

        // RAM Buffer 크기 증가
        config.setRAMBufferSizeMB(512);

        // TieredMergePolicy 튜닝
        TieredMergePolicy mergePolicy = new TieredMergePolicy();
        mergePolicy.setMaxMergedSegmentMB(5000); // 더 큰 세그먼트 허용
        mergePolicy.setSegmentsPerTier(10); // tier당 세그먼트 수
        config.setMergePolicy(mergePolicy);

        // ConcurrentMergeScheduler 튜닝
        ConcurrentMergeScheduler mergeScheduler = new ConcurrentMergeScheduler();
        mergeScheduler.setMaxMergesAndThreads(4, 2); // 병렬 병합
        config.setMergeScheduler(mergeScheduler);

        // OpenMode.CREATE (기존 색인 덮어쓰기)
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE);

        System.out.println("설정:");
        System.out.println("  RAM Buffer: 512MB");
        System.out.println("  Max Merged Segment: 5000MB");
        System.out.println("  Concurrent Merges: 4 threads");
        System.out.println("  문서 수: " + numDocs);
        System.out.println();

        long startTime = System.currentTimeMillis();

        try (Directory directory = FSDirectory.open(indexPath);
             IndexWriter writer = new IndexWriter(directory, config)) {

            System.out.println("색인 중...");

            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("id", String.valueOf(i), Field.Store.YES));
                doc.add(new TextField("title", "Document " + i, Field.Store.YES));
                doc.add(new TextField("content", generateContent(i), Field.Store.NO));

                writer.addDocument(doc);

                // 진행상황 표시
                if ((i + 1) % 10000 == 0) {
                    System.out.println("  " + (i + 1) + " 문서 색인 완료...");
                }
            }

            writer.commit();

            long endTime = System.currentTimeMillis();
            long totalTime = endTime - startTime;

            System.out.println("\n완료!");
            System.out.println("  총 시간: " + totalTime + "ms");
            System.out.println("  초당 문서 수: " + (numDocs * 1000 / totalTime));
            System.out.println("  색인 크기: " + getDirectorySize(indexPath) + " bytes");
        }

        // 정리
        cleanupDirectory(indexPath);
    }

    /**
     * 기본 설정
     */
    private IndexWriterConfig createDefaultConfig() {
        return new IndexWriterConfig(new StandardAnalyzer());
    }

    /**
     * 최적화 설정
     */
    private IndexWriterConfig createOptimizedConfig() {
        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());

        // RAM Buffer 증가
        config.setRAMBufferSizeMB(256);

        // Merge Policy 튜닝
        TieredMergePolicy mergePolicy = new TieredMergePolicy();
        mergePolicy.setMaxMergedSegmentMB(2000);
        config.setMergePolicy(mergePolicy);

        // Concurrent Merge
        ConcurrentMergeScheduler scheduler = new ConcurrentMergeScheduler();
        scheduler.setMaxMergesAndThreads(3, 2);
        config.setMergeScheduler(scheduler);

        return config;
    }

    /**
     * 색인 테스트
     */
    private long testIndexing(String indexName, IndexWriterConfig config, int numDocs) throws IOException {
        Path indexPath = Path.of(indexName);

        long startTime = System.currentTimeMillis();

        try (Directory directory = FSDirectory.open(indexPath);
             IndexWriter writer = new IndexWriter(directory, config)) {

            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("title", "Document " + i, Field.Store.YES));
                doc.add(new TextField("content", generateContent(i), Field.Store.NO));
                writer.addDocument(doc);
            }

            writer.commit();
        }

        long endTime = System.currentTimeMillis();

        // 정리
        cleanupDirectory(indexPath);

        return endTime - startTime;
    }

    /**
     * Commit 전략 테스트
     */
    private long testIndexingWithCommit(String indexName, int totalDocs, int commitInterval) throws IOException {
        Path indexPath = Path.of(indexName);

        long startTime = System.currentTimeMillis();

        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
        config.setRAMBufferSizeMB(256);

        try (Directory directory = FSDirectory.open(indexPath);
             IndexWriter writer = new IndexWriter(directory, config)) {

            for (int i = 0; i < totalDocs; i++) {
                Document doc = new Document();
                doc.add(new TextField("content", "Document " + i, Field.Store.YES));
                writer.addDocument(doc);

                if ((i + 1) % commitInterval == 0) {
                    writer.commit();
                }
            }

            writer.commit();
        }

        long endTime = System.currentTimeMillis();

        // 정리
        cleanupDirectory(indexPath);

        return endTime - startTime;
    }

    /**
     * 테스트 콘텐츠 생성
     */
    private String generateContent(int id) {
        return "This is a test document number " + id + ". " +
            "It contains some text for indexing and searching. " +
            "The content is generated automatically for testing purposes. " +
            "Document ID: " + id;
    }

    /**
     * 디렉토리 크기 계산
     */
    private long getDirectorySize(Path path) throws IOException {
        if (!Files.exists(path)) return 0;

        return Files.walk(path)
            .filter(Files::isRegularFile)
            .mapToLong(p -> {
                try {
                    return Files.size(p);
                } catch (IOException e) {
                    return 0;
                }
            })
            .sum();
    }

    /**
     * 테스트 디렉토리 정리
     */
    private void cleanupDirectory(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walk(path)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (IOException e) {
                        // 무시
                    }
                });
        }
    }

    public static void main(String[] args) {
        IndexWriterOptimization example = new IndexWriterOptimization();

        try {
            example.compareDefaultVsOptimized();
            System.out.println("\n" + "=".repeat(60));

            example.ramBufferSizeTuning();
            System.out.println("\n" + "=".repeat(60));

            example.mergePolicyComparison();
            System.out.println("\n" + "=".repeat(60));

            example.commitStrategyComparison();
            System.out.println("\n" + "=".repeat(60));

            example.optimizedBulkIndexing();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
