package smartcredit.service;

import smartcredit.model.User;
import smartcredit.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UserService {
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    public User register(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    public Optional<User> findByEmail(String email) { return userRepository.findByEmail(email); }
    public List<User> getAllUsers() { return userRepository.findAll(); }
    public Optional<User> getUserById(Long id) { return userRepository.findById(id); }

    public Optional<User> updateSpending(Long userId, Map<String, Double> spending) {
        return userRepository.findById(userId).map(user -> {
            if (spending.containsKey("rent")) user.setMonthlyRent(spending.get("rent"));
            if (spending.containsKey("food")) user.setMonthlyFood(spending.get("food"));
            if (spending.containsKey("transport")) user.setMonthlyTransport(spending.get("transport"));
            if (spending.containsKey("misc")) user.setMonthlyMisc(spending.get("misc"));
            return userRepository.save(user);
        });
    }
}