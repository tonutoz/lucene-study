# Lucene Study Project

아파치 루씬(Apache Lucene) 학습을 위한 프로젝트입니다.

## 프로젝트 구조

```
src/main/java/com/tonutoz/lucene/
├── index/              # 색인 관련 클래스
│   ├── SimpleIndexer.java               # 메모리 기반 기본 색인
│   └── FileSystemIndexer.java           # 파일 시스템 기반 색인 (FSDirectory)
├── search/             # 검색 관련 클래스
│   ├── SimpleSearcher.java              # 기본 검색
│   ├── AdvancedQueryExample.java        # 고급 쿼리 (Boolean, Phrase, Fuzzy, Wildcard, Range)
│   ├── CustomScoringExample.java        # 커스텀 스코어링 (BM25, TF-IDF, Boost)
│   ├── HighlightingExample.java         # 검색어 하이라이팅
│   ├── FilteringSortingExample.java     # 필터링 및 정렬
│   ├── FacetedSearchExample.java        # 패싯 검색 (카테고리별 집계)
│   ├── NearRealTimeSearchExample.java   # 실시간 검색 (NRT)
│   ├── SpellCheckerExample.java         # 철자 교정 (Spell Checker)
│   ├── AutoCompleteExample.java         # 자동완성 (Suggester)
│   └── MoreLikeThisExample.java         # 유사 문서 추천
├── analyzer/           # 분석기 관련 클래스
│   ├── KoreanAnalyzerExample.java       # 한글 형태소 분석기
│   └── CustomKoreanAnalyzer.java        # 커스텀 한글 분석기
├── performance/        # 성능 최적화 관련 클래스
│   ├── IndexWriterOptimization.java     # 색인 최적화 (RAM Buffer, Merge Policy)
│   ├── SearchPerformanceBenchmark.java  # 검색 성능 벤치마크
│   └── CachingStrategyExample.java      # 캐싱 전략
└── example/            # 실행 가능한 예제
    └── BasicLuceneExample.java          # Lucene 기본 사용법

src/test/java/com/tonutoz/lucene/
├── index/              # 색인 테스트
│   ├── SimpleIndexerTest.java
│   └── FileSystemIndexerTest.java
├── search/             # 검색 테스트
│   ├── SimpleSearcherTest.java
│   ├── AdvancedQueryTest.java
│   ├── CustomScoringTest.java
│   ├── HighlightingTest.java
│   ├── FilteringSortingTest.java
│   ├── FacetedSearchTest.java
│   └── NearRealTimeSearchTest.java
├── analyzer/           # 분석기 테스트
│   └── KoreanAnalyzerTest.java
└── performance/        # 성능 테스트
    ├── PerformanceTest.java             # 성능 측정 테스트
    └── ConcurrencyTest.java             # 동시성 테스트
```

## 실행 방법

### 빌드 및 테스트
```bash
# 프로젝트 빌드
./gradlew build

# 테스트 실행
./gradlew test

# 특정 테스트만 실행
./gradlew test --tests ConcurrencyTest
./gradlew test --tests PerformanceTest
```

### 예제 실행 (IDE에서 main 메서드 실행)

#### 1. 기본 예제
- `BasicLuceneExample.main()` - Lucene 기본 사용법
- `KoreanAnalyzerExample.main()` - 한글 형태소 분석기

#### 2. 고급 검색 예제
- `AdvancedQueryExample.main()` - 다양한 쿼리 타입
- `CustomScoringExample.main()` - 스코어링 커스터마이징
- `HighlightingExample.main()` - 검색어 강조
- `FilteringSortingExample.main()` - 필터링 및 정렬
- `FacetedSearchExample.main()` - 패싯 검색
- `NearRealTimeSearchExample.main()` - 실시간 검색

#### 3. 고급 기능 예제
- `SpellCheckerExample.main()` - 철자 교정 (Levenshtein, Jaro-Winkler, N-Gram)
- `AutoCompleteExample.main()` - 자동완성 (AnalyzingSuggester, FuzzySuggester, InfixSuggester)
- `MoreLikeThisExample.main()` - 유사 문서 추천

#### 4. 성능 최적화 예제
- `IndexWriterOptimization.main()` - 색인 최적화 기법
- `SearchPerformanceBenchmark.main()` - 검색 성능 벤치마크
- `CachingStrategyExample.main()` - 캐싱 전략

## 주요 학습 주제

### 1. ✅ 기본 색인 및 검색
- **SimpleIndexer**: 메모리 기반 색인 생성 (ByteBuffersDirectory)
- **FileSystemIndexer**: 파일 시스템 기반 색인 (FSDirectory)
- **SimpleSearcher**: 기본 검색 및 스코어링
- **다양한 필드 타입**: TextField, StringField, IntPoint, DoublePoint, NumericDocValuesField

