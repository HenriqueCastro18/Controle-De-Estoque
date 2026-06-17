package com.henrique.inventory.exception;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(String sku) {
        super("Nenhum produto encontrado com o codigo '" + sku + "'.");
    }
}
