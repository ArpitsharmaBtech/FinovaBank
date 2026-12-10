package com.finova.config;

import com.finova.dto.Requests.MoneyRequest;
import com.finova.entity.AccountApplication;
import com.finova.entity.User;
import com.finova.enums.AccountStatus;
import com.finova.enums.ApplicationStatus;
import com.finova.enums.Role;
import com.finova.repository.AccountApplicationRepository;
import com.finova.repository.UserRepository;
import com.finova.service.AccountService;
import com.finova.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Development sample data (enabled only when FINOVA_SEED_ENABLED=true, default in the "dev" profile).
 * Balances are produced by real deposit / withdrawal / transfer service calls, so they always match the transaction history.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class DevDataSeeder implements ApplicationRunner {
    static final String PASSWORD = "Customer@123";

    private final FinovaProperties props;
    private final UserRepository userRepo;
    private final AccountApplicationRepository applicationRepo;
    private final AccountService accountService;
    private final TransactionService tx;
    private final PasswordEncoder encoder;

    private record Seed(String name, String email, String dob, String gender, String city, String account, boolean active) {}

    @Override
    public void run(ApplicationArguments args) {
        if (!props.getSeed().isEnabled() || userRepo.countByRole(Role.CUSTOMER) > 0) return;
        Long managerId = userRepo.findByRole(Role.BANK_MANAGER).stream().findFirst().map(User::getId).orElse(null);
        if (managerId == null) { log.warn("Seed skipped: no bank manager exists"); return; }

        var seeds = new Seed[]{
                new Seed("Aarav Sharma", "aarav@example.com", "1992-04-12", "Male", "Pune", "100000000001", true),
                new Seed("Priya Patel", "priya@example.com", "1995-09-23", "Female", "Mumbai", "100000000002", true),
                new Seed("Rohan Mehta", "rohan@example.com", "1989-01-30", "Male", "Nagpur", "100000000003", true),
                new Seed("Sneha Iyer", "sneha@example.com", "1998-11-05", "Female", "Bengaluru", "100000000004", true),
                new Seed("Vikram Singh", "vikram@example.com", "1990-07-19", "Male", "Delhi", "100000000005", false)};
        for (Seed s : seeds) {
            User u = userRepo.save(User.builder().fullName(s.name()).email(s.email())
                    .dateOfBirth(LocalDate.parse(s.dob())).gender(s.gender()).address("12 MG Road").city(s.city()).state("Maharashtra")
                    .pinCode("411001").password(encoder.encode(PASSWORD)).role(Role.CUSTOMER).build());
            accountService.open(u, s.active() ? AccountStatus.ACTIVE : AccountStatus.PENDING, s.account());
            applicationRepo.save(AccountApplication.builder().userId(u.getId())
                    .applicationStatus(s.active() ? ApplicationStatus.APPROVED : ApplicationStatus.PENDING)
                    .reviewedBy(s.active() ? managerId : null).reviewedAt(s.active() ? java.time.LocalDateTime.now() : null).build());
        }
        tx.deposit(new MoneyRequest("100000000001", new BigDecimal("150000.00"), "Opening deposit"), managerId);
        tx.deposit(new MoneyRequest("100000000002", new BigDecimal("80000.00"), "Opening deposit"), managerId);
        tx.deposit(new MoneyRequest("100000000003", new BigDecimal("120000.00"), "Opening deposit"), managerId);
        tx.deposit(new MoneyRequest("100000000004", new BigDecimal("60000.00"), "Opening deposit"), managerId);
        tx.withdraw(new MoneyRequest("100000000001", new BigDecimal("20000.00"), "Cash withdrawal"), managerId);
        tx.withdraw(new MoneyRequest("100000000003", new BigDecimal("5000.00"), "Cash withdrawal"), managerId);
        transfer(seeds[0], "100000000002", "5000.00", "Rent share", "seed-1");
        transfer(seeds[2], "100000000004", "12000.50", "Course fees", "seed-2");
        transfer(seeds[1], "100000000001", "2500.00", "Dinner split", "seed-3");
        log.info("Development sample data created (customer password: {})", PASSWORD);
    }

    private void transfer(Seed from, String toAccount, String amount, String note, String key) {
        Long senderUserId = userRepo.findByEmailIgnoreCase(from.email()).map(User::getId).orElseThrow();
        tx.executeTransfer(senderUserId, toAccount, new BigDecimal(amount), note, key);
    }
}
