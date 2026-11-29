package com.teamschedule.service;  // 이 클래스가 속한 패키지(서비스 계층)

import com.teamschedule.entity.ActivityLog;  // 활동 로그 엔티티
import com.teamschedule.entity.ApprovalStatus;  // 가입 승인 상태 enum (PENDING/APPROVED/REJECTED)
import com.teamschedule.entity.Member;  // 회원 엔티티
import com.teamschedule.entity.Schedule;  // 일정 엔티티
import com.teamschedule.repository.ActivityLogRepository;  // 활동 로그 DB 접근용 레포지토리
import com.teamschedule.repository.MemberRepository;  // 회원 DB 접근용 레포지토리
import com.teamschedule.repository.ScheduleRepository;  // 일정 DB 접근용 레포지토리
import lombok.RequiredArgsConstructor;  // final 필드 생성자를 자동으로 만들어 주는 Lombok 어노테이션
import org.springframework.stereotype.Service;  // @Service 어노테이션
import org.springframework.transaction.annotation.Transactional;  // @Transactional 어노테이션

import java.time.LocalDateTime;  // 날짜+시간 타입 (가입 시각 기록용)
import java.util.List;  // 여러 결과를 담는 리스트 타입
import java.util.Optional;  // 값이 없을 수도 있음을 표현하는 타입

/**
 * 회원 관련 비즈니스 로직을 처리하는 서비스 클래스.
 * Controller에서 호출되며, Repository를 통해 DB에 접근한다.
 *
 * @Service: 이 클래스가 비즈니스 로직 계층(서비스 계층)임을 나타냄
 * @RequiredArgsConstructor: final 필드들을 인자로 받는 생성자를 자동 생성
 *   → 스프링이 MemberRepository, ActivityLogRepository, ScheduleRepository를 자동 주입 (DI)
 * @Transactional: 이 클래스의 모든 메서드에 트랜잭션을 적용
 *   → 메서드 실행 중 예외 발생 시 DB 변경사항을 자동 롤백
 */
@Service  // Spring이 이 클래스를 서비스 빈으로 등록
@RequiredArgsConstructor  // final 필드를 받는 생성자 자동 생성 → 생성자 주입(DI)
@Transactional  // 모든 public 메서드를 트랜잭션 안에서 실행 (예외 시 롤백)
public class MemberService {  // 회원 서비스 클래스 시작

    private final MemberRepository memberRepository;       // 회원 DB 접근
    private final ActivityLogRepository activityLogRepository; // 활동 로그 DB 접근
    private final ScheduleRepository scheduleRepository;    // 일정 DB 접근 (회원 삭제 시 참조 정리용)

    /**
     * 회원가입 처리.
     * 새 회원을 PENDING(대기) 상태로 생성하고, 활동 로그를 기록한다.
     *
     * @param loginId  로그인 ID
     * @param password 비밀번호
     * @param name     사용자명
     * @param email    이메일
     * @return 저장된 Member 엔티티
     */
    // 회원가입 메서드: 입력값으로 새 회원을 만들어 저장
    public Member signup(String loginId, String password, String name, String email) {
        Member member = new Member();  // 빈 Member 객체 생성
        member.setLoginId(loginId);  // 로그인 ID 설정
        member.setPassword(password);  // 비밀번호 설정 (암호화 없이 그대로 저장)
        member.setName(name);  // 사용자명 설정
        member.setEmail(email);  // 이메일 설정
        member.setCreatedAt(LocalDateTime.now());  // 가입 시각을 현재 시간으로 기록
        // Role과 ApprovalStatus는 엔티티 기본값(USER, PENDING) 사용
        Member saved = memberRepository.save(member);  // DB에 저장하고, 저장된 엔티티(ID 포함)를 돌려받음
        // "회원가입 신청" 활동 로그 저장 (행위자는 가입한 본인)
        activityLogRepository.save(new ActivityLog("회원가입 신청: " + loginId, loginId));
        return saved;  // 저장된 회원 반환
    }  // signup 메서드 끝

    /**
     * 로그인 처리.
     * ID/PW가 일치하고, 승인 상태(APPROVED)인 회원만 로그인 성공.
     *
     * @param loginId  로그인 ID
     * @param password 비밀번호
     * @return 로그인 성공 시 Member, 실패 시 null
     */
    @Transactional(readOnly = true) // 조회 전용 트랜잭션 (성능 최적화)
    public Member login(String loginId, String password) {  // 로그인 메서드: 성공 시 Member, 실패 시 null
        // ID와 비밀번호가 모두 일치하는 회원 조회 (결과는 Optional)
        return memberRepository.findByLoginIdAndPassword(loginId, password)
                .filter(m -> m.getApprovalStatus() == ApprovalStatus.APPROVED) // 승인된 회원만 통과
                .orElse(null); // 조건 불일치 시 null 반환
    }  // login 메서드 끝

