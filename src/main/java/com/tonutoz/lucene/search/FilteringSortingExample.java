package com.tonutoz.lucene.search;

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
 * 필터링 및 정렬 예제
 * - 범위 필터링
 * - 다중 조건 필터링
 * - 필드값으로 정렬
 * - 다중 필드 정렬
 */
public class FilteringSortingExample {

    private final String indexPath;

    public FilteringSortingExample(String indexPath) {
        this.indexPath = indexPath;
    }

    /**
     * 1. 기본 정렬 (스코어 내림차순)
     */
    public void defaultSortExample() throws IOException {
        System.out.println("=== 기본 정렬 (스코어 내림차순) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("category", "programming"));

            // 기본: Sort.RELEVANCE (스코어 내림차순)
            TopDocs topDocs = searcher.search(query, 10, Sort.RELEVANCE);
            printResults(searcher, topDocs, "스코어 내림차순");
        }
    }

    /**
     * 2. 가격으로 정렬
     */
    public void sortByPriceExample() throws IOException {
        System.out.println("\n=== 가격으로 정렬 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery(); // 모든 문서

            // 가격 오름차순 정렬
            Sort sortAsc = new Sort(new SortField("price", SortField.Type.DOUBLE, false));
            TopDocs topDocs = searcher.search(query, 10, sortAsc);
            printResults(searcher, topDocs, "가격 오름차순");

            System.out.println("\n" + "-".repeat(50) + "\n");

            // 가격 내림차순 정렬
            Sort sortDesc = new Sort(new SortField("price", SortField.Type.DOUBLE, true));
            topDocs = searcher.search(query, 10, sortDesc);
            printResults(searcher, topDocs, "가격 내림차순");
        }
    }

    /**
     * 3. 연도로 정렬 (최신순)
     */
    public void sortByYearExample() throws IOException {
        System.out.println("\n=== 연도로 정렬 (최신순) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();

            // 연도 내림차순 (최신순)
            Sort sort = new Sort(new SortField("year", SortField.Type.INT, true));
            TopDocs topDocs = searcher.search(query, 10, sort);
            printResults(searcher, topDocs, "연도 내림차순");
        }
    }

    /**
     * 4. Rating으로 정렬
     */
    public void sortByRatingExample() throws IOException {
        System.out.println("\n=== Rating으로 정렬 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();

            // Rating 내림차순 (높은 평점순)
            Sort sort = new Sort(new SortField("rating", SortField.Type.LONG, true));
            TopDocs topDocs = searcher.search(query, 10, sort);
            printResults(searcher, topDocs, "Rating 내림차순");
        }
    }

    /**
     * 5. 다중 필드 정렬 (카테고리 -> 가격)
     */
    public void multiFieldSortExample() throws IOException {
        System.out.println("\n=== 다중 필드 정렬 (카테고리 -> 가격) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();

            // 1차: 카테고리 오름차순, 2차: 가격 오름차순
            Sort sort = new Sort(
                new SortField("category", SortField.Type.STRING, false),
                new SortField("price", SortField.Type.DOUBLE, false)
            );

            TopDocs topDocs = searcher.search(query, 10, sort);
            printResults(searcher, topDocs, "카테고리 오름차순 -> 가격 오름차순");
        }
    }

    /**
     * 6. 필터링: 가격 범위
     */
    public void filterByPriceRangeExample() throws IOException {
        System.out.println("\n=== 가격 범위 필터링 ($40 ~ $80) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 가격 범위 쿼리
            Query query = DoublePoint.newRangeQuery("price", 40.0, 80.0);
            TopDocs topDocs = searcher.search(query, 10);
            printResults(searcher, topDocs, "가격 $40~$80");
        }
    }

