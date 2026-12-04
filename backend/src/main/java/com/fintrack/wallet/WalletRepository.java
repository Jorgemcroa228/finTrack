package com.fintrack.wallet;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    List<Wallet> findByUserIdOrderByNameAsc(Long userId);

    Optional<Wallet> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndName(Long userId, String name);

    /** Rows of [userId, walletCount]. */
    @Query("select w.userId, count(w) from Wallet w group by w.userId")
    List<Object[]> countWalletsByUser();
}
