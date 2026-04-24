package bih.iths.sedina.mfawebshopsecurity.controller;

import bih.iths.sedina.mfawebshopsecurity.model.AppUser;
import bih.iths.sedina.mfawebshopsecurity.repository.AppUserRepository;
import bih.iths.sedina.mfawebshopsecurity.service.TwoFactorService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    @Autowired
    private PasswordEncoder passwordEncoder;

    private final AppUserRepository appUserRepository;
    private final TwoFactorService twoFactorService;

    public AuthController(AppUserRepository appUserRepository, TwoFactorService twoFactorService) {
        this.appUserRepository = appUserRepository;
        this.twoFactorService = twoFactorService;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam(required = false) boolean use2fa, HttpSession session,
                           RedirectAttributes redirectAttributes) {

        if (appUserRepository.findByUsername(username).isPresent()) {
            redirectAttributes.addFlashAttribute("error", "User already exists");
            return "redirect:/register";
        }

        AppUser appUser = new AppUser();
        appUser.setUsername(username);
        appUser.setPassword(passwordEncoder.encode(password));

        if (use2fa) {
            String secret = twoFactorService.generateSecret();
            appUser.setSecret(secret);
            appUser.setTwoFactorEnabled(true);
            appUserRepository.save(appUser);

            session.setAttribute("registered_user", username);
            
            return "redirect:/qr";

        }
        appUser.setTwoFactorEnabled(false);
        appUserRepository.save(appUser);

        redirectAttributes.addFlashAttribute("success",
                "Registration successful! You can now log in.");

        return "redirect:/login";

    }

    @GetMapping("/qr")
    public String qrPage(HttpSession session, Model model) {

        String username = (String) session.getAttribute("registered_user");

        if (username == null) {
            return "redirect:/register";
        }
        AppUser user = appUserRepository.findByUsername(username).orElse(null);
        model.addAttribute("qrUrl",
                twoFactorService.getQRUrl(user.getUsername(), user.getSecret()));

        return "qr";
    }


    @GetMapping("/login")
    public String login(HttpSession session, Model model) {
        if (session.getAttribute("registered_user") != null) {
            model.addAttribute("success", "2FA setup complete! You can now log in!");
            session.removeAttribute("registered_user");
        }

        return "login";
    }

    @GetMapping("/post-login")
    public String postLogin(Authentication auth, HttpSession session) {
        String username = auth.getName();

        AppUser appUser = appUserRepository.findByUsername(username).orElse(null);

        if (appUser != null && appUser.isTwoFactorEnabled()) {
            session.setAttribute("2fa_user", appUser);
            return "redirect:/verify-2fa";
        }
        session.setAttribute("username", username);
        return "redirect:/welcome";
    }

    @GetMapping("/verify-2fa")
    public String verifyPage() {
        return "verify-2fa";
    }

    @PostMapping("/verify-2fa")
    public String verify(@RequestParam int code, HttpSession session, Model model) {

        AppUser appUser = (AppUser) session.getAttribute("2fa_user");

        if (appUser == null) return "redirect:/login";

        boolean isValid = twoFactorService.verifyCode(appUser.getSecret(), code);

        if (isValid) {
            session.removeAttribute("2fa_user");
            session.setAttribute("username", appUser.getUsername());
            return "redirect:/welcome";
        }
        model.addAttribute("error", "Wrong verification code, try again");

        return "verify-2fa";
    }


}
