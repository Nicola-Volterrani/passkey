package passkey.Model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;


@Entity
@Getter
@Setter
@Table(name = "webauthn_credentials")
public class WebAuthnCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "name")
    private String name;

    @Column(name = "user_handle", nullable = false)
    private byte[] userHandle;

    @Column(name = "credential_id", unique = true)
    private byte[] credentialId;

    @Lob
    @Column(name = "public_key")
    private byte[] publicKey;

    @Column(name = "signature_count")
    private long signatureCount;

    @Lob
    @Column(name = "attestation_object")
    private byte[] attestationObject;

    @Lob
    @Column(name = "client_data_json")
    private byte[] clientDataJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "is_passkey", nullable = false)
    private boolean isPasskey;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
