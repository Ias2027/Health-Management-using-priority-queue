package com.hms.service;

import com.hms.model.User;
import com.hms.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User authenticateAdmin(String username, String password) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user != null && BCrypt.checkpw(password, user.getPassword())) {
            return user;
        }
        return null;
    }

    public Map<String, Object> createGuestSession(String name, String phone) {
        String guestId = "guest_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 9);
        Map<String, Object> sessionMap = new HashMap<>();
        sessionMap.put("name", name);
        sessionMap.put("role", "guest");
        sessionMap.put("guestId", guestId);
        sessionMap.put("phone", phone);
        return sessionMap;
    }
}
