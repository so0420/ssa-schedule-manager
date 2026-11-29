package com.teamschedule.repository;  // 이 파일이 속한 패키지(레포지토리 계층)

import com.teamschedule.entity.ActivityLog;  // 활동 로그 엔티티
import org.springframework.data.jpa.repository.JpaRepository;  // Spring Data JPA 기본 레포지토리 인터페이스

import java.util.List;  // 여러 건 결과를 담는 List

/**
 * 활동 로그(ActivityLog) 데이터 접근 레포지토리 인터페이스.
 * JpaRepository를 상속하여 기본 CRUD 메서드를 자동 제공받는다.
 */
// ActivityLog(PK 타입 Long)용 레포지토리, 구현체는 Spring이 자동 생성
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    /**
     * 모든 활동 로그를 생성일시 내림차순으로 조회 (최신 로그가 먼저).
     * 관리자의 활동 로그 열람 화면에서 사용된다.
     *
     * @return 전체 활동 로그 목록 (최신순)
     */
    List<ActivityLog> findAllByOrderByCreatedAtDesc();  // 메서드 이름 규칙으로 쿼리 자동 생성: 전체 조회 + createdAt 내림차순
}  // ActivityLogRepository 인터페이스 끝
