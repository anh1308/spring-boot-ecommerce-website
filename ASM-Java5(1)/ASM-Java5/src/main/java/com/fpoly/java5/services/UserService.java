package com.fpoly.java5.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fpoly.java5.beans.RegisterBean;
import com.fpoly.java5.beans.UserBean;
import com.fpoly.java5.entities.UserEntity;
import com.fpoly.java5.jpas.UserJPA;

@Service
@Transactional
public class UserService {

    @Autowired
    private UserJPA userRepository;

    public List<UserEntity> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<UserEntity> getUserById(Integer id) {
        if (id == null) return Optional.empty();
        return userRepository.findById(id);
    }

    public Optional<UserEntity> getUserByEmail(String email) {
        if (email == null || email.isBlank()) return Optional.empty();
        return userRepository.findByEmail(email.trim().toLowerCase());
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) return false;
        return userRepository.existsByEmail(email.trim().toLowerCase());
    }

    /**
     * Xác thực thông tin đăng nhập của người dùng
     */
    public UserEntity authenticate(String emailOrUsername, String rawPassword) {
        if (emailOrUsername == null || rawPassword == null) {
            return null;
        }
        String input = emailOrUsername.trim().toLowerCase();
        Optional<UserEntity> userOpt = userRepository.findByEmail(input);
        if (userOpt.isEmpty() && !input.contains("@")) {
            userOpt = userRepository.findByEmail(input + "@gmail.com");
        }

        if (userOpt.isPresent() && userOpt.get().getPasswordHash().equals(rawPassword)) {
            return userOpt.get();
        }
        return null;
    }

    /**
     * Đăng ký tài khoản khách hàng mới từ trang Đăng ký
     */
    public UserEntity register(RegisterBean bean) {
        if (bean == null) {
            throw new IllegalArgumentException("Dữ liệu đăng ký không hợp lệ.");
        }
        if (existsByEmail(bean.getEmail())) {
            throw new IllegalStateException("Email này đã được sử dụng. Vui lòng chọn email khác!");
        }

        UserEntity newUser = new UserEntity();
        newUser.setFullName(bean.getFullname().trim());
        newUser.setEmail(bean.getEmail().trim().toLowerCase());
        newUser.setPasswordHash(bean.getPassword());
        newUser.setPhone(bean.getPhone() != null ? bean.getPhone().trim() : null);
        newUser.setAddress(bean.getAddress() != null ? bean.getAddress().trim() : null);
        newUser.setRole(0); // Khách hàng
        newUser.setIsActive(true);
        newUser.setCreatedAt(LocalDateTime.now());

        return userRepository.save(newUser);
    }

    /**
     * Tạo tài khoản mới từ trang Admin
     */
    public UserEntity createUser(UserBean bean) {
        if (bean == null) {
            throw new IllegalArgumentException("Dữ liệu người dùng không hợp lệ.");
        }
        if (existsByEmail(bean.getEmail())) {
            throw new IllegalStateException("Email \"" + bean.getEmail() + "\" đã tồn tại trên hệ thống!");
        }

        UserEntity user = new UserEntity();
        user.setFullName(bean.getFullName().trim());
        user.setEmail(bean.getEmail().trim().toLowerCase());
        user.setPasswordHash(bean.getPassword());
        user.setPhone(bean.getPhone().trim());
        user.setAddress(bean.getAddress().trim());
        user.setRole(0); // Khách hàng
        user.setIsActive(bean.getIsActive() != null ? bean.getIsActive() : true);
        user.setCreatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    /**
     * Cập nhật thông tin tài khoản từ trang Admin
     */
    public UserEntity updateUser(Integer id, UserBean bean) {
        UserEntity existing = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản #" + id + "!"));

        boolean editingAdmin = existing.isAdmin();

        if (editingAdmin) {
            existing.setFullName(bean.getFullName().trim());
            existing.setPhone(bean.getPhone() != null ? bean.getPhone().trim() : existing.getPhone());
            existing.setAddress(bean.getAddress() != null ? bean.getAddress().trim() : existing.getAddress());
            return userRepository.save(existing);
        }

        existing.setFullName(bean.getFullName().trim());
        existing.setPhone(bean.getPhone().trim());
        existing.setAddress(bean.getAddress().trim());
        existing.setRole(0);

        if (bean.getIsActive() != null) {
            existing.setIsActive(bean.getIsActive());
            if (Boolean.TRUE.equals(bean.getIsActive())) {
                existing.setLockReason(null);
            }
        }

        return userRepository.save(existing);
    }

    /**
     * Khóa tài khoản có lý do
     */
    public void lockUser(Integer id, String reason) {
        UserEntity u = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không tồn tại!"));

        if (u.isAdmin()) {
            throw new SecurityException("Không thể khóa tài khoản Quản trị viên (Admin)!");
        }

        String finalReason = (reason != null && !reason.trim().isEmpty())
                ? reason.trim()
                : "Vi phạm quy định sử dụng tài khoản";
        u.setIsActive(false);
        u.setLockReason(finalReason);
        userRepository.save(u);
    }

    /**
     * Mở khóa tài khoản
     */
    public void unlockUser(Integer id) {
        UserEntity u = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không tồn tại!"));
        u.setIsActive(true);
        u.setLockReason(null);
        userRepository.save(u);
    }

    /**
     * Đổi nhanh trạng thái tài khoản
     */
    public boolean toggleUserStatus(Integer id) {
        UserEntity u = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không tồn tại!"));

        if (u.isAdmin()) {
            throw new SecurityException("Không thể khóa tài khoản Quản trị viên (Admin)!");
        }

        if (Boolean.TRUE.equals(u.getIsActive())) {
            u.setIsActive(false);
            u.setLockReason("Khóa tài khoản theo yêu cầu quản trị viên");
        } else {
            u.setIsActive(true);
            u.setLockReason(null);
        }
        userRepository.save(u);
        return Boolean.TRUE.equals(u.getIsActive());
    }

    public long countTotalUsers() {
        return userRepository.count();
    }

    /**
     * Cập nhật mật khẩu mới cho người dùng theo Email
     */
    public void updatePassword(String email, String newPassword) {
        UserEntity user = getUserByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản với email này!"));
        user.setPasswordHash(newPassword);
        userRepository.save(user);
    }

    /**
     * Khách hàng tự cập nhật thông tin cá nhân của mình
     */
    public UserEntity updateProfile(Integer userId, String fullName, String phone, String address, String newPassword) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người dùng!"));

        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        user.setAddress(address != null ? address.trim() : null);

        if (newPassword != null && !newPassword.trim().isEmpty()) {
            user.setPasswordHash(newPassword.trim());
        }

        return userRepository.save(user);
    }

    /**
     * Admin cập nhật thông tin họ tên, số điện thoại, địa chỉ của tài khoản Admin
     */
    public UserEntity updateAdminInfo(Integer id, String fullName, String phone, String address) {
        UserEntity admin = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản #" + id + "!"));
        admin.setFullName(fullName != null ? fullName.trim() : admin.getFullName());
        admin.setPhone(phone != null ? phone.trim() : null);
        admin.setAddress(address != null ? address.trim() : null);
        return userRepository.save(admin);
    }

    /**
     * Admin cập nhật trạng thái hoạt động của người dùng
     */
    public void updateUserStatus(Integer id, Boolean isActive) {
        UserEntity existing = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản #" + id + "!"));

        if (existing.isAdmin()) {
            throw new SecurityException("Không thể thay đổi trạng thái tài khoản Quản trị viên (Admin)!");
        }

        if (isActive != null) {
            existing.setIsActive(isActive);
            if (Boolean.TRUE.equals(isActive)) {
                existing.setLockReason(null);
            } else {
                if (existing.getLockReason() == null || existing.getLockReason().isBlank()) {
                    existing.setLockReason("Khóa tài khoản bởi quản trị viên");
                }
            }
            userRepository.save(existing);
        }
    }
}
