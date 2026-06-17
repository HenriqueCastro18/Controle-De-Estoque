package com.henrique.inventory.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.henrique.inventory.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

class JsonProductRepositoryTest {

    @TempDir
    Path tempDir;

    private final ObjectMapper mapper = new ObjectMapper();

    private Product sample() {
        return new Product("BEB-COCA-2L", "Coca-Cola", "Coca-Cola", "2L",
                new BigDecimal("9.99"), 10);
    }

    @Test
    void saveThenReload_preservesState_roundTrip() {
        Path file = tempDir.resolve("products.json");

        ProductRepository writer = new JsonProductRepository(file, mapper);
        writer.save(sample());

        ProductRepository reader = new JsonProductRepository(file, mapper);
        Optional<Product> loaded = reader.findBySku("BEB-COCA-2L");

        assertThat(loaded).isPresent();
        Product p = loaded.get();
        assertThat(p.name()).isEqualTo("Coca-Cola");
        assertThat(p.quantity()).isEqualTo(10);
        assertThat(p.price()).isEqualByComparingTo("9.99");
    }

    @Test
    void newRepository_whenFileDoesNotExist_startsEmpty() {
        Path missing = tempDir.resolve("does-not-exist.json");

        ProductRepository repo = new JsonProductRepository(missing, mapper);

        assertThat(repo.findAll()).isEmpty();
    }

    @Test
    void newRepository_whenFileIsEmpty_startsEmpty() throws Exception {
        Path empty = tempDir.resolve("empty.json");
        Files.createFile(empty);

        ProductRepository repo = new JsonProductRepository(empty, mapper);

        assertThat(repo.findAll()).isEmpty();
    }

    @Test
    void deleteBySku_removesFromFile() {
        Path file = tempDir.resolve("products.json");
        ProductRepository repo = new JsonProductRepository(file, mapper);
        repo.save(sample());

        repo.deleteBySku("BEB-COCA-2L");

        ProductRepository reloaded = new JsonProductRepository(file, mapper);
        assertThat(reloaded.findBySku("BEB-COCA-2L")).isEmpty();
    }
}
