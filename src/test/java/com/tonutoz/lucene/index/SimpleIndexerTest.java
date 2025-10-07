package com.tonutoz.lucene.index;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.store.Directory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class SimpleIndexerTest {

    private SimpleIndexer indexer;

    @BeforeEach
    void setUp() {
        indexer = new SimpleIndexer();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (indexer != null) {
            indexer.close();
        }
    }

    @Test
    void testIndexSingleDocument() throws IOException {
        // Given
        String title = "Test Document";
        String content = "This is test content";

        // When
        indexer.indexDocument(title, content);

        // Then
        Directory directory = indexer.getDirectory();
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            assertEquals(1, reader.numDocs(), "색인된 문서 개수가 1개여야 합니다");
        }
    }

    @Test
    void testIndexMultipleDocuments() throws IOException {
        // Given
        String[][] documents = {
            {"Doc1", "Content 1"},
            {"Doc2", "Content 2"},
            {"Doc3", "Content 3"}
        };

        // When
        indexer.indexDocuments(documents);

        // Then
        Directory directory = indexer.getDirectory();
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            assertEquals(3, reader.numDocs(), "색인된 문서 개수가 3개여야 합니다");
        }
    }
}
