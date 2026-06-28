package org.com.paycore.account;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

/**
 * The "prove it" endpoint. In a correct double-entry system the balances of
 * EVERY account (user wallets + system accounts) sum to exactly zero, because
 * every paisa credited somewhere was debited somewhere else. If this ever
 * returns non-zero, money was created or destroyed -> there's a bug.
 *
 * Great thing to demo live in an interview.
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AccountService accountService;

    @GetMapping("/balance-check")
    public Map<String, Object> balanceCheck() {
        BigDecimal sum = accountService.sumAllBalances();
        return Map.of(
                "sumOfAllBalances", sum,
                "balanced", sum.signum() == 0
        );
    }
}
