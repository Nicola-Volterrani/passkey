package passkey.Service;

import com.yubico.webauthn.*;
import com.yubico.webauthn.data.*;
import passkey.Model.Role;
import passkey.Model.User;
import passkey.Model.WebAuthnCredential;
import passkey.Repository.RoleRepository;
import passkey.Repository.UserRepository;
import passkey.Repository.WebAuthnCredentialRepository;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

import lombok.RequiredArgsConstructor;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebAuthnService {

    private final PasswordEncoder passwordEncoder;
    private final RelyingParty relyingParty;
    private final WebAuthnCredentialRepository webAuthnCredentialRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;


    public PublicKeyCredentialCreationOptions startRegistration(
            String username, String firstname, String lastname, String email, String password,
            HttpSession session) {

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already taken");
        }

        byte[] userHandle = new byte[64];
        secureRandom.nextBytes(userHandle);

        UserIdentity userIdentity = UserIdentity.builder()
                .name(username)
                .displayName(firstname + " " + lastname)
                .id(new ByteArray(userHandle))
                .build();

        PublicKeyCredentialCreationOptions options = relyingParty.startRegistration(
                StartRegistrationOptions.builder()
                        .user(userIdentity)
                        .authenticatorSelection(AuthenticatorSelectionCriteria.builder()
                                .residentKey(ResidentKeyRequirement.REQUIRED)
                                .build())
                        .build()
        );

        Map<String, Object> pendingUser = new HashMap<>();
        pendingUser.put("username", username);
        pendingUser.put("firstname", firstname);
        pendingUser.put("lastname", lastname);
        pendingUser.put("email", email);
        pendingUser.put("password", password != null && !password.isEmpty() ? passwordEncoder.encode(password) : null);
        pendingUser.put("userHandle", userHandle);

        session.setAttribute("pendingUser", pendingUser);
        session.setAttribute("registrationOptions", options);

        return options;
    }

    @Transactional
    public String finishRegistration(String registrationData, HttpSession session) {
        try {
            PublicKeyCredentialCreationOptions registrationOptions =
                    (PublicKeyCredentialCreationOptions) session.getAttribute("registrationOptions");

            PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> pkc =
                    PublicKeyCredential.parseRegistrationResponseJson(registrationData);

            RegistrationResult result = relyingParty.finishRegistration(
                    FinishRegistrationOptions.builder()
                            .request(registrationOptions)
                            .response(pkc)
                            .build()
            );

            log.info("Registration result: {}", result);

            @SuppressWarnings("unchecked")
            Map<String, Object> pendingUser = (Map<String, Object>) session.getAttribute("pendingUser");

            if (pendingUser == null) {
                throw new RuntimeException("Pending user data not found in session");
            }

            String username = (String) pendingUser.get("username");
            String firstname = (String) pendingUser.get("firstname");
            String lastname = (String) pendingUser.get("lastname");
            String email = (String) pendingUser.get("email");
            String password = (String) pendingUser.get("password");
            byte[] userHandle = (byte[]) pendingUser.get("userHandle");

            User user = new User();
            user.setUsername(username);
            user.setFirstname(firstname != null && !firstname.isBlank() ? firstname : null);
            user.setLastname(lastname != null && !lastname.isBlank() ? lastname : null);
            user.setEmail(email != null && !email.isBlank() ? email : username + "@passkey.local");
            user.setPassword(password);

            Role userRole = roleRepository.findByName("USER");
            if (userRole == null) {
                userRole = new Role("USER");
                roleRepository.save(userRole);
            }
            user.getRolelist().add(userRole);
            userRepository.save(user);

            WebAuthnCredential credential = new WebAuthnCredential();
            credential.setUser(user);
            credential.setName("Passkey " + (webAuthnCredentialRepository.findAllByUser(user).size() + 1));
            credential.setUserHandle(userHandle);
            credential.setCredentialId(result.getKeyId().getId().getBytes());
            credential.setPublicKey(result.getPublicKeyCose().getBytes());
            credential.setSignatureCount(result.getSignatureCount());
            credential.setAttestationObject(pkc.getResponse().getAttestationObject().getBytes());
            credential.setClientDataJson(pkc.getResponse().getClientDataJSON().getBytes());
            credential.setPasskey(result.isDiscoverable().orElse(true));

            webAuthnCredentialRepository.save(credential);
            log.info("Credential saved for user: {}", username);

            CustomUserDetails userDetails = new CustomUserDetails(user);
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            session.setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    SecurityContextHolder.getContext());

            session.removeAttribute("pendingUser");
            session.removeAttribute("registrationOptions");

            return "Registration completed successfully";
        } catch (Exception e) {
            throw new RuntimeException("Failed to complete registration: " + e.getMessage());
        }
    }

    public PublicKeyCredentialRequestOptions startAuthentication(String username, HttpSession session) {
        log.info("Starting authentication for user: {}", username);

        AssertionRequest assertionRequest = relyingParty.startAssertion(
                StartAssertionOptions.builder()
                        .username(username)
                        .build()
        );

        session.setAttribute("assertionRequest", assertionRequest);
        return assertionRequest.getPublicKeyCredentialRequestOptions();
    }

    @Transactional
    public Map<String, String> finishAuthentication(String assertionData, HttpSession session) {
        try {
            AssertionRequest assertionRequest = (AssertionRequest) session.getAttribute("assertionRequest");

            if (assertionRequest == null) {
                throw new RuntimeException("Session expired or invalid request");
            }

            PublicKeyCredential<AuthenticatorAssertionResponse, ClientAssertionExtensionOutputs> pkc =
                    PublicKeyCredential.parseAssertionResponseJson(assertionData);

            AssertionResult result = relyingParty.finishAssertion(FinishAssertionOptions.builder()
                    .request(assertionRequest)
                    .response(pkc)
                    .build());

            if (result.isSuccess()) {
                WebAuthnCredential credential = webAuthnCredentialRepository
                        .findByCredentialId(result.getCredentialId().getBytes())
                        .orElseThrow(() -> new RuntimeException("Credential not found"));

                credential.setSignatureCount(result.getSignatureCount());
                webAuthnCredentialRepository.save(credential);

                Optional<User> userOpt = userRepository.findByUsername(result.getUsername());
                if (userOpt.isPresent()) {
                    User user = userOpt.get();
                    user.setLastLogin(LocalDateTime.now());
                    userRepository.save(user);

                    CustomUserDetails userDetails = new CustomUserDetails(user);
                    Authentication authentication = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    session.setAttribute(
                            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                            SecurityContextHolder.getContext());

                    log.info("User authenticated: {}", user.getUsername());
                    return Map.of("redirect", "/home");
                } else {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
                }
            }
            throw new RuntimeException("Authentication failed");
        } catch (Exception e) {
            throw new RuntimeException("Authentication error: " + e.getMessage());
        }
    }

    public PublicKeyCredentialCreationOptions startPasskeyRegistrationForAuthenticatedUser(User user, HttpSession session) {
        byte[] userHandle = new byte[64];
        secureRandom.nextBytes(userHandle);

        UserIdentity userIdentity = UserIdentity.builder()
                .name(user.getUsername())
                .displayName(user.getFirstname() + " " + user.getLastname())
                .id(new ByteArray(userHandle))
                .build();

        PublicKeyCredentialCreationOptions options = relyingParty.startRegistration(
                StartRegistrationOptions.builder()
                        .user(userIdentity)
                        .authenticatorSelection(AuthenticatorSelectionCriteria.builder()
                                .residentKey(ResidentKeyRequirement.REQUIRED)
                                .build())
                        .build()
        );

        Map<String, Object> pendingUser = new HashMap<>();
        pendingUser.put("userId", user.getId());
        pendingUser.put("userHandle", userHandle);

        session.setAttribute("pendingUser", pendingUser);
        session.setAttribute("registrationOptions", options);

        return options;
    }

    @Transactional
    public String finishPasskeyRegistration(String registrationData, HttpSession session) {
        try {
            PublicKeyCredentialCreationOptions registrationOptions =
                    (PublicKeyCredentialCreationOptions) session.getAttribute("registrationOptions");

            PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> pkc =
                    PublicKeyCredential.parseRegistrationResponseJson(registrationData);

            RegistrationResult result = relyingParty.finishRegistration(
                    FinishRegistrationOptions.builder()
                            .request(registrationOptions)
                            .response(pkc)
                            .build()
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> pendingUser = (Map<String, Object>) session.getAttribute("pendingUser");

            if (pendingUser == null) {
                throw new RuntimeException("Pending user data not found in session");
            }

            Long userId = ((Number) pendingUser.get("userId")).longValue();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            WebAuthnCredential credential = new WebAuthnCredential();
            credential.setUser(user);
            credential.setName("Passkey " + (webAuthnCredentialRepository.findAllByUser(user).size() + 1));
            credential.setUserHandle((byte[]) pendingUser.get("userHandle"));
            credential.setCredentialId(result.getKeyId().getId().getBytes());
            credential.setPublicKey(result.getPublicKeyCose().getBytes());
            credential.setSignatureCount(result.getSignatureCount());
            credential.setAttestationObject(pkc.getResponse().getAttestationObject().getBytes());
            credential.setClientDataJson(pkc.getResponse().getClientDataJSON().getBytes());
            credential.setPasskey(result.isDiscoverable().orElse(true));

            webAuthnCredentialRepository.save(credential);

            session.removeAttribute("pendingUser");
            session.removeAttribute("registrationOptions");

            return "Passkey registration completed successfully";
        } catch (Exception e) {
            throw new RuntimeException("Failed to complete passkey registration: " + e.getMessage());
        }
    }

}