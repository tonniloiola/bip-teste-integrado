package com.example.ejb.service;

import com.example.ejb.entity.Beneficio;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeneficioEjbServiceTest {

    @Mock EntityManager em;
    @InjectMocks BeneficioEjbService service;

    Beneficio b1, b2;

    @BeforeEach
    void setUp() {
        b1 = beneficio(1L, new BigDecimal("1000.00"), true);
        b2 = beneficio(2L, new BigDecimal("500.00"),  true);
    }

    // ─── Transfer ─────────────────────────────────────────────

    @Nested @DisplayName("transfer()")
    class TransferTests {

        @Test @DisplayName("Happy path: deducts from source and adds to destination")
        void happyPath() {
            mockLock(1L, b1);
            mockLock(2L, b2);

            service.transfer(1L, 2L, new BigDecimal("300.00"));

            assertEquals(new BigDecimal("700.00"), b1.getValor());
            assertEquals(new BigDecimal("800.00"), b2.getValor());
            verify(em, times(1)).merge(b1);
            verify(em, times(1)).merge(b2);
        }

        @Test @DisplayName("Throws when amount exceeds balance")
        void insufficientBalance() {
            mockLock(1L, b1);
            mockLock(2L, b2);

            assertThrows(IllegalStateException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("9999.00")));

            // No merge should have been called
            verify(em, never()).merge(any());
        }

        @Test @DisplayName("Throws when fromId == toId")
        void sameId() {
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 1L, BigDecimal.TEN));
        }

        @Test @DisplayName("Throws when amount is zero")
        void zeroAmount() {
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 2L, BigDecimal.ZERO));
        }

        @Test @DisplayName("Throws when amount is negative")
        void negativeAmount() {
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("-50")));
        }

        @Test @DisplayName("Throws when amount is null")
        void nullAmount() {
            assertThrows(NullPointerException.class,
                () -> service.transfer(1L, 2L, null));
        }

        @Test @DisplayName("Throws when source benefício is inactive")
        void inactiveSource() {
            b1.setAtivo(false);
            mockLock(1L, b1);
            mockLock(2L, b2);

            assertThrows(IllegalStateException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("100")));
        }

        @Test @DisplayName("Throws when source ID not found")
        void sourceNotFound() {
            mockLockNotFound(1L);
            mockLock(2L, b2);

            assertThrows(EntityNotFoundException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("100")));
        }

        @Test @DisplayName("Locks in ascending ID order to prevent deadlock (reversed args)")
        void lockOrderIsStable() {
            // Call with toId < fromId — locking order must still be 1L then 2L
            mockLock(1L, b2); // b2 has id=2 but mock uses key 1L for this test path
            mockLock(2L, b1);

            // Rebuild with swapped IDs for this scenario
            b1 = beneficio(2L, new BigDecimal("1000.00"), true);
            b2 = beneficio(1L, new BigDecimal("500.00"),  true);
            mockLock(1L, b2);
            mockLock(2L, b1);

            service.transfer(2L, 1L, new BigDecimal("200.00"));

            // 1L locked first (smaller ID) regardless of argument order
            var inOrder = inOrder(em);
            inOrder.verify(em).find(eq(Beneficio.class), eq(1L), any());
            inOrder.verify(em).find(eq(Beneficio.class), eq(2L), any());
        }
    }

    // ─── CRUD ─────────────────────────────────────────────────

    @Nested @DisplayName("findById()")
    class FindByIdTests {

        @Test @DisplayName("Returns benefício when found")
        void found() {
            when(em.find(Beneficio.class, 1L)).thenReturn(b1);
            assertSame(b1, service.findById(1L));
        }

        @Test @DisplayName("Throws when not found")
        void notFound() {
            when(em.find(Beneficio.class, 99L)).thenReturn(null);
            assertThrows(EntityNotFoundException.class, () -> service.findById(99L));
        }
    }

    // ─── Helpers ──────────────────────────────────────────────

    private static Beneficio beneficio(Long id, BigDecimal valor, boolean ativo) {
        Beneficio b = new Beneficio();
        b.setId(id);
        b.setNome("Beneficio " + id);
        b.setValor(valor);
        b.setAtivo(ativo);
        return b;
    }

    private void mockLock(Long id, Beneficio b) {
        when(em.find(eq(Beneficio.class), eq(id), any())).thenReturn(b);
    }

    private void mockLockNotFound(Long id) {
        when(em.find(eq(Beneficio.class), eq(id), any())).thenReturn(null);
    }
}
