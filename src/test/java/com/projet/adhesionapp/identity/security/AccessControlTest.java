package com.projet.adhesionapp.identity.security;

import com.projet.adhesionapp.config.SecurityConfig;
import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.repo.UserRepository;
import com.projet.adhesionapp.identity.service.UserService;
import com.projet.adhesionapp.identity.web.AuthController;
import com.projet.adhesionapp.identity.web.UserController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, UserController.class})
@Import({SecurityConfig.class, SessionTokenService.class})
class AccessControlTest {
    @Autowired MockMvc mvc;
    @Autowired SessionTokenService sessions;
    @MockBean UserRepository users;
    @MockBean UserService userService;
    @MockBean ResourceOwnership ownership;

    private User account(long id, String role, boolean active) {
        User user = User.builder().id(id).role(role).active(active)
            .email("demo" + id + "@example.invalid").build();
        when(users.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    @Test void anonymousAndFakeTokenRejected() throws Exception {
        mvc.perform(get("/api/users/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/1").header("Authorization","Bearer fake")).andExpect(status().isUnauthorized());
    }

    @Test void accountOwnerCanReadButOtherAccountIsForbidden() throws Exception {
        User user = account(1L,"USER",true);
        when(userService.findById(1L)).thenReturn(user);
        String token = sessions.issue(1L);
        mvc.perform(get("/api/users/1").header("Authorization","Bearer "+token)).andExpect(status().isOk());
        mvc.perform(get("/api/users/2").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/create").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/medications/1").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
        verify(userService, never()).findById(2L);
    }

    @Test void adminCanListAccounts() throws Exception {
        account(2L,"ADMIN",true);
        when(userService.findAll()).thenReturn(List.of());
        mvc.perform(get("/api/users").header("Authorization","Bearer "+sessions.issue(2L))).andExpect(status().isOk());
    }

    @Test void deactivatedAccountCannotUseExistingToken() throws Exception {
        account(1L,"USER",false);
        mvc.perform(get("/api/users/1").header("Authorization","Bearer "+sessions.issue(1L))).andExpect(status().isUnauthorized());
    }

    @Test void logoutRevokesToken() throws Exception {
        account(1L,"USER",true);
        String token = sessions.issue(1L);
        mvc.perform(post("/api/auth/logout").header("Authorization","Bearer "+token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/users/1").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
    }
}
