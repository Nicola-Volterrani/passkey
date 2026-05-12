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
public class ProfileValidator {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-ZàèéìòùÀÈÉÌÒÙ' -]{2,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern TAX_ID_PATTERN = Pattern.compile("^[A-Z]{6}[0-9]{2}[A-Z][0-9]{2}[A-Z][0-9]{3}[A-Z]$");

    private final UserRepository userRepository;

    public boolean validate(User formUser, User currentUser, Model model) {
        boolean hasErrors = false;

        if (formUser.getEmail() == null || formUser.getEmail().isBlank()) {
            model.addAttribute("emailError", "Email is required.");
            hasErrors = true;
        } else if (!EMAIL_PATTERN.matcher(formUser.getEmail()).matches()) {
            model.addAttribute("emailError", "Please enter a valid email address.");
            hasErrors = true;
        } else if (!formUser.getEmail().equalsIgnoreCase(currentUser.getEmail())
                && userRepository.existsByEmail(formUser.getEmail())) {
            model.addAttribute("emailError", "Email is already in use.");
            hasErrors = true;
        }

        if (formUser.getFirstname() != null && !formUser.getFirstname().isBlank()) {
            if (!NAME_PATTERN.matcher(formUser.getFirstname()).matches()) {
                model.addAttribute("firstnameError", "First name can only contain letters (2-30 chars).");
                hasErrors = true;
            }
        }

        if (formUser.getLastname() != null && !formUser.getLastname().isBlank()) {
            if (!NAME_PATTERN.matcher(formUser.getLastname()).matches()) {
                model.addAttribute("lastnameError", "Last name can only contain letters (2-30 chars).");
                hasErrors = true;
            }
        }

        if (formUser.getBirthDate() != null) {
            if (formUser.getBirthDate().isAfter(LocalDate.now().minusYears(14))) {
                model.addAttribute("birthDateError", "You must be at least 14 years old.");
                hasErrors = true;
            } else if (formUser.getBirthDate().isBefore(LocalDate.of(1900, 1, 1))) {
                model.addAttribute("birthDateError", "Invalid birth date.");
                hasErrors = true;
            }
        }

        if (formUser.getGender() != null && !formUser.getGender().isBlank()) {
            if (!formUser.getGender().equals("M") && !formUser.getGender().equals("F")) {
                model.addAttribute("genderError", "Gender must be M or F.");
                hasErrors = true;
            }
        }

        if (formUser.getTaxId() != null && !formUser.getTaxId().isBlank()) {
            if (!TAX_ID_PATTERN.matcher(formUser.getTaxId().toUpperCase()).matches()) {
                model.addAttribute("taxIdError", "Tax ID is not valid.");
                hasErrors = true;
            } else if (!formUser.getTaxId().equalsIgnoreCase(currentUser.getTaxId())
                    && userRepository.existsByTaxId(formUser.getTaxId().toUpperCase())) {
                model.addAttribute("taxIdError", "Tax ID is already registered.");
                hasErrors = true;
            }
        }

        return hasErrors;
    }
}

