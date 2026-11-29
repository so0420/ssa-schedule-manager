package com.teamschedule.service;  // 이 클래스가 속한 패키지 (서비스 계층)

import com.teamschedule.entity.ActivityLog;  // 활동 로그 엔티티 가져오기
import com.teamschedule.entity.Member;  // 회원 엔티티 가져오기
import com.teamschedule.entity.Schedule;  // 일정 엔티티 가져오기
import com.teamschedule.repository.ActivityLogRepository;  // 활동 로그 DB 접근용 Repository
import com.teamschedule.repository.MemberRepository;  // 회원 DB 접근용 Repository
import com.teamschedule.repository.ScheduleRepository;  // 일정 DB 접근용 Repository
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.scheduling.annotation.Scheduled;  // 메서드를 주기적으로 실행하는 어노테이션
import org.springframework.stereotype.Service;  // 서비스 빈 등록 어노테이션
import org.springframework.transaction.annotation.Transactional;  // 트랜잭션 처리 어노테이션

import java.time.LocalDateTime;  // 날짜+시간을 함께 다루는 타입
import java.util.List;  // 여러 값을 담는 리스트
import java.util.Objects;  // null을 안전하게 비교하는 equals 등 유틸
import java.util.Optional;  // 값이 없을 수도 있음을 표현하는 Optional

/**
 * 일정 관련 비즈니스 로직을 처리하는 서비스 클래스.
 * Controller에서 호출되며, Repository를 통해 DB에 접근한다.
 *
 * @Service: 서비스 계층 Bean으로 등록
 * @RequiredArgsConstructor: 생성자 주입으로 Repository들을 자동 주입 (DI)
 * @Transactional: 모든 메서드에 트랜잭션 적용
 */
@Service  // Spring이 이 클래스를 서비스 빈으로 등록
@RequiredArgsConstructor  // Lombok이 final 필드 생성자를 만들어 Spring이 Repository를 주입(DI)
@Transactional  // 모든 public 메서드를 트랜잭션 안에서 실행 (예외 시 롤백)
public class ScheduleService {  // 일정 서비스 클래스 선언

    private final ScheduleRepository scheduleRepository;       // 일정 DB 접근
    private final MemberRepository memberRepository;           // 회원 DB 접근 (태그된 멤버 조회용)
    private final ActivityLogRepository activityLogRepository; // 활동 로그 DB 접근
    private final DiscordNotifier discordNotifier;             // Discord 웹훅 알림 전송

    /**
     * 새 일정 등록.
     * 일정 정보를 받아 Schedule 엔티티를 생성하고 저장한다.
     *
     * @param title           일정명
     * @param content         내용/메모 (nullable)
     * @param startAt         시작일 (null이면 단일일 일정)
     * @param scheduledAt     종료일 또는 단일 일정일
     * @param taggedMemberIds 태그할 회원 ID 목록 (nullable)
     * @param createdBy       일정을 생성한 회원
     * @return 저장된 Schedule 엔티티
     */
    // create 메서드 선언: 받은 정보로 새 일정을 만들어 저장
    public Schedule create(String title, String content, LocalDateTime startAt, LocalDateTime scheduledAt,
                           List<Long> taggedMemberIds, Member createdBy) {  // 이어지는 매개변수(태그 회원 ID 목록, 작성자), 본문 시작
        Schedule schedule = new Schedule();  // 비어 있는 Schedule 객체 생성
        schedule.setTitle(title);  // 일정명 설정
        schedule.setContent(content);  // 내용 설정
        schedule.setStartAt(startAt);       // null이면 단일일, 값이 있으면 기간 시작일
        schedule.setScheduledAt(scheduledAt);  // 종료일(또는 단일 일정일) 설정
        schedule.setCreatedBy(createdBy);  // 작성자 설정
        schedule.setCreatedAt(LocalDateTime.now());  // 생성 시각을 현재 시각으로 기록

        // 태그된 멤버 ID 목록을 실제 Member 엔티티 목록으로 변환하여 설정
        if (taggedMemberIds != null) {  // 태그 목록이 넘어온 경우에만 처리
            List<Member> tagged = memberRepository.findAllById(taggedMemberIds);  // ID 목록으로 회원들을 한 번에 조회
            schedule.setTaggedMembers(tagged);  // 조회한 회원들을 일정에 태그
        }  // if 끝

        Schedule saved = scheduleRepository.save(schedule);  // DB에 저장하고, ID가 채워진 저장 결과를 받음
        // "일정 등록" 활동 로그 기록
        activityLogRepository.save(new ActivityLog("일정 등록: " + title, createdBy.getLoginId()));
        discordNotifier.notifyTaggedMembers(saved, "새 일정");  // 태그된 회원에게 Discord 알림 전송
        return saved;  // 저장된 일정 반환
    }  // create 메서드 끝

