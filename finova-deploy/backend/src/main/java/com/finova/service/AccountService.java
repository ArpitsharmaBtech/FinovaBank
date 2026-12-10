package com.finova.service;

import com.finova.entity.Account;
import com.finova.entity.User;
import com.finova.enums.AccountStatus;
import com.finova.repository.AccountRepository;
import com.finova.util.Formats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accountRepo;

    /** Creates an account with a unique 12-digit number. Pass explicitNumber only for development seed data. */
    public Account open(User user, AccountStatus status, String explicitNumber) {
        String number = explicitNumber;
        if (number == null) {
            do { number = Formats.newAccountNumber(); } while (accountRepo.existsByAccountNumber(number));
        }
        return accountRepo.save(Account.builder().accountNumber(number).user(user).accountType("SAVINGS")
                .balance(BigDecimal.ZERO.setScale(2)).status(status).build());
    }
}
