package org.com.paycore.transaction;

import org.com.paycore.auth.CurrentUser;
import org.com.paycore.transaction.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Money-moving endpoints. Each accepts an optional "Idempotency-Key" header.
 * The authenticated caller is always the source of funds (taken from the JWT,
 * never from the request body) so a user can't spend someone else's money.
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final CurrentUser currentUser;

    @PostMapping("/topup")
    public ResponseEntity<TransactionResponse> topUp(
            @Valid @RequestBody TopUpRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey) {
        return ResponseEntity.ok(
                transactionService.topUp(currentUser.requireId(), req, idemKey));
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey) {
        return ResponseEntity.ok(
                transactionService.transfer(currentUser.requireId(), req, idemKey));
    }

    @PostMapping("/pay")
    public ResponseEntity<TransactionResponse> pay(
            @Valid @RequestBody PaymentRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey) {
        return ResponseEntity.ok(
                transactionService.pay(currentUser.requireId(), req, idemKey));
    }

    @PostMapping("/refund")
    public ResponseEntity<TransactionResponse> refund(
            @Valid @RequestBody RefundRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey) {
        return ResponseEntity.ok(transactionService.refund(req, idemKey));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<TransactionResponse> get(@PathVariable UUID reference) {
        return ResponseEntity.ok(transactionService.getByReference(reference));
    }
}
