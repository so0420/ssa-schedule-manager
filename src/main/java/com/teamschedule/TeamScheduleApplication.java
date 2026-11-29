package com.teamschedule;  // 최상위 패키지 (이 패키지 하위가 컴포넌트 스캔 대상)

import com.teamschedule.entity.ApprovalStatus;  // 가입 승인 상태 enum
import com.teamschedule.entity.Member;  // 회원 엔티티
import com.teamschedule.entity.Role;  // 역할(USER/ADMIN) enum
import com.teamschedule.repository.MemberRepository;  // 회원 DB 접근용 레포지토리
import org.springframework.boot.CommandLineRunner;  // 앱 시작 후 실행할 작업을 정의하는 인터페이스
import org.springframework.boot.SpringApplication;  // 스프링 부트 앱을 실행하는 클래스
import org.springframework.boot.autoconfigure.SpringBootApplication;  // @SpringBootApplication 어노테이션
import org.springframework.context.annotation.Bean;  // @Bean 어노테이션
import org.springframework.scheduling.annotation.EnableScheduling;  // @EnableScheduling 어노테이션

import java.time.LocalDateTime;  // 날짜+시간 타입 (생성 시각 기록용)

/**
 * TeamSchedule 애플리케이션의 진입점(Entry Point) 클래스.
 *
 * @SpringBootApplication: 아래 세 가지 어노테이션을 한 번에 적용한다.
 *   - @Configuration: 이 클래스가 스프링 설정 클래스임을 나타냄
 *   - @EnableAutoConfiguration: 클래스패스의 의존성을 기반으로 자동 설정
 *   - @ComponentScan: 이 패키지 하위의 @Component, @Service, @Controller 등을 자동 스캔
 *
 * @EnableScheduling: @Scheduled 어노테이션이 붙은 메서드를 주기적으로 실행하도록 활성화
 *   → ScheduleService.autoCompleteExpiredSchedules()가 60초마다 실행됨
 */
@SpringBootApplication  // 설정 + 자동 설정 + 컴포넌트 스캔을 한 번에 켜는 스프링 부트 핵심 어노테이션
@EnableScheduling  // @Scheduled 메서드가 주기적으로 실행되도록 활성화
public class TeamScheduleApplication {  // 애플리케이션 메인 클래스 시작

    /**
     * 애플리케이션 시작 메서드.
     * SpringApplication.run()으로 내장 톰캣 서버를 시작하고,
     * 스프링 컨텍스트(Bean 컨테이너)를 초기화한다.
     *
     * @param args 커맨드라인 인자
     */
    public static void main(String[] args) {  // 자바 프로그램의 시작점(main 메서드)
        SpringApplication.run(TeamScheduleApplication.class, args);  // 스프링 부트 실행 (내장 톰캣 + 빈 컨테이너 시작)
    }  // main 메서드 끝

    /**
     * 애플리케이션 최초 실행 시 초기 데이터를 삽입하는 Bean.
     * CommandLineRunner를 반환하면 스프링 부트가 시작된 후 자동으로 실행된다.
     *
     * DB에 회원이 하나도 없으면 관리자(admin) 계정을 생성한다.
     * - ID: admin / PW: admin
     * - 역할: ADMIN, 승인 상태: APPROVED (즉시 로그인 가능)
     *
     * @param memberRepository 회원 레포지토리 (스프링이 자동 주입)
     * @return CommandLineRunner 인스턴스
     */
    @Bean  // 이 메서드의 반환값을 Spring 빈으로 등록
    // 초기 데이터를 넣는 CommandLineRunner를 만드는 메서드 (레포지토리는 자동 주입)
    CommandLineRunner initData(MemberRepository memberRepository) {
        return args -> {  // 람다로 CommandLineRunner의 run(args)를 구현해 반환
            if (memberRepository.count() == 0) { // DB에 회원이 없을 때만 실행
                Member admin = new Member();  // 새 회원 객체 생성
                admin.setLoginId("admin");  // 로그인 ID를 admin으로 설정
                admin.setPassword("admin");  // 비밀번호를 admin으로 설정
                admin.setName("관리자");  // 이름을 "관리자"로 설정
                admin.setEmail("admin@team.com");  // 이메일 설정
                admin.setRole(Role.ADMIN);                       // 관리자 역할 부여
                admin.setApprovalStatus(ApprovalStatus.APPROVED); // 승인 상태로 설정
                admin.setNotificationEnabled(false);  // 알림 기능은 꺼둔 상태로 시작
                admin.setCreatedAt(LocalDateTime.now());  // 생성 시각을 현재 시간으로 기록
                memberRepository.save(admin);  // 관리자 계정을 DB에 저장
            }  // if 끝
        };  // 람다 끝
    }  // initData 메서드 끝
}  // TeamScheduleApplication 클래스 끝
