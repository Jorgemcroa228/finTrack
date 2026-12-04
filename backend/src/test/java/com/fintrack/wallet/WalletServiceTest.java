package com.fintrack.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.fintrack.TestData;
import com.fintrack.common.ApiException;
import com.fintrack.wallet.WalletDtos.CreateWalletRequest;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository wallets;

    private WalletService service;

    @BeforeEach
    void setUp() {
        service = new WalletService(wallets, TestData.ENCODER);
    }

    @Test
    void createStoresHashAndZeroBalance() {
        when(wallets.existsByUserIdAndName(1L, "Ahorros")).thenReturn(false);
        when(wallets.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(1L, new CreateWalletRequest(" Ahorros ", "walletpass"));

        ArgumentCaptor<Wallet> saved = ArgumentCaptor.forClass(Wallet.class);
        verify(wallets).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(1L);
        assertThat(saved.getValue().getName()).isEqualTo("Ahorros");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("walletpass");
        assertThat(TestData.ENCODER.matches("walletpass", saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void repeatedNameIsConflict() {
        when(wallets.existsByUserIdAndName(1L, "Ahorros")).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new CreateWalletRequest("Ahorros", "walletpass")))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(wallets, never()).save(any());
    }

    @Test
    void listReturnsOnlyIdAndName() {
        when(wallets.findByUserIdOrderByNameAsc(1L)).thenReturn(List.of(TestData.wallet(5L, 1L, "Ahorros", "walletpass")));

        assertThat(service.list(1L)).containsExactly(new WalletSummary(5L, "Ahorros"));
    }

    @Test
    void unlockWithCorrectPasswordReturnsBalance() {
        when(wallets.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(TestData.wallet(5L, 1L, "Ahorros", "walletpass")));

        WalletDetail detail = service.unlock(1L, 5L, "walletpass");

        assertThat(detail.balance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void unlockWithWrongPasswordIsForbidden() {
        when(wallets.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(TestData.wallet(5L, 1L, "Ahorros", "walletpass")));

        assertThatThrownBy(() -> service.unlock(1L, 5L, "wrong-pass"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void walletOfAnotherUserIsNotFound() {
        when(wallets.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unlock(2L, 5L, "walletpass"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