    /**
     * ID로 일정 조회.
     * @param id 일정 ID
     * @return Optional<Schedule>
     */
    public Optional<Schedule> findById(Long id) {  // findById 메서드 선언: ID로 일정 하나 조회
        return scheduleRepository.findById(id);  // Repository에 조회를 맡기고 Optional로 반환
    }  // findById 메서드 끝

    /**
     * 전체 일정 조회 (scheduledAt 내림차순).
     * @return 전체 일정 목록
     */
    public List<Schedule> getAll() {  // getAll 메서드 선언: 전체 일정 조회
        return scheduleRepository.findAllByOrderByScheduledAtDesc();  // 일정일 내림차순(최근 것 먼저)으로 전체 조회
    }  // getAll 메서드 끝

    /**
     * 1주일 이내 다가오는 미완료 일정 조회 (대시보드용).
     * @return 1주일 내 예정된 미완료 일정 목록
     */
    public List<Schedule> getUpcoming() {  // getUpcoming 메서드 선언: 1주일 내 일정 조회
        LocalDateTime now = LocalDateTime.now();  // 현재 시각
        LocalDateTime weekLater = now.plusDays(7);  // 현재로부터 7일 뒤 시각
        // 지금~7일 뒤 사이의 미완료 일정을 날짜 오름차순으로 조회해 반환
        return scheduleRepository.findByCompletedFalseAndScheduledAtBetweenOrderByScheduledAtAsc(now, weekLater);
    }  // getUpcoming 메서드 끝

    /**
     * 키워드/완료상태 기반 일정 검색.
     * @param keyword   검색 키워드 (일정명/내용에 포함 여부)
     * @param completed 완료 상태 필터 (null이면 전체)
     * @return 검색 결과 일정 목록
     */
    public List<Schedule> search(String keyword, Boolean completed) {  // search 메서드 선언: 키워드/완료상태로 검색
        // 빈 문자열을 null로 변환 (JPQL에서 null은 조건 무시)
        String kw = (keyword != null && keyword.isBlank()) ? null : keyword;  // 공백뿐인 키워드는 null로 바꿔 조건에서 제외
        return scheduleRepository.search(kw, completed);  // Repository의 JPQL 검색 메서드 호출
    }  // search 메서드 끝

    /**
     * 일정 수정.
     * ID로 일정을 찾아 필드를 업데이트하고 저장한다.
     *
     * @param id              일정 ID
     * @param title           수정할 일정명
     * @param content         수정할 내용
     * @param startAt         수정할 시작일 (null이면 단일일로 변경)
     * @param scheduledAt     수정할 종료일
     * @param taggedMemberIds 수정할 태그 회원 ID 목록
     * @param actorLoginId    수정한 사용자의 loginId (로그 기록용)
     */
    // update 메서드 선언: 기존 일정의 내용을 수정
    public void update(Long id, String title, String content, LocalDateTime startAt, LocalDateTime scheduledAt,
                       List<Long> taggedMemberIds, String actorLoginId) {  // 이어지는 매개변수(태그 회원 ID 목록, 수정자 loginId), 본문 시작
        scheduleRepository.findById(id).ifPresent(schedule -> {  // ID로 일정을 찾고, 있으면 람다 안의 수정 작업 실행
            schedule.setTitle(title);  // 일정명 변경
            schedule.setContent(content);  // 내용 변경
            schedule.setStartAt(startAt);  // 시작일 변경 (null이면 단일일 일정)
            if (!Objects.equals(schedule.getScheduledAt(), scheduledAt)) {  // 마감일이 바뀌었으면
                schedule.setAutoCompleteDisabled(false);  // 새 마감 기준으로 다시 자동 완료 대상에 포함
            }  // if 끝
            schedule.setScheduledAt(scheduledAt);  // 종료일 변경

            if (taggedMemberIds != null) {  // 태그 목록이 넘어온 경우에만 태그 갱신
                List<Member> tagged = memberRepository.findAllById(taggedMemberIds);  // ID 목록으로 회원들을 조회
                schedule.setTaggedMembers(tagged);  // 태그된 회원 목록 교체
            }  // if 끝

            scheduleRepository.save(schedule);  // 변경 내용 저장 (트랜잭션 안이라 변경 감지로도 반영됨)
            activityLogRepository.save(new ActivityLog("일정 수정: " + title, actorLoginId));  // "일정 수정" 활동 로그 기록
            discordNotifier.notifyTaggedMembers(schedule, "일정 수정");  // 태그된 회원에게 Discord 알림 전송
        });  // ifPresent 람다 끝
    }  // update 메서드 끝

