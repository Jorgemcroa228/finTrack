package com.fintrack.wallet;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class WalletDtos {

    private WalletDtos() {
    }

    public record CreateWalletRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record UnlockWalletRequest(@NotBlank String password) {
    }

    /** List view: no balance until the wallet is unlocked with its password. */
    public record WalletSummary(Long id, String name) {
        static WalletSummary from(Wallet wallet) {
            return new WalletSummary(wallet.getId(), wallet.getName());
        }
    }

    public record WalletDetail(Long id, String name, BigDecimal balance) {
        static WalletDetail from(Wallet wallet) {
            return new WalletDetail(wallet.getId(), wallet.getName(), wallet.getBalance());
        }
    }
}
