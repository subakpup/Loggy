package com.c208.loggy.repository;

import com.c208.loggy.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 사용자 Repository
 * - 이메일 기반 사용자 조회/존재 확인 제공
 */
// JpaRepository 상속하면 CRUD 메서드가 자동 제공됨
// <User, Long> : 엔티티 타입, User의 PK타입
// PK 타입이 null 이어야 상태를 확인해서 여기에 쓰임 (null Insert, null아니면 Update)
public interface UserRepository extends JpaRepository<User, Long> {

    /** 이메일로 사용자 조회 (로그인 시 이메일로 User를 찾아 비밀번호 검증에 사용) */
    Optional<User> findByEmail(String email);

    /** 이메일 존재 여부 확인 (중복 체크 시 사용) */
    boolean existsByEmail(String email);

    Optional<User> findById(Long id);

    /** 제공 CRUD 메서드
     * save()
     * findById() : findBy + Email (email) -> WHERE Email = email?
     * findAll()
     * delete()
     * count()
     *
     * +
     * findByEmail(String email)
     * existsByEmail(String email)
     * deleteByEmail(String email)
     * countByEmail(String email)
     */
}
