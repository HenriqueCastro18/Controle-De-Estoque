package com.henrique.inventory.service;

import com.henrique.inventory.exception.DuplicateSkuException;
import com.henrique.inventory.exception.InsufficientStockException;
import com.henrique.inventory.exception.ProductNotFoundException;
import com.henrique.inventory.model.Product;
import com.henrique.inventory.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private InventoryService service;

    private Product sampleProduct(int quantity) {
        return new Product("BEB-COCA-2L", "Coca-Cola", "Coca-Cola", "2L",
                new BigDecimal("9.99"), quantity);
    }

    @Test
    void addProduct_whenSkuIsNew_savesIt() {
        Product product = sampleProduct(10);
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.empty());

        service.addProduct(product);

        verify(repository).save(product);
    }

    @Test
    void addProduct_whenSkuAlreadyExists_throwsAndDoesNotSave() {
        Product product = sampleProduct(10);
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> service.addProduct(product))
                .isInstanceOf(DuplicateSkuException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void sell_whenEnoughStock_savesDecrementedQuantity() {
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.of(sampleProduct(10)));

        Product result = service.sell("BEB-COCA-2L", 3);

        assertThat(result.quantity()).isEqualTo(7);
        verify(repository).save(argThat(p -> p.quantity() == 7));
    }

    @Test
    void sell_whenNotEnoughStock_throwsAndDoesNotSave() {
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.of(sampleProduct(2)));

        assertThatThrownBy(() -> service.sell("BEB-COCA-2L", 5))
                .isInstanceOf(InsufficientStockException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void sell_whenSkuMissing_throwsNotFound() {
        when(repository.findBySku("GHOST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sell("GHOST", 1))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void sell_whenUnitsNotPositive_throwsBeforeTouchingRepository() {
        assertThatThrownBy(() -> service.sell("BEB-COCA-2L", 0))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void restock_increasesQuantity() {
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.of(sampleProduct(4)));

        Product result = service.restock("BEB-COCA-2L", 6);

        assertThat(result.quantity()).isEqualTo(10);
        verify(repository).save(argThat(p -> p.quantity() == 10));
    }

    @Test
    void removeProduct_whenMissing_throwsAndDoesNotDelete() {
        when(repository.findBySku("GHOST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeProduct("GHOST"))
                .isInstanceOf(ProductNotFoundException.class);

        verify(repository, never()).deleteBySku(any());
    }

    @Test
    void removeProduct_whenPresent_deletesIt() {
        when(repository.findBySku("BEB-COCA-2L")).thenReturn(Optional.of(sampleProduct(1)));

        service.removeProduct("BEB-COCA-2L");

        verify(repository).deleteBySku("BEB-COCA-2L");
    }
}
