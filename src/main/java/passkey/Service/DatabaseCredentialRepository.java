package passkey.Service;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import passkey.Model.User;
import passkey.Model.WebAuthnCredential;
import passkey.Repository.UserRepository;
import passkey.Repository.WebAuthnCredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DatabaseCredentialRepository implements CredentialRepository {

    private final UserRepository userRepository;
    private final WebAuthnCredentialRepository webAuthnCredentialRepository;

    @Override
    public Set<PublicKeyCredentialDescriptor> getCredentialIdsForUsername(String username) {
        return userRepository.findByUsername(username)
                .map(user -> webAuthnCredentialRepository.findAllByUser(user).stream()
                        .map(cred -> PublicKeyCredentialDescriptor.builder()
                                .id(new ByteArray(cred.getCredentialId()))
                                .build())
                        .collect(Collectors.toSet()))
                .orElse(Collections.emptySet());
    }

    @Override
    public Optional<ByteArray> getUserHandleForUsername(String username) {
        return userRepository.findByUsername(username)
                .flatMap(user -> webAuthnCredentialRepository.findByUser(user)
                        .map(cred -> new ByteArray(cred.getUserHandle())));
    }

    @Override
    public Optional<String> getUsernameForUserHandle(ByteArray userHandle) {
        return webAuthnCredentialRepository.findByUserHandle(userHandle.getBytes())
                .map(WebAuthnCredential::getUser)
                .map(User::getUsername);
    }

    @Override
    public Optional<RegisteredCredential> lookup(ByteArray credentialId, ByteArray userHandle) {
        return webAuthnCredentialRepository.findByCredentialIdAndUserHandle(credentialId.getBytes(), userHandle.getBytes())
                .map(cred -> RegisteredCredential.builder()
                        .credentialId(new ByteArray(cred.getCredentialId()))
                        .userHandle(new ByteArray(cred.getUserHandle()))
                        .publicKeyCose(new ByteArray(cred.getPublicKey()))
                        .signatureCount(cred.getSignatureCount())
                        .build());
    }

    @Override
    public Set<RegisteredCredential> lookupAll(ByteArray credentialId) {
        return webAuthnCredentialRepository.findAllByCredentialId(credentialId.getBytes()).stream()
                .map(cred -> RegisteredCredential.builder()
                        .credentialId(new ByteArray(cred.getCredentialId()))
                        .userHandle(new ByteArray(cred.getUserHandle()))
                        .publicKeyCose(new ByteArray(cred.getPublicKey()))
                        .signatureCount(cred.getSignatureCount())
                        .build())
                .collect(Collectors.toSet());
    }

}