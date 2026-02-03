package com.c208.loggy.repository;

import com.c208.loggy.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** PR에 대한 리뷰 조회 (최신 1건) */
    Optional<Review> findTopByPrIdOrderByCreatedAtDesc(Long prId);
}
