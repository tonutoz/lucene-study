package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.search.highlight.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Paths;

/**
 * 하이라이팅 예제
 * 검색 결과에서 검색어를 강조 표시
 */
public class HighlightingExample {

    private final String indexPath;
    private final Analyzer analyzer;

    public HighlightingExample(String indexPath) {
        this.indexPath = indexPath;
        this.analyzer = new StandardAnalyzer();
    }

    /**
     * 1. 기본 하이라이팅
     */
    public void basicHighlightingExample() throws Exception {
        System.out.println("=== 기본 하이라이팅 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("java programming");

            TopDocs topDocs = searcher.search(query, 10);

            // Highlighter 설정
            Formatter formatter = new SimpleHTMLFormatter("<b>", "</b>");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            Fragmenter fragmenter = new SimpleFragmenter(100); // 100자 단위 fragment
            highlighter.setTextFragmenter(fragmenter);

            System.out.println("검색어: java programming");
            System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                String content = doc.get("content");

                // 하이라이트된 텍스트 생성
                String highlightedText = highlighter.getBestFragment(analyzer, "content", content);

                System.out.println("제목: " + doc.get("title"));
                if (highlightedText != null) {
                    System.out.println("하이라이트: " + highlightedText);
                } else {
                    System.out.println("내용: " + content);
                }
                System.out.println("스코어: " + scoreDoc.score);
                System.out.println();
            }
        }
    }

    /**
     * 2. 여러 Fragment 생성
     */
    public void multipleFragmentsExample() throws Exception {
        System.out.println("\n=== 여러 Fragment 생성 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("database systems");

            TopDocs topDocs = searcher.search(query, 5);

            Formatter formatter = new SimpleHTMLFormatter("<em>", "</em>");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(80));

            System.out.println("검색어: database systems\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                String content = doc.get("content");

                // 최대 3개의 fragment 생성
                String[] fragments = highlighter.getBestFragments(analyzer, "content", content, 3);

                System.out.println("제목: " + doc.get("title"));
                System.out.println("Fragments:");
                for (int i = 0; i < fragments.length; i++) {
                    System.out.println("  [" + (i + 1) + "] " + fragments[i]);
                }
                System.out.println();
            }
        }
    }

    /**
     * 3. 커스텀 포맷터 (색상 코드)
     */
    public void customFormatterExample() throws Exception {
        System.out.println("\n=== 커스텀 포맷터 (ANSI 색상) ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("algorithm");

            TopDocs topDocs = searcher.search(query, 5);

            // ANSI 색상 코드 포맷터
            Formatter formatter = new Formatter() {
                @Override
                public String highlightTerm(String originalText, TokenGroup tokenGroup) {
                    if (tokenGroup.getTotalScore() <= 0) {
                        return originalText;
                    }
                    // 빨간색으로 강조
                    return "\u001B[31m" + originalText + "\u001B[0m";
                }
            };

            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(150));

            System.out.println("검색어: algorithm\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                String content = doc.get("content");

                String highlightedText = highlighter.getBestFragment(analyzer, "content", content);

                System.out.println("제목: " + doc.get("title"));
                if (highlightedText != null) {
                    System.out.println("하이라이트: " + highlightedText);
                } else {
                    System.out.println("내용: " + content);
                }
                System.out.println();
            }
        }
    }

    /**
     * 4. 제목과 내용 모두 하이라이팅
     */
    public void multiFieldHighlightingExample() throws Exception {
        System.out.println("\n=== 다중 필드 하이라이팅 ===");

        try (Directory directory = FSDirectory.open(Paths.get(indexPath));
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("code");

            TopDocs topDocs = searcher.search(query, 5);

            Formatter formatter = new SimpleHTMLFormatter("【", "】");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(200));

            System.out.println("검색어: code\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);

                // 제목 하이라이팅
                String title = doc.get("title");
                String highlightedTitle = highlighter.getBestFragment(analyzer, "title", title);

                // 내용 하이라이팅
                String content = doc.get("content");
                String highlightedContent = highlighter.getBestFragment(analyzer, "content", content);

                System.out.println("제목: " + (highlightedTitle != null ? highlightedTitle : title));
                System.out.println("내용: " + (highlightedContent != null ? highlightedContent : content));
                System.out.println("스코어: " + scoreDoc.score);
                System.out.println();
            }
        }
    }

    public void close() throws IOException {
        analyzer.close();
    }

    public static void main(String[] args) {
        String indexPath = "lucene-index";
        HighlightingExample example = new HighlightingExample(indexPath);

        try {
            // 색인 확인
            System.out.println("=== 색인 준비 중... ===\n");
            com.tonutoz.lucene.index.FileSystemIndexer indexer =
                new com.tonutoz.lucene.index.FileSystemIndexer(indexPath);
            indexer.indexDocuments();
            indexer.close();
            System.out.println("색인 준비 완료!\n");
            System.out.println("=".repeat(60) + "\n");

            // 하이라이팅 예제 실행
            example.basicHighlightingExample();
            System.out.println("=".repeat(60));

            example.multipleFragmentsExample();
            System.out.println("=".repeat(60));

            example.customFormatterExample();
            System.out.println("=".repeat(60));

            example.multiFieldHighlightingExample();

            example.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
