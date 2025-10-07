package com.tonutoz.lucene.example;

import com.tonutoz.lucene.index.SimpleIndexer;
import com.tonutoz.lucene.search.SimpleSearcher;
import org.apache.lucene.document.Document;

import java.util.List;

/**
 * Lucene 기본 사용 예제
 */
public class BasicLuceneExample {

    public static void main(String[] args) {
        try {
            // 1. 색인 생성
            System.out.println("=== 색인 생성 ===");
            SimpleIndexer indexer = new SimpleIndexer();

            String[][] documents = {
                {"Lucene Tutorial", "Apache Lucene is a high-performance, full-featured text search engine library."},
                {"Java Programming", "Java is a popular programming language for building enterprise applications."},
                {"Search Engine", "A search engine is an information retrieval system designed to help find information."},
                {"Apache Software", "Apache Software Foundation develops open source software projects."}
            };

            indexer.indexDocuments(documents);
            System.out.println("총 " + documents.length + "개의 문서 색인 완료\n");

            // 2. 검색 수행
            System.out.println("=== 검색 수행 ===");
            SimpleSearcher searcher = new SimpleSearcher(indexer.getDirectory());

            // content 필드에서 "lucene" 검색
            String query = "lucene";
            System.out.println("검색어: " + query);
            List<Document> results = searcher.search("content", query, 10);

            System.out.println("검색 결과: " + results.size() + "개\n");
            for (Document doc : results) {
                System.out.println("제목: " + doc.get("title"));
                System.out.println("내용: " + doc.get("content"));
                System.out.println("---");
            }

            // 3. 스코어와 함께 검색
            System.out.println("\n=== 스코어와 함께 검색 ===");
            query = "apache";
            System.out.println("검색어: " + query);
            SimpleSearcher.SearchResult[] scoredResults =
                searcher.searchWithScore("content", query, 10);

            for (SimpleSearcher.SearchResult result : scoredResults) {
                System.out.println("제목: " + result.getDocument().get("title"));
                System.out.println("스코어: " + result.getScore());
                System.out.println("---");
            }

            // 정리
            searcher.close();
            indexer.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
