package rs.ac.uns.ftn.sitapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.LoginRequest;
import rs.ac.uns.ftn.sitapp.dto.LoginResponse;
import rs.ac.uns.ftn.sitapp.dto.RegisterRequest;
import rs.ac.uns.ftn.sitapp.dto.RegisterResponse;
import rs.ac.uns.ftn.sitapp.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(
            @Valid @ModelAttribute RegisterRequest request,
            @RequestParam(required = false) MultipartFile profilePicture) {
        return authService.register(request, profilePicture);
    }

}
