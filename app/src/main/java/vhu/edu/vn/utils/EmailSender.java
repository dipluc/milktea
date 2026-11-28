package vhu.edu.vn.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public class EmailSender {

    private static final String PREF_NAME = "smtp_config";
    private static final String KEY_SMTP_USER = "smtp_user";
    private static final String KEY_SMTP_PASS = "smtp_pass";

    public interface EmailCallback {
        void onSuccess(boolean isRealEmailSent, String message);
        void onError(String errorMessage);
    }

    public static void saveSmtpConfig(Context context, String user, String pass) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_SMTP_USER, user).putString(KEY_SMTP_PASS, pass).apply();
    }

    public static String getSmtpUser(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_SMTP_USER, "");
    }

    public static String getSmtpPass(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_SMTP_PASS, "");
    }

    public static void sendOtpEmail(Context context, String recipientEmail, String otpCode, EmailCallback callback) {
        String smtpUser = getSmtpUser(context);
        String smtpPass = getSmtpPass(context);

        new Thread(() -> {
            if (smtpUser != null && !smtpUser.trim().isEmpty() && smtpPass != null && !smtpPass.trim().isEmpty()) {
                try {
                    sendSmtpSsl("smtp.gmail.com", 465, smtpUser.trim(), smtpPass.trim(), recipientEmail,
                            "Mã OTP Đặt Lại Mật Khẩu - Trà Chưa",
                            "Xin chào,\n\nMã OTP để đặt lại mật khẩu tài khoản Trà Chưa của bạn là: " + otpCode + "\n\nMã này có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho bất kỳ ai.");
                    new Handler(Looper.getMainLooper()).post(() ->
                            callback.onSuccess(true, "Mã OTP đã được gửi thành công đến email: " + recipientEmail));
                } catch (Exception e) {
                    new Handler(Looper.getMainLooper()).post(() ->
                            callback.onError("Lỗi gửi Email SMTP: " + e.getMessage()));
                }
            } else {
                // If SMTP is not configured, simulate email sending and return success with test OTP guidance
                new Handler(Looper.getMainLooper()).post(() ->
                        callback.onSuccess(false, "Đã khởi tạo gửi OTP tới " + recipientEmail + ".\nMã OTP thử nghiệm: " + otpCode));
            }
        }).start();
    }

    private static void sendSmtpSsl(String host, int port, String user, String pass, String to, String subject, String body) throws Exception {
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        SSLSocket socket = (SSLSocket) factory.createSocket(host, port);
        socket.setSoTimeout(10000);

        BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

        readResponse(reader); // 220
        sendCommand(writer, reader, "EHLO " + host);
        sendCommand(writer, reader, "AUTH LOGIN");
        
        String userBase64 = encodeBase64(user);
        String passBase64 = encodeBase64(pass);

        sendCommand(writer, reader, userBase64);
        sendCommand(writer, reader, passBase64);
        sendCommand(writer, reader, "MAIL FROM:<" + user + ">");
        sendCommand(writer, reader, "RCPT TO:<" + to + ">");
        sendCommand(writer, reader, "DATA");

        writer.print("From: Trà Chưa App <" + user + ">\r\n");
        writer.print("To: " + to + "\r\n");
        writer.print("Subject: " + subject + "\r\n");
        writer.print("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
        writer.print(body + "\r\n.\r\n");
        writer.flush();
        readResponse(reader);

        sendCommand(writer, reader, "QUIT");
        socket.close();
    }

    private static String encodeBase64(String text) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            return java.util.Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
        } else {
            return android.util.Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
        }
    }

    private static void sendCommand(PrintWriter writer, BufferedReader reader, String cmd) throws Exception {
        writer.print(cmd + "\r\n");
        writer.flush();
        readResponse(reader);
    }

    private static void readResponse(BufferedReader reader) throws Exception {
        String line = reader.readLine();
        if (line == null || line.startsWith("4") || line.startsWith("5")) {
            throw new Exception("Lỗi máy chủ Email: " + (line != null ? line : "Không có phản hồi"));
        }
    }
}
