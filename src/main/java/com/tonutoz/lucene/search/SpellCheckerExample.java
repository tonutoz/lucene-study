package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.spell.*;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import java.io.IOException;

/**
 * Spell Checker 예제
 * 철자 오류 검사 및 수정 제안
 */
public class SpellCheckerExample {

    /**
     * 1. 기본 SpellChecker 사용
     */
    public void basicSpellCheck() throws IOException {
        System.out.println("=== 기본 SpellChecker ===\n");

        // 사전 색인 생성
        Directory indexDir = new ByteBuffersDirectory();
        Directory spellDir = new ByteBuffersDirectory();

        // 테스트 문서 색인
        indexDocuments(indexDir);

        // SpellChecker 초기화
        try (DirectoryReader reader = DirectoryReader.open(indexDir)) {
            SpellChecker spellChecker = new SpellChecker(spellDir);

            // 사전 구축 (title 필드 사용)
            Dictionary dictionary = new LuceneDictionary(reader, "title");
            IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
            spellChecker.indexDictionary(dictionary, config, true);

            // 철자 검사
            String[] testWords = {
                "java",      // 정확한 단어
                "jave",      // 오타 (java)
                "pythn",     // 오타 (python)
                "database",  // 정확한 단어
                "datbase"    // 오타 (database)
            };

            for (String word : testWords) {
                System.out.println("단어: \"" + word + "\"");

                if (spellChecker.exist(word)) {
                    System.out.println("  ✓ 사전에 있는 단어입니다");
                } else {
                    System.out.println("  ✗ 사전에 없는 단어입니다");

                    // 제안 단어 가져오기
                    String[] suggestions = spellChecker.suggestSimilar(word, 3);
                    if (suggestions.length > 0) {
                        System.out.print("  제안: ");
                        for (String suggestion : suggestions) {
                            System.out.print(suggestion + " ");
                        }
                        System.out.println();
                    } else {
                        System.out.println("  제안: 없음");
                    }
                }
                System.out.println();
            }

            spellChecker.close();
        }

        indexDir.close();
        spellDir.close();
    }

    /**
     * 2. 정확도 기반 SpellChecker
     */
    public void accuracyBasedSpellCheck() throws IOException {
        System.out.println("\n=== 정확도 기반 SpellChecker ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        Directory spellDir = new ByteBuffersDirectory();

        indexDocuments(indexDir);

        try (DirectoryReader reader = DirectoryReader.open(indexDir)) {
            SpellChecker spellChecker = new SpellChecker(spellDir);

            Dictionary dictionary = new LuceneDictionary(reader, "title");
            IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
            spellChecker.indexDictionary(dictionary, config, true);

            // 정확도 임계값 설정 (0.0 ~ 1.0)
            spellChecker.setAccuracy(0.7f);

            String testWord = "programing"; // programming의 오타

            System.out.println("검색어: \"" + testWord + "\"");
            System.out.println("정확도 임계값: 0.7\n");

            String[] suggestions = spellChecker.suggestSimilar(testWord, 5, 0.7f);

            System.out.println("제안 단어:");
            for (int i = 0; i < suggestions.length; i++) {
                System.out.println("  " + (i + 1) + ". " + suggestions[i]);
            }

            spellChecker.close();
        }

        indexDir.close();
        spellDir.close();
    }

    /**
     * 3. String Distance 알고리즘 비교
     */
    public void compareDistanceAlgorithms() throws IOException {
        System.out.println("\n=== String Distance 알고리즘 비교 ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        indexDocuments(indexDir);

        String testWord = "progrmming";

        // 1. Levenshtein Distance (기본)
        testWithDistance(indexDir, testWord, "Levenshtein Distance", new LevenshteinDistance());

        // 2. Jaro-Winkler Distance
        testWithDistance(indexDir, testWord, "Jaro-Winkler Distance", new JaroWinklerDistance());

        // 3. N-Gram Distance
        testWithDistance(indexDir, testWord, "N-Gram Distance", new NGramDistance(2));

        indexDir.close();
    }

    private void testWithDistance(Directory indexDir, String testWord, String algorithmName,
                                  StringDistance distance) throws IOException {
        Directory spellDir = new ByteBuffersDirectory();

        try (DirectoryReader reader = DirectoryReader.open(indexDir)) {
            SpellChecker spellChecker = new SpellChecker(spellDir, distance);

            Dictionary dictionary = new LuceneDictionary(reader, "title");
            IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
            spellChecker.indexDictionary(dictionary, config, true);

            System.out.println(algorithmName + ":");
            System.out.println("  검색어: \"" + testWord + "\"");

            String[] suggestions = spellChecker.suggestSimilar(testWord, 3, 0.5f);

            if (suggestions.length > 0) {
                System.out.print("  제안: ");
                for (String suggestion : suggestions) {
                    System.out.print(suggestion + " ");
                }
                System.out.println();
            } else {
                System.out.println("  제안: 없음");
            }
            System.out.println();

            spellChecker.close();
        }

        spellDir.close();
    }

    /**
     * 4. 사용자 정의 사전
     */
    public void customDictionary() throws IOException {
        System.out.println("\n=== 사용자 정의 사전 ===\n");

        Directory spellDir = new ByteBuffersDirectory();
        SpellChecker spellChecker = new SpellChecker(spellDir);

        // 사용자 정의 단어 목록
        String[] customWords = {
            "lucene", "elasticsearch", "solr", "apache",
            "indexing", "searching", "ranking", "scoring"
        };

        // PlainTextDictionary 사용 (실제로는 파일에서 읽어옴)
        Dictionary customDict = new PlainTextDictionary(
            new java.io.StringReader(String.join("\n", customWords))
        );

        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
        spellChecker.indexDictionary(customDict, config, true);

        // 철자 검사
        String[] testWords = {"lucene", "lucen", "elasticsearh", "apach"};

        for (String word : testWords) {
            System.out.println("단어: \"" + word + "\"");

            if (spellChecker.exist(word)) {
                System.out.println("  ✓ 올바른 단어");
            } else {
                String[] suggestions = spellChecker.suggestSimilar(word, 3);
                System.out.print("  제안: ");
                if (suggestions.length > 0) {
                    for (String suggestion : suggestions) {
                        System.out.print(suggestion + " ");
                    }
                } else {
                    System.out.print("없음");
                }
                System.out.println();
            }
            System.out.println();
        }

        spellChecker.close();
        spellDir.close();
    }

    /**
     * 테스트 문서 색인
     */
    private void indexDocuments(Directory directory) throws IOException {
        StandardAnalyzer analyzer = new StandardAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            String[][] docs = {
                {"Java Programming", "Learn Java programming language"},
                {"Python Tutorial", "Python programming for beginners"},
                {"Database Design", "Relational database design patterns"},
                {"Web Development", "Modern web development techniques"},
                {"Machine Learning", "Introduction to machine learning"},
                {"Data Structures", "Algorithms and data structures"},
                {"Software Engineering", "Software engineering best practices"}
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

    public static void main(String[] args) {
        SpellCheckerExample example = new SpellCheckerExample();

        try {
            example.basicSpellCheck();
            System.out.println("\n" + "=".repeat(60));

            example.accuracyBasedSpellCheck();
            System.out.println("\n" + "=".repeat(60));

            example.compareDistanceAlgorithms();
            System.out.println("\n" + "=".repeat(60));

            example.customDictionary();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
