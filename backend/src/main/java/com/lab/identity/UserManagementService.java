package com.lab.identity;

import com.lab.reservations.ReservationCancelService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {
    private final UserRepository users;
    private final ReservationCancelService reservationCancelService;

    public UserManagementService(UserRepository users, ReservationCancelService reservationCancelService) {
        this.users = users;
        this.reservationCancelService = reservationCancelService;
    }

    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listUsers() {
        return users.findByDeletedFalseOrderByFullNameAsc().stream().map(UserSummaryResponse::from).toList();
    }

    @Transactional
    public UserSummaryResponse block(Authentication authentication, Long id) {
        User user = findOtherUser(authentication, id);
        user.setStatus(UserStatus.BLOCKED);
        cancelReservations(authentication, user, "The user was blocked");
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
        User user = findOtherUser(authentication, id);
        user.setDeleted(true);
        cancelReservations(authentication, user, "The user was deleted");
    }

    private void cancelReservations(Authentication authentication, User user, String note) {
        Long adminId = users.findByEmail(authentication.getName()).map(User::getId).orElse(null);
        reservationCancelService.cancelActiveOf(user.getId(), adminId, note);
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
