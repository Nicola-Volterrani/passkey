package passkey.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import passkey.Model.User;
import passkey.Repository.UserRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProfileValidatorTest {

    private UserRepository userRepository;
    private ProfileValidator validator;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        validator = new ProfileValidator(userRepository);
    }

    @Test
    void validProfilePassesValidation() {
        when(userRepository.existsByEmail("user.b42@example.test")).thenReturn(false);
        when(userRepository.existsByTaxId("BNCLRD75M01F205X")).thenReturn(false);

        User currentUser = currentUser();
        User formUser = formUser();
        Model model = new ExtendedModelMap();

        boolean hasErrors = validator.validate(formUser, currentUser, model);

        assertFalse(hasErrors);
    }

    @Test
    void tooYoungBirthDateAddsError() {
        when(userRepository.existsByEmail("user.b42@example.test")).thenReturn(false);
        when(userRepository.existsByTaxId("BNCLRD75M01F205X")).thenReturn(false);

        User currentUser = currentUser();
        User formUser = formUser();
        formUser.setBirthDate(LocalDate.now().minusYears(10));
        Model model = new ExtendedModelMap();

        boolean hasErrors = validator.validate(formUser, currentUser, model);

        assertTrue(hasErrors);
        assertEquals("You must be at least 14 years old.", model.getAttribute("birthDateError"));
    }

    private User currentUser() {
        User user = new User();
        user.setId(7L);
        user.setEmail("legacy.user@example.test");
        user.setTaxId("VRDLGI66C41H501K");
        return user;
    }

    private User formUser() {
        User user = new User();
        user.setEmail("user.b42@example.test");
        user.setFirstname("Jordan");
        user.setLastname("Miller");
        user.setBirthDate(LocalDate.of(1990, 1, 15));
        user.setGender("M");
        user.setTaxId("BNCLRD75M01F205X");
        return user;
    }
}

