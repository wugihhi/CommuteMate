package project.group1.commutemate.account;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;


@Controller
public class RegisterController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public String processRegistration(@Valid @ModelAttribute("registerRequest") RegisterRequest registerRequest,
                                       BindingResult bindingResult,
                                       Model model) {

        String email = registerRequest.getEmail() == null
                ? ""
                : registerRequest.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!email.isEmpty() && userRepository.findByEmailIgnoreCase(email).isPresent()) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists");
        }

        if (bindingResult.hasErrors()) {
            return renderSignupWithErrors(registerRequest, bindingResult, model);
        }

        User user = new User();
        user.setFullName(registerRequest.getFullName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        // Every new member starts as a rider. Driver access is an explicit
        // profile upgrade so registration stays simple and reversible in UX.
        user.setRole(Role.RIDER);

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            // The pre-check above is UX only. The database unique constraint is
            // the real concurrency guard, so translate a simultaneous duplicate
            // registration into the same friendly field error instead of a 500.
            if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
                bindingResult.rejectValue(
                        "email", "duplicate", "An account with this email already exists");
            } else {
                bindingResult.reject(
                        "registration", "We couldn't create your account. Please try again.");
            }
            return renderSignupWithErrors(registerRequest, bindingResult, model);
        }

        return "redirect:/auth?mode=login&registered";
    }

    private String renderSignupWithErrors(RegisterRequest registerRequest,
                                          BindingResult bindingResult,
                                          Model model) {
        model.addAttribute("authenticated", false);
        model.addAttribute("mode", "signup");
        model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
        model.addAttribute("fullName", registerRequest.getFullName());
        model.addAttribute("email", registerRequest.getEmail());
        model.addAttribute("fieldErrors", fieldErrors(bindingResult));
        return "auth";
    }

    private Map<String, String> fieldErrors(BindingResult bindingResult) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : bindingResult.getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return errors;
    }

}
