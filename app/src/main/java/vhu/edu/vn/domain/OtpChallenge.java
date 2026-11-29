package vhu.edu.vn.domain;

import java.security.SecureRandom;

/** In-memory challenge: never serialized into saved state or preferences. */
public final class OtpChallenge {
    private String code;
    private long userId;
    private long expiresAt;
    private long resendAt;
    private int attempts;
    private boolean delivered;
    public synchronized String issue(long userId, long now) {
        if (now < resendAt) throw new IllegalStateException("Vui lòng đợi 60 giây trước khi gửi lại mã");
        this.userId = userId;
        code = String.format(java.util.Locale.ROOT, "%06d", new SecureRandom().nextInt(1_000_000));
        expiresAt = now + 300_000L;
        resendAt = now + 60_000L;
        attempts = 0;
        delivered = false;
        return code;
    }
    public synchronized void delivered() { delivered = true; }
    public synchronized void failed() { code = null; delivered = false; }
    public synchronized boolean verify(long userId, String input, long now) {
        if (!delivered || code == null || this.userId != userId || now >= expiresAt || attempts >= 5) return false;
        attempts++;
        return code.equals(input);
    }
    public synchronized void consume() { code = null; delivered = false; }
}
