package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.search.suggest.Lookup;
import org.apache.lucene.search.suggest.InputIterator;
import org.apache.lucene.search.suggest.analyzing.AnalyzingInfixSuggester;
import org.apache.lucene.search.suggest.analyzing.AnalyzingSuggester;
import org.apache.lucene.search.suggest.analyzing.FuzzySuggester;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.apache.lucene.util.BytesRef;

import java.io.IOException;
import java.util.*;

/**
 * 자동완성 (Suggester) 예제
 * 검색어 자동완성 기능
 */
public class AutoCompleteExample {

    /**
     * 1. 기본 AnalyzingSuggester
     */
    public void basicAutoComplete() throws IOException {
        System.out.println("=== 기본 자동완성 (AnalyzingSuggester) ===\n");

        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        AnalyzingSuggester suggester = new AnalyzingSuggester(directory, "suggester", analyzer);

        // 제안 데이터 준비 (검색어, 가중치)
        List<Lookup.LookupResult> suggestions = new ArrayList<>();
        String[][] data = {
            {"java programming", "100"},
            {"java tutorial", "90"},
            {"java spring boot", "85"},
            {"javascript", "80"},
            {"python programming", "95"},
            {"python tutorial", "88"},
            {"database design", "92"},
            {"data structures", "87"}
        };

        for (String[] item : data) {
            suggestions.add(new Lookup.LookupResult(
                item[0],
                Long.parseLong(item[1])
            ));
        }

        // Suggester 구축
        suggester.build(new ListInputIterator(suggestions));

        // 자동완성 테스트
        String[] queries = {"jav", "pyth", "data"};

        for (String query : queries) {
            System.out.println("입력: \"" + query + "\"");

            List<Lookup.LookupResult> results = suggester.lookup(query, false, 5);

            System.out.println("제안:");
            for (int i = 0; i < results.size(); i++) {
                Lookup.LookupResult result = results.get(i);
                System.out.println("  " + (i + 1) + ". " + result.key + " (가중치: " + result.value + ")");
            }
            System.out.println();
        }

        directory.close();
    }

    /**
     * 2. FuzzySuggester (오타 허용)
     */
    public void fuzzyAutoComplete() throws IOException {
        System.out.println("\n=== Fuzzy 자동완성 (오타 허용) ===\n");

        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        FuzzySuggester suggester = new FuzzySuggester(directory, "fuzzy", analyzer);

        // 제안 데이터
        List<Lookup.LookupResult> suggestions = Arrays.asList(
            new Lookup.LookupResult("elasticsearch", 100),
            new Lookup.LookupResult("elastic search", 95),
            new Lookup.LookupResult("apache lucene", 90),
            new Lookup.LookupResult("apache solr", 85),
            new Lookup.LookupResult("spring boot", 92),
            new Lookup.LookupResult("spring framework", 88)
        );

        suggester.build(new ListInputIterator(suggestions));

        // 오타가 있는 쿼리 테스트
        String[] typoQueries = {
            "elasticsearh",  // elasticsearch의 오타
            "apach",         // apache의 오타
            "sprin"          // spring의 일부
        };

        for (String query : typoQueries) {
            System.out.println("입력 (오타): \"" + query + "\"");

            List<Lookup.LookupResult> results = suggester.lookup(query, false, 3);

            System.out.println("제안:");
            for (Lookup.LookupResult result : results) {
                System.out.println("  - " + result.key);
            }
            System.out.println();
        }

        directory.close();
    }

    /**
     * 3. AnalyzingInfixSuggester (중간 매칭)
     */
    public void infixAutoComplete() throws IOException {
        System.out.println("\n=== Infix 자동완성 (중간 매칭) ===\n");

        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        AnalyzingInfixSuggester suggester = new AnalyzingInfixSuggester(directory, analyzer);

        // 제안 데이터
        List<Lookup.LookupResult> suggestions = Arrays.asList(
            new Lookup.LookupResult("Learn Java Programming", 100),
            new Lookup.LookupResult("Advanced Java Tutorial", 95),
            new Lookup.LookupResult("Java Spring Boot Framework", 90),
            new Lookup.LookupResult("Introduction to JavaScript", 85),
            new Lookup.LookupResult("Python for Data Science", 92)
        );

        InputIterator iterator = new ListInputIterator(suggestions);
        suggester.build(iterator);

        // 중간 단어로 검색
        String[] queries = {
            "java",      // 앞부분 매칭
            "tutorial",  // 중간 매칭
            "spring",    // 중간 매칭
            "science"    // 끝부분 매칭
        };

        for (String query : queries) {
            System.out.println("입력: \"" + query + "\"");

            List<Lookup.LookupResult> results = suggester.lookup(query, 5, true, false);

            System.out.println("제안:");
            for (Lookup.LookupResult result : results) {
                System.out.println("  - " + result.key);
            }
            System.out.println();
        }

        directory.close();
    }

