package com.fintrack.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fintrack.category.TransactionType;

/**
 * Every query filters by userId: a user only ever reads their own transactions.
 * Null from/to mean "no limit".
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @EntityGraph(attributePaths = { "category", "wallet" })
    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    @Query("""
        select t from Transaction t join fetch t.category left join fetch t.wallet
        where t.userId = :userId and t.type = :type
          and (cast(:from as LocalDate) is null or t.transactionDate >= :from)
          and (cast(:to as LocalDate) is null or t.transactionDate <= :to)
        order by t.transactionDate desc, t.id desc
        """)
    List<Transaction> search(@Param("userId") Long userId, @Param("type") TransactionType type,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @EntityGraph(attributePaths = { "category", "wallet" })
    List<Transaction> findTop5ByUserIdOrderByTransactionDateDescIdDesc(Long userId);

    // ---- Wallet movements (spec 011). The wallet itself is already checked to belong to the user. ----

    /** Sum of one type of movement of a wallet (0 if none). Balance = INCOME sum - EXPENSE sum. */
    @Query("""
        select coalesce(sum(t.amount), 0) from Transaction t
        where t.wallet.id = :walletId and t.type = :type
        """)
    BigDecimal sumByWallet(@Param("walletId") Long walletId, @Param("type") TransactionType type);

    /** Latest movements of a wallet: newest date first, then the last one registered. */
    @EntityGraph(attributePaths = { "category", "wallet" })
    List<Transaction> findByWalletIdOrderByTransactionDateDescIdDesc(Long walletId, Pageable page);

    long countByWalletId(Long walletId);

    @Query("""
        select coalesce(sum(t.amount), 0) from Transaction t
        where t.userId = :userId and t.type = :type
          and (cast(:from as LocalDate) is null or t.transactionDate >= :from)
          and (cast(:to as LocalDate) is null or t.transactionDate <= :to)
        """)
    BigDecimal sumAmount(@Param("userId") Long userId, @Param("type") TransactionType type,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
        select new com.fintrack.transaction.CategoryTotal(c.name, sum(t.amount))
        from Transaction t join t.category c
        where t.userId = :userId and t.type = com.fintrack.category.TransactionType.EXPENSE
          and (cast(:from as LocalDate) is null or t.transactionDate >= :from)
          and (cast(:to as LocalDate) is null or t.transactionDate <= :to)
        group by c.id, c.name
        order by sum(t.amount) desc
        """)
    List<CategoryTotal> sumExpensesByCategory(@Param("userId") Long userId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
        select t from Transaction t join fetch t.category c
        where t.userId = :userId and t.type = com.fintrack.category.TransactionType.EXPENSE
          and c.id = :categoryId
          and (cast(:from as LocalDate) is null or t.transactionDate >= :from)
          and (cast(:to as LocalDate) is null or t.transactionDate <= :to)
        order by t.transactionDate desc, t.id desc
        """)
    List<Transaction> findExpensesOfCategory(@Param("userId") Long userId, @Param("categoryId") Long categoryId,
            @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable page);
}
