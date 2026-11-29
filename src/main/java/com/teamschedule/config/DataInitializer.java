package com.teamschedule.config;  // 설정(config) 관련 클래스가 모인 패키지

import com.teamschedule.entity.ApprovalStatus;  // 가입 승인 상태 enum
import com.teamschedule.entity.Member;  // 회원 엔티티
import com.teamschedule.entity.Role;  // 역할(USER/ADMIN) enum
import com.teamschedule.repository.MemberRepository;  // 회원 DB 접근용 레포지토리
import lombok.RequiredArgsConstructor;  // final 필드 생성자를 자동으로 만들어 주는 Lombok 어노테이션
import org.springframework.boot.CommandLineRunner;  // 앱 시작 후 실행할 작업을 정의하는 인터페이스
import org.springframework.stereotype.Component;  // @Component 어노테이션

import java.time.LocalDateTime;  // 날짜+시간 타입 (생성 시각 기록용)

/**
 * 애플리케이션 초기 데이터 설정 클래스.
 * CommandLineRunner를 구현하여, 스프링 부트가 시작된 후 run() 메서드가 자동 실행된다.
 *
 * @Component: 스프링이 이 클래스를 Bean으로 등록하여 관리
 * @RequiredArgsConstructor: final 필드를 인자로 받는 생성자를 자동 생성 (DI 패턴)
 *
 * 역할: DB에 관리자 계정이 없으면 기본 admin 계정을 생성한다.
 * → 최초 실행 시 로그인 가능한 계정이 존재하도록 보장
 */
@Component  // Spring이 이 클래스를 빈으로 등록 (그래야 시작 시 자동 실행됨)
@RequiredArgsConstructor  // final 필드를 받는 생성자 자동 생성 → 생성자 주입(DI)
public class DataInitializer implements CommandLineRunner {  // CommandLineRunner 구현 → 앱 시작 직후 run()이 자동 호출됨

    private final MemberRepository memberRepository; // 스프링이 자동 주입 (생성자 주입)

    /**
     * 애플리케이션 시작 후 실행되는 메서드.
     * admin 계정이 존재하지 않으면 기본 관리자 계정을 생성한다.
     *
     * @param args 커맨드라인 인자 (사용하지 않음)
     */
    @Override  // 인터페이스의 run() 메서드를 재정의함을 표시
    public void run(String... args) {  // 앱 시작 직후 실행되는 메서드
        // admin 계정이 없을 때만 생성 (중복 생성 방지)
        if (memberRepository.findByLoginId("admin").isEmpty()) {  // loginId가 "admin"인 회원이 없으면 실행
            Member admin = new Member();  // 새 회원 객체 생성
            admin.setLoginId("admin");  // 로그인 ID를 admin으로 설정
            admin.setPassword("admin");  // 비밀번호를 admin으로 설정
            admin.setName("관리자");  // 이름을 "관리자"로 설정
            admin.setEmail("admin@team.com");  // 이메일 설정
            admin.setRole(Role.ADMIN);                       // 관리자 역할
            admin.setApprovalStatus(ApprovalStatus.APPROVED); // 승인 상태 (즉시 로그인 가능)
            admin.setCreatedAt(LocalDateTime.now());  // 생성 시각을 현재 시간으로 기록
            memberRepository.save(admin);  // 관리자 계정을 DB에 저장
        }  // if 끝
    }  // run 메서드 끝
}  // DataInitializer 클래스 끝
