package com.example.mimimimetr.controllers;

import com.example.mimimimetr.dto.LoginRequest;
import com.example.mimimimetr.dto.RegisterRequest;
import com.example.mimimimetr.dto.UserDto;
import com.example.mimimimetr.entities.User;
import com.example.mimimimetr.services.UserService;
import com.example.mimimimetr.services.VotingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class ApiAuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserService userService;
    private final VotingService votingService;
    private final PasswordEncoder passwordEncoder;

    public ApiAuthController(AuthenticationManager authenticationManager,
                             SecurityContextRepository securityContextRepository,
                             UserService userService,
                             VotingService votingService,
                             PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userService = userService;
        this.votingService = votingService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public UserDto login(@RequestBody LoginRequest request,
                         HttpServletRequest httpRequest,
                         HttpServletResponse httpResponse) {
        Authentication authentication = authenticate(request.getUsername(), request.getPassword(),
                httpRequest, httpResponse);
        return toDto(authentication.getName());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@RequestBody RegisterRequest request,
                            HttpServletRequest httpRequest,
                            HttpServletResponse httpResponse) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String password = request.getPassword() == null ? "" : request.getPassword();

        if (username.length() < 3 || password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Имя пользователя — минимум 3 символа, пароль — минимум 6");
        }
        if (userService.findUserByUsername(username) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Пользователь с таким именем уже существует");
        }

        User user = new User(username, passwordEncoder.encode(password));
        user.setCatOrder(votingService.buildOrder());
        userService.addUser(user);

        Authentication authentication = authenticate(username, password, httpRequest, httpResponse);
        return toDto(authentication.getName());
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(toDto(authentication.getName()));
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, String> onAuthenticationError(AuthenticationException exception) {
        return Map.of("error", "Неверный логин или пароль");
    }

    private Authentication authenticate(String username, String password,
                                        HttpServletRequest httpRequest,
                                        HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        httpRequest.getSession(true);
        httpRequest.changeSessionId();
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return authentication;
    }

    private UserDto toDto(String username) {
        User user = userService.findUserByUsername(username);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        }
        return new UserDto(user.getId(), user.getUsername());
    }
}
