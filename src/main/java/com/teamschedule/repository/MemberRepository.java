package com.teamschedule.repository;  // 이 파일이 속한 패키지(레포지토리 계층)

import com.teamschedule.entity.ApprovalStatus;  // 승인 상태 enum
import com.teamschedule.entity.Member;  // 회원 엔티티
import org.springframework.data.jpa.repository.JpaRepository;  // Spring Data JPA 기본 레포지토리 인터페이스

import java.util.List;  // 여러 건 결과를 담는 List
import java.util.Optional;  // 결과가 없을 수도 있는 값을 감싸는 Optional

/**
 * 회원(Member) 데이터 접근 레포지토리 인터페이스.
 * JpaRepository<Member, Long>을 상속하면 Spring Data JPA가 구현체를 자동 생성한다.
 *
 * JpaRepository가 기본 제공하는 메서드:
 * - save(): 엔티티 저장/수정
 * - findById(): ID로 조회
 * - findAll(): 전체 조회
 * - delete(): 삭제
 * - count(): 개수 조회 등
 *
 * 아래 메서드들은 메서드 이름 규칙에 따라 Spring Data JPA가 자동으로 쿼리를 생성한다.
 * 예: findByLoginId → SELECT * FROM member WHERE login_id = ?
 */
public interface MemberRepository extends JpaRepository<Member, Long> {  // Member(PK 타입 Long)용 레포지토리, 구현체는 Spring이 자동 생성

    /** loginId로 회원 조회 (로그인, 중복 ID 체크 등에 사용) */
    Optional<Member> findByLoginId(String loginId);  // WHERE login_id = ? (없으면 빈 Optional)

    /** 이메일로 회원 조회 */
    Optional<Member> findByEmail(String email);  // WHERE email = ?

    /** loginId와 password가 모두 일치하는 회원 조회 (로그인 인증) */
    Optional<Member> findByLoginIdAndPassword(String loginId, String password);  // WHERE login_id = ? AND password = ?

    /** 특정 승인 상태의 회원 목록 조회 (대기/승인/거절별 필터링) */
    List<Member> findByApprovalStatus(ApprovalStatus status);  // WHERE approval_status = ? (여러 명이므로 List)

    /** 특정 승인 상태 + 이름 포함 검색 (관리자 멤버 검색용) */
    // WHERE approval_status = ? AND name LIKE %?%
    List<Member> findByApprovalStatusAndNameContaining(ApprovalStatus status, String name);

    /** 이름과 이메일로 회원 조회 (ID 찾기 기능에 사용) */
    Optional<Member> findByNameAndEmail(String name, String email);  // WHERE name = ? AND email = ?
}  // MemberRepository 인터페이스 끝
