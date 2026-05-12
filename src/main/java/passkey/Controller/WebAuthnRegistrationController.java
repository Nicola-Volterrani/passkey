package passkey.Controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import passkey.Model.User;
import passkey.Model.WebAuthnCredential;
import passkey.Repository.WebAuthnCredentialRepository;
import passkey.Service.CustomUserDetails;
import passkey.Service.WebAuthnService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Slf4j
@Controller
public class WebAuthnRegistrationController {

    private final WebAuthnService webAuthnService;
    private final WebAuthnCredentialRepository webAuthnCredentialRepository;
    private final ObjectMapper objectMapper;

    public WebAuthnRegistrationController(WebAuthnService webAuthnService,
                                          WebAuthnCredentialRepository webAuthnCredentialRepository) {
        this.webAuthnService = webAuthnService;
        this.webAuthnCredentialRepository = webAuthnCredentialRepository;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new Jdk8Module());
    }

    @PostMapping("/start-registration")
    public ResponseEntity<?> startRegistration(@RequestParam String username,
                                               @RequestParam String firstname,
                                               @RequestParam String lastname,
                                               @RequestParam String email,
                                               @RequestParam(required = false) String password,
                                               HttpSession session) {
        log.info("Starting passkey registration for: {}", username);

        try {
            PublicKeyCredentialCreationOptions options = webAuthnService.startRegistration(
                    username, firstname, lastname, email, password, session);

            Map<String, Object> responseMap = serializeCreationOptions(options);
            session.setAttribute("registrationOptions", options);
            return ResponseEntity.ok(responseMap);
        } catch (Exception e) {
            log.error("Registration start failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/finish-registration")
    public ResponseEntity<?> finishRegistration(@RequestBody String registrationData, HttpSession session) {
        try {
            log.info("Completing passkey registration");
            String result = webAuthnService.finishRegistration(registrationData, session);
            return ResponseEntity.ok(Map.of("message", "Registration completed successfully", "result", result));
        } catch (Exception e) {
            log.error("Registration completion failed", e);
            return ResponseEntity.status(500).body(Map.of("error", "Registration failed: " + e.getMessage()));
        }
    }

    @GetMapping("/passkey-registration")
    public String passkeyRegistrationPage(Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/home";
        }

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        assert userDetails != null;
        User user = userDetails.getUser();

        List<WebAuthnCredential> credentials = webAuthnCredentialRepository.findAllByUser(user);
        if (!credentials.isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "You already have a registered passkey.");
            return "redirect:/home";
        }

        model.addAttribute("user", user);
        return "passkey-registration";
    }

    @PostMapping("/start-passkey-registration")
    public ResponseEntity<?> startPasskeyRegistration(Authentication authentication, HttpSession session) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        assert userDetails != null;
        User user = userDetails.getUser();

        try {
            PublicKeyCredentialCreationOptions options = webAuthnService
                    .startPasskeyRegistrationForAuthenticatedUser(user, session);

            Map<String, Object> responseMap = serializeCreationOptions(options);
            return ResponseEntity.ok(responseMap);
        } catch (Exception e) {
            log.error("Authenticated passkey registration start failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/finish-passkey-registration")
    public ResponseEntity<?> finishPasskeyRegistration(@RequestBody String registrationData, HttpSession session) {
        try {
            log.info("Completing passkey registration (authenticated user)");
            String result = webAuthnService.finishPasskeyRegistration(registrationData, session);
            return ResponseEntity.ok(Map.of("message", result));
        } catch (Exception e) {
            log.error("Passkey registration completion failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> serializeCreationOptions(PublicKeyCredentialCreationOptions options) throws Exception {
        String json = objectMapper.writeValueAsString(options);
        Map<String, Object> responseMap = objectMapper.readValue(json, new TypeReference<>() {});

        responseMap.put("challenge", Base64.getEncoder().encodeToString(options.getChallenge().getBytes()));
        ((Map<String, Object>) responseMap.get("user")).put("id",
                Base64.getEncoder().encodeToString(options.getUser().getId().getBytes()));

        if (responseMap.containsKey("extensions")) {
            ((Map<String, Object>) responseMap.get("extensions")).remove("appidExclude");
        }

        return responseMap;
    }
}
