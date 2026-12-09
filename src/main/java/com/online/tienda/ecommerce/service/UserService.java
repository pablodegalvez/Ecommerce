package com.online.tienda.ecommerce.service;

import com.online.tienda.ecommerce.dto.RegisterRequest;
import com.online.tienda.ecommerce.entity.Role;
import com.online.tienda.ecommerce.entity.User;
import com.online.tienda.ecommerce.enums.RoleType;
import com.online.tienda.ecommerce.exception.EmailAlreadyExistsException;
import com.online.tienda.ecommerce.repository.RoleRepository;
import com.online.tienda.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;

    @Transactional
    public void registerUser (RegisterRequest registerRequest) {

        String normalizedEmail = registerRequest.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException("This email address is already in use");
        }

        User user = new User();
        user.setUsername(registerRequest.username().trim());
        user.setEmail(normalizedEmail);
        user.setEnabled(true);
        user.setPassword(passwordEncoder.encode(registerRequest.password()));

        Set<Role> roles = new HashSet<>();
        Role roleUser = roleRepository.findByRoleType(RoleType.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("Role ROLE_USER not found"));
        roles.add(roleUser);

        user.setRoles(roles);

        // existsByEmail y save no son atómicos: entre la comprobación y el insert puede entrar otra petición.
        // El índice único en BD rechaza el duplicado y Spring lanza DataIntegrityViolationException; la convertimos a 409.
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException("This email address is already in use");
        }

    }
}
