package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class NearRealTimeSearchTest {

    private Directory directory;
    private StandardAnalyzer analyzer;
    private IndexWriter indexWriter;
    private SearcherManager searcherManager;

    @BeforeEach
    void setUp() throws IOException {
        directory = new ByteBuffersDirectory();
        analyzer = new StandardAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        indexWriter = new IndexWriter(directory, config);
        searcherManager = new SearcherManager(indexWriter, new SearcherFactory());
    }

    @AfterEach
    void tearDown() throws IOException {
        if (searcherManager != null) searcherManager.close();
        if (indexWriter != null) indexWriter.close();
        if (directory != null) directory.close();
        if (analyzer != null) analyzer.close();
    }

    private void addDocument(String title, String content) throws IOException {
        Document doc = new Document();
        doc.add(new TextField("title", title, Field.Store.YES));
        doc.add(new TextField("content", content, Field.Store.YES));
        indexWriter.addDocument(doc);
        indexWriter.commit();
    }

    private int search(String fieldName, String queryText) throws IOException {
        searcherManager.maybeRefresh();
        IndexSearcher searcher = searcherManager.acquire();
        try {
            Query query = new TermQuery(new Term(fieldName, queryText));
            TopDocs topDocs = searcher.search(query, 10);
            return (int) topDocs.totalHits.value;
        } finally {
            searcherManager.release(searcher);
        }
    }

    @Test
    void testBasicNRTSearch() throws IOException {
        // 초기 문서 추가
        addDocument("Doc1", "lucene search");

        // 검색
        int count = search("content", "lucene");
        assertEquals(1, count, "1개의 문서가 검색되어야 합니다");

        // 추가 문서 색인
        addDocument("Doc2", "lucene indexing");

        // NRT 검색 (즉시 반영)
        count = search("content", "lucene");
        assertEquals(2, count, "2개의 문서가 검색되어야 합니다");
    }

    @Test
    void testDocumentAddition() throws IOException {
        // 문서가 없을 때
        int count = search("content", "test");
        assertEquals(0, count, "초기에는 문서가 없어야 합니다");

        // 문서 추가
        addDocument("TestDoc", "test content");

        // 추가 후 검색
        count = search("content", "test");
        assertEquals(1, count, "문서가 추가되었어야 합니다");
    }

    @Test
    void testDocumentDeletion() throws IOException {
        // 문서 추가
        addDocument("Doc1", "delete test");
        addDocument("Doc2", "keep this");

        int count = search("content", "delete");
        assertEquals(1, count, "delete를 포함한 문서가 1개 있어야 합니다");

        // 문서 삭제
        indexWriter.deleteDocuments(new Term("content", "delete"));
        indexWriter.commit();

        // 삭제 후 검색
        count = search("content", "delete");
        assertEquals(0, count, "문서가 삭제되었어야 합니다");

        // 다른 문서는 그대로
        count = search("content", "keep");
        assertEquals(1, count, "다른 문서는 유지되어야 합니다");
    }

    @Test
    void testDocumentUpdate() throws IOException {
        // 초기 문서
        addDocument("UpdateDoc", "old content");

        int count = search("content", "old");
        assertTrue(count >= 1, "초기 내용이 검색되어야 합니다");

        // 문서 업데이트
        Term term = new Term("title", "UpdateDoc");
        Document newDoc = new Document();
        newDoc.add(new TextField("title", "UpdateDoc", Field.Store.YES));
        newDoc.add(new TextField("content", "new content", Field.Store.YES));
        indexWriter.updateDocument(term, newDoc);
        indexWriter.commit();

        // 업데이트 후 검색
        count = search("content", "new");
        assertTrue(count >= 1, "새로운 내용이 검색되어야 합니다");
    }

    @Test
    void testMultipleAdditions() throws IOException {
        // 여러 문서 추가
        for (int i = 1; i <= 5; i++) {
            addDocument("Doc" + i, "content number " + i);
        }

        // 모든 문서 검색
        int count = search("content", "content");
        assertEquals(5, count, "5개의 문서가 검색되어야 합니다");
    }

    @Test
    void testSearcherManagerRefresh() throws IOException {
        addDocument("Doc1", "refresh test");

        // 첫 번째 검색
        searcherManager.maybeRefresh();
        IndexSearcher searcher1 = searcherManager.acquire();
        try {
            TopDocs topDocs1 = searcher1.search(new TermQuery(new Term("content", "refresh")), 10);
            assertEquals(1, topDocs1.totalHits.value, "1개의 문서가 있어야 합니다");
        } finally {
            searcherManager.release(searcher1);
        }

        // 문서 추가
        addDocument("Doc2", "refresh test");

        // 리프레시 후 검색
        searcherManager.maybeRefresh();
        IndexSearcher searcher2 = searcherManager.acquire();
        try {
            TopDocs topDocs2 = searcher2.search(new TermQuery(new Term("content", "refresh")), 10);
            assertEquals(2, topDocs2.totalHits.value, "2개의 문서가 있어야 합니다");
        } finally {
            searcherManager.release(searcher2);
        }
    }

    @Test
    void testSearcherAcquireRelease() throws IOException {
        addDocument("Doc1", "test");

        searcherManager.maybeRefresh();

        // Searcher 획득
        IndexSearcher searcher = searcherManager.acquire();
        assertNotNull(searcher, "Searcher가 null이 아니어야 합니다");

        try {
            Query query = new TermQuery(new Term("content", "test"));
            TopDocs topDocs = searcher.search(query, 10);
            assertTrue(topDocs.totalHits.value >= 1, "검색 결과가 있어야 합니다");
        } finally {
            // 반드시 release 호출
            searcherManager.release(searcher);
        }
    }

    @Test
    void testEmptyIndex() throws IOException {
        // 빈 인덱스에서 검색
        int count = search("content", "anything");
        assertEquals(0, count, "빈 인덱스에서는 결과가 없어야 합니다");
    }

    @Test
    void testRapidAdditionsAndSearches() throws IOException {
        // 빠른 추가와 검색
        for (int i = 1; i <= 10; i++) {
            addDocument("RapidDoc" + i, "rapid test");

            // 각 추가 후 즉시 검색
            int count = search("content", "rapid");
            assertEquals(i, count, i + "개의 문서가 검색되어야 합니다");
        }
    }
}
