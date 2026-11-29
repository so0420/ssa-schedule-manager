package com.teamschedule.entity;  // 이 파일이 속한 패키지(엔티티 계층)

import jakarta.persistence.*;  // JPA 어노테이션(@Entity, @Id 등) 전체 import
import lombok.Getter;  // Lombok getter 자동 생성
import lombok.NoArgsConstructor;  // Lombok 기본 생성자 자동 생성
import lombok.Setter;  // Lombok setter 자동 생성

import java.time.LocalDateTime;  // 날짜+시간 타입
import java.util.ArrayList;  // 크기가 늘어나는 리스트 구현체 (태그 목록 초기화용)
import java.util.List;  // List 인터페이스

/**
 * 일정(Schedule) 엔티티 클래스.
 * DB의 schedule 테이블과 매핑되며, 팀 프로젝트의 개별 일정을 나타낸다.
 *
 * 일정 유형:
 * - 단일일 일정: startAt이 null, scheduledAt만 사용
 * - 기간 일정: startAt(시작일) ~ scheduledAt(종료일)
 *
 * 관계:
 * - createdBy: 일정을 생성한 회원 (N:1 관계)
 * - taggedMembers: 일정에 태그된 회원들 (N:M 관계, 중간 테이블 schedule_tag)
 */
@Entity  // JPA가 이 클래스를 schedule 테이블과 매핑
@Getter @Setter @NoArgsConstructor  // Lombok이 getter/setter/기본 생성자 자동 생성
public class Schedule {  // 일정 엔티티 클래스 선언

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)  // 기본키(PK) 지정 + DB가 ID 자동 증가(AUTO_INCREMENT)
    private Long id; // 일정 고유 식별자

    private String title; // 일정명

    @Column(length = 2000) // 최대 2000자 허용 (기본값 255자보다 넓힘)
    private String content; // 일정 내용/메모

    private LocalDateTime startAt;     // 시작일 (null이면 단일일 일정)
    private LocalDateTime scheduledAt; // 종료일 또는 단일 일정일
    private boolean completed = false; // 완료 여부 (기본값: 미완료)

    /**
     * 자동 완료 제외 여부.
     * 마감이 지난 일정을 사용자가 직접 '완료 취소'하면 true가 되어, 스케줄러가 다시 자동 완료하지 않는다.
     * 마감일(scheduledAt)을 바꾸면 false로 돌아가 새 마감 기준으로 다시 자동 완료 대상이 된다.
     */
    @Column(nullable = false, columnDefinition = "boolean default false")  // 기존 DB 행에도 false로 채워지도록 기본값 지정
    private boolean autoCompleteDisabled = false;  // 자동 완료 제외 여부 (기본값: 자동 완료 대상)

    /**
     * 일정을 생성한 회원과의 다대일(N:1) 관계.
     * @ManyToOne: 여러 일정이 한 회원에 의해 생성될 수 있음
     * @JoinColumn: DB에 'created_by' 외래키(FK) 컬럼 생성
     */
    @ManyToOne  // 다대일 관계: 여러 일정이 한 명의 작성자(회원)를 가리킴
    @JoinColumn(name = "created_by")  // FK 컬럼 이름을 created_by로 지정
    private Member createdBy;  // 일정을 만든 회원

    /**
     * 일정에 태그된 회원들과의 다대다(N:M) 관계.
     * @ManyToMany: 한 일정에 여러 회원이 태그되고, 한 회원이 여러 일정에 태그될 수 있음
     * @JoinTable: 중간 테이블 'schedule_tag'를 생성하여 관계를 관리
     *   - joinColumns: schedule_tag.schedule_id → schedule.id
     *   - inverseJoinColumns: schedule_tag.member_id → member.id
     */
    @ManyToMany  // 다대다 관계: 일정과 회원을 서로 여러 개 연결
    @JoinTable(name = "schedule_tag",  // 중간 테이블 이름을 schedule_tag로 지정
            joinColumns = @JoinColumn(name = "schedule_id"),  // 중간 테이블에서 이 일정을 가리키는 FK 컬럼
            inverseJoinColumns = @JoinColumn(name = "member_id"))  // 중간 테이블에서 회원을 가리키는 FK 컬럼
    private List<Member> taggedMembers = new ArrayList<>();  // 태그된 회원 목록 (null 대신 빈 리스트로 초기화)

    private LocalDateTime createdAt; // 일정 등록 일시
}  // Schedule 클래스 끝
