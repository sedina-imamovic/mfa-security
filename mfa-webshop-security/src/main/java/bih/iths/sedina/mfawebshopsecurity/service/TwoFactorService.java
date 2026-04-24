package bih.iths.sedina.mfawebshopsecurity.service;

import com.warrenstrange.googleauth.GoogleAuthenticator;
import org.springframework.stereotype.Service;

@Service
public class TwoFactorService {
    public String generateSecret() {
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        return gAuth.createCredentials().getKey();
    }

    public boolean verifyCode(String secret, int code) {
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        return gAuth.authorize(secret, code);
    }

    public String getQRUrl(String username, String secret) {
        return "otpauth://totp/" + username +
                "?secret=" + secret + "&issuer=";
    }
    
}
