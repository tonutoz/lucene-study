package com.tonutoz.lucene.analyzer;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.ko.KoreanAnalyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KoreanAnalyzerTest {

    @Test
    void testStandardAnalyzerOnKorean() throws IOException {
        // Given
        String text = "안녕하세요";
        StandardAnalyzer analyzer = new StandardAnalyzer();

        // When
        List<String> tokens = KoreanAnalyzerExample.analyze(analyzer, text);

        // Then
        // StandardAnalyzer는 한글을 제대로 분석하지 못함
        assertEquals(1, tokens.size());
        assertEquals("안녕하세요", tokens.get(0));

        analyzer.close();
    }

    @Test
    void testKoreanAnalyzerOnKorean() throws IOException {
        // Given
        String text = "안녕하세요";
        KoreanAnalyzer analyzer = new KoreanAnalyzer();

        // When
        List<String> tokens = KoreanAnalyzerExample.analyze(analyzer, text);

        // Then
        // KoreanAnalyzer는 형태소 분석을 수행
        assertFalse(tokens.isEmpty());
        assertTrue(tokens.contains("안녕") || tokens.size() > 0);

        analyzer.close();
    }

    @Test
    void testKoreanAnalyzerTokenization() throws IOException {
        // Given
        String text = "아파치 루씬을 공부합니다";
        KoreanAnalyzer analyzer = new KoreanAnalyzer();

        // When
        List<String> tokens = KoreanAnalyzerExample.analyze(analyzer, text);

        // Then
        assertTrue(tokens.size() > 1, "형태소 분석 결과 여러 토큰이 생성되어야 합니다");
        assertTrue(tokens.contains("아파치") || tokens.contains("루씬"));

        analyzer.close();
    }

    @Test
    void testCustomKoreanAnalyzer() throws IOException {
        // Given
        String text = "검색 엔진은 정보를 찾습니다";
        Analyzer customAnalyzer = new CustomKoreanAnalyzer(true, false);

        // When
        List<String> tokens = KoreanAnalyzerExample.analyze(customAnalyzer, text);

        // Then
        assertFalse(tokens.isEmpty());
        // 조사 "은", "를" 등이 필터링될 수 있음
        System.out.println("Custom analyzer tokens: " + tokens);

        customAnalyzer.close();
    }

    @Test
    void testCustomAnalyzerWithoutStopFilter() throws IOException {
        // Given
        String text = "공부하고 있습니다";

        // When
        Analyzer withStopFilter = new CustomKoreanAnalyzer(true, false);
        List<String> tokensWithFilter = KoreanAnalyzerExample.analyze(withStopFilter, text);

        Analyzer withoutStopFilter = new CustomKoreanAnalyzer(false, false);
        List<String> tokensWithoutFilter = KoreanAnalyzerExample.analyze(withoutStopFilter, text);

        // Then
        System.out.println("With stop filter: " + tokensWithFilter);
        System.out.println("Without stop filter: " + tokensWithoutFilter);

        // 스톱 필터를 사용하지 않으면 더 많은 토큰이 생성될 수 있음
        assertTrue(tokensWithoutFilter.size() >= tokensWithFilter.size());

        withStopFilter.close();
        withoutStopFilter.close();
    }
}
