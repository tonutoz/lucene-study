package com.tonutoz.lucene.index;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

/**
 * 파일 시스템 기반 색인 예제
 * FSDirectory를 사용하여 디스크에 영구적으로 색인 저장
 */
public class FileSystemIndexer {

    private final Path indexPath;
    private final StandardAnalyzer analyzer;

    public FileSystemIndexer(String indexPath) {
        this.indexPath = Paths.get(indexPath);
        this.analyzer = new StandardAnalyzer();
    }

    /**
     * 다양한 필드 타입을 가진 문서 색인
     */
    public void indexDocuments() throws IOException {
        try (Directory directory = FSDirectory.open(indexPath);
             IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(analyzer))) {

            // 문서 1: 기술 서적
            Document doc1 = new Document();
            doc1.add(new TextField("title", "Effective Java", Field.Store.YES));
            doc1.add(new TextField("author", "Joshua Bloch", Field.Store.YES));
            doc1.add(new TextField("content", "Java programming best practices and design patterns", Field.Store.YES));
            doc1.add(new StringField("category", "programming", Field.Store.YES)); // 정확한 매칭용
            doc1.add(new IntPoint("year", 2018)); // 숫자 범위 검색용
            doc1.add(new StoredField("year", 2018)); // 저장용 (검색 불가)
            doc1.add(new DoublePoint("price", 45.99));
            doc1.add(new StoredField("price", 45.99));
            doc1.add(new NumericDocValuesField("rating", 95)); // 정렬/집계용
            writer.addDocument(doc1);

            // 문서 2: 프로그래밍 서적
            Document doc2 = new Document();
            doc2.add(new TextField("title", "Clean Code", Field.Store.YES));
            doc2.add(new TextField("author", "Robert C. Martin", Field.Store.YES));
            doc2.add(new TextField("content", "Writing readable and maintainable code", Field.Store.YES));
            doc2.add(new StringField("category", "programming", Field.Store.YES));
            doc2.add(new IntPoint("year", 2008));
            doc2.add(new StoredField("year", 2008));
            doc2.add(new DoublePoint("price", 39.99));
            doc2.add(new StoredField("price", 39.99));
            doc2.add(new NumericDocValuesField("rating", 92));
            writer.addDocument(doc2);

            // 문서 3: 알고리즘 서적
            Document doc3 = new Document();
            doc3.add(new TextField("title", "Introduction to Algorithms", Field.Store.YES));
            doc3.add(new TextField("author", "Thomas H. Cormen", Field.Store.YES));
            doc3.add(new TextField("content", "Comprehensive guide to algorithms and data structures", Field.Store.YES));
            doc3.add(new StringField("category", "algorithms", Field.Store.YES));
            doc3.add(new IntPoint("year", 2009));
            doc3.add(new StoredField("year", 2009));
            doc3.add(new DoublePoint("price", 89.99));
            doc3.add(new StoredField("price", 89.99));
            doc3.add(new NumericDocValuesField("rating", 98));
            writer.addDocument(doc3);

            // 문서 4: 데이터베이스 서적
            Document doc4 = new Document();
            doc4.add(new TextField("title", "Database System Concepts", Field.Store.YES));
            doc4.add(new TextField("author", "Abraham Silberschatz", Field.Store.YES));
            doc4.add(new TextField("content", "Fundamental concepts of database management systems", Field.Store.YES));
            doc4.add(new StringField("category", "database", Field.Store.YES));
            doc4.add(new IntPoint("year", 2020));
            doc4.add(new StoredField("year", 2020));
            doc4.add(new DoublePoint("price", 79.99));
            doc4.add(new StoredField("price", 79.99));
            doc4.add(new NumericDocValuesField("rating", 90));
            writer.addDocument(doc4);

            // 문서 5: 네트워크 서적
            Document doc5 = new Document();
            doc5.add(new TextField("title", "Computer Networks", Field.Store.YES));
            doc5.add(new TextField("author", "Andrew S. Tanenbaum", Field.Store.YES));
            doc5.add(new TextField("content", "Networks protocols and internet architecture", Field.Store.YES));
            doc5.add(new StringField("category", "networking", Field.Store.YES));
            doc5.add(new IntPoint("year", 2021));
            doc5.add(new StoredField("year", 2021));
            doc5.add(new DoublePoint("price", 69.99));
            doc5.add(new StoredField("price", 69.99));
            doc5.add(new NumericDocValuesField("rating", 88));
            writer.addDocument(doc5);

            writer.commit();
        }
    }

    public Path getIndexPath() {
        return indexPath;
    }

    public void close() throws IOException {
        analyzer.close();
    }
}
