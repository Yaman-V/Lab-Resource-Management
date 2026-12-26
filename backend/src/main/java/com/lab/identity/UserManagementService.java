package com.lab.identity;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {
    private final UserRepository users;

    public UserManagementService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listUsers() {
        return users.findByDeletedFalseOrderByFullNameAsc().stream().map(UserSummaryResponse::from).toList();
    }

    @Transactional
    public UserSummaryResponse block(Authentication authentication, Long id) {
        User user = findOtherUser(authentication, id);
        user.setStatus(UserStatus.BLOCKED);
        return UserSummaryResponse.from(user);
    }

    @Transactional
    public UserSummaryResponse unblock(Authentication authentication, Long id) {
        User user = findOtherUser(authentication, id);
        user.setStatus(UserStatus.ACTIVE);
        return UserSummaryResponse.from(user);
    }

    @Transactional
    public UserSummaryResponse changeRole(Authentication authentication, Long id, RoleRequest request) {
        User user = findOtherUser(authentication, id);
        user.setRole(request.role());
        return UserSummaryResponse.from(user);
    }

    @Transactional
    public void delete(Authentication authentication, Long id) {
        findOtherUser(authentication, id).setDeleted(true);
    }

    private User findOtherUser(Authentication authentication, Long id) {
        User user = users.findById(id)
                .filter(found -> !found.isDeleted())
                .orElseThrow(() -> IdentityException.notFound("USER_NOT_FOUND", "User not found"));
        if (user.getEmail().equals(authentication.getName())) {
            throw IdentityException.badRequest("OWN_ACCOUNT", "You cannot change your own account here");
        }
        return user;
    }
}
