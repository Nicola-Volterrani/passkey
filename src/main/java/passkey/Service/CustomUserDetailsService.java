package passkey.Service;

import org.jspecify.annotations.NonNull;
import passkey.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) {
        return userRepository.findByUsername(username)
                .map(user -> {
                    log.info("User {} found, logging in", username);
                    user.setLastLogin(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
                    userRepository.save(user);
                    return new CustomUserDetails(user);
                })
                .orElseThrow(() -> {
                    log.warn("Login attempt failed: user {} not found", username);
                    return new UsernameNotFoundException("Invalid credentials");
                });
    }
}
