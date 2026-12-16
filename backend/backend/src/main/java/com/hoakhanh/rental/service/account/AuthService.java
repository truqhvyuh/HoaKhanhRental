
package com.hoakhanh.rental.service.account;

import com.hoakhanh.rental.model.dto.account.CurrentUserResponse;
import com.hoakhanh.rental.model.dto.account.LoginRequest;
import com.hoakhanh.rental.model.dto.account.LoginResponse;
import com.hoakhanh.rental.model.dto.account.RegisterRequest;
import com.hoakhanh.rental.model.dto.account.RegisterResponse;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }


    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email da duoc su dung"
            );
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setPhone(
                request.phone() == null || request.phone().isBlank()
                        ? null
                        : request.phone().trim()
        );
        user.setRole(parseRegisterRole(request.role()));
        user.setActive(true);

        try {
            User saved = userRepository.saveAndFlush(user);

            return new RegisterResponse(
                    saved.getId(),
                    saved.getFullName(),
                    saved.getEmail(),
                    saved.getRole().name(),
                    "Dang ky tai khoan thanh cong"
            );
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Khong the tao tai khoan, email co the da ton tai"
            );
        }
    }

    private Role parseRegisterRole(String role) {
        if (role == null || role.isBlank()
                || role.trim().equalsIgnoreCase("STUDENT")) {
            return Role.STUDENT;
        }
        if (role.trim().equalsIgnoreCase("LANDLORD")) {
            return Role.LANDLORD;
        }
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vai tro dang ky khong hop le"
        );
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Email hoac mat khau khong dung"
                ));

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Email hoac mat khau khong dung"
            );
        }

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        );

        if (!passwordMatches) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Email hoac mat khau khong dung"
            );
        }

        String token = jwtService.generateToken(user);


        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name()
        );
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(Jwt jwt) {

        Long userId;

        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token subject"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User no longer exists"
                ));

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is inactive"
            );
        }

        return new CurrentUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}

