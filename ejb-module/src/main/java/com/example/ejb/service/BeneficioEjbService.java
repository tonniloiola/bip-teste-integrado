package com.example.ejb.service;

import com.example.ejb.entity.Beneficio;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * EJB service for Beneficio CRUD + transfer operations.
 *
 * ════════════════════════════════════════════════════════════════
 *  BUG ORIGINAL (3 problemas)
 * ════════════════════════════════════════════════════════════════
 *  1. Sem validação de saldo  → valor pode ficar negativo.
 *  2. Sem locking             → duas transações concorrentes podem
 *                               ler o mesmo valor e gravar resultados
 *                               inconsistentes (lost update).
 *  3. Sem validação de args   → amount nulo/negativo aceito
 *                               silenciosamente; fromId == toId aceito.
 *
 * ════════════════════════════════════════════════════════════════
 *  CORREÇÃO APLICADA
 * ════════════════════════════════════════════════════════════════
 *  1. Validações explícitas de todos os parâmetros de entrada.
 *  2. Pessimistic Write Lock (SELECT … FOR UPDATE) garante que
 *     nenhuma outra transação leia/escreva as mesmas linhas até o
 *     commit da transação atual.  Ordem determinística de locking
 *     (sempre menor ID primeiro) previne deadlock entre transações
 *     concorrentes que trocam from/to.
 *  3. Verificação de saldo antes da subtração; exceção lançada caso
 *     insuficiente → o container EJB faz rollback automático da
 *     transação inteira (ambas as entidades voltam ao estado original).
 *  4. @Version na entidade provê Optimistic Locking como segunda
 *     camada de defesa (ex.: cenários sem suporte a SELECT FOR UPDATE).
 * ════════════════════════════════════════════════════════════════
 */
@Stateless
public class BeneficioEjbService {

    @PersistenceContext
    private EntityManager em;

    // ── Transfer ─────────────────────────────────────────────

    /**
     * Transfers {@code amount} from benefício {@code fromId} to {@code toId}.
     *
     * <p>The method runs inside a single JTA transaction (REQUIRED is the
     * container default for @Stateless).  Any unchecked exception causes the
     * container to mark the transaction for rollback, so partial updates are
     * never committed.</p>
     *
     * @throws IllegalArgumentException if any argument is invalid
     * @throws IllegalStateException    if the source benefício has insufficient balance
     * @throws jakarta.persistence.EntityNotFoundException if either ID is not found
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void transfer(Long fromId, Long toId, BigDecimal amount) {

        // ── 1. Validate inputs ────────────────────────────────
        Objects.requireNonNull(fromId,  "fromId must not be null");
        Objects.requireNonNull(toId,    "toId must not be null");
        Objects.requireNonNull(amount,  "amount must not be null");

        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Source and destination must be different");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive, got: " + amount);
        }

        // ── 2. Acquire pessimistic locks in a consistent order ─
        //     Always lock the record with the smaller ID first to
        //     avoid deadlocks when two concurrent transactions swap
        //     from/to arguments.
        Long firstId  = fromId < toId ? fromId : toId;
        Long secondId = fromId < toId ? toId   : fromId;

        Beneficio first  = lockOrThrow(firstId);
        Beneficio second = lockOrThrow(secondId);

        Beneficio from = fromId.equals(firstId) ? first : second;
        Beneficio to   = fromId.equals(firstId) ? second : first;

        // ── 3. Validate active status ─────────────────────────
        if (!Boolean.TRUE.equals(from.getAtivo())) {
            throw new IllegalStateException("Source benefício " + fromId + " is inactive");
        }
        if (!Boolean.TRUE.equals(to.getAtivo())) {
            throw new IllegalStateException("Destination benefício " + toId + " is inactive");
        }

        // ── 4. Validate balance ───────────────────────────────
        if (from.getValor().compareTo(amount) < 0) {
            throw new IllegalStateException(
                "Insufficient balance in benefício " + fromId +
                ": available=" + from.getValor() + ", requested=" + amount);
        }

        // ── 5. Apply transfer — both writes in the same TX ────
        from.setValor(from.getValor().subtract(amount));
        to.setValor(to.getValor().add(amount));

        // em.merge() is required because entities were loaded with
        // find(..., PESSIMISTIC_WRITE); they are already managed, so
        // merge() here is redundant but kept for explicitness/clarity.
        em.merge(from);
        em.merge(to);

        // The container commits (or rolls back) when the method returns.
    }

    // ── CRUD ──────────────────────────────────────────────────

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Beneficio create(Beneficio beneficio) {
        Objects.requireNonNull(beneficio, "beneficio must not be null");
        if (beneficio.getValor() == null || beneficio.getValor().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Valor must be >= 0");
        }
        em.persist(beneficio);
        em.flush();
        return beneficio;
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Beneficio findById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        Beneficio b = em.find(Beneficio.class, id);
        if (b == null) {
            throw new jakarta.persistence.EntityNotFoundException("Beneficio not found: " + id);
        }
        return b;
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Beneficio> findAll() {
        return em.createQuery("SELECT b FROM Beneficio b ORDER BY b.id", Beneficio.class)
                 .getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Beneficio> findAllAtivos() {
        return em.createQuery(
                "SELECT b FROM Beneficio b WHERE b.ativo = true ORDER BY b.id",
                Beneficio.class)
                .getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Beneficio update(Beneficio beneficio) {
        Objects.requireNonNull(beneficio, "beneficio must not be null");
        Objects.requireNonNull(beneficio.getId(), "beneficio.id must not be null");
        return em.merge(beneficio);
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void delete(Long id) {
        Beneficio b = findById(id);
        em.remove(b);
    }

    // ── Helpers ───────────────────────────────────────────────

    private Beneficio lockOrThrow(Long id) {
        Beneficio b = em.find(Beneficio.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (b == null) {
            throw new jakarta.persistence.EntityNotFoundException("Beneficio not found: " + id);
        }
        return b;
    }
}
