package com.teamschedule.controller;  // 이 클래스가 속한 패키지(폴더 경로) 선언

import com.teamschedule.entity.Member;  // 회원 엔티티 클래스 가져오기
import com.teamschedule.entity.Role;  // 회원 역할(ADMIN 등) enum 가져오기
import com.teamschedule.service.MemberService;  // 회원 비즈니스 로직 서비스 가져오기
import jakarta.servlet.http.HttpSession;  // HTTP 세션(로그인 상태 저장소) 클래스 가져오기
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.stereotype.Controller;  // @Controller 어노테이션 가져오기
import org.springframework.ui.Model;  // Model: 뷰(HTML)에 데이터를 넘기는 객체
import org.springframework.web.bind.annotation.*;  // @GetMapping, @PostMapping, @PathVariable 등 매핑 어노테이션 전체 가져오기
import org.springframework.web.servlet.mvc.support.RedirectAttributes;  // 리다이렉트 시 일회성 메시지 전달 객체

/**
 * 관리자(Admin) 전용 요청을 처리하는 컨트롤러.
 * 멤버 가입 승인/거절, 추방, 활동 로그 열람을 담당한다.
 *
 * @Controller: Spring MVC 컨트롤러
 * @RequestMapping("/admin"): 모든 URL이 /admin으로 시작
 * @RequiredArgsConstructor: MemberService를 생성자 주입 (DI)
 *
 * 주의: LoginInterceptor는 "로그인 여부"만 확인하고,
 * "관리자 여부"는 각 메서드 첫 줄에서 직접 체크한다.
 * → ADMIN이 아니면 대시보드(/)로 리다이렉트
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록 (뷰 이름 반환)
@RequestMapping("/admin")  // 이 컨트롤러의 모든 URL 앞에 /admin을 붙임
@RequiredArgsConstructor  // Lombok이 final 필드를 받는 생성자를 만들어 의존성 주입
public class AdminController {  // 관리자 컨트롤러 클래스 시작

    private final MemberService memberService; // 회원 비즈니스 로직 서비스

    /**
     * 멤버 관리 페이지 표시.
     * GET /admin/members
     *
     * 가입 대기(PENDING) 회원과 승인(APPROVED) 회원을 각각 조회하여 표시.
     *
     * @param session 세션에서 로그인 회원 조회 (관리자 체크)
     * @param model   뷰에 전달할 데이터
     * @return 멤버 관리 화면 템플릿 경로
     */
    @GetMapping("/members")  // GET /admin/members 요청을 이 메서드에 연결
    public String members(HttpSession session, Model model) {  // 멤버 관리 화면 메서드 (세션, Model을 Spring이 넣어줌)
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼내기 (Object라서 Member로 형변환)
        if (loginMember.getRole() != Role.ADMIN) { // 관리자가 아니면 접근 차단
            return "redirect:/";  // 관리자가 아니면 대시보드로 돌려보냄
        }  // if 끝
        model.addAttribute("pendingMembers", memberService.getPendingMembers());   // 가입 대기 목록
        model.addAttribute("approvedMembers", memberService.getApprovedMembers()); // 승인된 멤버 목록
        model.addAttribute("rejectedMembers", memberService.getRejectedMembers()); // 거절된 회원 목록 (삭제 가능)
        return "admin/members"; // templates/admin/members.html 렌더링
    }  // members 메서드 끝

    /**
     * 멤버 가입 승인 처리.
     * POST /admin/members/{id}/approve
     *
     * 대상 회원의 approvalStatus를 APPROVED로 변경.
     *
     * @param id      승인할 회원 ID (@PathVariable: URL에서 추출)
     * @param session 세션 (관리자 체크 + 관리자 이름 조회)
     * @param ra      리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/members/{id}/approve")  // POST /admin/members/{id}/approve 요청을 이 메서드에 연결
    public String approve(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {  // URL의 {id} 값을 id로 받아 승인 처리
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼내기 (Member로 형변환)
        if (loginMember.getRole() != Role.ADMIN) return "redirect:/";  // 관리자가 아니면 대시보드로 돌려보냄
        memberService.approveMember(id, loginMember.getName()); // 승인 + 활동 로그 기록
        ra.addFlashAttribute("message", "회원이 승인되었습니다.");  // 승인 완료 메시지를 flash attribute로 저장
        return "redirect:/admin/members";  // 멤버 관리 페이지로 다시 이동
    }  // approve 메서드 끝

    /**
     * 멤버 가입 거절 처리.
     * POST /admin/members/{id}/reject
     *
     * 대상 회원의 approvalStatus를 REJECTED로 변경.
     *
     * @param id      거절할 회원 ID
     * @param session 세션 (관리자 체크)
     * @param ra      리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/members/{id}/reject")  // POST /admin/members/{id}/reject 요청을 이 메서드에 연결
    public String reject(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {  // URL의 {id} 값을 id로 받아 거절 처리
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼내기 (Member로 형변환)
        if (loginMember.getRole() != Role.ADMIN) return "redirect:/";  // 관리자가 아니면 대시보드로 돌려보냄
        memberService.rejectMember(id, loginMember.getName()); // 거절 + 활동 로그 기록
        ra.addFlashAttribute("message", "회원이 거절되었습니다.");  // 거절 완료 메시지를 flash attribute로 저장
        return "redirect:/admin/members";  // 멤버 관리 페이지로 다시 이동
    }  // reject 메서드 끝

    /**
     * 멤버 추방 처리.
     * POST /admin/members/{id}/kick
     *
     * 대상 회원을 DB에서 삭제하고, 연관 일정 참조를 정리한다.
     *
     * @param id      추방할 회원 ID
     * @param session 세션 (관리자 체크)
     * @param ra      리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/members/{id}/kick")  // POST /admin/members/{id}/kick 요청을 이 메서드에 연결
    public String kick(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {  // URL의 {id} 값을 id로 받아 추방 처리
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼내기 (Member로 형변환)
        if (loginMember.getRole() != Role.ADMIN) return "redirect:/";  // 관리자가 아니면 대시보드로 돌려보냄
        memberService.kickMember(id, loginMember.getName()); // 참조 정리 + 삭제 + 활동 로그 기록
        ra.addFlashAttribute("message", "멤버가 추방되었습니다.");  // 추방 완료 메시지를 flash attribute로 저장
        return "redirect:/admin/members";  // 멤버 관리 페이지로 다시 이동
    }  // kick 메서드 끝

    /**
     * 활동 로그 열람 페이지 표시.
     * GET /admin/logs
     *
     * 모든 활동 로그를 최신순으로 조회하여 표시.
     *
     * @param session 세션 (관리자 체크)
     * @param model   뷰에 전달할 데이터
     * @return 활동 로그 화면 템플릿 경로
     */
    @GetMapping("/logs")  // GET /admin/logs 요청을 이 메서드에 연결
    public String logs(HttpSession session, Model model) {  // 활동 로그 화면 메서드 (세션, Model을 Spring이 넣어줌)
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼내기 (Member로 형변환)
        if (loginMember.getRole() != Role.ADMIN) return "redirect:/";  // 관리자가 아니면 대시보드로 돌려보냄
        model.addAttribute("logs", memberService.getAllLogs()); // 전체 로그 조회 (최신순)
        return "admin/logs"; // templates/admin/logs.html 렌더링
    }  // logs 메서드 끝
}  // AdminController 클래스 끝
