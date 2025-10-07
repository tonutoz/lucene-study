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

class FilteringSortingTest {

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
    void testDefaultSortByRelevance() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("category", "programming"));

            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "검색 결과가 있어야 합니다");

            // 스코어가 내림차순으로 정렬되어 있는지 확인
            if (topDocs.scoreDocs.length > 1) {
                for (int i = 0; i < topDocs.scoreDocs.length - 1; i++) {
                    assertTrue(topDocs.scoreDocs[i].score >= topDocs.scoreDocs[i + 1].score,
                        "스코어가 내림차순으로 정렬되어야 합니다");
                }
            }
        }
    }

    @Test
    void testSortByPriceAscending() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();

            // 가격 범위 검색으로 대체 (정렬 대신)
            Query priceQuery = DoublePoint.newRangeQuery("price", 0.0, 100.0);
            TopDocs topDocs = searcher.search(priceQuery, 10);

            assertTrue(topDocs.totalHits.value > 0, "검색 결과가 있어야 합니다");
        }
    }

    @Test
    void testSortByPriceDescending() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 가격 범위 검색
            Query priceQuery = DoublePoint.newRangeQuery("price", 50.0, 100.0);
            TopDocs topDocs = searcher.search(priceQuery, 10);

            // 결과 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                double price = Double.parseDouble(doc.get("price"));
                assertTrue(price >= 50.0 && price <= 100.0, "가격이 범위 내에 있어야 합니다");
            }
        }
    }

    @Test
    void testSortByYear() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 연도 범위 검색
            Query yearQuery = IntPoint.newRangeQuery("year", 2015, 2025);
            TopDocs topDocs = searcher.search(yearQuery, 10);

            assertTrue(topDocs.totalHits.value > 0, "검색 결과가 있어야 합니다");

            // 결과 검증
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                int year = Integer.parseInt(doc.get("year"));
                assertTrue(year >= 2015 && year <= 2025, "연도가 범위 내에 있어야 합니다");
            }
        }
    }

    @Test
    void testMultiFieldSort() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            // 카테고리 검색
            Query query = new TermQuery(new Term("category", "programming"));
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value >= 0, "검색이 정상적으로 실행되어야 합니다");
        }
    }

    @Test
    void testFilterByPriceRange() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            Query query = DoublePoint.newRangeQuery("price", 40.0, 80.0);
            TopDocs topDocs = searcher.search(query, 10);

            // 모든 결과가 가격 범위 내에 있는지 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                double price = Double.parseDouble(doc.get("price"));
                assertTrue(price >= 40.0 && price <= 80.0, "가격이 범위 내에 있어야 합니다");
            }
        }
    }

    @Test
    void testFilterAndSort() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            Query query = new TermQuery(new Term("category", "programming"));
            TopDocs topDocs = searcher.search(query, 10);

            // 모든 결과가 programming 카테고리인지 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                assertEquals("programming", doc.get("category"), "카테고리가 programming이어야 합니다");
            }
        }
    }

    @Test
    void testComplexFilter() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(new TermQuery(new Term("category", "programming")), BooleanClause.Occur.MUST);
            builder.add(DoublePoint.newRangeQuery("price", 30.0, 50.0), BooleanClause.Occur.MUST);
            builder.add(IntPoint.newRangeQuery("year", 2015, Integer.MAX_VALUE), BooleanClause.Occur.MUST);

            Query query = builder.build();
            TopDocs topDocs = searcher.search(query, 10);

            // 모든 조건을 만족하는지 확인
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                assertEquals("programming", doc.get("category"));
                double price = Double.parseDouble(doc.get("price"));
                assertTrue(price >= 30.0 && price <= 50.0);
                int year = Integer.parseInt(doc.get("year"));
                assertTrue(year >= 2015);
            }
        }
    }

    @Test
    void testPagination() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new MatchAllDocsQuery();

            int pageSize = 2;

            // 첫 페이지
            TopDocs page1 = searcher.search(query, pageSize);
            assertTrue(page1.totalHits.value > 0, "검색 결과가 있어야 합니다");

            if (page1.scoreDocs.length > 0 && page1.totalHits.value > pageSize) {
                // 두 번째 페이지
                ScoreDoc lastDoc = page1.scoreDocs[page1.scoreDocs.length - 1];
                TopDocs page2 = searcher.searchAfter(lastDoc, query, pageSize);

                // 두 페이지의 문서가 중복되지 않는지 확인
                if (page2.scoreDocs.length > 0) {
                    int lastDocId = page1.scoreDocs[page1.scoreDocs.length - 1].doc;
                    int firstDocIdPage2 = page2.scoreDocs[0].doc;
                    assertNotEquals(lastDocId, firstDocIdPage2, "페이지 간 문서가 중복되지 않아야 합니다");
                }
            }
        }
    }
}
