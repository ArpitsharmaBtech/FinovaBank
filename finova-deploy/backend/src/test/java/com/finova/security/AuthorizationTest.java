package com.finova.security;

import com.finova.config.FinovaProperties;
import com.finova.config.SecurityConfig;
import com.finova.controller.CustomerController;
import com.finova.controller.ManagerController;
import com.finova.entity.User;
import com.finova.enums.Role;
import com.finova.service.CustomerService;
import com.finova.service.ManagerService;
import com.finova.service.StatementService;
import com.finova.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ManagerController.class, CustomerController.class})
@Import({SecurityConfig.class, JwtService.class, RestAuthHandlers.class})
@EnableConfigurationProperties(FinovaProperties.class)
@TestPropertySource(properties = "finova.jwt.secret=test-secret-test-secret-test-secret-123456")
class AuthorizationTest {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @MockBean ManagerService managerService;
    @MockBean CustomerService customerService;
    @MockBean TransactionService transactionService;
    @MockBean StatementService statementService;

    private String token(Role role) {
        return "Bearer " + jwt.generate(User.builder().id(1L).role(role).build());
    }

    @Test
    void anonymousRequestsAreUnauthorized() throws Exception {
        mvc.perform(get("/api/manager/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/customer/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotAccessManagerEndpoints() throws Exception {
        mvc.perform(get("/api/manager/dashboard").header("Authorization", token(Role.CUSTOMER))).andExpect(status().isForbidden());
        mvc.perform(get("/api/manager/customers").header("Authorization", token(Role.CUSTOMER))).andExpect(status().isForbidden());
    }

    @Test
    void managerCannotAccessCustomerEndpoints() throws Exception {
        mvc.perform(get("/api/customer/dashboard").header("Authorization", token(Role.BANK_MANAGER))).andExpect(status().isForbidden());
    }

    @Test
    void managerCanAccessManagerEndpoints() throws Exception {
        mvc.perform(get("/api/manager/dashboard").header("Authorization", token(Role.BANK_MANAGER))).andExpect(status().isOk());
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        mvc.perform(get("/api/manager/dashboard").header("Authorization", token(Role.BANK_MANAGER) + "x")).andExpect(status().isUnauthorized());
    }
}
