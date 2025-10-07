package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.DoublePoint;
import org.apache.lucene.document.IntPoint;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Paths;

/**
 * 고급 쿼리 예제
 * - BooleanQuery: 여러 쿼리 조합
 * - PhraseQuery: 구문 검색
 * - FuzzyQuery: 유사 검색 (오타 허용)
 * - WildcardQuery: 와일드카드 검색
 * - RangeQuery: 범위 검색
 */
public class AdvancedQueryExample {

    private final String indexPath;

    public AdvancedQueryExample(String indexPath) {
        this.indexPath = indexPath;
    }

    /**
     * 1. BooleanQuery: AND, OR, NOT 조합
     */
    public void booleanQueryExample() throws IOException {
        System.out.println("=== BooleanQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // MUST (AND): "java"와 "programming" 둘 다 포함
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST);
            builder.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);

            Query query = builder.build();
            System.out.println("쿼리: " + query);
            printSearchResults(searcher, query, 5);

            // SHOULD (OR): "java" 또는 "algorithm" 포함
            builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.SHOULD);
            builder.add(new TermQuery(new Term("content", "algorithm")), BooleanClause.Occur.SHOULD);

            query = builder.build();
            System.out.println("\n쿼리: " + query);
            printSearchResults(searcher, query, 5);

            // MUST_NOT: "programming" 포함하지만 "java" 제외
            builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);
            builder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST_NOT);

            query = builder.build();
            System.out.println("\n쿼리: " + query);
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 2. PhraseQuery: 구문 검색 (단어 순서 중요)
     */
    public void phraseQueryExample() throws IOException {
        System.out.println("\n=== PhraseQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 정확한 구문 검색
            PhraseQuery query = new PhraseQuery("content", "data", "structures");
            System.out.println("쿼리: " + query);
            printSearchResults(searcher, query, 5);

            // Slop: 단어 사이 거리 허용
            PhraseQuery.Builder builder = new PhraseQuery.Builder();
            builder.add(new Term("content", "database"));
            builder.add(new Term("content", "systems"));
            builder.setSlop(2); // 2단어 거리까지 허용

            query = builder.build();
            System.out.println("\n쿼리 (slop=2): " + query);
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 3. FuzzyQuery: 유사 검색 (오타 허용)
     */
    public void fuzzyQueryExample() throws IOException {
        System.out.println("\n=== FuzzyQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "algorithm"의 유사 단어 검색 (최대 편집 거리 2)
            FuzzyQuery query = new FuzzyQuery(new Term("content", "algoritm"), 2);
            System.out.println("쿼리: " + query);
            printSearchResults(searcher, query, 5);

            // "programming"의 유사 단어 검색
            query = new FuzzyQuery(new Term("content", "programing"), 1);
            System.out.println("\n쿼리: " + query);
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 4. WildcardQuery: 와일드카드 검색
     */
    public void wildcardQueryExample() throws IOException {
        System.out.println("\n=== WildcardQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // * : 0개 이상의 문자
            WildcardQuery query = new WildcardQuery(new Term("content", "prog*"));
            System.out.println("쿼리: " + query);
            printSearchResults(searcher, query, 5);

            // ? : 정확히 1개의 문자
            query = new WildcardQuery(new Term("content", "dat?"));
            System.out.println("\n쿼리: " + query);
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 5. RangeQuery: 범위 검색
     */
    public void rangeQueryExample() throws IOException {
        System.out.println("\n=== RangeQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 출판 연도 범위 검색 (2010 ~ 2020)
            Query query = IntPoint.newRangeQuery("year", 2010, 2020);
            System.out.println("쿼리: year [2010 TO 2020]");
            printSearchResults(searcher, query, 10);

            // 가격 범위 검색 ($40 ~ $80)
            query = DoublePoint.newRangeQuery("price", 40.0, 80.0);
            System.out.println("\n쿼리: price [40.0 TO 80.0]");
            printSearchResults(searcher, query, 10);
        }
    }

    /**
     * 6. 복합 쿼리: Boolean + Range + Term
     */
    public void complexQueryExample() throws IOException {
        System.out.println("\n=== 복합 쿼리 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "programming" 카테고리 + 2015년 이후 + 가격 $50 이하
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("category", "programming")), BooleanClause.Occur.MUST);
            builder.add(IntPoint.newRangeQuery("year", 2015, Integer.MAX_VALUE), BooleanClause.Occur.MUST);
            builder.add(DoublePoint.newRangeQuery("price", 0.0, 50.0), BooleanClause.Occur.MUST);

            Query query = builder.build();
            System.out.println("쿼리: category=programming AND year>=2015 AND price<=50.0");
            printSearchResults(searcher, query, 10);
        }
    }

    /**
     * 검색 결과 출력 헬퍼 메서드
     */
    private void printSearchResults(IndexSearcher searcher, Query query, int maxHits) throws IOException {
        TopDocs topDocs = searcher.search(query, maxHits);
        System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document doc = searcher.doc(scoreDoc.doc);
            System.out.println("  제목: " + doc.get("title"));
            System.out.println("  저자: " + doc.get("author"));
            System.out.println("  카테고리: " + doc.get("category"));
            System.out.println("  연도: " + doc.get("year"));
            System.out.println("  가격: $" + doc.get("price"));
            System.out.println("  스코어: " + scoreDoc.score);
            System.out.println();
        }
    }

    public static void main(String[] args) {
        String indexPath = "lucene-index";
        AdvancedQueryExample example = new AdvancedQueryExample(indexPath);

        try {
            // 먼저 색인 생성
            System.out.println("=== 색인 생성 중... ===\n");
            com.tonutoz.lucene.index.FileSystemIndexer indexer =
                new com.tonutoz.lucene.index.FileSystemIndexer(indexPath);
            indexer.indexDocuments();
            indexer.close();
            System.out.println("색인 생성 완료!\n");
            System.out.println("=".repeat(60) + "\n");

            // 다양한 쿼리 예제 실행
            example.booleanQueryExample();
            System.out.println("\n" + "=".repeat(60));

            example.phraseQueryExample();
            System.out.println("\n" + "=".repeat(60));

            example.fuzzyQueryExample();
            System.out.println("\n" + "=".repeat(60));

            example.wildcardQueryExample();
            System.out.println("\n" + "=".repeat(60));

            example.rangeQueryExample();
            System.out.println("\n" + "=".repeat(60));

            example.complexQueryExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
