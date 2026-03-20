package com.example.backend.service;

import com.example.backend.dto.BeneficioDTO;
import com.example.backend.entity.Beneficio;
import com.example.backend.repository.BeneficioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class BeneficioService {

    private final BeneficioRepository repo;

    public BeneficioService(BeneficioRepository repo) {
        this.repo = repo;
    }

    // ── Queries ───────────────────────────────────────────────

    public List<Beneficio> findAll() {
        return repo.findAll();
    }

    public List<Beneficio> findAtivos() {
        return repo.findByAtivoTrue();
    }

    public Beneficio findById(Long id) {
        return repo.findById(id)
                   .orElseThrow(() -> new NoSuchElementException("Beneficio não encontrado: " + id));
    }

    // ── Commands ──────────────────────────────────────────────

    @Transactional
    public Beneficio create(BeneficioDTO.CreateRequest req) {
        Beneficio b = new Beneficio();
        b.setNome(req.nome());
        b.setDescricao(req.descricao());
        b.setValor(req.valor());
        b.setAtivo(req.ativo() != null ? req.ativo() : Boolean.TRUE);
        return repo.save(b);
    }

    @Transactional
    public Beneficio update(Long id, BeneficioDTO.UpdateRequest req) {
        Beneficio b = findById(id);
        b.setNome(req.nome());
        b.setDescricao(req.descricao());
        b.setValor(req.valor());
        if (req.ativo() != null) b.setAtivo(req.ativo());
        return repo.save(b);
    }

    @Transactional
    public void delete(Long id) {
        Beneficio b = findById(id);
        repo.delete(b);
    }

    /**
     * Transfers {@code amount} from one benefício to another.
     *
     * Mirrors the EJB fix:
     *  - Input validation
     *  - Locks in ascending ID order (deadlock prevention)
     *  - Balance check before deduction
     *  - @Transactional ensures full rollback on any exception
     */
    @Transactional
    public void transfer(Long fromId, Long toId, BigDecimal amount) {

        // 1. Validate inputs
        Objects.requireNonNull(fromId,  "fromId obrigatório");
        Objects.requireNonNull(toId,    "toId obrigatório");
        Objects.requireNonNull(amount,  "amount obrigatório");

        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Origem e destino devem ser diferentes");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor da transferência deve ser positivo");
        }

        // 2. Lock in consistent order to prevent deadlock
        Long firstId  = fromId < toId ? fromId : toId;
        Long secondId = fromId < toId ? toId   : fromId;

        Beneficio first  = lockOrThrow(firstId);
        Beneficio second = lockOrThrow(secondId);

        Beneficio from = fromId.equals(firstId) ? first : second;
        Beneficio to   = fromId.equals(firstId) ? second : first;

        // 3. Active check
        if (!Boolean.TRUE.equals(from.getAtivo())) {
            throw new IllegalStateException("Benefício de origem inativo: " + fromId);
        }
        if (!Boolean.TRUE.equals(to.getAtivo())) {
            throw new IllegalStateException("Benefício de destino inativo: " + toId);
        }

        // 4. Balance check
        if (from.getValor().compareTo(amount) < 0) {
            throw new IllegalStateException(
                "Saldo insuficiente no benefício " + fromId +
                ": disponível=" + from.getValor() + ", solicitado=" + amount);
        }

        // 5. Apply
        from.setValor(from.getValor().subtract(amount));
        to.setValor(to.getValor().add(amount));

        repo.save(from);
        repo.save(to);
    }

    // ── Helpers ───────────────────────────────────────────────

    private Beneficio lockOrThrow(Long id) {
        return repo.findByIdWithLock(id)
                   .orElseThrow(() -> new NoSuchElementException("Beneficio não encontrado: " + id));
    }

    // ── Mapper ────────────────────────────────────────────────

    public static BeneficioDTO.Response toResponse(Beneficio b) {
        return new BeneficioDTO.Response(
            b.getId(), b.getNome(), b.getDescricao(), b.getValor(),
            b.getAtivo(), b.getVersion(), b.getCreatedAt(), b.getUpdatedAt()
        );
    }
}