### 2. ✅ 한글 형태소 분석기 (Nori)
- **StandardAnalyzer vs KoreanAnalyzer** 비교
- **형태소 분석 및 토큰화**
- **CustomKoreanAnalyzer**: 품사 태그 필터링, 읽기 형식 변환

### 3. ✅ 고급 쿼리
- **BooleanQuery**: AND, OR, NOT 조합
- **PhraseQuery**: 구문 검색 (단어 순서 중요)
- **FuzzyQuery**: 유사 검색 (오타 허용)
- **WildcardQuery**: 와일드카드 검색 (*, ?)
- **RangeQuery**: 범위 검색 (날짜, 가격 등)

### 4. ✅ 커스텀 스코어링
- **Similarity 변경**: BM25Similarity, ClassicSimilarity (TF-IDF)
- **BoostQuery**: 특정 쿼리/필드 가중치 조정
- **FunctionScoreQuery**: 필드 값 기반 스코어 조정

### 5. ✅ 하이라이팅
- **SimpleHTMLFormatter**: HTML 태그로 강조
- **Multiple Fragments**: 여러 구간 하이라이트
- **커스텀 포맷터**: ANSI 색상 코드 등
- **다중 필드 하이라이팅**: 제목과 내용 동시 강조

### 6. ✅ 필터링 및 정렬
- **Sort**: 스코어, 가격, 날짜, 평점 등으로 정렬
- **다중 필드 정렬**: 카테고리 -> 가격 순
- **범위 필터링**: IntPoint, DoublePoint 활용
- **복합 필터링**: BooleanQuery + Range + Term
- **페이지네이션**: searchAfter 사용

### 7. ✅ 패싯 검색 (Faceted Search)
- **FacetField**: 카테고리별 문서 개수 집계
- **DrillDown**: 특정 카테고리로 필터링
- **다중 드릴다운**: 여러 조건 동시 적용
- **텍스트 검색 + 패싯**: 검색 결과의 카테고리별 분포

### 8. ✅ 실시간 검색 (NRT - Near Real-Time)
- **SearcherManager**: 효율적인 IndexSearcher 관리
- **maybeRefresh()**: 변경사항 즉시 반영
- **문서 추가/삭제/업데이트**: 실시간 검색에 반영
- **자동 리프레시**: 백그라운드 스레드 활용
- **성능 비교**: NRT vs 전통적 방식

### 9. ✅ 철자 교정 (Spell Checker)
- **SpellChecker**: 철자 오류 감지 및 제안
- **StringDistance 알고리즘**:
  - Levenshtein Distance (편집 거리)
  - Jaro-Winkler Distance (유사도)
  - N-Gram Distance (부분 문자열)
- **사전 생성**: LuceneDictionary, PlainTextDictionary
- **다중 제안**: 상위 N개 추천

### 10. ✅ 자동완성 (Suggester)
- **AnalyzingSuggester**: 기본 접두사 매칭
- **FuzzySuggester**: 오타 허용 자동완성
- **AnalyzingInfixSuggester**: 중간 단어 매칭
- **컨텍스트 기반 자동완성**: 카테고리별 제안
- **가중치 기반 순위**: 인기도/관련도 반영

### 11. ✅ 유사 문서 추천 (MoreLikeThis)
- **MoreLikeThis**: 컨텐츠 기반 추천
- **TF-IDF 기반 유사도**: 문서 간 유사도 계산
- **MinTermFreq/MinDocFreq**: 노이즈 필터링
- **다중 필드 추천**: 제목 + 내용 조합
- **실전 응용**: 관련 상품/기사 추천

### 12. ✅ 색인 최적화
- **RAM Buffer 튜닝**: 메모리 사용량 조정
- **Merge Policy**:
  - TieredMergePolicy (기본)
  - LogByteSizeMergePolicy
  - NoMergePolicy
- **Commit 전략**: 주기적 vs 조건부
- **세그먼트 관리**: forceMerge()

### 13. ✅ 검색 성능 최적화
- **쿼리 타입별 성능**: TermQuery, BooleanQuery, RangeQuery
- **페이지네이션 성능**: 깊은 페이지 비용
- **정렬 성능**: DocValues 활용
- **결과 크기별 성능**: Top 10 vs Top 10000
- **벤치마크 도구**: 체계적인 성능 측정

### 14. ✅ 캐싱 전략
- **QueryCache**: Lucene 내장 쿼리 캐시
- **Filter 재사용**: 자주 사용되는 필터 캐싱
- **커스텀 결과 캐싱**: 애플리케이션 레벨 캐시
- **LRU Cache**: 메모리 효율적인 캐싱
- **캐시 통계**: 히트율 모니터링

