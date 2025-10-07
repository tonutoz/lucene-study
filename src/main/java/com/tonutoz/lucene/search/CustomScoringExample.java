package com.tonutoz.lucene.search;

import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.queries.function.FunctionScoreQuery;
import org.apache.lucene.search.*;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.ClassicSimilarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Paths;

/**
 * 커스텀 스코어링 예제
 * - Similarity 변경 (BM25, Classic TF-IDF)
 * - BoostQuery: 특정 쿼리 가중치 조정
 * - FunctionScoreQuery: 필드 값 기반 스코어 조정
 */
public class CustomScoringExample {

    private final String indexPath;

    public CustomScoringExample(String indexPath) {
        this.indexPath = indexPath;
    }

    /**
     * 1. 기본 검색 (BM25 Similarity)
     */
    public void defaultSearchExample() throws IOException {
        System.out.println("=== 기본 검색 (BM25) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            // 기본값: BM25Similarity
            searcher.setSimilarity(new BM25Similarity());

            Query query = new TermQuery(new Term("content", "programming"));
            System.out.println("Similarity: BM25");
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 2. Classic TF-IDF Similarity
     */
    public void classicSimilarityExample() throws IOException {
        System.out.println("\n=== Classic TF-IDF Similarity ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new ClassicSimilarity());

            Query query = new TermQuery(new Term("content", "programming"));
            System.out.println("Similarity: Classic TF-IDF");
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 3. BoostQuery: 특정 쿼리의 가중치 증가
     */
    public void boostQueryExample() throws IOException {
        System.out.println("\n=== BoostQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "java" 또는 "algorithm" 검색, "java"에 2배 가중치
            BooleanQuery.Builder builder = new BooleanQuery.Builder();

            Query javaQuery = new TermQuery(new Term("content", "java"));
            Query boostedJavaQuery = new BoostQuery(javaQuery, 2.0f); // 2배 부스트

            Query algorithmQuery = new TermQuery(new Term("content", "algorithm"));

            builder.add(boostedJavaQuery, BooleanClause.Occur.SHOULD);
            builder.add(algorithmQuery, BooleanClause.Occur.SHOULD);

            Query query = builder.build();
            System.out.println("쿼리: java^2.0 OR algorithm");
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 4. 필드 부스팅: 제목이 내용보다 중요
     */
    public void fieldBoostExample() throws IOException {
        System.out.println("\n=== 필드 부스팅 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 제목에서 "algorithm"을 찾으면 5배 가중치
            Query titleQuery = new BoostQuery(
                new TermQuery(new Term("title", "algorithm")), 5.0f
            );

            // 내용에서 "algorithm" 찾기 (기본 가중치)
            Query contentQuery = new TermQuery(new Term("content", "algorithm"));

            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(titleQuery, BooleanClause.Occur.SHOULD);
            builder.add(contentQuery, BooleanClause.Occur.SHOULD);

            Query query = builder.build();
            System.out.println("쿼리: title:algorithm^5.0 OR content:algorithm");
            printSearchResults(searcher, query, 5);
        }
    }

    /**
     * 5. FunctionScoreQuery: rating 값으로 스코어 조정
     */
    public void functionScoreExample() throws IOException {
        System.out.println("\n=== FunctionScoreQuery 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 기본 쿼리
            Query baseQuery = new TermQuery(new Term("content", "programming"));

            // rating 값을 스코어에 반영
            Query functionQuery = FunctionScoreQuery.boostByValue(
                baseQuery,
                DoubleValuesSource.fromLongField("rating")
            );

            System.out.println("쿼리: programming (rating으로 부스트)");
            System.out.println("높은 rating을 가진 문서가 상위에 노출됩니다.\n");
            printSearchResults(searcher, functionQuery, 5);
        }
    }

    /**
     * 6. 복합 스코어링: 검색 관련성 + rating + 최신성
     */
    public void complexScoringExample() throws IOException {
        System.out.println("\n=== 복합 스코어링 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 1. 기본 검색 쿼리
            Query baseQuery = new TermQuery(new Term("category", "programming"));

            // 2. rating 값으로 부스팅
            Query ratingBoosted = FunctionScoreQuery.boostByValue(
                baseQuery,
                DoubleValuesSource.fromLongField("rating")
            );

            System.out.println("쿼리: category=programming (rating으로 정렬)");
            printSearchResults(searcher, ratingBoosted, 5);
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
            System.out.println("  카테고리: " + doc.get("category"));
            System.out.println("  연도: " + doc.get("year"));
            System.out.println("  검색 스코어: " + scoreDoc.score);
            System.out.println();
        }
    }

    public static void main(String[] args) {
        String indexPath = "lucene-index";
        CustomScoringExample example = new CustomScoringExample(indexPath);

        try {
            // 색인이 없으면 생성
            System.out.println("=== 색인 확인 중... ===\n");
            com.tonutoz.lucene.index.FileSystemIndexer indexer =
                new com.tonutoz.lucene.index.FileSystemIndexer(indexPath);
            indexer.indexDocuments();
            indexer.close();
            System.out.println("색인 준비 완료!\n");
            System.out.println("=".repeat(60) + "\n");

            // 다양한 스코어링 예제
            example.defaultSearchExample();
            System.out.println("=".repeat(60));

            example.classicSimilarityExample();
            System.out.println("=".repeat(60));

            example.boostQueryExample();
            System.out.println("=".repeat(60));

            example.fieldBoostExample();
            System.out.println("=".repeat(60));

            example.functionScoreExample();
            System.out.println("=".repeat(60));

            example.complexScoringExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
