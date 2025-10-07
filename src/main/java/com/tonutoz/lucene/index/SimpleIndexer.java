package com.tonutoz.lucene.index;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.ByteBuffersDirectory;

import java.io.IOException;

/**
 * 간단한 Lucene 색인 생성 예제
 */
public class SimpleIndexer {

    private final Directory directory;
    private final StandardAnalyzer analyzer;

    public SimpleIndexer() {
        this.directory = new ByteBuffersDirectory(); // 메모리 기반 디렉토리
        this.analyzer = new StandardAnalyzer();
    }

    /**
     * 문서를 색인에 추가
     */
    public void indexDocument(String title, String content) throws IOException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            Document doc = new Document();
            doc.add(new TextField("title", title, Field.Store.YES));
            doc.add(new TextField("content", content, Field.Store.YES));
            writer.addDocument(doc);
            writer.commit();
        }
    }

    /**
     * 여러 문서를 한번에 색인
     */
    public void indexDocuments(String[][] docs) throws IOException {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);

        try (IndexWriter writer = new IndexWriter(directory, config)) {
            for (String[] docData : docs) {
                Document doc = new Document();
                doc.add(new TextField("title", docData[0], Field.Store.YES));
                doc.add(new TextField("content", docData[1], Field.Store.YES));
                writer.addDocument(doc);
            }
            writer.commit();
        }
    }

    public Directory getDirectory() {
        return directory;
    }

    public void close() throws IOException {
        directory.close();
        analyzer.close();
    }
}