### 15. ✅ 동시성 및 스레드 안전성
- **동시 읽기**: 멀티스레드 검색
- **동시 쓰기**: NRT를 활용한 병렬 색인
- **동시 읽기-쓰기**: SearcherManager 활용
- **SearcherManager 동시성**: 스레드 안전한 검색
- **스레드 안전성 검증**: Stress Test

## 의존성

```gradle
dependencies {
    implementation 'org.apache.lucene:lucene-core:9.9.1'
    implementation 'org.apache.lucene:lucene-queryparser:9.9.1'
    implementation 'org.apache.lucene:lucene-analyzers-common:8.11.2'
    implementation 'org.apache.lucene:lucene-analysis-nori:9.9.1'  // 한글 분석기
    implementation 'org.apache.lucene:lucene-highlighter:9.9.1'     // 하이라이팅
    implementation 'org.apache.lucene:lucene-facet:9.9.1'           // 패싯 검색
    implementation 'org.apache.lucene:lucene-suggest:9.9.1'         // 자동완성
    implementation 'org.apache.lucene:lucene-queries:9.9.1'         // 고급 쿼리

    testImplementation 'org.junit.jupiter:junit-jupiter:5.10.0'
}
```

## 학습 가이드

### 초급 (기본 개념)
1. `BasicLuceneExample` - 기본 색인 및 검색
2. `KoreanAnalyzerExample` - 한글 분석기
3. `FileSystemIndexer` - 영구 저장소 활용
4. `AdvancedQueryExample` - 다양한 쿼리 타입

### 중급 (검색 품질 개선)
5. `FilteringSortingExample` - 정렬 및 필터링
6. `HighlightingExample` - 검색어 강조
7. `CustomScoringExample` - 검색 품질 개선
8. `FacetedSearchExample` - 카테고리 집계

### 고급 (실시간 & 고급 기능)
9. `NearRealTimeSearchExample` - 실시간 검색 최적화
10. `SpellCheckerExample` - 철자 교정
11. `AutoCompleteExample` - 자동완성
12. `MoreLikeThisExample` - 유사 문서 추천

### 전문가 (성능 최적화)
13. `IndexWriterOptimization` - 색인 최적화
14. `SearchPerformanceBenchmark` - 성능 벤치마크
15. `CachingStrategyExample` - 캐싱 전략
16. `PerformanceTest` - 성능 측정
17. `ConcurrencyTest` - 동시성 테스트

## 실전 활용 예시

### E-commerce 검색
- 상품 색인 (제목, 설명, 카테고리, 가격)
- 가격/평점 필터링 및 정렬
- 카테고리별 패싯 검색
- 검색어 하이라이팅
- **자동완성**: 인기 검색어 제안
- **철자 교정**: "appl" → "apple"
- **유사 상품 추천**: MoreLikeThis

### 문서 관리 시스템
- 파일 내용 전문 색인
- 한글 형태소 분석
- 날짜/작성자 필터링
- 실시간 검색 (NRT)
- **성능 최적화**: 대용량 문서 색인
- **동시성**: 멀티 유저 검색

### 블로그/뉴스 사이트
- 제목/본문 검색
- 태그 기반 패싯
- 날짜순/인기순 정렬
- 유사 문서 추천 (FuzzyQuery)
- **자동완성**: 실시간 검색어 제안
- **관련 기사 추천**: MoreLikeThis

### 고성능 검색 엔진
- **색인 최적화**: RAM Buffer, Merge Policy 튜닝
- **검색 성능**: 쿼리 최적화, 캐싱
- **동시성**: 멀티스레드 처리
- **모니터링**: 성능 벤치마크

## 성능 지표 (참고)

프로젝트 테스트 기준 (메모리 기반 색인):
- **색인 속도**: 10,000문서 5초 이내
- **검색 응답 시간**: 평균 1ms 이하
- **동시 처리량**: QPS 500 이상
- **메모리 사용량**: 10,000문서 100MB 이하

## 참고 자료

### 공식 문서
- [Apache Lucene 공식 문서](https://lucene.apache.org/)
- [Lucene Core 9.9.1 API](https://lucene.apache.org/core/9_9_1/core/)
- [Lucene Nori 분석기](https://lucene.apache.org/core/9_9_1/analysis/nori/overview-summary.html)
- [Lucene Suggest 모듈](https://lucene.apache.org/core/9_9_1/suggest/overview-summary.html)

### 책
- [Lucene in Action (Second Edition)](https://www.manning.com/books/lucene-in-action-second-edition)
- [Elasticsearch: The Definitive Guide](https://www.elastic.co/guide/en/elasticsearch/guide/current/index.html)

### 블로그
- [Lucene Performance Tips](https://blog.mikemccandless.com/)
- [Elasticsearch Blog](https://www.elastic.co/blog/)

## 라이선스

Apache License 2.0