    /**
     * 일정 삭제.
     * @param id           삭제할 일정 ID
     * @param actorLoginId 삭제한 사용자의 loginId (로그 기록용)
     */
    public void delete(Long id, String actorLoginId) {  // delete 메서드 선언: 일정 삭제
        scheduleRepository.findById(id).ifPresent(schedule -> {  // ID로 일정을 찾고, 있으면 삭제 작업 실행
            // 삭제 전에 제목을 로그로 남김 (삭제 후엔 제목을 알 수 없음)
            activityLogRepository.save(new ActivityLog("일정 삭제: " + schedule.getTitle(), actorLoginId));
            scheduleRepository.delete(schedule);  // 일정을 DB에서 삭제
        });  // ifPresent 람다 끝
    }  // delete 메서드 끝

    /**
     * 일정 완료/미완료 토글.
     * completed 필드를 반전시킨다 (true ↔ false).
     * 마감이 지난 일정을 미완료로 되돌리면 자동 완료 대상에서 제외한다 (스케줄러가 다시 완료하지 않도록).
     *
     * @param id           토글할 일정 ID
     * @param actorLoginId 토글한 사용자의 loginId (로그 기록용)
     */
    public void toggleComplete(Long id, String actorLoginId) {  // toggleComplete 메서드 선언: 완료 상태 뒤집기
        scheduleRepository.findById(id).ifPresent(schedule -> {  // ID로 일정을 찾고, 있으면 토글 작업 실행
            schedule.setCompleted(!schedule.isCompleted()); // 완료 상태 반전
            // 미완료로 되돌렸고 마감이 이미 지났으면 → 사용자의 선택을 존중해 자동 완료 대상에서 제외
            if (!schedule.isCompleted() && schedule.getScheduledAt() != null
                    && schedule.getScheduledAt().isBefore(LocalDateTime.now())) {  // 이어지는 조건: 마감 시각이 현재보다 이전
                schedule.setAutoCompleteDisabled(true);  // 자동 완료 제외 표시
            }  // if 끝
            scheduleRepository.save(schedule);  // 바뀐 완료 상태 저장
            String status = schedule.isCompleted() ? "완료" : "미완료";  // 로그에 쓸 상태 문자열 결정 (완료/미완료)
            // 토글 결과를 활동 로그로 기록
            activityLogRepository.save(new ActivityLog("일정 " + status + ": " + schedule.getTitle(), actorLoginId));
        });  // ifPresent 람다 끝
    }  // toggleComplete 메서드 끝

    /**
     * 만료된 일정을 자동으로 완료 처리하는 스케줄러 메서드.
     *
     * @Scheduled(fixedRate = 60000): 60초(1분)마다 주기적으로 실행
     *   → @EnableScheduling (TeamScheduleApplication)에 의해 활성화됨
     *
     * scheduledAt이 현재 시각 이전이고 미완료인 일정을 찾아 자동 완료 처리.
     * 단, 사용자가 마감 후 직접 완료 취소한 일정(autoCompleteDisabled)은 건드리지 않는다.
     * actor는 "시스템"으로 기록하여 사용자 직접 완료와 구분한다.
     */
    @Scheduled(fixedRate = 60000)  // 60000ms(1분)마다 이 메서드를 자동 실행
    public void autoCompleteExpiredSchedules() {  // 만료 일정 자동 완료 메서드 선언
        List<Schedule> expired = scheduleRepository  // 만료된 일정 목록을 받을 변수 (다음 줄로 이어짐)
                // 마감(scheduledAt)이 현재보다 이전이고 미완료이며 자동 완료 제외가 아닌 일정 조회
                .findByCompletedFalseAndAutoCompleteDisabledFalseAndScheduledAtBeforeAndScheduledAtIsNotNull(LocalDateTime.now());
        for (Schedule s : expired) {  // 만료된 일정을 하나씩 처리
            s.setCompleted(true);  // 완료로 표시
            scheduleRepository.save(s);  // 변경 내용 저장
            activityLogRepository.save(new ActivityLog("일정 자동 완료: " + s.getTitle(), "시스템"));  // 작업자를 "시스템"으로 하여 자동 완료 로그 기록
            discordNotifier.notifyTaggedMembers(s, "일정 마감");  // 태그된 회원에게 마감 알림 전송
        }  // for 끝
    }  // autoCompleteExpiredSchedules 메서드 끝
}  // ScheduleService 클래스 끝
