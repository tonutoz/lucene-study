package com.tonutoz.lucene.analyzer;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.ko.KoreanTokenizer;
import org.apache.lucene.analysis.ko.KoreanPartOfSpeechStopFilter;
import org.apache.lucene.analysis.ko.KoreanReadingFormFilter;
import org.apache.lucene.analysis.ko.POS.Tag;

import java.util.HashSet;
import java.util.Set;

/**
 * 커스텀 한글 분석기 예제
 * - 품사 태그 필터링
 * - 읽기 형식 변환
 */
public class CustomKoreanAnalyzer extends Analyzer {

    private final boolean useStopFilter;
    private final boolean useReadingForm;

    public CustomKoreanAnalyzer() {
        this(true, false);
    }

    public CustomKoreanAnalyzer(boolean useStopFilter, boolean useReadingForm) {
        this.useStopFilter = useStopFilter;
        this.useReadingForm = useReadingForm;
    }

    @Override
    protected TokenStreamComponents createComponents(String fieldName) {
        Tokenizer tokenizer = new KoreanTokenizer();

        TokenStream stream = tokenizer;

        // 품사 태그 필터 (조사, 어미 등 제거)
        if (useStopFilter) {
            Set<Tag> stopTags = new HashSet<>();
            stopTags.add(Tag.J);   // 조사 (Josa)
            stopTags.add(Tag.E);   // 어미 (Ending)
            stopTags.add(Tag.SF);  // 마침표, 쉼표 등
            stream = new KoreanPartOfSpeechStopFilter(stream, stopTags);
        }

        // 읽기 형식 변환 (한자를 한글로)
        if (useReadingForm) {
            stream = new KoreanReadingFormFilter(stream);
        }

        // 소문자 변환
        stream = new LowerCaseFilter(stream);

        return new TokenStreamComponents(tokenizer, stream);
    }
}
