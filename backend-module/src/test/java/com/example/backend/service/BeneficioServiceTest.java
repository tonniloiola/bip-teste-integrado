package com.example.backend.service;

import com.example.backend.dto.BeneficioDTO;
import com.example.backend.entity.Beneficio;
import com.example.backend.repository.BeneficioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeneficioServiceTest {

    @Mock BeneficioRepository repo;
    @InjectMocks BeneficioService service;

    Beneficio b1, b2;

    @BeforeEach
    void setup() {
        b1 = make(1L, "1000.00", true);
        b2 = make(2L, "500.00",  true);
    }

    // ── Transfer ─────────────────────────────────────────────

    @Nested @DisplayName("transfer()")
    class Transfer {

        @Test @DisplayName("Transfers amount between two active benefícios")
        void success() {
            mockLock(1L, b1); mockLock(2L, b2);
            when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

            service.transfer(1L, 2L, new BigDecimal("200"));

            assertEquals(new BigDecimal("800.00"), b1.getValor());
            assertEquals(new BigDecimal("700.00"), b2.getValor());
        }

        @Test @DisplayName("Rejects same fromId and toId")
        void sameIds() {
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 1L, BigDecimal.TEN));
        }

        @Test @DisplayName("Rejects zero or negative amount")
        void badAmount() {
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 2L, BigDecimal.ZERO));
            assertThrows(IllegalArgumentException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("-1")));
        }

        @Test @DisplayName("Rejects when balance is insufficient")
        void insufficientBalance() {
            mockLock(1L, b1); mockLock(2L, b2);
            assertThrows(IllegalStateException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("9999")));
            verify(repo, never()).save(any());
        }

        @Test @DisplayName("Rejects when source is inactive")
        void inactiveSource() {
            b1.setAtivo(false);
            mockLock(1L, b1); mockLock(2L, b2);
            assertThrows(IllegalStateException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("100")));
        }

        @Test @DisplayName("Throws when source ID not found")
        void notFound() {
            when(repo.findByIdWithLock(1L)).thenReturn(Optional.empty());
            when(repo.findByIdWithLock(2L)).thenReturn(Optional.of(b2));
            assertThrows(NoSuchElementException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("100")));
        }
    }

    // ── CRUD ─────────────────────────────────────────────────

    @Nested @DisplayName("create()")
    class Create {
        @Test @DisplayName("Persists new benefício")
        void creates() {
            when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
            var req = new BeneficioDTO.CreateRequest("Test", "Desc", new BigDecimal("100"), true);
            Beneficio saved = service.create(req);
            assertEquals("Test", saved.getNome());
        }
    }

    @Nested @DisplayName("findById()")
    class FindById {
        @Test @DisplayName("Returns benefício when exists")
        void found() {
            when(repo.findById(1L)).thenReturn(Optional.of(b1));
            assertSame(b1, service.findById(1L));
        }

        @Test @DisplayName("Throws when not found")
        void notFound() {
            when(repo.findById(99L)).thenReturn(Optional.empty());
            assertThrows(NoSuchElementException.class, () -> service.findById(99L));
        }
    }

    // ── Helpers ───────────────────────────────────────────────

    private static Beneficio make(Long id, String valor, boolean ativo) {
        Beneficio b = new Beneficio();
        b.setId(id);
        b.setNome("B" + id);
        b.setValor(new BigDecimal(valor));
        b.setAtivo(ativo);
        return b;
    }

    private void mockLock(Long id, Beneficio b) {
        when(repo.findByIdWithLock(id)).thenReturn(Optional.of(b));
    }
}
