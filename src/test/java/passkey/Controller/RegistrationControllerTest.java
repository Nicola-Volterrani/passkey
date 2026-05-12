package passkey.Controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import passkey.Model.Role;
import passkey.Model.User;
import passkey.Repository.RoleRepository;
import passkey.Repository.UserRepository;
import passkey.Validator.RegistrationValidator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationControllerTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private RegistrationValidator registrationValidator;
    private RegistrationController controller;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        registrationValidator = mock(RegistrationValidator.class);
        controller = new RegistrationController(userRepository, roleRepository, passwordEncoder, registrationValidator);
    }

    @Test
    void successfulRegistrationRedirectsToLoginWithFlashMessage() {
        User user = validUser();
        Model model = new ExtendedModelMap();
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        when(registrationValidator.validate(any(User.class), any(Model.class))).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(new Role("USER"));
        when(passwordEncoder.encode("Password1!")).thenReturn("encoded-password");

        String viewName = controller.processRegister(user, model, redirectAttributes);

        assertEquals("redirect:/login", viewName);
        assertEquals("Registration completed successfully. You can now log in.", redirectAttributes.getFlashAttributes().get("success"));
        verify(userRepository).save(user);
    }

    private User validUser() {
        User user = new User();
        user.setUsername("user_c88");
        user.setEmail("user.c88@example.test");
        user.setPassword("Password1!");
        user.setFirstname("Taylor");
        user.setLastname("Parker");
        user.setGender("M");
        return user;
    }
}

