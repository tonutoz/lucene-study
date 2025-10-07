package com.tonutoz.lucene.search;

import com.tonutoz.lucene.index.SimpleIndexer;
import org.apache.lucene.document.Document;
import org.apache.lucene.queryparser.classic.ParseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimpleSearcherTest {

    private SimpleIndexer indexer;
    private SimpleSearcher searcher;

    @BeforeEach
    void setUp() throws IOException {
        indexer = new SimpleIndexer();

        // 테스트 데이터 색인
        String[][] documents = {
            {"Lucene Guide", "Apache Lucene is a search library"},
            {"Java Tutorial", "Java is a programming language"},
            {"Search Engines", "Search engines help find information"}
        };
        indexer.indexDocuments(documents);

        searcher = new SimpleSearcher(indexer.getDirectory());
    }

    @AfterEach
    void tearDown() throws IOException {
        if (searcher != null) {
            searcher.close();
        }
        if (indexer != null) {
            indexer.close();
        }
    }

    @Test
    void testSearch() throws IOException, ParseException {
        // When
        List<Document> results = searcher.search("content", "lucene", 10);

        // Then
        assertFalse(results.isEmpty(), "검색 결과가 있어야 합니다");
        assertEquals("Lucene Guide", results.get(0).get("title"));
    }

    @Test
    void testSearchWithScore() throws IOException, ParseException {
        // When
        SimpleSearcher.SearchResult[] results =
            searcher.searchWithScore("content", "search", 10);

        // Then
        assertTrue(results.length > 0, "검색 결과가 있어야 합니다");
        assertTrue(results[0].getScore() > 0, "스코어는 0보다 커야 합니다");
    }

    @Test
    void testSearchNoResults() throws IOException, ParseException {
        // When
        List<Document> results = searcher.search("content", "nonexistent", 10);

        // Then
        assertTrue(results.isEmpty(), "검색 결과가 없어야 합니다");
    }
}
