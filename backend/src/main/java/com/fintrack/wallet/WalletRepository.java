package com.fintrack.wallet;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    List<Wallet> findByUserIdOrderByNameAsc(Long userId);

    Optional<Wallet> findByIdAndUserId(Long id, Long userId);

    /**
     * Same as findByIdAndUserId, locking the row until the transaction ends, so two
     * movements on the same wallet cannot both pass the balance check (spec 011).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id = :id and w.userId = :userId")
    Optional<Wallet> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    boolean existsByUserIdAndName(Long userId, String name);

    /** Rows of [userId, walletCount]. */
    @Query("select w.userId, count(w) from Wallet w group by w.userId")
    List<Object[]> countWalletsByUser();
}
