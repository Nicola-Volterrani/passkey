package passkey.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.Model;
import org.springframework.ui.ExtendedModelMap;
import passkey.Model.User;
import passkey.Repository.UserRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistrationValidatorTest {

    private UserRepository userRepository;
    private RegistrationValidator validator;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        validator = new RegistrationValidator(userRepository);
    }

    @Test
    void validUserPassesValidation() {
        when(userRepository.existsByUsername("user_a17")).thenReturn(false);
        when(userRepository.existsByEmail("user.a17@example.test")).thenReturn(false);
        when(userRepository.existsByTaxId("RSSMRA80A01H501U")).thenReturn(false);

        User user = validUser();
        Model model = new ExtendedModelMap();

        boolean hasErrors = validator.validate(user, model);

        assertFalse(hasErrors);
    }

    @Test
    void duplicateUsernameAddsError() {
        when(userRepository.existsByUsername("user_a17")).thenReturn(true);
        when(userRepository.existsByEmail("user.a17@example.test")).thenReturn(false);
        when(userRepository.existsByTaxId("RSSMRA80A01H501U")).thenReturn(false);

        User user = validUser();
        Model model = new ExtendedModelMap();

        boolean hasErrors = validator.validate(user, model);

        assertTrue(hasErrors);
        assertEquals("Username is already taken.", model.getAttribute("usernameError"));
    }

    private User validUser() {
        User user = new User();
        user.setUsername("user_a17");
        user.setEmail("user.a17@example.test");
        user.setPassword("Password1!");
        user.setFirstname("Alex");
        user.setLastname("Foster");
        user.setBirthDate(LocalDate.of(1990, 1, 15));
        user.setGender("M");
        user.setTaxId("RSSMRA80A01H501U");
        return user;
    }
}

