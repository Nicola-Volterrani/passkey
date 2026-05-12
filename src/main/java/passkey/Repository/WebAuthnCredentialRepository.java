package passkey.Repository;

import passkey.Model.User;
import passkey.Model.WebAuthnCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebAuthnCredentialRepository extends JpaRepository<WebAuthnCredential, Long> {

    Optional<WebAuthnCredential> findByCredentialId(byte[] credentialId);

    Optional<WebAuthnCredential> findByUserHandle(byte[] userHandle);

    List<WebAuthnCredential> findAllByCredentialId(byte[] credentialId);

    List<WebAuthnCredential> findAllByUser(User user);

    Optional<WebAuthnCredential> findByUser(User user);

    Optional<WebAuthnCredential> findByCredentialIdAndUserHandle(byte[] credentialId, byte[] userHandle);

}
