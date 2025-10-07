package com.tonutoz.lucene.index;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileSystemIndexerTest {

    @TempDir
    Path tempDir;

    private FileSystemIndexer indexer;
    private String indexPath;

    @BeforeEach
    void setUp() {
        indexPath = tempDir.resolve("test-index").toString();
        indexer = new FileSystemIndexer(indexPath);
    }

    @AfterEach
    void tearDown() throws IOException {
        if (indexer != null) {
            indexer.close();
        }
    }

    @Test
    void testIndexDocuments() throws IOException {
        // When
        indexer.indexDocuments();

        // Then
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {
            assertEquals(5, reader.numDocs(), "5개의 문서가 색인되어야 합니다");
        }
    }

    @Test
    void testIndexPathExists() throws IOException {
        // When
        indexer.indexDocuments();

        // Then
        assertTrue(indexer.getIndexPath().toFile().exists(), "색인 디렉토리가 존재해야 합니다");
    }

    @Test
    void testDocumentFields() throws IOException {
        // When
        indexer.indexDocuments();

        // Then
        try (Directory directory = FSDirectory.open(indexer.getIndexPath());
             DirectoryReader reader = DirectoryReader.open(directory)) {

            org.apache.lucene.document.Document doc = reader.document(0);

            assertNotNull(doc.get("title"), "title 필드가 존재해야 합니다");
            assertNotNull(doc.get("author"), "author 필드가 존재해야 합니다");
            assertNotNull(doc.get("content"), "content 필드가 존재해야 합니다");
            assertNotNull(doc.get("category"), "category 필드가 존재해야 합니다");
            assertNotNull(doc.get("year"), "year 필드가 존재해야 합니다");
            assertNotNull(doc.get("price"), "price 필드가 존재해야 합니다");
        }
    }
}
