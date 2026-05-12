# Passkey - WebAuthn Authentication with Spring Boot

A Spring Boot web application that implements **passwordless authentication** using WebAuthn/FIDO2 passkeys, with traditional password-based login as fallback.

## Features

- 🔐 **Passkey Registration & Authentication** (WebAuthn/FIDO2)
- 🔑 Traditional username/password login
- 👤 User registration with optional passkey setup
- 🛡️ Spring Security integration
- 🗄️ MySQL database with JPA/Hibernate
- 🌐 Thymeleaf server-side templates
- 🔒 TLS/SSL support

## Prerequisites

- **Java 25+**
- **MySQL 8.0+**
- **Gradle 9+** (or use the included `gradlew` wrapper)

## Quick Start

### 1. Database Setup

Create the MySQL database and apply the schema:

```bash
mysql -u root -p -e "CREATE DATABASE passkey;"
mysql -u root -p passkey < database/schema.sql
```

### 2. Configuration

Copy the example environment file and edit it:

```bash
cp .env.example .env
```

> **Note:** `.env` is not committed to the repository. You must create it locally from `.env.example`.

Required environment variables:

| Variable | Description | Default |
|----------|-------------|---------|
| `DB_USERNAME` | MySQL username | `root` |
| `DB_PASSWORD` | MySQL password | *(none)* |
| `SSL_KEYSTORE_PATH` | Path to PKCS12 keystore | `classpath:keystore.p12` |
| `SSL_KEYSTORE_PASSWORD` | Keystore password | *(none)* |
| `SSL_KEY_ALIAS` | Key alias in keystore | `passkey` |
| `WEBAUTHN_RP_ID` | Relying Party ID (your domain) | `localhost` |
| `WEBAUTHN_RP_NAME` | Relying Party display name | `Passkey` |
| `WEBAUTHN_RP_ORIGINS` | Allowed origins (comma-separated) | `https://localhost:8443` |

### 3. Generate TLS Certificate (Development)

```bash
./generate-tls-cert.sh
```

### 4. Run

```bash
./gradlew bootRun
```

The application will be available at: `https://localhost:8443`

## Project Structure

```
src/main/java/passkey/
├── Config/          # Spring configuration (Security, WebAuthn)
├── Controller/      # MVC and REST controllers
├── Model/           # JPA entities (User, Role, WebAuthnCredential)
├── Repository/      # Spring Data JPA repositories
├── Service/         # Business logic (WebAuthn, UserDetails)
├── Utils/           # Utility classes (input sanitization)
└── Validator/       # Input validation
```

## WebAuthn Flow

### Registration
1. User fills signup form → `/start-registration` generates challenge
2. Browser calls `navigator.credentials.create()` with the challenge
3. Authenticator creates key pair → `/finish-registration` verifies & stores credential

### Authentication
1. User enters username → `/start-authentication` generates challenge
2. Browser calls `navigator.credentials.get()` with the challenge
3. Authenticator signs challenge → `/finish-authentication` verifies signature

## Production Deployment

For production, ensure you:

1. Set `WEBAUTHN_RP_ID` to your **actual domain** (e.g., `example.com`)
2. Set `WEBAUTHN_RP_ORIGINS` to your **actual origin** (e.g., `https://example.com`)
3. Use a proper TLS certificate (Let's Encrypt, etc.)
4. Set strong database credentials
5. Disable `spring.jpa.show-sql` and enable `spring.thymeleaf.cache`

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

