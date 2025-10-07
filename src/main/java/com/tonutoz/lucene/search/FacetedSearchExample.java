package com.tonutoz.lucene.search;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.facet.*;
import org.apache.lucene.facet.taxonomy.*;
import org.apache.lucene.facet.taxonomy.directory.DirectoryTaxonomyReader;
import org.apache.lucene.facet.taxonomy.directory.DirectoryTaxonomyWriter;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.ByteBuffersDirectory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Faceted Search (패싯 검색) 예제
 * 카테고리별 집계 및 필터링
 */
public class FacetedSearchExample {

    /**
     * 패싯 색인 생성
     */
    public void indexDocumentsWithFacets(Directory indexDir, Directory taxoDir) throws IOException {
        StandardAnalyzer analyzer = new StandardAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter indexWriter = new IndexWriter(indexDir, config);
             DirectoryTaxonomyWriter taxoWriter = new DirectoryTaxonomyWriter(taxoDir)) {

            FacetsConfig facetsConfig = new FacetsConfig();

            // 문서 1
            Document doc1 = new Document();
            doc1.add(new TextField("title", "Effective Java", Field.Store.YES));
            doc1.add(new TextField("content", "Java programming best practices", Field.Store.YES));
            doc1.add(new FacetField("category", "Programming", "Java"));
            doc1.add(new FacetField("level", "Advanced"));
            doc1.add(new DoublePoint("price", 45.99));
            doc1.add(new StoredField("price", 45.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc1));

            // 문서 2
            Document doc2 = new Document();
            doc2.add(new TextField("title", "Clean Code", Field.Store.YES));
            doc2.add(new TextField("content", "Writing clean and maintainable code", Field.Store.YES));
            doc2.add(new FacetField("category", "Programming", "General"));
            doc2.add(new FacetField("level", "Intermediate"));
            doc2.add(new DoublePoint("price", 39.99));
            doc2.add(new StoredField("price", 39.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc2));

            // 문서 3
            Document doc3 = new Document();
            doc3.add(new TextField("title", "Python Crash Course", Field.Store.YES));
            doc3.add(new TextField("content", "Learn Python programming from scratch", Field.Store.YES));
            doc3.add(new FacetField("category", "Programming", "Python"));
            doc3.add(new FacetField("level", "Beginner"));
            doc3.add(new DoublePoint("price", 29.99));
            doc3.add(new StoredField("price", 29.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc3));

            // 문서 4
            Document doc4 = new Document();
            doc4.add(new TextField("title", "Database Design", Field.Store.YES));
            doc4.add(new TextField("content", "Relational database design patterns", Field.Store.YES));
            doc4.add(new FacetField("category", "Database", "Relational"));
            doc4.add(new FacetField("level", "Intermediate"));
            doc4.add(new DoublePoint("price", 59.99));
            doc4.add(new StoredField("price", 59.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc4));

            // 문서 5
            Document doc5 = new Document();
            doc5.add(new TextField("title", "MongoDB Essentials", Field.Store.YES));
            doc5.add(new TextField("content", "NoSQL database fundamentals", Field.Store.YES));
            doc5.add(new FacetField("category", "Database", "NoSQL"));
            doc5.add(new FacetField("level", "Beginner"));
            doc5.add(new DoublePoint("price", 35.99));
            doc5.add(new StoredField("price", 35.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc5));

            // 문서 6
            Document doc6 = new Document();
            doc6.add(new TextField("title", "Java Concurrency", Field.Store.YES));
            doc6.add(new TextField("content", "Multithreading and parallel programming", Field.Store.YES));
            doc6.add(new FacetField("category", "Programming", "Java"));
            doc6.add(new FacetField("level", "Advanced"));
            doc6.add(new DoublePoint("price", 49.99));
            doc6.add(new StoredField("price", 49.99));
            indexWriter.addDocument(facetsConfig.build(taxoWriter, doc6));

            indexWriter.commit();
        }
    }

    /**
     * 1. 기본 패싯 검색
     */
    public void basicFacetSearch() throws IOException {
        System.out.println("=== 기본 패싯 검색 ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        Directory taxoDir = new ByteBuffersDirectory();

        // 색인 생성
        indexDocumentsWithFacets(indexDir, taxoDir);

        try (DirectoryReader indexReader = DirectoryReader.open(indexDir);
             DirectoryTaxonomyReader taxoReader = new DirectoryTaxonomyReader(taxoDir)) {

            IndexSearcher searcher = new IndexSearcher(indexReader);
            FacetsCollector fc = new FacetsCollector();

            // 모든 문서 검색
            Query query = new MatchAllDocsQuery();
            FacetsCollector.search(searcher, query, 10, fc);

            // 패싯 집계
            Facets facets = new FastTaxonomyFacetCounts(taxoReader, new FacetsConfig(), fc);

            // 카테고리별 집계
            System.out.println("카테고리별 집계:");
            FacetResult categoryResult = facets.getTopChildren(10, "category");
            printFacetResult(categoryResult);

            System.out.println("\n레벨별 집계:");
            FacetResult levelResult = facets.getTopChildren(10, "level");
            printFacetResult(levelResult);
        }

        indexDir.close();
        taxoDir.close();
    }

    /**
     * 2. 특정 카테고리 드릴다운
     */
    public void drillDownExample() throws IOException {
        System.out.println("\n=== 드릴다운 예제 (Programming 카테고리) ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        Directory taxoDir = new ByteBuffersDirectory();

        indexDocumentsWithFacets(indexDir, taxoDir);

        try (DirectoryReader indexReader = DirectoryReader.open(indexDir);
             DirectoryTaxonomyReader taxoReader = new DirectoryTaxonomyReader(taxoDir)) {

            IndexSearcher searcher = new IndexSearcher(indexReader);
            FacetsConfig config = new FacetsConfig();

            // Programming 카테고리로 드릴다운
            DrillDownQuery ddq = new DrillDownQuery(config);
            ddq.add("category", "Programming");

            FacetsCollector fc = new FacetsCollector();
            TopDocs topDocs = FacetsCollector.search(searcher, ddq, 10, fc);

            System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

            // 검색 결과 출력
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("제목: " + doc.get("title"));
                System.out.println("가격: $" + doc.get("price"));
                System.out.println();
            }

            // 하위 카테고리 집계
            Facets facets = new FastTaxonomyFacetCounts(taxoReader, config, fc);
            System.out.println("Programming 하위 카테고리:");
            FacetResult result = facets.getTopChildren(10, "category", "Programming");
            printFacetResult(result);

            System.out.println("\n레벨별 집계:");
            FacetResult levelResult = facets.getTopChildren(10, "level");
            printFacetResult(levelResult);
        }

        indexDir.close();
        taxoDir.close();
    }

    /**
     * 3. 다중 패싯 드릴다운
     */
    public void multiDrillDownExample() throws IOException {
        System.out.println("\n=== 다중 드릴다운 (Programming + Beginner) ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        Directory taxoDir = new ByteBuffersDirectory();

        indexDocumentsWithFacets(indexDir, taxoDir);

        try (DirectoryReader indexReader = DirectoryReader.open(indexDir);
             DirectoryTaxonomyReader taxoReader = new DirectoryTaxonomyReader(taxoDir)) {

            IndexSearcher searcher = new IndexSearcher(indexReader);
            FacetsConfig config = new FacetsConfig();

            // Programming 카테고리 + Beginner 레벨
            DrillDownQuery ddq = new DrillDownQuery(config);
            ddq.add("category", "Programming");
            ddq.add("level", "Beginner");

            FacetsCollector fc = new FacetsCollector();
            TopDocs topDocs = FacetsCollector.search(searcher, ddq, 10, fc);

            System.out.println("검색 결과: " + topDocs.totalHits + "개\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("제목: " + doc.get("title"));
                System.out.println("내용: " + doc.get("content"));
                System.out.println("가격: $" + doc.get("price"));
                System.out.println();
            }
        }

        indexDir.close();
        taxoDir.close();
    }

    /**
     * 4. 텍스트 검색 + 패싯
     */
    public void searchWithFacetsExample() throws IOException {
        System.out.println("\n=== 텍스트 검색 + 패싯 (\"database\" 검색) ===\n");

        Directory indexDir = new ByteBuffersDirectory();
        Directory taxoDir = new ByteBuffersDirectory();

        indexDocumentsWithFacets(indexDir, taxoDir);

        try (DirectoryReader indexReader = DirectoryReader.open(indexDir);
             DirectoryTaxonomyReader taxoReader = new DirectoryTaxonomyReader(taxoDir)) {

            IndexSearcher searcher = new IndexSearcher(indexReader);
            FacetsConfig config = new FacetsConfig();

            // "database" 텍스트 검색
            Query textQuery = new TermQuery(new org.apache.lucene.index.Term("content", "database"));

            FacetsCollector fc = new FacetsCollector();
            TopDocs topDocs = FacetsCollector.search(searcher, textQuery, 10, fc);

            System.out.println("\"database\" 검색 결과: " + topDocs.totalHits + "개\n");

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                System.out.println("제목: " + doc.get("title"));
                System.out.println("가격: $" + doc.get("price"));
                System.out.println();
            }

            // 패싯 집계
            Facets facets = new FastTaxonomyFacetCounts(taxoReader, config, fc);

            System.out.println("카테고리별 집계:");
            FacetResult categoryResult = facets.getTopChildren(10, "category");
            printFacetResult(categoryResult);

            System.out.println("\n레벨별 집계:");
            FacetResult levelResult = facets.getTopChildren(10, "level");
            printFacetResult(levelResult);
        }

        indexDir.close();
        taxoDir.close();
    }

    /**
     * 패싯 결과 출력 헬퍼 메서드
     */
    private void printFacetResult(FacetResult result) {
        if (result == null) {
            System.out.println("  결과 없음");
            return;
        }

        for (LabelAndValue lv : result.labelValues) {
            System.out.println("  " + lv.label + ": " + lv.value + "개");
        }
    }

    public static void main(String[] args) {
        FacetedSearchExample example = new FacetedSearchExample();

        try {
            example.basicFacetSearch();
            System.out.println("\n" + "=".repeat(60));

            example.drillDownExample();
            System.out.println("\n" + "=".repeat(60));

            example.multiDrillDownExample();
            System.out.println("\n" + "=".repeat(60));

            example.searchWithFacetsExample();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
