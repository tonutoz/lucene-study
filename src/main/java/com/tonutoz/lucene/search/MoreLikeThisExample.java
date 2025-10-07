package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.queries.mlt.MoreLikeThis;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import java.io.IOException;
import java.io.StringReader;

/**
 * MoreLikeThis 예제
 * 유사 문서 검색 (추천 시스템)
 */
public class MoreLikeThisExample {

    private Directory directory;
    private StandardAnalyzer analyzer;

    public MoreLikeThisExample() throws IOException {
        this.directory = new ByteBuffersDirectory();
        this.analyzer = new StandardAnalyzer();
        indexSampleDocuments();
    }

    /**
     * 샘플 문서 색인
     */
    private void indexSampleDocuments() throws IOException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            String[][] docs = {
                // Java 관련
                {"Java Programming Tutorial", "Learn Java programming with examples, " +
                    "including object-oriented programming, collections, and streams."},
                {"Advanced Java Concepts", "Deep dive into advanced Java topics like " +
                    "concurrency, JVM internals, and performance tuning."},
                {"Java Spring Framework", "Build enterprise applications using Spring Boot, " +
                    "Spring Data, and Spring Security."},

                // Python 관련
                {"Python for Beginners", "Introduction to Python programming language, " +
                    "covering basics, data types, and control structures."},
                {"Python Data Science", "Use Python for data analysis with pandas, numpy, " +
                    "and scikit-learn libraries."},
                {"Django Web Framework", "Build web applications using Django framework " +
                    "with Python."},

                // 데이터베이스 관련
                {"SQL Database Design", "Learn relational database design, normalization, " +
                    "and SQL queries."},
                {"NoSQL Databases", "Introduction to NoSQL databases like MongoDB, " +
                    "Redis, and Cassandra."},
                {"Database Performance Tuning", "Optimize database queries and improve " +
                    "database performance."},

                // 웹 개발
                {"Web Development Basics", "HTML, CSS, and JavaScript fundamentals " +
                    "for web development."},
                {"React Frontend Development", "Build modern user interfaces using React " +
                    "library and hooks."},
                {"Node.js Backend", "Server-side JavaScript with Node.js and Express " +
                    "framework."}
            };

            for (String[] docData : docs) {
                Document doc = new Document();
                doc.add(new TextField("title", docData[0], Field.Store.YES));
                doc.add(new TextField("content", docData[1], Field.Store.YES));
                writer.addDocument(doc);
            }

