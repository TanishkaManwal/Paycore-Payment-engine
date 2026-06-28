package org.com.paycore.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByOwnerIdAndAccountType(
            Long ownerId,
            AccountType accountType
    );

    @Query("""
           select a.id
           from Account a
           where a.ownerId = :ownerId
             and a.accountType = :accountType
           """)
    Optional<Long> findIdByOwnerIdAndAccountType(
            @Param("ownerId") Long ownerId,
            @Param("accountType") AccountType accountType
    );

    @Query("""
           select a.id
           from Account a
           where a.accountType = :accountType
           """)
    List<Long> findIdsByAccountType(
            @Param("accountType") AccountType accountType
    );

    Optional<Account> findFirstByAccountType(AccountType accountType);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
           select a
           from Account a
           where a.id in :ids
           order by a.id
           """)
    List<Account> lockByIds(@Param("ids") List<Long> ids);

    @Query("""
           select coalesce(sum(a.balance),0)
           from Account a
           """)
    BigDecimal sumAllBalances();
}