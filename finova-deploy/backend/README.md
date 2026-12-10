# Finova - Backend

Spring Boot 3.3 (Java 21) REST API for the Finova digital banking system. MySQL 8, Spring Security + JWT, Spring Data JPA, Flyway, OpenPDF.
See `HOW_TO_RUN_BACKEND.txt` for quick start.

## Architecture
`controller` (HTTP only) -> `service` / `service.impl` (business rules) -> `repository` (JPA) -> MySQL. DTOs (`dto`) are used everywhere; entities are never exposed. `security` holds JWT filter/service, `exception` the global `@RestControllerAdvice`, `config` security/CORS/seed.

## Key design decisions
- **Money**: `BigDecimal` / `DECIMAL(19,2)`, max 2 decimals, validated server-side; DB `CHECK (balance >= 0)`.
- **Transfers**: one `@Transactional` method, pessimistic row locks on both accounts taken in id order (no double spend, no deadlock), debit+credit atomic.
- **Idempotency**: transfers require an `Idempotency-Key` header; a retry returns the original result (`transaction_idempotency`, unique key).
- **Transfer records**: two rows share one reference (`TRANSFER_SENT`, `TRANSFER_RECEIVED`); unique `(reference, type)`. Transactions are never updated or deleted.
- **Ownership**: customer endpoints derive the account from the JWT, never from a request id.
- **OTP (emailed)**: HMAC-hashed, 5-minute expiry, 5 attempts, 30 s resend cooldown, friendly error if the email cannot be sent. Registration data is held (password already BCrypt-hashed) in `otp_verifications.payload` until the OTP is verified; the user is created only then.
- **Login**: customers use account number; manager uses email. PENDING/REJECTED accounts cannot log in. 5 failed logins lock an identifier for 15 minutes. Logout revokes the token (in-memory list).
- **Transfer confirmation**: the customer's password is required (acts as the "secure confirmation").
- **Email change**: verified with an OTP emailed to the NEW address.
- **Email**: `EmailService` abstraction; `log` provider (dev, prints to console) or `smtp` (real email via Gmail/Outlook/any SMTP). OTP and all alerts are sent by email; alert emails are sent in the background after the DB commit.

## Database (ER)
```
users 1--1 accounts 1--* transactions (sender / receiver)
users 1--* notifications      users 1--* account_applications
users 1--* audit_logs (performed_by)   transaction_idempotency -> transaction_reference
otp_verifications (by email + purpose)
```
Schema: `src/main/resources/db/migration/V1__init.sql` (extra columns beyond the brief: `otp_verifications.purpose/payload`).

## API summary
| Area | Endpoints |
|---|---|
| Auth (public) | `POST /api/auth/register`, `verify-otp`, `resend-otp`, `login`, `forgot-password`, `reset-password`; `POST /api/auth/logout` (auth) |
| Customer | `GET /api/customer/dashboard`, `account`, `profile`; `PUT profile`, `change-password`; `POST profile/contact-change`, `profile/contact-change/verify`; `GET transactions`, `transactions/{id}`, `statement?format=pdf|csv&from&to` |
| Transfers | `GET /api/transfers/beneficiary/{acc}`, `POST /api/transfers` (+`Idempotency-Key`), `GET /api/transfers/history` |
| Notifications | `GET /api/notifications`, `PUT /{id}/read`, `PUT /read-all` |
| Manager | `GET /api/manager/dashboard`, `analytics`, `customers`, `customers/{accountNumber}`, `transactions`, `transactions/{id}`; `PUT customers/{userId}/approve|reject|block|unblock`; `POST deposits`, `withdrawals` |

Errors: `{timestamp,status,error,message,details,path}`.

## Tests
`mvn test` - Mockito unit tests (registration, OTP, login, deposit, withdrawal, transfer, insufficient balance, idempotent duplicate, validation) and a MockMvc authorization test (401/403 role checks).
