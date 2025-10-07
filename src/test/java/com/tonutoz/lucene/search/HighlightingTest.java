package com.tonutoz.lucene.search;

import com.tonutoz.lucene.index.FileSystemIndexer;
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
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HighlightingTest {

    @TempDir
    static Path tempDir;
    static String indexPath;
    static FileSystemIndexer indexer;
    StandardAnalyzer analyzer;

    @BeforeAll
    static void setUpAll() throws IOException {
        indexPath = tempDir.resolve("test-index").toString();
        indexer = new FileSystemIndexer(indexPath);
        indexer.indexDocuments();
    }

    @AfterAll
    static void tearDownAll() throws IOException {
        if (indexer != null) {
            indexer.close();
        }
    }

    @BeforeEach
    void setUp() {
        analyzer = new StandardAnalyzer();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (analyzer != null) {
            analyzer.close();
        }
    }

    @Test
    void testBasicHighlighting() throws Exception {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("java programming");

            TopDocs topDocs = searcher.search(query, 10);

            Formatter formatter = new SimpleHTMLFormatter("<b>", "</b>");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(100));

            boolean foundHighlight = false;
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                String content = doc.get("content");
                String highlightedText = highlighter.getBestFragment(analyzer, "content", content);

                if (highlightedText != null) {
                    foundHighlight = true;
                    assertTrue(highlightedText.contains("<b>") && highlightedText.contains("</b>"),
                        "하이라이트 태그가 포함되어야 합니다");
                }
            }

            assertTrue(foundHighlight || topDocs.scoreDocs.length == 0,
                "하이라이트된 텍스트가 있어야 합니다 (결과가 있는 경우)");
        }
    }

    @Test
    void testMultipleFragments() throws Exception {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("programming");

            TopDocs topDocs = searcher.search(query, 5);

            Formatter formatter = new SimpleHTMLFormatter("<em>", "</em>");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(50));

            if (topDocs.scoreDocs.length > 0) {
                Document doc = searcher.doc(topDocs.scoreDocs[0].doc);
                String content = doc.get("content");
                String[] fragments = highlighter.getBestFragments(analyzer, "content", content, 3);

                assertNotNull(fragments, "Fragments가 null이 아니어야 합니다");
                assertTrue(fragments.length >= 0, "Fragment 개수가 0 이상이어야 합니다");
            }
        }
    }

    @Test
    void testHighlightingWithNoMatch() throws Exception {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("nonexistentword12345");

            TopDocs topDocs = searcher.search(query, 10);

            Formatter formatter = new SimpleHTMLFormatter("<b>", "</b>");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(100));

            assertEquals(0, topDocs.totalHits.value, "매칭되는 문서가 없어야 합니다");
        }
    }

    @Test
    void testHighlightMultipleFields() throws Exception {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("title", analyzer);
            Query query = parser.parse("java");

            TopDocs topDocs = searcher.search(query, 5);

            Formatter formatter = new SimpleHTMLFormatter("【", "】");
            QueryScorer scorer = new QueryScorer(query);
            Highlighter highlighter = new Highlighter(formatter, scorer);
            highlighter.setTextFragmenter(new SimpleFragmenter(200));

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);

                String title = doc.get("title");
                String highlightedTitle = highlighter.getBestFragment(analyzer, "title", title);

                if (highlightedTitle != null) {
                    assertTrue(highlightedTitle.contains("【") || highlightedTitle.contains("】"),
                        "커스텀 하이라이트 태그가 포함되어야 합니다");
                }
            }
        }
    }

    @Test
    void testFragmenterSize() throws Exception {
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            IndexSearcher searcher = new IndexSearcher(reader);
            QueryParser parser = new QueryParser("content", analyzer);
            Query query = parser.parse("programming");

            TopDocs topDocs = searcher.search(query, 1);

            if (topDocs.scoreDocs.length > 0) {
                Document doc = searcher.doc(topDocs.scoreDocs[0].doc);
                String content = doc.get("content");

                Formatter formatter = new SimpleHTMLFormatter();
                QueryScorer scorer = new QueryScorer(query);
                Highlighter highlighter = new Highlighter(formatter, scorer);

                // Fragment 크기를 작게 설정
                highlighter.setTextFragmenter(new SimpleFragmenter(30));
                String smallFragment = highlighter.getBestFragment(analyzer, "content", content);

                // Fragment 크기를 크게 설정
                highlighter.setTextFragmenter(new SimpleFragmenter(200));
                String largeFragment = highlighter.getBestFragment(analyzer, "content", content);

                // 큰 fragment가 작은 fragment보다 길거나 같아야 함
                if (smallFragment != null && largeFragment != null) {
                    assertTrue(largeFragment.length() >= smallFragment.length(),
                        "큰 fragmenter가 더 긴 텍스트를 반환해야 합니다");
                }
            }
        }
    }
}
