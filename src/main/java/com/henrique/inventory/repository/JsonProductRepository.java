package com.henrique.inventory.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henrique.inventory.exception.StorageException;
import com.henrique.inventory.model.Product;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JsonProductRepository implements ProductRepository {

    private final Path file;
    private final ObjectMapper mapper;
    private final Map<String, Product> products = new LinkedHashMap<>();

    public JsonProductRepository(Path file, ObjectMapper mapper) {
        this.file = file;
        this.mapper = mapper;
        load();
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            if (Files.size(file) == 0) {
                return;
            }
            List<Product> loaded = mapper.readValue(
                    file.toFile(), new TypeReference<List<Product>>() {});
            for (Product p : loaded) {
                products.put(p.sku(), p);
            }
        } catch (IOException e) {
            throw new StorageException("Falha ao ler o arquivo de estoque: " + file, e);
        }
    }

    private void persist() {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            mapper.writerWithDefaultPrettyPrinter()
                  .writeValue(file.toFile(), new ArrayList<>(products.values()));
        } catch (IOException e) {
            throw new StorageException("Falha ao gravar o arquivo de estoque: " + file, e);
        }
    }

    @Override
    public List<Product> findAll() {
        return new ArrayList<>(products.values());
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        return Optional.ofNullable(products.get(sku));
    }

    @Override
    public void save(Product product) {
        products.put(product.sku(), product);
        persist();
    }

    @Override
    public void deleteBySku(String sku) {
        products.remove(sku);
        persist();
    }
}
