package passkey.Validator;

import passkey.Model.User;
import passkey.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.time.LocalDate;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class RegistrationValidator {

    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[0-9])(?=.*[^a-zA-Z0-9]).{8,64}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-ZàèéìòùÀÈÉÌÒÙ' -]{2,30}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{2,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern TAX_ID_PATTERN = Pattern.compile("^[A-Z]{6}[0-9]{2}[A-Z][0-9]{2}[A-Z][0-9]{3}[A-Z]$");

    private final UserRepository userRepository;

    public boolean validate(User user, Model model) {
        boolean hasErrors = false;

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            model.addAttribute("usernameError", "Username is required.");
            hasErrors = true;
        } else if (!USERNAME_PATTERN.matcher(user.getUsername()).matches()) {
            model.addAttribute("usernameError", "Username can only contain letters, numbers, dots, hyphens and underscores (2-20 chars).");
            hasErrors = true;
        } else if (userRepository.existsByUsername(user.getUsername())) {
            model.addAttribute("usernameError", "Username is already taken.");
            hasErrors = true;
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            model.addAttribute("emailError", "Email is required.");
            hasErrors = true;
        } else if (!EMAIL_PATTERN.matcher(user.getEmail()).matches()) {
            model.addAttribute("emailError", "Please enter a valid email address.");
            hasErrors = true;
        } else if (userRepository.existsByEmail(user.getEmail())) {
            model.addAttribute("emailError", "Email is already in use.");
            hasErrors = true;
        }

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            model.addAttribute("passwordError", "Password is required.");
            hasErrors = true;
        } else if (!PASSWORD_PATTERN.matcher(user.getPassword()).matches()) {
            model.addAttribute("passwordError", "Password must be 8-64 characters, with at least one number and one special character.");
            hasErrors = true;
        }

        if (user.getFirstname() == null || user.getFirstname().isBlank()) {
            model.addAttribute("firstnameError", "First name is required.");
            hasErrors = true;
        } else if (!NAME_PATTERN.matcher(user.getFirstname()).matches()) {
            model.addAttribute("firstnameError", "First name can only contain letters (2-30 chars).");
            hasErrors = true;
        }

        if (user.getLastname() == null || user.getLastname().isBlank()) {
            model.addAttribute("lastnameError", "Last name is required.");
            hasErrors = true;
        } else if (!NAME_PATTERN.matcher(user.getLastname()).matches()) {
            model.addAttribute("lastnameError", "Last name can only contain letters (2-30 chars).");
            hasErrors = true;
        }

        if (user.getBirthDate() == null) {
            model.addAttribute("birthDateError", "Birth date is required.");
            hasErrors = true;
        } else if (user.getBirthDate().isAfter(LocalDate.now().minusYears(14))) {
            model.addAttribute("birthDateError", "You must be at least 14 years old to register.");
            hasErrors = true;
        } else if (user.getBirthDate().isBefore(LocalDate.of(1900, 1, 1))) {
            model.addAttribute("birthDateError", "Invalid birth date.");
            hasErrors = true;
        }

        if (user.getGender() == null || user.getGender().isBlank()) {
            model.addAttribute("genderError", "Gender is required.");
            hasErrors = true;
        } else if (!user.getGender().equals("M") && !user.getGender().equals("F")) {
            model.addAttribute("genderError", "Gender must be M or F.");
            hasErrors = true;
        }

        if (user.getTaxId() == null || user.getTaxId().isBlank()) {
            model.addAttribute("taxIdError", "Tax ID is required.");
            hasErrors = true;
        } else if (!TAX_ID_PATTERN.matcher(user.getTaxId().toUpperCase()).matches()) {
            model.addAttribute("taxIdError", "Tax ID is not valid.");
            hasErrors = true;
        } else if (userRepository.existsByTaxId(user.getTaxId().toUpperCase())) {
            model.addAttribute("taxIdError", "Tax ID is already registered.");
            hasErrors = true;
        }

        return hasErrors;
    }
}