    /**
     * 4. 컨텍스트 기반 자동완성
     */
    public void contextBasedAutoComplete() throws IOException {
        System.out.println("\n=== 컨텍스트 기반 자동완성 ===\n");

        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        AnalyzingInfixSuggester suggester = new AnalyzingInfixSuggester(directory, analyzer);

        // 컨텍스트와 함께 제안 데이터 (카테고리별)
        InputIterator iterator = new InputIterator() {
            private int current = 0;
            private final String[][] data = {
                {"Java Programming", "100", "programming"},
                {"Java Tutorial", "90", "programming"},
                {"JavaScript Basics", "85", "programming"},
                {"Java Coffee", "70", "beverage"},
                {"Python Programming", "95", "programming"},
                {"Database Design", "92", "database"}
            };

            @Override
            public long weight() {
                return Long.parseLong(data[current - 1][1]);
            }

            @Override
            public BytesRef payload() {
                return null;
            }

            @Override
            public boolean hasPayloads() {
                return false;
            }

            @Override
            public Set<BytesRef> contexts() {
                Set<BytesRef> contextSet = new HashSet<>();
                contextSet.add(new BytesRef(data[current - 1][2]));
                return contextSet;
            }

            @Override
            public boolean hasContexts() {
                return true;
            }

            @Override
            public BytesRef next() {
                if (current < data.length) {
                    return new BytesRef(data[current++][0]);
                }
                return null;
            }
        };

        suggester.build(iterator);

        // 컨텍스트별 검색
        System.out.println("입력: \"java\" (카테고리: programming)");
        Set<BytesRef> contexts = new HashSet<>();
        contexts.add(new BytesRef("programming"));

        List<Lookup.LookupResult> results = suggester.lookup("java", contexts, 5, true, false);

        System.out.println("제안 (programming 카테고리만):");
        for (Lookup.LookupResult result : results) {
            System.out.println("  - " + result.key);
        }

        directory.close();
    }

    /**
     * 5. 가중치 기반 순위 조정
     */
    public void weightBasedRanking() throws IOException {
        System.out.println("\n=== 가중치 기반 순위 조정 ===\n");

        Directory directory = new ByteBuffersDirectory();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        AnalyzingSuggester suggester = new AnalyzingSuggester(directory, "weighted", analyzer);

        // 같은 접두사, 다른 가중치
        List<Lookup.LookupResult> suggestions = Arrays.asList(
            new Lookup.LookupResult("java programming tutorial", 100),
            new Lookup.LookupResult("java programming guide", 90),
            new Lookup.LookupResult("java programming basics", 80),
            new Lookup.LookupResult("java programming advanced", 95),
            new Lookup.LookupResult("java programming examples", 85)
        );

        suggester.build(new ListInputIterator(suggestions));

        System.out.println("입력: \"java prog\"");

        List<Lookup.LookupResult> results = suggester.lookup("java prog", false, 5);

        System.out.println("제안 (가중치 순):");
        for (int i = 0; i < results.size(); i++) {
            Lookup.LookupResult result = results.get(i);
            System.out.println("  " + (i + 1) + ". " + result.key +
                " (가중치: " + result.value + ")");
        }

        directory.close();
    }

    /**
     * ListInputIterator helper class
     */
    static class ListInputIterator implements InputIterator {
        private final Iterator<Lookup.LookupResult> iterator;
        private Lookup.LookupResult current;

        public ListInputIterator(List<Lookup.LookupResult> suggestions) {
            this.iterator = suggestions.iterator();
        }

        @Override
        public long weight() {
            return current.value;
        }

        @Override
        public BytesRef payload() {
            return null;
        }

        @Override
        public boolean hasPayloads() {
            return false;
        }

        @Override
        public Set<BytesRef> contexts() {
            return null;
        }

        @Override
        public boolean hasContexts() {
            return false;
        }

        @Override
        public BytesRef next() {
            if (iterator.hasNext()) {
                current = iterator.next();
                return new BytesRef(current.key.toString());
            }
            return null;
        }
    }

    public static void main(String[] args) {
        AutoCompleteExample example = new AutoCompleteExample();

        try {
            example.basicAutoComplete();
            System.out.println("=".repeat(60));

            example.fuzzyAutoComplete();
            System.out.println("=".repeat(60));

            example.infixAutoComplete();
            System.out.println("=".repeat(60));

            example.contextBasedAutoComplete();
            System.out.println("=".repeat(60));

            example.weightBasedRanking();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
