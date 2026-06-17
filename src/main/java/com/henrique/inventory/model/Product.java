package com.henrique.inventory.model;

import java.math.BigDecimal;

public record Product(
        String sku,
        String name,
        String brand,
        String size,
        BigDecimal price,
        int quantity
) {

    public Product {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("Informe o codigo do produto.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do produto.");
        }
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("O preco nao pode ser negativo.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("A quantidade nao pode ser negativa.");
        }
    }

    public Product withQuantity(int newQuantity) {
        return new Product(sku, name, brand, size, price, newQuantity);
    }
}
