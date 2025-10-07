package com.tonutoz.lucene.analyzer;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.ko.KoreanAnalyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 한글 형태소 분석기 (Nori) 예제
 */
public class KoreanAnalyzerExample {

    /**
     * 분석기를 사용하여 텍스트를 토큰으로 분해
     */
    public static List<String> analyze(Analyzer analyzer, String text) throws IOException {
        List<String> tokens = new ArrayList<>();

        try (TokenStream tokenStream = analyzer.tokenStream("field", text)) {
            CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
            tokenStream.reset();

            while (tokenStream.incrementToken()) {
                tokens.add(attr.toString());
            }
            tokenStream.end();
        }

        return tokens;
    }

    /**
     * StandardAnalyzer vs KoreanAnalyzer 비교
     */
    public static void compareAnalyzers() throws IOException {
        String[] testTexts = {
            "안녕하세요",
            "아파치 루씬을 공부하고 있습니다",
            "검색 엔진은 정보 검색 시스템입니다",
            "자바 프로그래밍 언어"
        };

        System.out.println("=== StandardAnalyzer vs KoreanAnalyzer 비교 ===\n");

        StandardAnalyzer standardAnalyzer = new StandardAnalyzer();
        KoreanAnalyzer koreanAnalyzer = new KoreanAnalyzer();

        for (String text : testTexts) {
            System.out.println("원문: " + text);

            List<String> standardTokens = analyze(standardAnalyzer, text);
            System.out.println("StandardAnalyzer: " + standardTokens);

            List<String> koreanTokens = analyze(koreanAnalyzer, text);
            System.out.println("KoreanAnalyzer: " + koreanTokens);

            System.out.println();
        }

        standardAnalyzer.close();
        koreanAnalyzer.close();
    }

    /**
     * 한글 문서 색인 및 검색 예제
     */
    public static void koreanSearchExample() throws Exception {
        System.out.println("=== 한글 문서 색인 및 검색 ===\n");

        Directory directory = new ByteBuffersDirectory();
        KoreanAnalyzer analyzer = new KoreanAnalyzer();

        // 1. 한글 문서 색인
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        try (IndexWriter writer = new IndexWriter(directory, config)) {
            String[][] documents = {
                {"루씬 소개", "아파치 루씬은 자바로 작성된 고성능 전문 검색 라이브러리입니다."},
                {"검색 엔진", "검색 엔진은 사용자가 원하는 정보를 빠르게 찾을 수 있도록 도와줍니다."},
                {"자바 프로그래밍", "자바는 객체지향 프로그래밍 언어로 엔터프라이즈 애플리케이션 개발에 널리 사용됩니다."},
                {"정보 검색", "정보 검색 시스템은 대량의 문서에서 관련 정보를 찾는 기술입니다."}
            };

            for (String[] docData : documents) {
                Document doc = new Document();
                doc.add(new TextField("title", docData[0], Field.Store.YES));
                doc.add(new TextField("content", docData[1], Field.Store.YES));
                writer.addDocument(doc);
            }
            writer.commit();
        }

        System.out.println("4개의 한글 문서 색인 완료\n");

        // 2. 한글 검색
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            String[] queries = {"검색", "자바", "루씬", "정보"};

            for (String queryString : queries) {
                System.out.println("검색어: \"" + queryString + "\"");

                // 토큰 분석 결과 보기
                List<String> tokens = analyze(analyzer, queryString);
                System.out.println("분석된 토큰: " + tokens);

                QueryParser parser = new QueryParser("content", analyzer);
                Query query = parser.parse(queryString);

                TopDocs topDocs = searcher.search(query, 10);
                System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

                for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                    Document doc = searcher.doc(scoreDoc.doc);
                    System.out.println("  제목: " + doc.get("title"));
                    System.out.println("  내용: " + doc.get("content"));
                    System.out.println("  스코어: " + scoreDoc.score);
                    System.out.println();
                }
            }
        }

        analyzer.close();
        directory.close();
    }

    public static void main(String[] args) {
        try {
            // 1. 분석기 비교
            compareAnalyzers();

            System.out.println("\n" + "=".repeat(60) + "\n");

            // 2. 한글 검색 예제
            koreanSearchExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
