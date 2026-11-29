package com.teamschedule.controller;  // 이 파일이 속한 패키지(컨트롤러 계층)

import com.teamschedule.entity.Member;  // 회원 엔티티 클래스 사용
import com.teamschedule.service.DiscordNotifier;  // Discord 웹훅 URL 형식 검사용
import com.teamschedule.service.MemberService;  // 회원 비즈니스 로직을 담은 서비스 사용
import jakarta.servlet.http.HttpSession;  // 로그인 정보를 보관하는 HTTP 세션
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.stereotype.Controller;  // @Controller 어노테이션
import org.springframework.ui.Model;  // 뷰(HTML)에 데이터를 넘겨주는 Model
import org.springframework.web.bind.annotation.GetMapping;  // GET 요청 매핑 어노테이션
import org.springframework.web.bind.annotation.PostMapping;  // POST 요청 매핑 어노테이션
import org.springframework.web.bind.annotation.RequestMapping;  // 클래스 공통 URL 경로 지정 어노테이션
import org.springframework.web.bind.annotation.RequestParam;  // 요청 파라미터를 메서드 인자로 받는 어노테이션
import org.springframework.web.servlet.mvc.support.RedirectAttributes;  // 리다이렉트 후 1회성 메시지 전달용

/**
 * 개인 정보 관리 요청을 처리하는 컨트롤러.
 * 프로필 조회, 사용자명/비밀번호 변경, 알림 설정, 회원 탈퇴를 담당한다.
 *
 * @Controller: Spring MVC 컨트롤러
 * @RequestMapping("/member"): 모든 URL이 /member로 시작
 * @RequiredArgsConstructor: MemberService를 생성자 주입 (DI)
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록
@RequestMapping("/member")  // 이 컨트롤러의 모든 URL 앞에 /member가 붙음
@RequiredArgsConstructor  // Lombok이 final 필드(memberService)를 받는 생성자를 만들어 의존성 주입
public class MemberController {  // 회원 개인정보 관리 컨트롤러 클래스 선언

    private final MemberService memberService; // 회원 비즈니스 로직 서비스

    /**
     * 프로필 페이지 표시.
     * GET /member/profile
     *
     * 세션의 loginMember ID로 DB에서 최신 회원 정보를 조회하여 표시.
     * 회원이 존재하지 않으면(탈퇴된 경우) 세션 무효화 후 로그인 페이지로 이동.
     *
     * @param session 세션에서 로그인 회원 정보 조회
     * @param model   뷰에 전달할 데이터
     * @return 프로필 화면 템플릿 경로
     */
    @GetMapping("/profile")  // GET /member/profile 요청을 이 메서드가 처리
    public String profile(HttpSession session, Model model) {  // 프로필 화면 처리 메서드 (세션, 모델은 Spring이 넣어줌)
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에 저장된 로그인 회원을 꺼냄 (Object → Member 형변환)
        var member = memberService.findById(loginMember.getId());  // DB에서 최신 회원 정보 조회 (결과는 Optional)
        if (member.isEmpty()) {  // DB에 회원이 없으면(탈퇴/추방된 경우)
            session.invalidate(); // 회원이 삭제된 경우 세션 무효화
            return "redirect:/auth/login";  // 로그인 페이지로 리다이렉트
        }  // if 끝
        model.addAttribute("member", member.get());  // 조회한 회원을 "member"라는 이름으로 뷰에 전달
        return "member/profile"; // templates/member/profile.html 렌더링
    }  // profile 메서드 끝

    /**
     * 사용자명 변경 처리.
     * POST /member/update-name
     *
     * DB와 세션의 사용자명을 모두 업데이트한다.
     *
     * @param name    새 사용자명
     * @param session 세션 (세션 내 loginMember 갱신용)
     * @param ra      리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/update-name")  // POST /member/update-name 요청을 처리
    // 사용자명 변경 메서드 (name은 폼 입력값에서 받음)
    public String updateName(@RequestParam String name, HttpSession session, RedirectAttributes ra) {
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼냄
        memberService.updateName(loginMember.getId(), name);  // DB에 새 사용자명 저장
        // 세션에도 변경된 이름을 반영 (다음 요청부터 사이드바 등에 새 이름 표시)
        loginMember.setName(name);  // 세션 속 회원 객체의 이름도 변경
        session.setAttribute("loginMember", loginMember);  // 변경된 회원 객체를 세션에 다시 저장
        ra.addFlashAttribute("message", "사용자명이 변경되었습니다.");  // 리다이렉트 후 한 번만 보여줄 성공 메시지
        return "redirect:/member/profile";  // 프로필 페이지로 리다이렉트 (새로고침 시 중복 제출 방지)
    }  // updateName 메서드 끝

    /**
     * 비밀번호 변경 처리.
     * POST /member/update-password
     *
     * 현재 비밀번호가 일치하는 경우에만 변경 허용.
     *
     * @param currentPassword 현재 비밀번호 (확인용)
     * @param newPassword     새 비밀번호
     * @param session         세션
     * @param ra              리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/update-password")  // POST /member/update-password 요청을 처리
    public String updatePassword(@RequestParam String currentPassword,  // 비밀번호 변경 메서드, 현재 비밀번호 파라미터
                                 @RequestParam String newPassword,  // 새 비밀번호 파라미터
                                 HttpSession session, RedirectAttributes ra) {  // 세션과 리다이렉트 메시지 객체
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼냄
        // 현재 비밀번호 확인 후 변경 시도 (성공하면 true)
        boolean success = memberService.updatePassword(loginMember.getId(), currentPassword, newPassword);
        if (success) {  // 변경에 성공했으면
            ra.addFlashAttribute("message", "비밀번호가 변경되었습니다.");  // 성공 메시지 전달
        } else {  // 실패했으면 (현재 비밀번호 불일치)
            ra.addFlashAttribute("error", "현재 비밀번호가 일치하지 않습니다.");  // 오류 메시지 전달
        }  // if-else 끝
        return "redirect:/member/profile";  // 프로필 페이지로 리다이렉트
    }  // updatePassword 메서드 끝

    /**
     * 알림 설정 변경 처리.
     * POST /member/update-notification
     *
     * @param notificationEnabled 알림 활성화 여부 (체크박스 → 미체크 시 false)
     * @param webhookUrl          Discord 웹훅 URL (선택, 비우면 연동 해제)
     * @param session             세션 (세션 내 알림 설정 갱신용)
     * @param ra                  리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/update-notification")  // POST /member/update-notification 요청을 처리
    // 알림 설정 변경 메서드, 체크박스 미체크 시 값이 안 오므로 기본값 false
    public String updateNotification(@RequestParam(defaultValue = "false") boolean notificationEnabled,
                                     // 웹훅 URL (입력 안 해도 되는 선택 파라미터)
                                     @RequestParam(required = false) String webhookUrl,
                                     HttpSession session, RedirectAttributes ra) {  // 세션과 리다이렉트 메시지 객체
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼냄
        // 앞뒤 공백 제거, 빈 값이면 null (= 연동 해제)
        webhookUrl = (webhookUrl == null || webhookUrl.isBlank()) ? null : webhookUrl.strip();
        if (webhookUrl != null && !DiscordNotifier.isDiscordWebhookUrl(webhookUrl)) {  // Discord 웹훅 형식이 아니면
            ra.addFlashAttribute("error", "Discord 웹훅 URL 형식이 아닙니다. (https://discord.com/api/webhooks/...)");  // 오류 메시지 전달
            return "redirect:/member/profile";  // 저장하지 않고 프로필로 돌아감
        }  // if 끝
        // DB에 알림 설정 저장
        memberService.updateNotification(loginMember.getId(), notificationEnabled, webhookUrl);
        // 세션에도 변경사항 반영
        loginMember.setNotificationEnabled(notificationEnabled);  // 세션 속 회원 객체의 알림 여부 갱신
        loginMember.setWebhookUrl(webhookUrl);  // 세션 속 회원 객체의 웹훅 URL 갱신
        session.setAttribute("loginMember", loginMember);  // 변경된 회원 객체를 세션에 다시 저장
        ra.addFlashAttribute("message", "알림 설정이 변경되었습니다.");  // 성공 메시지 전달
        return "redirect:/member/profile";  // 프로필 페이지로 리다이렉트
    }  // updateNotification 메서드 끝

    /**
     * 회원 탈퇴 처리.
     * POST /member/delete
     *
     * 회원 데이터를 삭제하고 세션을 무효화한다.
     * MemberService.deleteMember()가 연관 일정 참조도 정리한다.
     *
     * @param session 세션 (무효화용)
     * @return 리다이렉트 URL (로그인 페이지)
     */
    @PostMapping("/delete")  // POST /member/delete 요청을 처리
    public String deleteMember(HttpSession session) {  // 회원 탈퇴 메서드
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인 회원 꺼냄
        memberService.deleteMember(loginMember.getId());  // DB에서 회원 삭제 (연관 일정 참조도 정리)
        session.invalidate(); // 세션 무효화 → 로그아웃 처리
        return "redirect:/auth/login";  // 탈퇴 후 로그인 페이지로 이동
    }  // deleteMember 메서드 끝
}  // MemberController 클래스 끝
