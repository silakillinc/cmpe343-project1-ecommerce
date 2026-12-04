import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

	/** Creates password hashes and verifies passwords during login. */

public class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    private static final int DEMO_ITERATIONS = 65_536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;


       /**
     * Creates an encoded PBKDF2 hash with a fresh random salt.
     *
     * @param password password to hash
     * @return encoded iteration count, salt, and hash
     * @throws GeneralSecurityException if the hash cannot be derived
     */

    public static String hash(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = deriveHash(password, salt, ITERATIONS);

        Base64.Encoder encoder = Base64.getEncoder();
        return ITERATIONS + "$" + encoder.encodeToString(salt)
                + "$" + encoder.encodeToString(hash);
    }

    /**
     * Checks a password against a stored registration or demo account hash.
     * @param password password supplied at login
     * @param storedHash encoded hash from the database
     * @return true if the password matches the stored hash
     * @throws GeneralSecurityException if the hash cannot be derived
     */

    public static boolean matches(char[] password, String storedHash)
            throws GeneralSecurityException {
        String[] parts = storedHash.split("\\$", -1);
        int iterations;
        int saltIndex;

        if (parts.length == 3 && parts[0].equals(Integer.toString(ITERATIONS))) {
            iterations = ITERATIONS;
            saltIndex = 1;
        } else if (parts.length == 4 && parts[0].equals("PBKDF2")
                && parts[1].equals(Integer.toString(DEMO_ITERATIONS))) {
            iterations = DEMO_ITERATIONS;
            saltIndex = 2;
        } else {
            return false;
        }

        Base64.Decoder decoder = Base64.getDecoder();
        byte[] salt;
        byte[] expectedHash;

        try {
            salt = decoder.decode(parts[saltIndex]);
            expectedHash = decoder.decode(parts[saltIndex + 1]);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        if (salt.length != SALT_BYTES || expectedHash.length != HASH_BITS / 8) {
            return false;
        }

        byte[] actualHash = deriveHash(password, salt, iterations);
        return MessageDigest.isEqual(expectedHash, actualHash);
    }

    /**
     * Derives the hash bytes using PBKDF2 with HMAC-SHA256.
     * @param password password to hash
     * @param salt salt used for the derivation
     * @param iterations number of PBKDF2 iterations
     * @return derived hash bytes
     * @throws GeneralSecurityException if the derivation fails
     */

    private static byte[] deriveHash(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}