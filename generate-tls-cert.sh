
keytool -genkeypair -alias passkey -keyalg RSA -keysize 4096 \
  -validity 3650 -dname "CN=localhost" -keypass changeit -keystore keystore.p12 \
  -storeType "PKCS12" -storepass changeit


# -genkeypair: generates a key pair (private and public).
# -alias passkey: the alias used to identify the key in the keystore.
# -keyalg RSA: RSA encryption algorithm.
# -keysize 4096: key size.
# -validity 3650: certificate validity period (set to 10 years here).
# -dname "CN=localhost": certificate distinguished name (set to localhost in this case).
# -keypass: password for the private key.
# -keystore keystore.p12: name of the keystore file.
# -storeType "PKCS12": keystore format type.
# -storepass: password used to protect the keystore.

