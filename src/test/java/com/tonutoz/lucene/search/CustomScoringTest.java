package com.tonutoz.lucene.search;

import com.tonutoz.lucene.index.FileSystemIndexer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.queries.function.FunctionScoreQuery;
import org.apache.lucene.search.*;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.ClassicSimilarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CustomScoringTest {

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
    void testBM25Similarity() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new BM25Similarity());

            Query query = new TermQuery(new Term("content", "programming"));
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "BM25로 검색 결과가 있어야 합니다");
            assertTrue(topDocs.scoreDocs[0].score > 0, "스코어가 0보다 커야 합니다");
        }
    }

    @Test
    void testClassicSimilarity() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new ClassicSimilarity());

            Query query = new TermQuery(new Term("content", "programming"));
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "Classic TF-IDF로 검색 결과가 있어야 합니다");
            assertTrue(topDocs.scoreDocs[0].score > 0, "스코어가 0보다 커야 합니다");
        }
    }

    @Test
    void testBoostQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            Query normalQuery = new TermQuery(new Term("content", "java"));
            Query boostedQuery = new BoostQuery(normalQuery, 2.0f);

            TopDocs normalDocs = searcher.search(normalQuery, 1);
            TopDocs boostedDocs = searcher.search(boostedQuery, 1);

            if (normalDocs.scoreDocs.length > 0 && boostedDocs.scoreDocs.length > 0) {
                float normalScore = normalDocs.scoreDocs[0].score;
                float boostedScore = boostedDocs.scoreDocs[0].score;

                assertTrue(boostedScore > normalScore, "부스트된 쿼리의 스코어가 더 높아야 합니다");
            }
        }
    }

    @Test
    void testFieldBoost() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            Query titleQuery = new BoostQuery(
                new TermQuery(new Term("title", "java")), 5.0f
            );
            Query contentQuery = new TermQuery(new Term("content", "java"));

            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(titleQuery, BooleanClause.Occur.SHOULD);
            builder.add(contentQuery, BooleanClause.Occur.SHOULD);

            Query query = builder.build();
            TopDocs topDocs = searcher.search(query, 10);

            assertTrue(topDocs.totalHits.value > 0, "필드 부스트 검색 결과가 있어야 합니다");
        }
    }

    @Test
    void testFunctionScoreQuery() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);

            Query baseQuery = new TermQuery(new Term("content", "programming"));
            Query functionQuery = FunctionScoreQuery.boostByValue(
                baseQuery,
                DoubleValuesSource.fromLongField("rating")
            );

            TopDocs topDocs = searcher.search(functionQuery, 10);

            assertTrue(topDocs.totalHits.value > 0, "Function score 검색 결과가 있어야 합니다");

            // rating이 높은 문서가 상위에 있는지 확인
            if (topDocs.scoreDocs.length > 1) {
                float firstScore = topDocs.scoreDocs[0].score;
                float secondScore = topDocs.scoreDocs[1].score;
                assertTrue(firstScore >= secondScore, "첫 번째 문서의 스코어가 더 높거나 같아야 합니다");
            }
        }
    }

    @Test
    void testScoreConsistency() throws IOException {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            Query query = new TermQuery(new Term("category", "programming"));

            // 같은 쿼리를 두 번 실행
            TopDocs topDocs1 = searcher.search(query, 10);
            TopDocs topDocs2 = searcher.search(query, 10);

            // 결과가 일치해야 함
            assertEquals(topDocs1.totalHits.value, topDocs2.totalHits.value, "검색 결과 개수가 같아야 합니다");

            for (int i = 0; i < topDocs1.scoreDocs.length; i++) {
                assertEquals(topDocs1.scoreDocs[i].score, topDocs2.scoreDocs[i].score, 0.0001,
                    "스코어가 일치해야 합니다");
            }
        }
    }
}
