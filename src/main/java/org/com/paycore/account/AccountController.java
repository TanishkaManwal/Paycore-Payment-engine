package org.com.paycore.account;

import org.com.paycore.auth.CurrentUser;
import org.com.paycore.ledger.LedgerEntry;
import org.com.paycore.ledger.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final CurrentUser currentUser;
    private final LedgerEntryRepository ledgerEntryRepository;

    /** The caller's own wallet + balance. */
    @GetMapping
    public ResponseEntity<AccountResponse> myWallet() {
        Account w = accountService.getUserWallet(currentUser.requireId());
        return ResponseEntity.ok(new AccountResponse(
                w.getId(), w.getAccountType(), w.getCurrency(), w.getBalance()));
    }

    /** This wallet's ledger history (newest first). */
    @GetMapping("/ledger")
    public ResponseEntity<List<LedgerEntry>> ledger() {
        Account w = accountService.getUserWallet(currentUser.requireId());
        return ResponseEntity.ok(
                ledgerEntryRepository.findByAccountIdOrderByIdDesc(w.getId()));
    }
}
