package passkey.Controller;

import org.springframework.web.bind.annotation.ModelAttribute;
import passkey.Model.User;
import passkey.Repository.UserRepository;
import passkey.Service.CustomUserDetails;
import passkey.Validator.ProfileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;
import java.util.regex.Pattern;

@Slf4j
@Controller
@RequiredArgsConstructor
public class UserController {

    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[0-9])(?=.*[^a-zA-Z0-9]).{8,64}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileValidator profileValidator;

    @GetMapping("/home")
    public String homePage(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        } else {
            model.addAttribute("username", "User");
        }
        return "home";
    }

    @GetMapping("/user-details")
    public String userDetails(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            assert userDetails != null;
            User user = userRepository.findById(userDetails.getUser().getId()).orElse(userDetails.getUser());
            model.addAttribute("user", user);
            return "user-details";
        }
        return "redirect:/home";
    }


    @GetMapping("/change_password")
    public String showChangePasswordForm(Authentication authentication) {
        User user = ((CustomUserDetails) Objects.requireNonNull(authentication.getPrincipal())).getUser();
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            return "redirect:/set-password?reason=no-password";
        }
        return "change_password";
    }

    @PostMapping("/change_password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {

        User user = ((CustomUserDetails) Objects.requireNonNull(authentication.getPrincipal())).getUser();
        log.info("Password change requested for: {}", user.getUsername());

        if (currentPassword.equals(newPassword)) {
            redirectAttributes.addFlashAttribute("error", "New password cannot be the same as the current one.");
            return "redirect:/change_password";
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Passwords do not match.");
            return "redirect:/change_password";
        }

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "Current password is incorrect.");
            return "redirect:/change_password";
        }

        if (!PASSWORD_PATTERN.matcher(newPassword).matches()) {
            redirectAttributes.addFlashAttribute("error", "Password must be 8-64 characters long, contain a number and a special character.");
            return "redirect:/change_password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("success", "Password changed successfully.");
        return "redirect:/home";
    }


    @GetMapping("/set-password")
    public String showSetPasswordForm(@RequestParam(required = false) String reason, Model model) {
        if ("no-password".equals(reason)) {
            model.addAttribute("info", "You registered with a passkey without setting a password. Add one to complete your profile.");
        }
        return "set-password";
    }

    @PostMapping("/set-password")
    public String setPassword(@RequestParam String newPassword,
                              @RequestParam String confirmPassword,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Passwords do not match.");
            return "redirect:/set-password";
        }

        if (!PASSWORD_PATTERN.matcher(newPassword).matches()) {
            redirectAttributes.addFlashAttribute("error", "Password must contain at least a number and a special character.");
            return "redirect:/set-password";
        }

        User user = ((CustomUserDetails) Objects.requireNonNull(authentication.getPrincipal())).getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("success", "Password set successfully.");
        return "redirect:/home";
    }

    @GetMapping("/edit-profile")
    public String showEditProfileForm(Authentication authentication, Model model) {
        User sessionUser = ((CustomUserDetails) Objects.requireNonNull(authentication.getPrincipal())).getUser();
        User user = userRepository.findById(sessionUser.getId()).orElse(sessionUser);
        model.addAttribute("user", user);
        return "edit-profile";
    }

    @PostMapping("/edit-profile")
    public String updateProfile(@ModelAttribute User formUser,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {

        User user = ((CustomUserDetails) Objects.requireNonNull(authentication.getPrincipal())).getUser();

        if (profileValidator.validate(formUser, user, model)) {
            model.addAttribute("user", formUser);
            return "edit-profile";
        }

        user.setEmail(formUser.getEmail());
        user.setFirstname(formUser.getFirstname() != null && !formUser.getFirstname().isBlank() ? formUser.getFirstname() : null);
        user.setLastname(formUser.getLastname() != null && !formUser.getLastname().isBlank() ? formUser.getLastname() : null);
        user.setBirthDate(formUser.getBirthDate());
        user.setGender(formUser.getGender() != null && !formUser.getGender().isBlank() ? formUser.getGender() : null);
        user.setTaxId(formUser.getTaxId() != null && !formUser.getTaxId().isBlank() ? formUser.getTaxId().toUpperCase() : null);

        userRepository.save(user);

        redirectAttributes.addFlashAttribute("success", "Profile updated successfully.");
        return "redirect:/user-details";
    }
}