            writer.commit();
        }
    }

    /**
     * 1. 기본 MoreLikeThis 사용
     */
    public void basicMoreLikeThis() throws IOException {
        System.out.println("=== 기본 MoreLikeThis ===\n");

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            // MoreLikeThis 설정
            MoreLikeThis mlt = new MoreLikeThis(reader);
            mlt.setAnalyzer(analyzer);
            mlt.setFieldNames(new String[]{"content"});
            mlt.setMinTermFreq(1);
            mlt.setMinDocFreq(1);

            // 첫 번째 문서 (Java Programming Tutorial) 기준으로 유사 문서 찾기
            int docId = 0;
            Document sourceDoc = reader.document(docId);

            System.out.println("기준 문서:");
            System.out.println("  제목: " + sourceDoc.get("title"));
            System.out.println("  내용: " + sourceDoc.get("content").substring(0, 80) + "...");
            System.out.println();

            Query query = mlt.like(docId);

            TopDocs topDocs = searcher.search(query, 5);

            System.out.println("유사한 문서 (" + topDocs.totalHits + "개):");
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                if (scoreDoc.doc == docId) continue; // 자기 자신 제외

                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("  - " + doc.get("title"));
                System.out.println("    스코어: " + scoreDoc.score);
            }
        }
    }

    /**
     * 2. 텍스트 기반 MoreLikeThis
     */
    public void textBasedMoreLikeThis() throws IOException {
        System.out.println("\n=== 텍스트 기반 유사 문서 검색 ===\n");

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            MoreLikeThis mlt = new MoreLikeThis(reader);
            mlt.setAnalyzer(analyzer);
            mlt.setFieldNames(new String[]{"content"});
            mlt.setMinTermFreq(1);
            mlt.setMinDocFreq(1);

            // 사용자 입력 텍스트로 유사 문서 검색
            String userText = "I want to learn web development with JavaScript and build " +
                "modern user interfaces";

            System.out.println("입력 텍스트:");
            System.out.println("  \"" + userText + "\"");
            System.out.println();

            Query query = mlt.like("content", new StringReader(userText));

            TopDocs topDocs = searcher.search(query, 5);

            System.out.println("추천 문서 (" + topDocs.totalHits + "개):");
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("  - " + doc.get("title"));
                System.out.println("    스코어: " + scoreDoc.score);
            }
        }
    }

    /**
     * 3. 파라미터 튜닝
     */
    public void tunedMoreLikeThis() throws IOException {
        System.out.println("\n=== 파라미터 튜닝 비교 ===\n");

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            int docId = 0; // Java Programming Tutorial
            Document sourceDoc = reader.document(docId);

            System.out.println("기준 문서: " + sourceDoc.get("title"));
            System.out.println();

            // 기본 설정
            System.out.println("1. 기본 설정:");
            MoreLikeThis mlt1 = new MoreLikeThis(reader);
            mlt1.setAnalyzer(analyzer);
            mlt1.setFieldNames(new String[]{"content"});
            mlt1.setMinTermFreq(1);
            mlt1.setMinDocFreq(1);

            Query query1 = mlt1.like(docId);
            TopDocs topDocs1 = searcher.search(query1, 3);
            printResults(searcher, topDocs1, docId);

            // 엄격한 설정 (더 유사한 문서만)
            System.out.println("\n2. 엄격한 설정 (minTermFreq=2, minDocFreq=2):");
            MoreLikeThis mlt2 = new MoreLikeThis(reader);
            mlt2.setAnalyzer(analyzer);
            mlt2.setFieldNames(new String[]{"content"});
            mlt2.setMinTermFreq(2);
            mlt2.setMinDocFreq(2);
            mlt2.setMaxQueryTerms(20);

            Query query2 = mlt2.like(docId);
            TopDocs topDocs2 = searcher.search(query2, 3);
            printResults(searcher, topDocs2, docId);

            // 느슨한 설정 (더 많은 추천)
            System.out.println("\n3. 느슨한 설정 (minTermFreq=1, maxQueryTerms=50):");
            MoreLikeThis mlt3 = new MoreLikeThis(reader);
            mlt3.setAnalyzer(analyzer);
            mlt3.setFieldNames(new String[]{"content"});
            mlt3.setMinTermFreq(1);
            mlt3.setMinDocFreq(1);
            mlt3.setMaxQueryTerms(50);

            Query query3 = mlt3.like(docId);
            TopDocs topDocs3 = searcher.search(query3, 3);
            printResults(searcher, topDocs3, docId);
        }
    }

    /**
     * 4. 다중 필드 MoreLikeThis
     */
    public void multiFieldMoreLikeThis() throws IOException {
        System.out.println("\n=== 다중 필드 유사 문서 검색 ===\n");

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            MoreLikeThis mlt = new MoreLikeThis(reader);
            mlt.setAnalyzer(analyzer);
            mlt.setFieldNames(new String[]{"title", "content"}); // 제목과 내용 모두 사용
            mlt.setMinTermFreq(1);
            mlt.setMinDocFreq(1);

            int docId = 4; // Python Data Science
            Document sourceDoc = reader.document(docId);

            System.out.println("기준 문서: " + sourceDoc.get("title"));
            System.out.println();

            Query query = mlt.like(docId);

            TopDocs topDocs = searcher.search(query, 5);

            System.out.println("유사한 문서 (제목 + 내용 기반):");
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                if (scoreDoc.doc == docId) continue;

                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("  - " + doc.get("title"));
                System.out.println("    스코어: " + scoreDoc.score);
            }
        }
    }

    /**
     * 5. 추천 시스템 시뮬레이션
     */
    public void recommendationSystem() throws IOException {
        System.out.println("\n=== 추천 시스템 시뮬레이션 ===\n");

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            MoreLikeThis mlt = new MoreLikeThis(reader);
            mlt.setAnalyzer(analyzer);
            mlt.setFieldNames(new String[]{"content"});
            mlt.setMinTermFreq(1);
            mlt.setMinDocFreq(1);
            mlt.setMaxQueryTerms(25);
            mlt.setBoost(true);

            // 사용자가 본 문서들
            int[] viewedDocs = {0, 1}; // Java Programming, Advanced Java

            System.out.println("사용자가 본 문서:");
            for (int docId : viewedDocs) {
                Document doc = reader.document(docId);
                System.out.println("  - " + doc.get("title"));
            }
            System.out.println();

            // 복합 쿼리로 추천 (첫 번째 문서 기준)
            Query query = mlt.like(viewedDocs[0]);

            TopDocs topDocs = searcher.search(query, 5);

            System.out.println("추천 문서:");
            int rank = 1;
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                // 이미 본 문서 제외
                boolean alreadyViewed = false;
                for (int viewed : viewedDocs) {
                    if (scoreDoc.doc == viewed) {
                        alreadyViewed = true;
                        break;
                    }
                }
                if (alreadyViewed) continue;

                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("  " + rank + ". " + doc.get("title"));
                System.out.println("     관련도: " + scoreDoc.score);
                rank++;
            }
        }
    }

    private void printResults(IndexSearcher searcher, TopDocs topDocs, int excludeDocId) throws IOException {
        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            if (scoreDoc.doc == excludeDocId) continue;

            Document doc = searcher.doc(scoreDoc.doc);
            System.out.println("  - " + doc.get("title") + " (스코어: " + scoreDoc.score + ")");
        }
    }

    public void close() throws IOException {
        directory.close();
        analyzer.close();
    }

    public static void main(String[] args) {
        try {
            MoreLikeThisExample example = new MoreLikeThisExample();

            example.basicMoreLikeThis();
            System.out.println("\n" + "=".repeat(60));

            example.textBasedMoreLikeThis();
            System.out.println("\n" + "=".repeat(60));

            example.tunedMoreLikeThis();
            System.out.println("\n" + "=".repeat(60));

            example.multiFieldMoreLikeThis();
            System.out.println("\n" + "=".repeat(60));

            example.recommendationSystem();

            example.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
