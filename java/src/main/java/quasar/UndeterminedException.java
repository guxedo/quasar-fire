package quasar;

/** The readings are well formed, but no position or message can be derived. */
public class UndeterminedException extends RuntimeException {
    public UndeterminedException(String message) {
        super(message);
    }
}
