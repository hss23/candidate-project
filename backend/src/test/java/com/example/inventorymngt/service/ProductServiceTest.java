package com.example.inventorymngt.service;

import com.example.inventorymngt.entity.Category;
import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.entity.ProductRepo;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Covers the IMS business rules from PRODUCT.md section 2.3. */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepo productRepo;

    @InjectMocks
    private ProductService productService;

    private static ProductEntitiy product(Long id, Integer stock) {
        ProductEntitiy product = new ProductEntitiy();
        product.setId(id);
        product.setName("Running Shoes");
        product.setCategory(Category.SPORTS);
        product.setPrice(89.50);
        product.setStock(stock);
        return product;
    }

    /** save() returns whatever it was handed, so assertions can inspect the persisted state. */
    private void echoSave() {
        when(productRepo.save(any(ProductEntitiy.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Nested
    @DisplayName("creating a product")
    class AddProduct {

        @Test
        @DisplayName("always starts at zero stock, ignoring any stock the client sent")
        void forcesZeroStock() {
            echoSave();
            ProductEntitiy payload = product(null, 500);

            ProductEntitiy created = productService.addProduct(payload);

            assertThat(created.getStock()).isZero();
        }

        @Test
        @DisplayName("ignores a client supplied id so an existing product cannot be overwritten")
        void clearsClientSuppliedId() {
            echoSave();

            ProductEntitiy created = productService.addProduct(product(42L, 0));

            assertThat(created.getId()).isNull();
        }
    }

    @Nested
    @DisplayName("reading products")
    class ReadProducts {

        @Test
        @DisplayName("listing excludes soft deleted products")
        void listExcludesDeleted() {
            when(productRepo.findByDeletedAtIsNull()).thenReturn(List.of(product(1L, 5)));

            assertThat(productService.getProducts()).hasSize(1);
            verify(productRepo, never()).findAll();
        }

        @Test
        @DisplayName("a missing product is reported as not found, not as a server error")
        void missingProductIsNotFound() {
            when(productRepo.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProduct(99L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("updating a product")
    class UpdateProduct {

        @Test
        @DisplayName("changes the editable fields but never the stock level")
        void doesNotTouchStock() {
            ProductEntitiy existing = product(1L, 7);
            when(productRepo.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(existing));
            echoSave();

            ProductEntitiy payload = product(1L, 999);
            payload.setName("Trail Shoes");
            payload.setPrice(120.00);

            ProductEntitiy updated = productService.updateProduct(1L, payload);

            assertThat(updated.getName()).isEqualTo("Trail Shoes");
            assertThat(updated.getPrice()).isEqualTo(120.00);
            assertThat(updated.getStock()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("deleting a product")
    class DeleteProduct {

        @Test
        @DisplayName("is a soft delete, so orders referencing the product keep a valid row")
        void softDeletes() {
            ProductEntitiy existing = product(1L, 5);
            when(productRepo.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(existing));
            echoSave();

            productService.deleteProduct(1L);

            ArgumentCaptor<ProductEntitiy> saved = ArgumentCaptor.forClass(ProductEntitiy.class);
            verify(productRepo).save(saved.capture());
            assertThat(saved.getValue().getDeletedAt()).isNotNull();
            verify(productRepo, never()).deleteById(anyLong());
        }

        @Test
        @DisplayName("a product that is already gone is reported as not found")
        void missingProductIsNotFound() {
            when(productRepo.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.deleteProduct(99L))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("adjusting stock")
    class AdjustStock {

        @Test
        @DisplayName("adds the requested amount")
        void increases() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, 5)));
            echoSave();

            assertThat(productService.adjustStock(1L, 3).getStock()).isEqualTo(8);
        }

        @Test
        @DisplayName("subtracts a negative amount")
        void decreases() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, 5)));
            echoSave();

            assertThat(productService.adjustStock(1L, -2).getStock()).isEqualTo(3);
        }

        @Test
        @DisplayName("may take stock down to exactly zero")
        void allowsExactlyZero() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, 5)));
            echoSave();

            assertThat(productService.adjustStock(1L, -5).getStock()).isZero();
        }

        @Test
        @DisplayName("refuses to take stock below zero and leaves the product untouched")
        void rejectsNegativeResult() {
            ProductEntitiy existing = product(1L, 2);
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(existing));

            assertThatThrownBy(() -> productService.adjustStock(1L, -3))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("below zero");

            assertThat(existing.getStock()).isEqualTo(2);
            verify(productRepo, never()).save(any(ProductEntitiy.class));
        }

        @Test
        @DisplayName("treats a product with no stock value as zero rather than failing")
        void handlesNullStock() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, null)));
            echoSave();

            assertThat(productService.adjustStock(1L, 4).getStock()).isEqualTo(4);
        }

        @Test
        @DisplayName("rejects an adjustment that would exceed the maximum stock level")
        void rejectsOverflow() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, ProductEntitiy.MAX_STOCK)));

            assertThatThrownBy(() -> productService.adjustStock(1L, 1))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("exceed");
        }

        @Test
        @DisplayName("rejects a zero or missing amount")
        void rejectsNoOpAmount() {
            assertThatThrownBy(() -> productService.adjustStock(1L, 0))
                    .isInstanceOf(BusinessRuleException.class);
            assertThatThrownBy(() -> productService.adjustStock(1L, null))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        @DisplayName("a missing product is reported as not found")
        void missingProductIsNotFound() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.adjustStock(99L, 1))
                    .isInstanceOf(NotFoundException.class);
        }
    }
}
