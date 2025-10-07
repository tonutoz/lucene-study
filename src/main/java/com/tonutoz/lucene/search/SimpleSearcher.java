package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 간단한 Lucene 검색 예제
 */
public class SimpleSearcher {

    private final Directory directory;
    private final StandardAnalyzer analyzer;

    public SimpleSearcher(Directory directory) {
        this.directory = directory;
        this.analyzer = new StandardAnalyzer();
    }

    /**
     * 특정 필드에서 검색
     */
    public List<Document> search(String field, String queryString, int maxHits)
            throws IOException, ParseException {

        List<Document> results = new ArrayList<>();

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser(field, analyzer);
            Query query = parser.parse(queryString);

            TopDocs topDocs = searcher.search(query, maxHits);

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                results.add(doc);
            }
        }

        return results;
    }

    /**
     * 검색 결과를 스코어와 함께 반환
     */
    public SearchResult[] searchWithScore(String field, String queryString, int maxHits)
            throws IOException, ParseException {

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser(field, analyzer);
            Query query = parser.parse(queryString);

            TopDocs topDocs = searcher.search(query, maxHits);
            SearchResult[] results = new SearchResult[topDocs.scoreDocs.length];

            for (int i = 0; i < topDocs.scoreDocs.length; i++) {
                ScoreDoc scoreDoc = topDocs.scoreDocs[i];
                Document doc = searcher.doc(scoreDoc.doc);
                results[i] = new SearchResult(doc, scoreDoc.score);
            }

            return results;
        }
    }

    public void close() throws IOException {
        analyzer.close();
    }

    /**
     * 검색 결과를 담는 클래스
     */
    public static class SearchResult {
        private final Document document;
        private final float score;

        public SearchResult(Document document, float score) {
            this.document = document;
            this.score = score;
        }

        public Document getDocument() {
            return document;
        }

        public float getScore() {
            return score;
        }
    }
}
