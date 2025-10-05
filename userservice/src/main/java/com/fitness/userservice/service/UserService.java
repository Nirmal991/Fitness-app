package com.fitness.userservice.service;


import com.fitness.userservice.dtos.RegisterRequest;
import com.fitness.userservice.dtos.UserResponse;
import com.fitness.userservice.model.User;
import com.fitness.userservice.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class UserService {

    @Autowired
    private UserRepository repository;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        log.info("Starting user registration for email: {} with keycloakId: {}",
                request.getEmail(), request.getKeycloakId());

        // Validate input
        if (request.getKeycloakId() == null || request.getKeycloakId().trim().isEmpty()) {
            log.error("Registration failed: Keycloak ID is null or empty");
            throw new IllegalArgumentException("Keycloak ID cannot be null or empty");
        }

        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            log.error("Registration failed: Email is null or empty");
            throw new IllegalArgumentException("Email cannot be null or empty");
        }

        // Check if user already exists by email
        if (repository.existsByEmail(request.getEmail())) {
            log.info("User already exists with email: {}", request.getEmail());
            User existingUser = repository.findByEmail(request.getEmail());

            // Update keycloak ID if it's different
            if (!request.getKeycloakId().equals(existingUser.getKeycloakId())) {
                log.info("Updating keycloak ID for existing user from {} to {}",
                        existingUser.getKeycloakId(), request.getKeycloakId());
                existingUser.setKeycloakId(request.getKeycloakId());
                existingUser = repository.save(existingUser);
                log.info("Keycloak ID updated successfully for user: {}", existingUser.getId());
            }

            return mapToUserResponse(existingUser);
        }

        // Check if user already exists by keycloak ID
        if (repository.existsByKeycloakId(request.getKeycloakId())) {
            log.info("User already exists with keycloakId: {}", request.getKeycloakId());
            User existingUser = repository.findByKeycloakId(request.getKeycloakId());
            return mapToUserResponse(existingUser);
        }

        // Create new user
        log.info("Creating new user with keycloakId: {} and email: {}",
                request.getKeycloakId(), request.getEmail());

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setKeycloakId(request.getKeycloakId());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());

        try {
            User savedUser = repository.save(user);
            log.info("User created successfully with id: {}, keycloakId: {}, email: {}",
                    savedUser.getId(), savedUser.getKeycloakId(), savedUser.getEmail());
            return mapToUserResponse(savedUser);
        } catch (Exception e) {
            log.error("Failed to save user with keycloakId: {} and email: {}. Error: {}",
                    request.getKeycloakId(), request.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to create user: " + e.getMessage(), e);
        }
    }

    public UserResponse getUserProfile(String userId) {
        log.info("Fetching user profile for userId: {}", userId);

        if (userId == null || userId.trim().isEmpty()) {
            log.error("getUserProfile failed: userId is null or empty");
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }

        try {
            User user = repository.findById(userId)
                    .orElseThrow(() -> {
                        log.error("User not found with id: {}", userId);
                        return new RuntimeException("User not found with id: " + userId);
                    });

            log.info("User profile fetched successfully for userId: {}", userId);
            return mapToUserResponse(user);
        } catch (Exception e) {
            log.error("Error fetching user profile for userId: {}. Error: {}", userId, e.getMessage(), e);
            throw e;
        }
    }

    public Boolean existByUserId(String userId) {
        log.info("Checking user existence for keycloakId: {}", userId);

        if (userId == null || userId.trim().isEmpty()) {
            log.warn("existByUserId called with null or empty userId");
            return false;
        }

        try {
            boolean exists = repository.existsByKeycloakId(userId);
            log.info("User existence check for keycloakId: {} - Result: {}", userId, exists);
            return exists;
        } catch (Exception e) {
            log.error("Error checking user existence for keycloakId: {}. Error: {}", userId, e.getMessage(), e);
            return false;
        }
    }

    public UserResponse getUserByKeycloakId(String keycloakId) {
        log.info("Fetching user by keycloakId: {}", keycloakId);

        if (keycloakId == null || keycloakId.trim().isEmpty()) {
            log.error("getUserByKeycloakId failed: keycloakId is null or empty");
            throw new IllegalArgumentException("Keycloak ID cannot be null or empty");
        }

        try {
            User user = repository.findByKeycloakId(keycloakId);
            if (user == null) {
                log.error("User not found with keycloakId: {}", keycloakId);
                throw new RuntimeException("User not found with keycloakId: " + keycloakId);
            }

            log.info("User fetched successfully by keycloakId: {}", keycloakId);
            return mapToUserResponse(user);
        } catch (Exception e) {
            log.error("Error fetching user by keycloakId: {}. Error: {}", keycloakId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public UserResponse updateUser(String userId, RegisterRequest request) {
        log.info("Updating user with id: {}", userId);

        if (userId == null || userId.trim().isEmpty()) {
            log.error("updateUser failed: userId is null or empty");
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }

        try {
            User user = repository.findById(userId)
                    .orElseThrow(() -> {
                        log.error("User not found for update with id: {}", userId);
                        return new RuntimeException("User not found with id: " + userId);
                    });

            // Update fields if provided
            if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
                user.setEmail(request.getEmail());
            }
            if (request.getFirstName() != null) {
                user.setFirstName(request.getFirstName());
            }
            if (request.getLastName() != null) {
                user.setLastName(request.getLastName());
            }
            if (request.getKeycloakId() != null && !request.getKeycloakId().trim().isEmpty()) {
                user.setKeycloakId(request.getKeycloakId());
            }
            if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
                user.setPassword(request.getPassword());
            }

            User updatedUser = repository.save(user);
            log.info("User updated successfully with id: {}", updatedUser.getId());
            return mapToUserResponse(updatedUser);
        } catch (Exception e) {
            log.error("Error updating user with id: {}. Error: {}", userId, e.getMessage(), e);
            throw e;
        }
    }

    private UserResponse mapToUserResponse(User user) {
        if (user == null) {
            return null;
        }

        UserResponse userResponse = new UserResponse();
        userResponse.setId(user.getId());
        userResponse.setKeycloakId(user.getKeycloakId());
        userResponse.setPassword(user.getPassword());
        userResponse.setEmail(user.getEmail());
        userResponse.setFirstName(user.getFirstName());
        userResponse.setLastName(user.getLastName());
        userResponse.setCreatedAt(user.getCreatedAt());
        userResponse.setUpdatedAt(user.getUpdatedAt());
        return userResponse;
    }
}




