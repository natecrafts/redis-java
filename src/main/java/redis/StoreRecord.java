package redis;

public class StoreRecord {
    public static final long NO_EXPIRY = -1;

    private final String value;
    private final long expiryMillis;
    private final long storeTimeMillis;

    public StoreRecord(String value, long storeTimeMillis, long expiryMillis) {
        this.value = value;
        this.storeTimeMillis = storeTimeMillis;
        this.expiryMillis = expiryMillis;
    }

    public String getValue() {
        return value;
    }

    public boolean isExpired(long currentTimeMillis) {
        if (expiryMillis == NO_EXPIRY) {
            return false;
        }
        return currentTimeMillis - storeTimeMillis >= expiryMillis;
    }
}
