package java.security;

// Hands work with keys to the system, which has it built in.
public final class Secret {
    private Secret() {
    }

    // What goes in depends on the job. A failure comes back as the Java failure it is.
    public static native byte[] run(String job, String name, byte[]... parts) throws GeneralSecurityException;

    // For keys that were already found to be good, where nothing can go wrong but the system itself.
    public static byte[] sure(String job, String name, byte[]... parts) {
        try {
            return run(job, name, parts);
        } catch (GeneralSecurityException failed) {
            throw new IllegalStateException(failed);
        }
    }

    public static byte[] number(int n) {
        return Integer.toString(n).getBytes();
    }
}
