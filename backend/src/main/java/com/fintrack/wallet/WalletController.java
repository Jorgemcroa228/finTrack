package com.fintrack.wallet;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fintrack.common.CurrentUser;
import com.fintrack.wallet.WalletDtos.CreateWalletRequest;
import com.fintrack.wallet.WalletDtos.UnlockWalletRequest;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletMovementRequest;
import com.fintrack.wallet.WalletDtos.WalletMovementResponse;
import com.fintrack.wallet.WalletDtos.WalletSummary;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public List<WalletSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return walletService.list(CurrentUser.id(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WalletSummary create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateWalletRequest request) {
        return walletService.create(CurrentUser.id(jwt), request);
    }

    @PostMapping("/{id}/unlock")
    public WalletDetail unlock(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody UnlockWalletRequest request) {
        return walletService.unlock(CurrentUser.id(jwt), id, request.password());
    }

    /** "Agregar dinero" / "Agregar gasto" (spec 011). */
    @PostMapping("/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public WalletMovementResponse addMovement(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody WalletMovementRequest request) {
        return walletService.addMovement(CurrentUser.id(jwt), id, request);
    }
}
