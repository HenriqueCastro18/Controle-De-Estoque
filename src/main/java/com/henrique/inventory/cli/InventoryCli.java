package com.henrique.inventory.cli;

import com.henrique.inventory.exception.DuplicateSkuException;
import com.henrique.inventory.exception.InsufficientStockException;
import com.henrique.inventory.exception.ProductNotFoundException;
import com.henrique.inventory.exception.StorageException;
import com.henrique.inventory.model.Product;
import com.henrique.inventory.service.InventoryService;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class InventoryCli {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private static final DecimalFormat MONEY =
            new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.of("pt", "BR")));

    private static final int[] COLS = {16, 20, 13, 8, 12, 4};
    private static final String ROW_FORMAT =
            "  | %-16s | %-20s | %-13s | %-8s | %12s | %4s |%n";

    private final InventoryService service;
    private final Scanner in;

    public InventoryCli(InventoryService service, Scanner in) {
        this.service = service;
        this.in = in;
    }

    public void run() {
        printBanner();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = in.nextLine().trim();
            System.out.println();
            try {
                switch (choice) {
                    case "1" -> addProduct();
                    case "2" -> listProducts();
                    case "3" -> sell();
                    case "4" -> restock();
                    case "5" -> remove();
                    case "0" -> running = false;
                    default -> warn("Opcao invalida. Digite um numero do menu (0-5).");
                }
            } catch (DuplicateSkuException | ProductNotFoundException
                     | InsufficientStockException | IllegalArgumentException e) {
                warn(e.getMessage());
            } catch (StorageException e) {
                warn("Erro de armazenamento: " + e.getMessage());
            }
        }
        System.out.println();
        System.out.println("  Ate logo! Estoque salvo em data/products.json");
        System.out.println();
    }

    private void printBanner() {
        System.out.println();
        System.out.println("  ============================================================");
        System.out.println("        C O N T R O L E   D E   E S T O Q U E");
        System.out.println("        Mercado / Supermercado");
        System.out.println("  ============================================================");
    }

    private void printMenu() {
        int count = service.listProducts().size();
        System.out.println();
        System.out.println("  +--------------------------------------------+");
        System.out.printf( "  |  MENU                %3d produto(s) salvo(s)|%n", count);
        System.out.println("  +--------------------------------------------+");
        System.out.println("  |  1  Adicionar produto                      |");
        System.out.println("  |  2  Listar produtos                        |");
        System.out.println("  |  3  Vender unidades                        |");
        System.out.println("  |  4  Repor estoque                          |");
        System.out.println("  |  5  Remover produto                        |");
        System.out.println("  |  0  Sair                                   |");
        System.out.println("  +--------------------------------------------+");
        System.out.print("  Escolha uma opcao: ");
    }

    private void addProduct() {
        section("ADICIONAR PRODUTO");
        System.out.println("  Preencha cada campo. O [exemplo] mostra o formato esperado.");
        System.out.println();

        String sku   = ask("Codigo",      "BEB-COCA-2L");
        String name  = ask("Produto",     "Coca-Cola");
        String brand = ask("Marca",       "Coca-Cola");
        String size  = ask("Volume/Peso", "2L");
        BigDecimal price = parsePrice(ask("Preco (R$)", "9,99"));
        int quantity = parseQuantity(ask("Quantidade", "40"));

        Product product = new Product(sku, name, brand, size, price, quantity);
        service.addProduct(product);

        ok("Produto adicionado:");
        printProductCard(product);
    }

    private void listProducts() {
        section("PRODUTOS");
        List<Product> products = service.listProducts();
        if (products.isEmpty()) {
            System.out.println("  (estoque vazio - use a opcao 1 para adicionar um produto)");
            return;
        }
        printTable(products);
        printSummary(products);
    }

    private void sell() {
        section("VENDER UNIDADES");
        String sku = ask("Codigo", "BEB-COCA-2L");
        int units = parseQuantity(ask("Unidades para vender", "2"));

        Product updated = service.sell(sku, units);
        ok("Vendido(s) " + units + " unidade(s) de " + updated.name() + ".");
        System.out.println("     Estoque restante: " + updated.quantity());
    }

    private void restock() {
        section("REPOR ESTOQUE");
        String sku = ask("Codigo", "BEB-COCA-2L");
        int units = parseQuantity(ask("Unidades para repor", "10"));

        Product updated = service.restock(sku, units);
        ok("Reposto(s) " + units + " unidade(s) de " + updated.name() + ".");
        System.out.println("     Novo estoque: " + updated.quantity());
    }

    private void remove() {
        section("REMOVER PRODUTO");
        String sku = ask("Codigo", "BEB-COCA-2L");
        service.removeProduct(sku);
        ok("Produto '" + sku + "' removido.");
    }

    private void printTable(List<Product> products) {
        String separator = tableSeparator();
        System.out.println(separator);
        System.out.printf(ROW_FORMAT, "CODIGO", "PRODUTO", "MARCA", "VOL/PESO", "PRECO", "QTD");
        System.out.println(separator);
        for (Product p : products) {
            System.out.printf(ROW_FORMAT,
                    cut(p.sku(), COLS[0]),
                    cut(p.name(), COLS[1]),
                    cut(p.brand(), COLS[2]),
                    cut(p.size(), COLS[3]),
                    money(p.price()),
                    p.quantity());
        }
        System.out.println(separator);
    }

    private String tableSeparator() {
        StringBuilder sb = new StringBuilder("  +");
        for (int width : COLS) {
            sb.append("-".repeat(width + 2)).append("+");
        }
        return sb.toString();
    }

    private void printSummary(List<Product> products) {
        int totalUnits = products.stream().mapToInt(Product::quantity).sum();
        BigDecimal totalValue = products.stream()
                .map(p -> p.price().multiply(BigDecimal.valueOf(p.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        System.out.printf("  %d produto(s) | %d unidade(s) em estoque | valor total %s%n",
                products.size(), totalUnits, money(totalValue));

        String lowStock = products.stream()
                .filter(p -> p.quantity() <= LOW_STOCK_THRESHOLD)
                .map(p -> p.sku() + " (" + p.quantity() + ")")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        if (!lowStock.isEmpty()) {
            System.out.println("  [!] Estoque baixo (<= " + LOW_STOCK_THRESHOLD + "): " + lowStock);
        }
    }

    private void printProductCard(Product p) {
        System.out.println("     Codigo ...... " + p.sku());
        System.out.println("     Produto ..... " + p.name());
        System.out.println("     Marca ....... " + p.brand());
        System.out.println("     Volume/Peso . " + p.size());
        System.out.println("     Preco ....... " + money(p.price()));
        System.out.println("     Quantidade .. " + p.quantity());
    }

    private String ask(String label, String example) {
        System.out.printf("  %s [ex: %s]: ", label, example);
        return in.nextLine().trim();
    }

    private BigDecimal parsePrice(String raw) {
        return new BigDecimal(raw.replace(",", "."));
    }

    private int parseQuantity(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + raw + "' nao e um numero inteiro");
        }
    }

    private String money(BigDecimal value) {
        return "R$ " + MONEY.format(value);
    }

    private String cut(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1) + "~";
    }

    private void section(String title) {
        System.out.println("  --- " + title + " ---");
    }

    private void ok(String message) {
        System.out.println("  [OK] " + message);
    }

    private void warn(String message) {
        System.out.println("  [X] " + message);
    }
}
