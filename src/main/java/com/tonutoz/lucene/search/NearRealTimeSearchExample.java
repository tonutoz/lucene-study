package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.ByteBuffersDirectory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Near Real-Time (NRT) 검색 예제
 * SearcherManager를 사용하여 실시간으로 색인 변경사항을 검색에 반영
 */
public class NearRealTimeSearchExample {

    private final Directory directory;
    private final StandardAnalyzer analyzer;
    private IndexWriter indexWriter;
    private SearcherManager searcherManager;

    public NearRealTimeSearchExample() throws IOException {
        this.directory = new ByteBuffersDirectory();
        this.analyzer = new StandardAnalyzer();
    }

    /**
     * 초기화: IndexWriter와 SearcherManager 생성
     */
    public void initialize() throws IOException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        indexWriter = new IndexWriter(directory, config);

        // SearcherManager 생성 (NRT 검색 지원)
        searcherManager = new SearcherManager(indexWriter, new SearcherFactory());
    }

    /**
     * 문서 추가
     */
    public void addDocument(String title, String content) throws IOException {
        Document doc = new Document();
        doc.add(new TextField("title", title, Field.Store.YES));
        doc.add(new TextField("content", content, Field.Store.YES));
        indexWriter.addDocument(doc);
        indexWriter.commit(); // 변경사항을 디스크에 커밋
    }

    /**
     * 문서 검색 (NRT)
     */
    public void search(String fieldName, String queryText) throws IOException {
        // SearcherManager를 통해 최신 IndexSearcher 획득
        searcherManager.maybeRefresh(); // 변경사항이 있으면 리프레시

        IndexSearcher searcher = searcherManager.acquire();
        try {
            Query query = new TermQuery(new Term(fieldName, queryText));
            TopDocs topDocs = searcher.search(query, 10);

            System.out.println("검색어: \"" + queryText + "\" (총 " + topDocs.totalHits + "개)");
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("  - " + doc.get("title") + ": " + doc.get("content"));
            }
            System.out.println();
        } finally {
            searcherManager.release(searcher); // 반드시 release 필요!
        }
    }

    /**
     * 문서 삭제
     */
    public void deleteDocument(String fieldName, String value) throws IOException {
        indexWriter.deleteDocuments(new Term(fieldName, value));
        indexWriter.commit();
    }

    /**
     * 문서 업데이트
     */
    public void updateDocument(String title, String newContent) throws IOException {
        Term term = new Term("title", title);
        Document doc = new Document();
        doc.add(new TextField("title", title, Field.Store.YES));
        doc.add(new TextField("content", newContent, Field.Store.YES));
        indexWriter.updateDocument(term, doc);
        indexWriter.commit();
    }

    /**
     * 종료
     */
    public void close() throws IOException {
        if (searcherManager != null) {
            searcherManager.close();
        }
        if (indexWriter != null) {
            indexWriter.close();
        }
        directory.close();
        analyzer.close();
    }

    /**
     * 1. 기본 NRT 검색 예제
     */
    public static void basicNRTExample() throws IOException, InterruptedException {
        System.out.println("=== 기본 NRT 검색 예제 ===\n");

        NearRealTimeSearchExample nrt = new NearRealTimeSearchExample();
        nrt.initialize();

        // 초기 문서 추가
        System.out.println("[1] 문서 3개 추가");
        nrt.addDocument("Doc1", "lucene search engine");
        nrt.addDocument("Doc2", "java programming language");
        nrt.addDocument("Doc3", "lucene indexing tutorial");

        // 검색 1
        System.out.println("\n[2] 'lucene' 검색:");
        nrt.search("content", "lucene");

        // 추가 문서 색인
        System.out.println("[3] 문서 1개 추가");
        nrt.addDocument("Doc4", "lucene query parser");

        // 검색 2 (NRT - 즉시 반영)
        System.out.println("\n[4] 'lucene' 재검색 (NRT):");
        nrt.search("content", "lucene");

        nrt.close();
    }

    /**
     * 2. 문서 삭제 및 업데이트
     */
    public static void updateDeleteExample() throws IOException {
        System.out.println("\n=== 문서 삭제 및 업데이트 예제 ===\n");

        NearRealTimeSearchExample nrt = new NearRealTimeSearchExample();
        nrt.initialize();

        // 초기 문서
        System.out.println("[1] 문서 3개 추가");
        nrt.addDocument("Book1", "java programming tutorial");
        nrt.addDocument("Book2", "python programming guide");
        nrt.addDocument("Book3", "java design patterns");

        System.out.println("\n[2] 'programming' 검색:");
        nrt.search("content", "programming");

        // 문서 삭제
        System.out.println("[3] 'Book2' 삭제");
        nrt.deleteDocument("title", "Book2");

        System.out.println("\n[4] 'programming' 재검색:");
        nrt.search("content", "programming");

        // 문서 업데이트
        System.out.println("[5] 'Book1' 업데이트");
        nrt.updateDocument("Book1", "java advanced programming");

        System.out.println("\n[6] 'programming' 재검색:");
        nrt.search("content", "programming");

        nrt.close();
    }

    /**
     * 3. 자동 리프레시 스레드
     */
    public static void autoRefreshExample() throws IOException, InterruptedException {
        System.out.println("\n=== 자동 리프레시 예제 ===\n");

        NearRealTimeSearchExample nrt = new NearRealTimeSearchExample();
        nrt.initialize();

        // 백그라운드에서 주기적으로 리프레시하는 스레드
        Thread refreshThread = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(1000); // 1초마다
                    nrt.searcherManager.maybeRefresh();
                }
            } catch (InterruptedException | IOException e) {
                Thread.currentThread().interrupt();
            }
        });
        refreshThread.setDaemon(true);
        refreshThread.start();

        System.out.println("[1] 초기 문서 추가");
        nrt.addDocument("Item1", "laptop computer");
        nrt.addDocument("Item2", "desktop computer");

        System.out.println("\n[2] 'computer' 검색:");
        nrt.search("content", "computer");

        // 1초 대기
        System.out.println("[3] 1초 후 문서 추가...");
        TimeUnit.SECONDS.sleep(1);
        nrt.addDocument("Item3", "tablet computer");

        System.out.println("\n[4] 'computer' 재검색 (자동 리프레시됨):");
        nrt.search("content", "computer");

        refreshThread.interrupt();
        nrt.close();
    }

    /**
     * 4. 성능 비교: NRT vs 전통적 방식
     */
    public static void performanceComparisonExample() throws IOException {
        System.out.println("\n=== 성능 비교: NRT vs 전통적 방식 ===\n");

        // 전통적 방식 (IndexReader 매번 재생성)
        Directory dir1 = new ByteBuffersDirectory();
        StandardAnalyzer analyzer1 = new StandardAnalyzer();
        IndexWriter writer1 = new IndexWriter(dir1, new IndexWriterConfig(analyzer1));

        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 100; i++) {
            Document doc = new Document();
            doc.add(new TextField("content", "document " + i, Field.Store.YES));
            writer1.addDocument(doc);
            writer1.commit();

            // 매번 DirectoryReader 재생성 (비효율적)
            try (DirectoryReader reader = DirectoryReader.open(dir1)) {
                IndexSearcher searcher = new IndexSearcher(reader);
                searcher.search(new TermQuery(new Term("content", "document")), 10);
            }
        }
        long traditionalTime = System.currentTimeMillis() - startTime;
        System.out.println("전통적 방식: " + traditionalTime + "ms");

        writer1.close();
        dir1.close();
        analyzer1.close();

        // NRT 방식 (SearcherManager 사용)
        Directory dir2 = new ByteBuffersDirectory();
        StandardAnalyzer analyzer2 = new StandardAnalyzer();
        IndexWriter writer2 = new IndexWriter(dir2, new IndexWriterConfig(analyzer2));
        SearcherManager manager = new SearcherManager(writer2, new SearcherFactory());

        startTime = System.currentTimeMillis();
        for (int i = 0; i < 100; i++) {
            Document doc = new Document();
            doc.add(new TextField("content", "document " + i, Field.Store.YES));
            writer2.addDocument(doc);
            writer2.commit();

            // SearcherManager로 효율적으로 검색
            manager.maybeRefresh();
            IndexSearcher searcher = manager.acquire();
            try {
                searcher.search(new TermQuery(new Term("content", "document")), 10);
            } finally {
                manager.release(searcher);
            }
        }
        long nrtTime = System.currentTimeMillis() - startTime;
        System.out.println("NRT 방식: " + nrtTime + "ms");

        System.out.println("\n성능 향상: " + (traditionalTime - nrtTime) + "ms 빠름");
        System.out.println("비율: " + String.format("%.2f", (double) traditionalTime / nrtTime) + "x");

        manager.close();
        writer2.close();
        dir2.close();
        analyzer2.close();
    }

    public static void main(String[] args) {
        try {
            basicNRTExample();
            System.out.println("\n" + "=".repeat(60));

            updateDeleteExample();
            System.out.println("\n" + "=".repeat(60));

            autoRefreshExample();
            System.out.println("\n" + "=".repeat(60));

            performanceComparisonExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
