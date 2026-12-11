package com.pm.authservice.service;

import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.exception.EmailAlreadyExistsException;
import com.pm.authservice.infrastructure.outbox.OutboxService;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final OutboxService outboxService;
    private final EmailVerificationService emailVerificationService;

    public UserRegistrationService(
            UserRepository userRepository,
            OutboxService outboxService,
            EmailVerificationService emailVerificationService
    ) {
        this.userRepository = userRepository;
        this.outboxService = outboxService;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public User register(
            RegisterUserRequest request,
            String encodedPassword
    ) {
        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException();
        }

        User user = User.register(
                request.fullName().trim(),
                normalizedEmail,
                encodedPassword
        );

        final User savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (userRepository.existsByEmail(normalizedEmail)) {
                throw new EmailAlreadyExistsException();
            }

            throw exception;
        }

        outboxService.recordUserRegistered(savedUser);
        emailVerificationService.issueForNewUser(savedUser);

        return savedUser;
    }
}