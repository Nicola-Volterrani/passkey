package passkey.Controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import passkey.Model.User;
import passkey.Repository.UserRepository;
import passkey.Service.CustomUserDetails;
import passkey.Validator.ProfileValidator;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserControllerTest {

    private UserRepository userRepository;
    private Authentication authentication;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        ProfileValidator profileValidator = mock(ProfileValidator.class);
        authentication = mock(Authentication.class);
        controller = new UserController(userRepository, passwordEncoder, profileValidator);
    }

    @Test
    void showEditProfileFormReloadsUserFromDatabase() {
        User sessionUser = new User();
        sessionUser.setId(7L);
        sessionUser.setUsername("user_d31");

        User databaseUser = new User();
        databaseUser.setId(7L);
        databaseUser.setUsername("user_d31");
        databaseUser.setBirthDate(LocalDate.of(1990, 1, 15));

        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(sessionUser));
        when(userRepository.findById(7L)).thenReturn(Optional.of(databaseUser));

        Model model = new ExtendedModelMap();
        String viewName = controller.showEditProfileForm(authentication, model);
        User loadedUser = (User) model.getAttribute("user");

        assertEquals("edit-profile", viewName);
        assertNotNull(loadedUser);
        assertSame(databaseUser, loadedUser);
        assertEquals(LocalDate.of(1990, 1, 15), loadedUser.getBirthDate());
    }

    @Test
    void userDetailsReloadsUserFromDatabase() {
        User sessionUser = new User();
        sessionUser.setId(7L);
        sessionUser.setUsername("user_d31");

        User databaseUser = new User();
        databaseUser.setId(7L);
        databaseUser.setUsername("user_d31");
        databaseUser.setBirthDate(LocalDate.of(1990, 1, 15));

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(sessionUser));
        when(userRepository.findById(7L)).thenReturn(Optional.of(databaseUser));

        Model model = new ExtendedModelMap();
        String viewName = controller.userDetails(authentication, model);
        User loadedUser = (User) model.getAttribute("user");

        assertEquals("user-details", viewName);
        assertNotNull(loadedUser);
        assertSame(databaseUser, loadedUser);
        assertEquals(LocalDate.of(1990, 1, 15), loadedUser.getBirthDate());
    }
}

