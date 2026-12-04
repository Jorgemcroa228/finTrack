package com.fintrack.wallet;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.common.ApiException;
import com.fintrack.wallet.WalletDtos.CreateWalletRequest;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@Service
public class WalletService {

    private final WalletRepository wallets;
    private final PasswordEncoder encoder;

    public WalletService(WalletRepository wallets, PasswordEncoder encoder) {
        this.wallets = wallets;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<WalletSummary> list(Long userId) {
        return wallets.findByUserIdOrderByNameAsc(userId).stream().map(WalletSummary::from).toList();
    }

    @Transactional
    public WalletSummary create(Long userId, CreateWalletRequest request) {
        String name = request.name().trim();
        if (wallets.existsByUserIdAndName(userId, name)) {
            throw ApiException.conflict("Ya tienes una billetera con ese nombre");
        }
        Wallet wallet = wallets.save(new Wallet(userId, name, encoder.encode(request.password())));
        return WalletSummary.from(wallet);
    }

    /** Another user's wallet answers 404, so its existence is not revealed. */
    @Transactional(readOnly = true)
    public WalletDetail unlock(Long userId, Long walletId, String password) {
        Wallet wallet = wallets.findByIdAndUserId(walletId, userId)
            .orElseThrow(() -> ApiException.notFound("Billetera no encontrada"));
        if (!encoder.matches(password, wallet.getPasswordHash())) {
            throw ApiException.forbidden("Contraseña de la billetera incorrecta");
        }
        return WalletDetail.from(wallet);
    }
}
