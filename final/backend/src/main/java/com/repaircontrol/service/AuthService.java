package com.repaircontrol.service;

import com.repaircontrol.api.dto.LoginRequest;
import com.repaircontrol.api.dto.LoginResponse;
import com.repaircontrol.security.AuthUser;
import com.repaircontrol.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        AuthUser user = (AuthUser) authentication.getPrincipal();
        return new LoginResponse(jwtService.generateToken(user), "Bearer");
    }
}
