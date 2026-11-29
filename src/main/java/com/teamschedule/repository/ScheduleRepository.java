package com.teamschedule.repository;  // 이 파일이 속한 패키지(레포지토리 계층)

import com.teamschedule.entity.Schedule;  // 일정 엔티티
import org.springframework.data.jpa.repository.JpaRepository;  // Spring Data JPA 기본 레포지토리 인터페이스
import org.springframework.data.jpa.repository.Query;  // @Query: 쿼리를 직접 작성할 때 쓰는 어노테이션
import org.springframework.data.repository.query.Param;  // @Param: 쿼리의 :이름 파라미터와 메서드 인자를 연결

import java.time.LocalDateTime;  // 날짜+시간 타입
import java.util.List;  // 여러 건 결과를 담는 List

/**
 * 일정(Schedule) 데이터 접근 레포지토리 인터페이스.
 * JpaRepository를 상속하여 기본 CRUD 메서드를 자동 제공받는다.
 */
// Schedule(PK 타입 Long)용 레포지토리, 구현체는 Spring이 자동 생성
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    /**
     * 1주일 이내 다가오는 미완료 일정 조회 (대시보드용).
     * completed = false이고, scheduledAt이 start~end 범위인 일정을 시간순 정렬하여 반환.
     *
     * @param start 조회 시작 시각 (보통 현재 시각)
     * @param end   조회 종료 시각 (보통 현재 + 7일)
     * @return 미완료 일정 목록 (시간순 오름차순)
     */
    // 이름 규칙: completed=false AND scheduledAt BETWEEN start AND end, scheduledAt 오름차순
    List<Schedule> findByCompletedFalseAndScheduledAtBetweenOrderByScheduledAtAsc(
            LocalDateTime start, LocalDateTime end);  // 조회 시작 시각, 종료 시각 파라미터

    /**
     * 만료된 미완료 일정 조회 (자동 완료 스케줄러용).
     * completed = false, autoCompleteDisabled = false이고, scheduledAt이 현재 시각 이전인 일정을 반환.
     * 사용자가 마감 후 직접 완료 취소한 일정(autoCompleteDisabled = true)은 제외한다.
     *
     * @param now 현재 시각
     * @return 만료된 미완료 일정 목록
     */
    // 이름 규칙: completed=false AND autoCompleteDisabled=false AND scheduledAt < now AND scheduledAt IS NOT NULL
    List<Schedule> findByCompletedFalseAndAutoCompleteDisabledFalseAndScheduledAtBeforeAndScheduledAtIsNotNull(
            LocalDateTime now);  // 기준이 되는 현재 시각 파라미터

    /**
     * 키워드 및 완료 상태로 일정 검색 (일정 목록 필터링용).
     * JPQL(Java Persistence Query Language)로 직접 작성한 커스텀 쿼리.
     *
     * - keyword가 null이면 키워드 조건 무시
     * - completed가 null이면 상태 조건 무시
     * - scheduledAt 기준 내림차순 정렬
     *
     * @param keyword   검색 키워드 (일정명 또는 내용에 포함 여부)
     * @param completed 완료 상태 필터 (true/false/null)
     * @return 조건에 맞는 일정 목록
     */
    @Query("SELECT s FROM Schedule s WHERE " +  // JPQL 직접 지정: 테이블이 아닌 Schedule 엔티티에서 조회
           // 키워드가 없거나, 제목 또는 내용에 키워드가 포함된 일정
           "(:keyword IS NULL OR s.title LIKE %:keyword% OR s.content LIKE %:keyword%) " +
           "AND (:completed IS NULL OR s.completed = :completed) " +  // 완료 상태 필터가 없거나 값이 일치하는 일정
           "ORDER BY s.scheduledAt DESC")  // 일정일 기준 내림차순 정렬
    List<Schedule> search(@Param("keyword") String keyword,  // 검색 메서드, keyword 인자를 쿼리의 :keyword에 연결
                          // completed 인자를 :completed에 연결 (null 허용 위해 Boolean 사용)
                          @Param("completed") Boolean completed);

    /** 전체 일정을 scheduledAt 내림차순으로 조회 (최신 일정이 먼저) */
    List<Schedule> findAllByOrderByScheduledAtDesc();  // 전체 일정을 scheduledAt 내림차순으로 조회
}  // ScheduleRepository 인터페이스 끝
