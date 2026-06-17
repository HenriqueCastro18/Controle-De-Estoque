package com.henrique.inventory.exception;

public class DuplicateSkuException extends RuntimeException {
    public DuplicateSkuException(String sku) {
        super("Ja existe um produto com o codigo '" + sku + "'.");
    }
}
