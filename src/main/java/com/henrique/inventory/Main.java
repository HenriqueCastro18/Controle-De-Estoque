package com.henrique.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.henrique.inventory.cli.InventoryCli;
import com.henrique.inventory.repository.JsonProductRepository;
import com.henrique.inventory.repository.ProductRepository;
import com.henrique.inventory.service.InventoryService;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Path dataFile = Path.of("data", "products.json");
        ObjectMapper mapper = new ObjectMapper();

        ProductRepository repository = new JsonProductRepository(dataFile, mapper);
        InventoryService service = new InventoryService(repository);

        try (Scanner scanner = new Scanner(System.in)) {
            new InventoryCli(service, scanner).run();
        }
    }
}
