package com.henrique.inventory.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String sku, int requested, int available) {
        super("Nao da pra vender " + requested + " unidade(s) do codigo '" + sku
                + "': so tem " + available + " em estoque.");
    }
}
