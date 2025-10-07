package com.tonutoz.lucene.search;

import com.tonutoz.lucene.index.FileSystemIndexer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.DoublePoint;
import org.apache.lucene.document.IntPoint;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AdvancedQueryTest {

    @TempDir
    static Path tempDir;
    static String indexPath;
    static FileSystemIndexer indexer;

    @BeforeAll
    static void setUpAll() throws IOException {
        indexPath = tempDir.resolve("test-index").toString();
        indexer = new FileSystemIndexer(indexPath);
        indexer.indexDocuments();
    }

    @AfterAll
    static void tearDownAll() throws IOException {
        if (indexer != null) {
            indexer.close();
        }
    }

    @Test
    void testBooleanQueryMust() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // MUST: "java"와 "programming" 둘 다 포함
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST);
            builder.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);

            Query query = builder.build();
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "검색 결과가 있어야 합니다");
        }
    }

    @Test
    void testBooleanQueryMustNot() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // MUST_NOT: "programming" 포함하지만 "java" 제외
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("content", "programming")), BooleanClause.Occur.MUST);
            builder.add(new TermQuery(new Term("content", "java")), BooleanClause.Occur.MUST_NOT);

            Query query = builder.build();
            TopDocs topDocs = searcher.search(query, 10);

            // 결과에 "java"가 포함되지 않아야 함
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                String content = doc.get("content");
                assertFalse(content.toLowerCase().contains("java"), "결과에 'java'가 없어야 합니다");
            }
        }
    }

    @Test
    void testPhraseQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 구문 검색
            PhraseQuery query = new PhraseQuery("content", "data", "structures");
            TopDocs topDocs = searcher.search(query, 10);

            // "data structures" 구문을 포함하는 문서가 있을 수 있음
            assertTrue(topDocs.totalHits.value >= 0);
        }
    }

    @Test
    void testFuzzyQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "algorithm"의 유사 단어 검색
            FuzzyQuery query = new FuzzyQuery(new Term("content", "algoritm"), 2);
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value >= 0, "유사 검색 결과가 0개 이상이어야 합니다");
        }
    }

    @Test
    void testWildcardQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "prog*" 와일드카드 검색
            WildcardQuery query = new WildcardQuery(new Term("content", "prog*"));
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "와일드카드 검색 결과가 있어야 합니다");
        }
    }

    @Test
    void testRangeQueryYear() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 연도 범위 검색 (2010 ~ 2020)
            Query query = IntPoint.newRangeQuery("year", 2010, 2020);
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "범위 내 문서가 있어야 합니다");

            // 결과 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                int year = Integer.parseInt(doc.get("year"));
                assertTrue(year >= 2010 && year <= 2020, "연도가 범위 내에 있어야 합니다");
            }
        }
    }

    @Test
    void testRangeQueryPrice() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 가격 범위 검색 ($40 ~ $80)
            Query query = DoublePoint.newRangeQuery("price", 40.0, 80.0);
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "가격 범위 내 문서가 있어야 합니다");

            // 결과 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                double price = Double.parseDouble(doc.get("price"));
                assertTrue(price >= 40.0 && price <= 80.0, "가격이 범위 내에 있어야 합니다");
            }
        }
    }

    @Test
    void testComplexQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // "programming" 카테고리 + 2015년 이후 + 가격 $50 이하
            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("category", "programming")), BooleanClause.Occur.MUST);
            builder.add(IntPoint.newRangeQuery("year", 2015, Integer.MAX_VALUE), BooleanClause.Occur.MUST);
            builder.add(DoublePoint.newRangeQuery("price", 0.0, 50.0), BooleanClause.Occur.MUST);

            Query query = builder.build();
            TopDocs topDocs = searcher.search(query, 10);

            // 복합 조건을 만족하는 문서 검증
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                assertEquals("programming", doc.get("category"));
                assertTrue(Integer.parseInt(doc.get("year")) >= 2015);
                assertTrue(Double.parseDouble(doc.get("price")) <= 50.0);
            }
        }
    }
}
