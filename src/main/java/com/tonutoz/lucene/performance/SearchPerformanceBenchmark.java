package com.tonutoz.lucene.performance;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Random;

/**
 * 검색 성능 벤치마크
 * 다양한 쿼리 타입의 성능 측정
 */
public class SearchPerformanceBenchmark {

    private final Path indexPath;
    private final int numDocs = 100000;
    private Directory directory;
    private DirectoryReader reader;
    private IndexSearcher searcher;

    public SearchPerformanceBenchmark() {
        this.indexPath = Path.of("benchmark-index");
    }

    /**
     * 초기화: 대용량 색인 생성
     */
    public void setup() throws IOException {
        System.out.println("=== 벤치마크 준비 ===\n");
        System.out.println("색인 생성 중... (" + numDocs + " 문서)");

        // 기존 색인 삭제
        cleanupDirectory(indexPath);

        StandardAnalyzer analyzer = new StandardAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setRAMBufferSizeMB(512);
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE);

        Random random = new Random(42); // 재현 가능한 랜덤

        try (Directory dir = FSDirectory.open(indexPath);
             IndexWriter writer = new IndexWriter(dir, config)) {

            String[] keywords = {"java", "python", "javascript", "database", "web",
                "mobile", "cloud", "security", "network", "data"};

            for (int i = 0; i < numDocs; i++) {
                Document doc = new Document();

                // 다양한 필드 타입
                doc.add(new TextField("id", String.valueOf(i), Field.Store.YES));
                doc.add(new TextField("title", "Document " + i + " " + keywords[i % keywords.length], Field.Store.YES));
                doc.add(new TextField("content", generateContent(i, keywords, random), Field.Store.NO));
                doc.add(new StringField("category", keywords[i % keywords.length], Field.Store.YES));
                doc.add(new IntPoint("number", i));
                doc.add(new StoredField("number", i));
                doc.add(new NumericDocValuesField("score", random.nextInt(100)));

                writer.addDocument(doc);

                if ((i + 1) % 20000 == 0) {
                    System.out.println("  " + (i + 1) + " 문서 완료...");
                }
            }

            writer.commit();
        }

        // IndexSearcher 준비
        directory = FSDirectory.open(indexPath);
        reader = DirectoryReader.open(directory);
        searcher = new IndexSearcher(reader);

