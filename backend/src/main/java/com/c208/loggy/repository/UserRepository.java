package com.c208.loggy.repository;

import com.c208.loggy.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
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

    /** 이메일 또는 닉네임으로 사용자 검색 (팀 초대용) */
    @Query("SELECT u FROM User u WHERE u.email LIKE %:keyword% OR u.displayName LIKE %:keyword%")
    Page<User> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    /** 커서 기반 사용자 검색 (소셜용) */
    @Query("SELECT u FROM User u WHERE (u.email LIKE %:keyword% OR u.displayName LIKE %:keyword%) AND u.id > :lastId ORDER BY u.id ASC")
    List<User> searchByKeywordWithCursor(@Param("keyword") String keyword, @Param("lastId") Long lastId, Pageable pageable);

    /** 여러 userId로 사용자 조회 */
    List<User> findByIdIn(List<Long> ids);
}
