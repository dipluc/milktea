package vhu.edu.vn.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.*;

import vhu.edu.vn.R;

/** SMTP transport for the local demo. Credentials remain on this device. */
public final class EmailSender {
    private static final String ALIAS="milktea.smtp";
    private static final String PREF="smtp_secure";
    private EmailSender() {}
    private static javax.crypto.SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if(store.containsAlias(ALIAS)) return (javax.crypto.SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    public static synchronized void saveSmtpConfig(Context context,String user,String pass) {
        SharedPreferences prefs=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        if(user.trim().isEmpty() && pass.isEmpty()) {
            prefs.edit().clear().apply(); context.getSharedPreferences("smtp_config",0).edit().clear().apply(); return;
        }
        if(pass.isEmpty() && user.trim().equals(prefs.getString("user","")) && prefs.contains("secret")) return;
        Context localized = LocaleHelper.wrap(context);
        if(!Validator.isValidEmail(user) || pass.trim().isEmpty()) throw new IllegalArgumentException(localized.getString(R.string.smtp_err_invalid));
        try {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE,key());
            byte[] encrypted=cipher.doFinal(pass.replace(" ","").getBytes(StandardCharsets.UTF_8));
            prefs.edit().putString("user",user.trim()).putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP))
                .putString("secret",Base64.encodeToString(encrypted,Base64.NO_WRAP)).commit();
            context.getSharedPreferences("smtp_config",0).edit().clear().commit();
        } catch(Exception e) { throw new IllegalStateException(localized.getString(R.string.smtp_err_save_failed)); }
    }
    private static synchronized void migrate(Context context) {
        SharedPreferences old=context.getSharedPreferences("smtp_config",0);
        String user=old.getString("smtp_user",""), pass=old.getString("smtp_pass","");
        if(!user.isEmpty() && !pass.isEmpty()) saveSmtpConfig(context,user,pass);
    }
    public static String getSmtpUser(Context context) {
        migrate(context); return context.getSharedPreferences(PREF,0).getString("user","");
    }
    public static boolean isConfigured(Context context) { return !getSmtpUser(context).isEmpty(); }
    private static String password(Context context) throws Exception {
        SharedPreferences prefs=context.getSharedPreferences(PREF,0);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(prefs.getString("secret",""),Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }
    public static void sendOtp(Context context,String recipient,String code) throws Exception {
        Context localized = LocaleHelper.wrap(context);
        String user=getSmtpUser(context);
        if(user.isEmpty()) throw new IllegalStateException(localized.getString(R.string.email_not_configured));
        if(!Validator.isValidEmail(recipient)) throw new IllegalArgumentException(localized.getString(R.string.email_recipient_invalid));
        String pass=password(context);
        String host="smtp.gmail.com";
        try(java.net.Socket tcp=new java.net.Socket()) {
            tcp.connect(new InetSocketAddress(host,465),10000); tcp.setSoTimeout(10000);
            try(SSLSocket socket=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(tcp,host,465,true)) {
                SSLParameters parameters=socket.getSSLParameters(); parameters.setEndpointIdentificationAlgorithm("HTTPS");
                socket.setSSLParameters(parameters); socket.setSoTimeout(10000); socket.startHandshake();
                BufferedReader reader=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
                BufferedWriter writer=new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8));
                vhu.edu.vn.domain.SmtpProtocol.expect(reader,220);
                command(writer,reader,"EHLO milktea.local",250);
                command(writer,reader,"AUTH LOGIN",334);
                command(writer,reader,base64(user),334);
                command(writer,reader,base64(pass),235);
                command(writer,reader,"MAIL FROM:<"+user+">",250);
                command(writer,reader,"RCPT TO:<"+recipient+">",250);
                command(writer,reader,"DATA",354);
                String subject="=?UTF-8?B?"+base64(localized.getString(R.string.email_otp_subject))+"?=";
                writer.write("From: Tra Chua <"+user+">\r\nTo: "+recipient+"\r\nSubject: "+subject
                    +"\r\nMIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n"
                    +base64(localized.getString(R.string.email_otp_body, code))+"\r\n.\r\n");
                writer.flush(); vhu.edu.vn.domain.SmtpProtocol.expect(reader,250);
                // Acceptance above is authoritative; failure to QUIT must not report a failed delivery.
                try { command(writer,reader,"QUIT",221); } catch(IOException ignored) {}
            }
        }
    }
    private static String base64(String value) { return java.util.Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)); }
    private static void command(BufferedWriter writer,BufferedReader reader,String command,int code) throws IOException {
        writer.write(command+"\r\n"); writer.flush(); vhu.edu.vn.domain.SmtpProtocol.expect(reader,code);
    }
}