        System.out.println("\n색인 생성 완료!");
        System.out.println("세그먼트 수: " + reader.leaves().size());
        System.out.println();
    }

    /**
     * 1. TermQuery 성능
     */
    public void benchmarkTermQuery() throws IOException {
        System.out.println("=== TermQuery 벤치마크 ===\n");

        String[] terms = {"java", "python", "database", "security"};
        int iterations = 1000;

        for (String term : terms) {
            Query query = new TermQuery(new Term("category", term));

            long startTime = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                TopDocs topDocs = searcher.search(query, 10);
            }
            long endTime = System.nanoTime();

            double avgTime = (endTime - startTime) / 1_000_000.0 / iterations;
            System.out.println("Term: " + term);
            System.out.println("  평균 검색 시간: " + String.format("%.3f", avgTime) + "ms");

            // 결과 확인
            TopDocs topDocs = searcher.search(query, 1);
            System.out.println("  검색 결과: " + topDocs.totalHits + "개");
            System.out.println();
        }
    }

    /**
     * 2. BooleanQuery 성능
     */
    public void benchmarkBooleanQuery() throws IOException {
        System.out.println("\n=== BooleanQuery 벤치마크 ===\n");

        int iterations = 1000;

        // 간단한 AND 쿼리
        BooleanQuery.Builder builder1 = new BooleanQuery.Builder();
        builder1.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST);
        builder1.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);
        Query simple = builder1.build();

        double time1 = benchmarkQuery(simple, iterations);
        System.out.println("간단한 AND (2 terms): " + String.format("%.3f", time1) + "ms");

        // 복잡한 쿼리
        BooleanQuery.Builder builder2 = new BooleanQuery.Builder();
        builder2.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST);
        builder2.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.SHOULD);
        builder2.add(new TermQuery(new Term("content", "tutorial")), BooleanClause.Occur.SHOULD);
        builder2.add(new TermQuery(new Term("content", "database")), BooleanClause.Occur.MUST_NOT);
        Query complex = builder2.build();

        double time2 = benchmarkQuery(complex, iterations);
        System.out.println("복잡한 쿼리 (4 clauses): " + String.format("%.3f", time2) + "ms");
        System.out.println();
    }

    /**
     * 3. RangeQuery 성능
     */
    public void benchmarkRangeQuery() throws IOException {
        System.out.println("\n=== RangeQuery 벤치마크 ===\n");

        int iterations = 1000;

        // 작은 범위
        Query smallRange = IntPoint.newRangeQuery("number", 1000, 2000);
        double time1 = benchmarkQuery(smallRange, iterations);
        System.out.println("작은 범위 (1000~2000): " + String.format("%.3f", time1) + "ms");

        // 중간 범위
        Query mediumRange = IntPoint.newRangeQuery("number", 10000, 30000);
        double time2 = benchmarkQuery(mediumRange, iterations);
        System.out.println("중간 범위 (10k~30k): " + String.format("%.3f", time2) + "ms");

        // 큰 범위
        Query largeRange = IntPoint.newRangeQuery("number", 0, 50000);
        double time3 = benchmarkQuery(largeRange, iterations);
        System.out.println("큰 범위 (0~50k): " + String.format("%.3f", time3) + "ms");
        System.out.println();
    }

    /**
     * 4. 페이지네이션 성능
     */
    public void benchmarkPagination() throws IOException {
        System.out.println("\n=== 페이지네이션 벤치마크 ===\n");

        Query query = new TermQuery(new Term("content", "programming"));
        int pageSize = 20;
        int iterations = 100;

        // 첫 페이지
        long startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            searcher.search(query, pageSize);
        }
        long endTime = System.nanoTime();
        double page1Time = (endTime - startTime) / 1_000_000.0 / iterations;
        System.out.println("첫 페이지 (1-20): " + String.format("%.3f", page1Time) + "ms");

        // 10번째 페이지
        startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            searcher.search(query, 200);
        }
        endTime = System.nanoTime();
        double page10Time = (endTime - startTime) / 1_000_000.0 / iterations;
        System.out.println("10번째 페이지 (181-200): " + String.format("%.3f", page10Time) + "ms");

        // 100번째 페이지
        startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            searcher.search(query, 2000);
        }
        endTime = System.nanoTime();
        double page100Time = (endTime - startTime) / 1_000_000.0 / iterations;
        System.out.println("100번째 페이지 (1981-2000): " + String.format("%.3f", page100Time) + "ms");
        System.out.println();
    }

    /**
     * 5. 정렬 성능
     */
    public void benchmarkSorting() throws IOException {
        System.out.println("\n=== 정렬 벤치마크 ===\n");

        Query query = new MatchAllDocsQuery();
        int iterations = 100;

        // 관련도순 (기본)
        double time1 = benchmarkQueryWithSort(query, Sort.RELEVANCE, iterations);
        System.out.println("관련도순 (기본): " + String.format("%.3f", time1) + "ms");

        // 숫자 필드 정렬
        Sort numSort = new Sort(new SortField("score", SortField.Type.LONG, true));
        double time2 = benchmarkQueryWithSort(query, numSort, iterations);
        System.out.println("숫자 필드 정렬: " + String.format("%.3f", time2) + "ms");

        // 문자열 필드 정렬
        Sort strSort = new Sort(new SortField("category", SortField.Type.STRING, false));
        double time3 = benchmarkQueryWithSort(query, strSort, iterations);
        System.out.println("문자열 필드 정렬: " + String.format("%.3f", time3) + "ms");
        System.out.println();
    }

    /**
     * 6. 결과 크기별 성능
     */
    public void benchmarkResultSize() throws IOException {
        System.out.println("\n=== 결과 크기별 성능 ===\n");

        Query query = new MatchAllDocsQuery();
        int iterations = 100;
        int[] resultSizes = {10, 100, 1000, 10000};

        for (int size : resultSizes) {
            long startTime = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                searcher.search(query, size);
            }
            long endTime = System.nanoTime();

            double avgTime = (endTime - startTime) / 1_000_000.0 / iterations;
            System.out.println("상위 " + size + "개: " + String.format("%.3f", avgTime) + "ms");
        }
        System.out.println();
    }

    /**
     * 7. 종합 성능 리포트
     */
    public void performanceSummary() throws IOException {
        System.out.println("\n=== 종합 성능 리포트 ===\n");

        // 워밍업
        Query warmupQuery = new TermQuery(new Term("category", "java"));
        for (int i = 0; i < 1000; i++) {
            searcher.search(warmupQuery, 10);
        }

        System.out.println("쿼리 타입별 평균 응답 시간:");
        System.out.println("  TermQuery: " + String.format("%.3f", benchmarkQuery(
            new TermQuery(new Term("category", "java")), 1000)) + "ms");

        BooleanQuery.Builder boolBuilder = new BooleanQuery.Builder();
        boolBuilder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST);
        boolBuilder.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);
        System.out.println("  BooleanQuery: " + String.format("%.3f", benchmarkQuery(
            boolBuilder.build(), 1000)) + "ms");

        System.out.println("  RangeQuery: " + String.format("%.3f", benchmarkQuery(
            IntPoint.newRangeQuery("number", 10000, 20000), 1000)) + "ms");

        System.out.println("\n처리량:");
        double time = benchmarkQuery(new TermQuery(new Term("category", "java")), 10000);
        System.out.println("  초당 쿼리 수 (QPS): " + (int)(10000 / (time / 1000)));

        System.out.println("\n인덱스 정보:");
        System.out.println("  총 문서 수: " + reader.numDocs());
        System.out.println("  세그먼트 수: " + reader.leaves().size());
    }

    /**
     * 쿼리 벤치마크 헬퍼
     */
    private double benchmarkQuery(Query query, int iterations) throws IOException {
        long startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            searcher.search(query, 10);
        }
        long endTime = System.nanoTime();
        return (endTime - startTime) / 1_000_000.0 / iterations;
    }

    /**
     * 정렬 포함 벤치마크
     */
    private double benchmarkQueryWithSort(Query query, Sort sort, int iterations) throws IOException {
        long startTime = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            searcher.search(query, 20, sort);
        }
        long endTime = System.nanoTime();
        return (endTime - startTime) / 1_000_000.0 / iterations;
    }

    /**
     * 컨텐츠 생성
     */
    private String generateContent(int id, String[] keywords, Random random) {
        StringBuilder sb = new StringBuilder();
        sb.append("This is document ").append(id).append(". ");

        for (int i = 0; i < 20; i++) {
            sb.append(keywords[random.nextInt(keywords.length)]).append(" ");
            sb.append("programming tutorial example guide introduction ");
        }

        return sb.toString();
    }

    /**
     * 정리
     */
    public void cleanup() throws IOException {
        if (reader != null) reader.close();
        if (directory != null) directory.close();
        cleanupDirectory(indexPath);
    }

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
        SearchPerformanceBenchmark benchmark = new SearchPerformanceBenchmark();

        try {
            benchmark.setup();
            System.out.println("=".repeat(60) + "\n");

            benchmark.benchmarkTermQuery();
            benchmark.benchmarkBooleanQuery();
            benchmark.benchmarkRangeQuery();
            benchmark.benchmarkPagination();
            benchmark.benchmarkSorting();
            benchmark.benchmarkResultSize();
            benchmark.performanceSummary();

            System.out.println("\n" + "=".repeat(60));
            System.out.println("벤치마크 완료!");

            benchmark.cleanup();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
