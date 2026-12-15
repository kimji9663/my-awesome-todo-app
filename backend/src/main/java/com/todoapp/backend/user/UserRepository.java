package com.todoapp.backend.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

    /** 로그인 (prisma.user.findUnique where email) */
    Optional<User> findByEmail(String email);

    /** 회원가입 시 중복 확인 */
    boolean existsByEmail(String email);
}