    /**
     * 7. 필터링 + 정렬: 특정 카테고리에서 가격순 정렬
     */
    public void filterAndSortExample() throws IOException {
        System.out.println("\n=== 필터링 + 정렬 (programming 카테고리, 가격 오름차순) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 카테고리 필터
            Query query = new TermQuery(new Term("category", "programming"));

            // 가격 오름차순 정렬
            Sort sort = new Sort(new SortField("price", SortField.Type.DOUBLE, false));

            TopDocs topDocs = searcher.search(query, 10, sort);
            printResults(searcher, topDocs, "programming 카테고리, 가격 오름차순");
        }
    }

    /**
     * 8. 복합 필터링: 카테고리 + 가격 범위 + 연도 범위
     */
    public void complexFilterExample() throws IOException {
        System.out.println("\n=== 복합 필터링 (programming, $30~$50, 2015년 이후) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 복합 조건
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("category", "programming")), BooleanClause.Occur.MUST);
            builder.add(DoublePoint.newRangeQuery("price", 30.0, 50.0), BooleanClause.Occur.MUST);
            builder.add(IntPoint.newRangeQuery("year", 2015, Integer.MAX_VALUE), BooleanClause.Occur.MUST);

            Query query = builder.build();

            // Rating 내림차순 정렬
            Sort sort = new Sort(new SortField("rating", SortField.Type.LONG, true));

            TopDocs topDocs = searcher.search(query, 10, sort);
            printResults(searcher, topDocs, "복합 필터 + Rating 정렬");
        }
    }

    /**
     * 9. 페이지네이션 (after를 사용한 다음 페이지)
     */
    public void paginationExample() throws IOException {
        System.out.println("\n=== 페이지네이션 예제 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();
            Sort sort = new Sort(new SortField("year", SortField.Type.INT, true));

            int pageSize = 2;

            // 첫 페이지
            System.out.println("--- 페이지 1 ---");
            TopDocs page1 = searcher.search(query, pageSize, sort);
            printResults(searcher, page1, "페이지 1");

            if (page1.scoreDocs.length > 0) {
                // 두 번째 페이지 (searchAfter 사용)
                System.out.println("\n--- 페이지 2 ---");
                ScoreDoc lastDoc = page1.scoreDocs[page1.scoreDocs.length - 1];
                TopDocs page2 = searcher.searchAfter(lastDoc, query, pageSize, sort);
                printResults(searcher, page2, "페이지 2");
            }
        }
    }

    /**
     * 결과 출력 헬퍼 메서드
     */
    private void printResults(IndexSearcher searcher, TopDocs topDocs, String description) throws IOException {
        System.out.println(description);
        System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document doc = searcher.doc(scoreDoc.doc);
            System.out.println("  제목: " + doc.get("title"));
            System.out.println("  카테고리: " + doc.get("category"));
            System.out.println("  연도: " + doc.get("year"));
            System.out.println("  가격: $" + doc.get("price"));
            System.out.println("  스코어: " + scoreDoc.score);
            System.out.println();
        }
    }

    public static void main(String[] args) {
        String indexPath = "lucene-index";
        FilteringSortingExample example = new FilteringSortingExample(indexPath);

        try {
            // 색인 준비
            System.out.println("=== 색인 준비 중... ===\n");
            com.tonutoz.lucene.index.FileSystemIndexer indexer =
                new com.tonutoz.lucene.index.FileSystemIndexer(indexPath);
            indexer.indexDocuments();
            indexer.close();
            System.out.println("색인 준비 완료!\n");
            System.out.println("=".repeat(60) + "\n");

            // 다양한 예제 실행
            example.defaultSortExample();
            System.out.println("=".repeat(60));

            example.sortByPriceExample();
            System.out.println("=".repeat(60));

            example.sortByYearExample();
            System.out.println("=".repeat(60));

            example.sortByRatingExample();
            System.out.println("=".repeat(60));

            example.multiFieldSortExample();
            System.out.println("=".repeat(60));

            example.filterByPriceRangeExample();
            System.out.println("=".repeat(60));

            example.filterAndSortExample();
            System.out.println("=".repeat(60));

            example.complexFilterExample();
            System.out.println("=".repeat(60));

            example.paginationExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