    /**
     * ID로 회원 조회.
     * @param id 회원 ID
     * @return Optional<Member> (존재하지 않을 수 있음)
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public Optional<Member> findById(Long id) {  // ID(기본키)로 회원을 찾는 메서드
        return memberRepository.findById(id);  // JpaRepository 기본 메서드로 조회
    }  // findById 메서드 끝

    /**
     * loginId로 회원 조회 (중복 ID 체크에 사용).
     * @param loginId 로그인 ID
     * @return Optional<Member>
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public Optional<Member> findByLoginId(String loginId) {  // loginId로 회원을 찾는 메서드
        return memberRepository.findByLoginId(loginId);  // 이름 규칙으로 만든 쿼리 메서드로 조회
    }  // findByLoginId 메서드 끝

    /**
     * 이름과 이메일로 loginId 찾기 (ID 찾기 기능).
     * @param name  사용자명
     * @param email 이메일
     * @return 일치하는 회원의 loginId, 없으면 null
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public String findLoginIdByNameAndEmail(String name, String email) {  // 이름+이메일로 로그인 ID를 찾는 메서드
        return memberRepository.findByNameAndEmail(name, email)  // 이름과 이메일이 모두 일치하는 회원 조회
                .map(Member::getLoginId) // Member에서 loginId만 추출
                .orElse(null);  // 회원이 없으면 null 반환
    }  // findLoginIdByNameAndEmail 메서드 끝

    /**
     * loginId와 이메일로 비밀번호 찾기 (비밀번호 힌트 제공).
     * @param loginId 로그인 ID
     * @param email   이메일
     * @return 일치하는 회원의 비밀번호, 없으면 null
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public String findPasswordByLoginIdAndEmail(String loginId, String email) {  // 로그인 ID+이메일로 비밀번호를 찾는 메서드
        return memberRepository.findByLoginId(loginId)  // 먼저 loginId로 회원 조회
                .filter(m -> email != null && email.equals(m.getEmail())) // 이메일도 일치하는지 확인
                .map(Member::getPassword)  // 회원에서 비밀번호만 추출
                .orElse(null);  // 조건 불일치 시 null 반환
    }  // findPasswordByLoginIdAndEmail 메서드 끝

    /**
     * 사용자명 변경.
     * @param memberId 회원 ID
     * @param newName  새 사용자명
     */
    public void updateName(Long memberId, String newName) {  // 사용자명 변경 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            m.setName(newName);  // 이름을 새 값으로 변경
            memberRepository.save(m);  // 변경 내용 DB에 저장
        });  // ifPresent 람다 끝
    }  // updateName 메서드 끝

    /**
     * 비밀번호 변경.
     * 현재 비밀번호가 일치하는 경우에만 변경 허용.
     *
     * @param memberId        회원 ID
     * @param currentPassword 현재 비밀번호 (확인용)
     * @param newPassword     새 비밀번호
     * @return 변경 성공 여부
     */
    // 비밀번호 변경 메서드 (성공 여부를 true/false로 반환)
    public boolean updatePassword(Long memberId, String currentPassword, String newPassword) {
        return memberRepository.findById(memberId)  // 회원 ID로 조회
                .filter(m -> m.getPassword().equals(currentPassword)) // 현재 비밀번호 확인
                .map(m -> {  // 필터를 통과한 회원에 대해 변경 수행
                    m.setPassword(newPassword);  // 새 비밀번호로 변경
                    memberRepository.save(m);  // DB에 저장
                    return true;  // 변경 성공 → true
                }).orElse(false);  // map 람다 끝 / 회원이 없거나 비밀번호 불일치면 false
    }  // updatePassword 메서드 끝

    /**
     * 알림 설정 변경.
     * @param memberId 회원 ID
     * @param enabled  알림 활성화 여부
     * @param webhookUrl Discord 웹훅 URL (null이면 연동 해제)
     */
    public void updateNotification(Long memberId, boolean enabled, String webhookUrl) {  // 알림 설정 변경 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            m.setNotificationEnabled(enabled);  // 알림 on/off 설정
            m.setWebhookUrl(webhookUrl);  // 웹훅 URL 설정
            memberRepository.save(m);  // DB에 저장
        });  // ifPresent 람다 끝
    }  // updateNotification 메서드 끝

    /**
     * 회원 탈퇴 처리.
     * 연관된 일정 참조를 정리한 후, 회원을 삭제한다.
     *
     * @param memberId 탈퇴할 회원 ID
     */
    public void deleteMember(Long memberId) {  // 회원 탈퇴 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            cleanupMemberReferences(m);  // 일정의 createdBy, taggedMembers에서 참조 제거
            // "회원 탈퇴" 로그 저장 (행위자는 본인)
            activityLogRepository.save(new ActivityLog("회원 탈퇴: " + m.getLoginId(), m.getLoginId()));
            memberRepository.delete(m);  // 회원을 DB에서 삭제
        });  // ifPresent 람다 끝
    }  // deleteMember 메서드 끝

    /**
     * 가입 대기(PENDING) 상태 회원 목록 조회.
     * @return 대기 중인 회원 목록
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public List<Member> getPendingMembers() {  // 가입 대기 회원 목록 조회 메서드
        return memberRepository.findByApprovalStatus(ApprovalStatus.PENDING);  // 상태가 PENDING인 회원들만 조회
    }  // getPendingMembers 메서드 끝

    /**
     * 승인(APPROVED) 상태 회원 목록 조회.
     * @return 승인된 회원 목록
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public List<Member> getApprovedMembers() {  // 승인된 회원 목록 조회 메서드
        return memberRepository.findByApprovalStatus(ApprovalStatus.APPROVED);  // 상태가 APPROVED인 회원들만 조회
    }  // getApprovedMembers 메서드 끝

    /**
     * 거절(REJECTED) 상태 회원 목록 조회.
     * 관리자가 거절된 회원을 확인하고 삭제(추방)할 수 있도록 멤버 관리 화면에 표시한다.
     * @return 거절된 회원 목록
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public List<Member> getRejectedMembers() {  // 거절된 회원 목록 조회 메서드
        return memberRepository.findByApprovalStatus(ApprovalStatus.REJECTED);  // 상태가 REJECTED인 회원들만 조회
    }  // getRejectedMembers 메서드 끝

    /**
     * 관리자가 회원 가입을 승인.
     * @param memberId  대상 회원 ID
     * @param adminName 승인한 관리자 이름 (로그 기록용)
     */
    public void approveMember(Long memberId, String adminName) {  // 회원 가입 승인 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            m.setApprovalStatus(ApprovalStatus.APPROVED);  // 상태를 APPROVED로 변경
            memberRepository.save(m);  // DB에 저장
            // "회원 승인" 로그 저장 (행위자는 관리자)
            activityLogRepository.save(new ActivityLog("회원 승인: " + m.getLoginId(), adminName));
        });  // ifPresent 람다 끝
    }  // approveMember 메서드 끝

    /**
     * 관리자가 회원 가입을 거절.
     * @param memberId  대상 회원 ID
     * @param adminName 거절한 관리자 이름 (로그 기록용)
     */
    public void rejectMember(Long memberId, String adminName) {  // 회원 가입 거절 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            m.setApprovalStatus(ApprovalStatus.REJECTED);  // 상태를 REJECTED로 변경
            memberRepository.save(m);  // DB에 저장
            // "회원 거절" 로그 저장 (행위자는 관리자)
            activityLogRepository.save(new ActivityLog("회원 거절: " + m.getLoginId(), adminName));
        });  // ifPresent 람다 끝
    }  // rejectMember 메서드 끝

    /**
     * 관리자가 멤버를 추방.
     * 회원 탈퇴와 동일하게 참조 정리 후 삭제하되, 로그에 "멤버 추방"으로 기록.
     *
     * @param memberId  추방할 회원 ID
     * @param adminName 추방한 관리자 이름 (로그 기록용)
     */
    public void kickMember(Long memberId, String adminName) {  // 멤버 추방 메서드
        memberRepository.findById(memberId).ifPresent(m -> {  // 회원이 존재할 때만 람다 실행
            cleanupMemberReferences(m);  // 삭제 전에 일정에 남은 이 회원의 참조부터 정리
            // "멤버 추방" 로그 저장 (행위자는 관리자)
            activityLogRepository.save(new ActivityLog("멤버 추방: " + m.getLoginId(), adminName));
            memberRepository.delete(m);  // 회원을 DB에서 삭제
        });  // ifPresent 람다 끝
    }  // kickMember 메서드 끝

    /**
     * 전체 활동 로그 조회 (최신순).
     * @return 전체 활동 로그 목록
     */
    @Transactional(readOnly = true)  // 조회 전용 트랜잭션
    public List<ActivityLog> getAllLogs() {  // 전체 활동 로그 조회 메서드
        return activityLogRepository.findAllByOrderByCreatedAtDesc();  // 생성 시각 내림차순(최신순)으로 전체 로그 조회
    }  // getAllLogs 메서드 끝

    /**
     * 회원 삭제 전, 해당 회원에 대한 일정 참조를 정리하는 private 메서드.
     *
     * 모든 일정을 순회하며:
     * 1. taggedMembers 목록에서 해당 회원을 제거
     * 2. createdBy가 해당 회원인 일정의 createdBy를 null로 설정
     *
     * 이렇게 해야 외래키 제약 위반 없이 회원을 삭제할 수 있다.
     *
     * @param member 삭제할 회원
     */
    private void cleanupMemberReferences(Member member) {  // 회원 삭제 전 일정 참조를 정리하는 메서드 (클래스 내부 전용)
        List<Schedule> allSchedules = scheduleRepository.findAll();  // 모든 일정을 DB에서 가져옴
        for (Schedule s : allSchedules) {  // 일정을 하나씩 순회
            s.getTaggedMembers().remove(member);    // N:M 관계에서 제거 - 태그 제거
            // 작성자가 있고(null 아님) 그 작성자가 삭제할 회원과 같은지 확인
            if (s.getCreatedBy() != null && s.getCreatedBy().getId().equals(member.getId())) {
                s.setCreatedBy(null);                // N:1 관계 해제 - 작성자에서 제거
            }  // if 끝
            scheduleRepository.save(s);  // 변경된 일정 DB에 저장
        }  // for 끝
    }  // cleanupMemberReferences 메서드 끝
}  // MemberService 클래스 끝
