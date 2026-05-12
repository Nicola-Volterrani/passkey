package passkey.Controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.yubico.webauthn.data.PublicKeyCredentialRequestOptions;
import passkey.Service.WebAuthnService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.Map;

@Slf4j
@Controller
public class WebAuthnAuthenticationController {

    private final WebAuthnService webAuthnService;
    private final ObjectMapper objectMapper;

    public WebAuthnAuthenticationController(WebAuthnService webAuthnService) {
        this.webAuthnService = webAuthnService;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new Jdk8Module());
    }

    @PostMapping("/start-authentication")
    public ResponseEntity<?> startAuthentication(@RequestParam String username, HttpSession session) {
        try {
            log.info("Starting passkey authentication for: {}", username);
            PublicKeyCredentialRequestOptions options = webAuthnService.startAuthentication(username, session);

            Map<String, Object> responseMap = serializeRequestOptions(options);
            return ResponseEntity.ok(responseMap);
        } catch (Exception e) {
            log.error("Authentication start failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/finish-authentication")
    public ResponseEntity<?> finishAuthentication(@RequestBody String assertionData, HttpSession session) {
        try {
            log.info("Completing passkey authentication");
            Map<String, String> result = webAuthnService.finishAuthentication(assertionData, session);

            if (result.containsKey("redirect")) {
                log.info("Authentication completed successfully");
                return ResponseEntity.ok(result);
            } else {
                throw new RuntimeException("Authentication failed");
            }
        } catch (Exception e) {
            log.error("Authentication completion failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> serializeRequestOptions(PublicKeyCredentialRequestOptions options) throws Exception {
        String json = objectMapper.writeValueAsString(options);
        Map<String, Object> responseMap = objectMapper.readValue(json, new TypeReference<>() {});

        if (responseMap.containsKey("extensions")) {
            ((Map<String, Object>) responseMap.get("extensions")).remove("appid");
        }

        responseMap.put("challenge", Base64.getEncoder().encodeToString(options.getChallenge().getBytes()));

        return responseMap;
    }
}
