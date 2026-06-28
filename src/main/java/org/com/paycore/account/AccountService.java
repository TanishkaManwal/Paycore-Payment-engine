package org.com.paycore.account;

import org.com.paycore.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    /** Called at registration so every user starts with exactly one wallet. */
    public Account createUserWallet(Long userId) {
        Account wallet = Account.builder()
                .ownerId(userId)
                .accountType(AccountType.USER_WALLET)
                .currency("INR")
                .balance(BigDecimal.ZERO)
                .build();
        return accountRepository.save(wallet);
    }

    public Account getUserWallet(Long userId) {
        return accountRepository
                .findByOwnerIdAndAccountType(userId, AccountType.USER_WALLET)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No wallet for user " + userId));
    }

    /** Resolve a user's wallet id WITHOUT loading the managed entity. */
    public Long getUserWalletId(Long userId) {
        return accountRepository
                .findIdByOwnerIdAndAccountType(userId, AccountType.USER_WALLET)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No wallet for user " + userId));
    }

    /** Resolve a system account id WITHOUT loading the managed entity. */
    public Long getSystemAccountId(AccountType type) {
        return accountRepository.findIdsByAccountType(type).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "System account missing: " + type));
    }

    public Account getSystemAccount(AccountType type) {
        return accountRepository.findFirstByAccountType(type)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "System account missing: " + type));
    }

    /**
     * Lock the given accounts FOR UPDATE, returned as an id->account map.
     *
     * Locking in a *consistent order* (the query has ORDER BY a.id, and we pass
     * a de-duplicated id list) is what prevents deadlocks: if request A locks
     * accounts 1 then 2, and request B also locks 1 then 2 (never 2 then 1),
     * they can't form a cycle waiting on each other.
     */
    public Map<Long, Account> lockAccounts(Collection<Long> ids) {
        List<Long> sorted = ids.stream().distinct().sorted().toList();
        return accountRepository.lockByIds(sorted).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
    }

    public BigDecimal sumAllBalances() {
        return accountRepository.sumAllBalances();
    }
}
