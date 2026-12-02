package com.lab.share.auth.service;

import com.lab.share.auth.dto.AuthDtos.ManagedUserView;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.repository.SessionRepository;
import com.lab.share.auth.repository.UserRepository;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class UserManagementService {
  private final UserRepository users;
  private final SessionRepository sessions;

  public UserManagementService(UserRepository users, SessionRepository sessions) {
    this.users = users;
    this.sessions = sessions;
  }

  @Transactional(readOnly = true)
  public List<ManagedUserView> list() {
    return users.findAllByOrderByUserIdAsc().stream().map(UserManagementService::view).toList();
  }

  @Transactional
  public ManagedUserView changeStatus(long userId, String status) {
    if (!"0".equals(status) && !"1".equals(status))
      throw new ApiException(400, "账号状态必须为0（启用）或1（停用）");
    // Serialize with login's lock before changing status and revoking every session.
    User user = users.lockById(userId).orElseThrow(() -> new ApiException(404, "用户不存在"));
    if (!"user".equals(user.getRole()))
      throw new ApiException(403, "管理员账号受保护，不能修改状态", "ADMIN_PROTECTED");
    user.setStatus(status);
    if ("1".equals(status)) sessions.revokeUser(userId);
    // No account deletion: IDs, credentials, profile and historical foreign keys stay intact.
    return view(user);
  }

  private static ManagedUserView view(User user) {
    return new ManagedUserView(
        user.getUserId(), user.getUserName(), user.getNickName(), user.getStatus(), user.getRole());
  }
}
