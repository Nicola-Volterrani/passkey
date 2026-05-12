package passkey.Controller;

import passkey.Model.Role;
import passkey.Model.User;
import passkey.Repository.RoleRepository;
import passkey.Repository.UserRepository;
import passkey.Utils.SanitizeUtils;
import passkey.Validator.RegistrationValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
public class RegistrationController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistrationValidator registrationValidator;

    @GetMapping("/signup")
    public String showSignUpForm(Model model) {
        model.addAttribute("user", new User());
        return "signup";
    }

    @PostMapping("/signup")
    public String processRegister(@ModelAttribute User user, Model model, RedirectAttributes redirectAttributes) {
        log.info("Registration started for user: {}", user.getUsername());

        SanitizeUtils.sanitizeObject(user);

        if (user.getTaxId() != null) {
            user.setTaxId(user.getTaxId().toUpperCase());
        }

        if (registrationValidator.validate(user, model)) {
            model.addAttribute("user", user);
            return "signup";
        }

        Role userRole = roleRepository.findByName("USER");
        if (userRole == null) {
            userRole = new Role("USER");
            roleRepository.save(userRole);
        }
        user.getRolelist().add(userRole);

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);

        log.info("User registered successfully: {}", user.getUsername());
        redirectAttributes.addFlashAttribute("success", "Registration completed successfully. You can now log in.");
        return "redirect:/login";
    }
}
