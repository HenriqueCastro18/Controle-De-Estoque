package com.henrique.inventory.service;

import com.henrique.inventory.exception.DuplicateSkuException;
import com.henrique.inventory.exception.InsufficientStockException;
import com.henrique.inventory.exception.ProductNotFoundException;
import com.henrique.inventory.model.Product;
import com.henrique.inventory.repository.ProductRepository;

import java.util.List;

public class InventoryService {

    private final ProductRepository repository;

    public InventoryService(ProductRepository repository) {
        this.repository = repository;
    }

    public void addProduct(Product product) {
        repository.findBySku(product.sku()).ifPresent(existing -> {
            throw new DuplicateSkuException(product.sku());
        });
        repository.save(product);
    }

    public List<Product> listProducts() {
        return repository.findAll();
    }

    public Product sell(String sku, int units) {
        requirePositive(units);
        Product product = require(sku);
        if (product.quantity() < units) {
            throw new InsufficientStockException(sku, units, product.quantity());
        }
        Product updated = product.withQuantity(product.quantity() - units);
        repository.save(updated);
        return updated;
    }

    public Product restock(String sku, int units) {
        requirePositive(units);
        Product product = require(sku);
        Product updated = product.withQuantity(product.quantity() + units);
        repository.save(updated);
        return updated;
    }

    public void removeProduct(String sku) {
        require(sku);
        repository.deleteBySku(sku);
    }

    private Product require(String sku) {
        return repository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));
    }

    private void requirePositive(int units) {
        if (units <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
    }
}
