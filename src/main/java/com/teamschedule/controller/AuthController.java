package com.teamschedule.controller;  // 이 클래스가 속한 패키지(폴더 경로) 선언

import com.teamschedule.entity.Member;  // 회원 엔티티 클래스 가져오기
import com.teamschedule.service.MemberService;  // 회원 비즈니스 로직 서비스 가져오기
import jakarta.servlet.http.HttpSession;  // HTTP 세션(로그인 상태 저장소) 클래스 가져오기
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.stereotype.Controller;  // @Controller 어노테이션 가져오기
import org.springframework.ui.Model;  // Model: 뷰(HTML)에 데이터를 넘기는 객체
import org.springframework.web.bind.annotation.GetMapping;  // GET 요청 매핑 어노테이션
import org.springframework.web.bind.annotation.PostMapping;  // POST 요청 매핑 어노테이션
import org.springframework.web.bind.annotation.RequestMapping;  // 공통 URL 경로 지정 어노테이션
import org.springframework.web.bind.annotation.RequestParam;  // 폼 파라미터를 메서드 인자로 받는 어노테이션
import org.springframework.web.servlet.mvc.support.RedirectAttributes;  // 리다이렉트 시 일회성 메시지 전달 객체

/**
 * 인증(Authentication) 관련 요청을 처리하는 컨트롤러.
 * 로그인, 회원가입, 로그아웃, ID 찾기, 비밀번호 찾기 기능을 담당한다.
 *
 * @Controller: 이 클래스가 Spring MVC 컨트롤러임을 나타냄 (HTML 뷰를 반환)
 * @RequestMapping("/auth"): 이 컨트롤러의 모든 URL이 /auth로 시작
 * @RequiredArgsConstructor: MemberService를 생성자 주입으로 자동 주입 (DI)
 *
 * LoginInterceptor의 excludePathPatterns에 "/auth/**"가 등록되어 있으므로,
 * 이 컨트롤러의 모든 경로는 로그인 없이 접근 가능하다.
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록 (뷰 이름 반환)
@RequestMapping("/auth")  // 이 컨트롤러의 모든 URL 앞에 /auth를 붙임
@RequiredArgsConstructor  // Lombok이 final 필드를 받는 생성자를 만들어 의존성 주입
public class AuthController {  // 인증 컨트롤러 클래스 시작

    private final MemberService memberService; // 회원 비즈니스 로직 서비스

    /**
     * 로그인 페이지 표시.
     * GET /auth/login
     *
     * @return 로그인 화면 템플릿 경로
     */
    @GetMapping("/login")  // GET /auth/login 요청을 이 메서드에 연결
    public String loginForm() {  // 로그인 화면을 보여주는 메서드
        return "auth/login"; // templates/auth/login.html 렌더링
    }  // loginForm 메서드 끝

    /**
     * 로그인 처리.
     * POST /auth/login
     *
     * 성공 시: 세션에 loginMember 저장 → 대시보드(/)로 리다이렉트
     * 실패 시: 에러 메시지 → 로그인 페이지로 리다이렉트
     *
     * @param loginId  폼에서 입력한 로그인 ID
     * @param password 폼에서 입력한 비밀번호
     * @param session  HTTP 세션 (로그인 정보 저장용)
     * @param ra       리다이렉트 시 일회성 메시지 전달용 (flash attribute)
     * @return 리다이렉트 URL
     */
    @PostMapping("/login")  // POST /auth/login 요청을 이 메서드에 연결
    public String login(@RequestParam String loginId, @RequestParam String password,  // 폼의 loginId, password 값을 파라미터로 받음
                        HttpSession session, RedirectAttributes ra) {  // 세션과 리다이렉트 메시지 객체도 Spring이 자동으로 넣어줌
        Member member = memberService.login(loginId, password);  // 서비스에 로그인 검증을 맡기고 회원을 받음 (실패 시 null)
        if (member == null) {  // null이면 로그인 실패
            // 로그인 실패: flash attribute로 에러 메시지 전달 (리다이렉트 후 1회만 표시)
            // "error" 키로 실패 메시지를 담아 로그인 화면에서 꺼내 쓰게 함
            ra.addFlashAttribute("error", "로그인 실패: ID/비밀번호를 확인하거나 승인 대기 중입니다.");
            return "redirect:/auth/login";  // 로그인 페이지로 다시 이동
        }  // if 끝
        // 로그인 성공: 세션에 회원 정보 저장 (LoginInterceptor가 이 값으로 인증 확인)
        session.setAttribute("loginMember", member);  // 세션에 로그인 회원 저장 → 이후 요청에서 로그인 상태 유지
        return "redirect:/";  // 대시보드(메인 페이지)로 이동
    }  // login 메서드 끝

    /**
     * 회원가입 페이지 표시.
     * GET /auth/signup
     */
    @GetMapping("/signup")  // GET /auth/signup 요청을 이 메서드에 연결
    public String signupForm() {  // 회원가입 화면을 보여주는 메서드
        return "auth/signup"; // templates/auth/signup.html 렌더링
    }  // signupForm 메서드 끝

    /**
     * 회원가입 처리.
     * POST /auth/signup
     *
     * 중복 ID 체크 후, 새 회원을 PENDING 상태로 생성.
     * 관리자 승인 후에야 로그인 가능.
     *
     * @param loginId  가입할 로그인 ID
     * @param password 비밀번호
     * @param name     사용자명
     * @param email    이메일
     * @param ra       리다이렉트 시 메시지 전달용
     * @return 리다이렉트 URL
     */
    @PostMapping("/signup")  // POST /auth/signup 요청을 이 메서드에 연결
    public String signup(@RequestParam String loginId, @RequestParam String password,  // 폼의 loginId, password 값을 받음
                         @RequestParam String name, @RequestParam String email,  // 폼의 name, email 값을 받음
                         RedirectAttributes ra) {  // 리다이렉트 메시지 전달 객체
        // 중복 ID 체크
        if (memberService.findByLoginId(loginId).isPresent()) {  // 같은 loginId 회원이 이미 있으면 (Optional에 값이 있으면)
            ra.addFlashAttribute("error", "이미 사용 중인 ID입니다.");  // 중복 에러 메시지를 flash attribute로 저장
            return "redirect:/auth/signup";  // 회원가입 페이지로 다시 이동
        }  // if 끝
        memberService.signup(loginId, password, name, email);  // 서비스로 새 회원 생성 (PENDING 상태로 저장)
        // 가입 완료 안내 메시지를 flash attribute로 저장
        ra.addFlashAttribute("message", "회원가입이 완료되었습니다. 관리자 승인 후 로그인 가능합니다.");
        return "redirect:/auth/login";  // 로그인 페이지로 이동
    }  // signup 메서드 끝

    /**
     * 로그아웃 처리.
     * GET /auth/logout
     *
     * 세션을 무효화(invalidate)하여 모든 세션 데이터를 삭제한다.
     */
    @GetMapping("/logout")  // GET /auth/logout 요청을 이 메서드에 연결
    public String logout(HttpSession session) {  // 로그아웃 메서드 (현재 세션을 인자로 받음)
        session.invalidate(); // 세션 무효화 → loginMember 포함 모든 데이터 삭제
        return "redirect:/auth/login";  // 로그아웃 후 로그인 페이지로 이동
    }  // logout 메서드 끝

    /**
     * ID 찾기 페이지 표시.
     * GET /auth/find-id
     */
    @GetMapping("/find-id")  // GET /auth/find-id 요청을 이 메서드에 연결
    public String findIdForm() {  // ID 찾기 화면을 보여주는 메서드
        return "auth/find-id";  // templates/auth/find-id.html 렌더링
    }  // findIdForm 메서드 끝

    /**
     * ID 찾기 처리.
     * POST /auth/find-id
     *
     * 이름과 이메일이 일치하는 회원의 loginId를 화면에 표시.
     *
     * @param name  이름
     * @param email 이메일
     * @param model 뷰에 전달할 데이터
     * @return ID 찾기 화면 (결과 포함)
     */
    @PostMapping("/find-id")  // POST /auth/find-id 요청을 이 메서드에 연결
    public String findId(@RequestParam String name, @RequestParam String email, Model model) {  // 이름·이메일을 받고, 결과를 담을 Model도 받음
        String loginId = memberService.findLoginIdByNameAndEmail(name, email);  // 이름+이메일로 loginId 조회 (없으면 null)
        if (loginId != null) {  // 찾았으면
            model.addAttribute("result", "회원님의 ID는 [ " + loginId + " ] 입니다.");  // 결과 메시지를 Model에 담아 뷰로 전달
        } else {  // 못 찾았으면 (if 끝, else 시작)
            model.addAttribute("error", "일치하는 회원 정보가 없습니다.");  // 에러 메시지를 Model에 담음
        }  // if-else 끝
        return "auth/find-id"; // 같은 페이지에 결과를 표시 (리다이렉트가 아님)
    }  // findId 메서드 끝

    /**
     * 비밀번호 찾기 페이지 표시.
     * GET /auth/find-password
     */
    @GetMapping("/find-password")  // GET /auth/find-password 요청을 이 메서드에 연결
    public String findPasswordForm() {  // 비밀번호 찾기 화면을 보여주는 메서드
        return "auth/find-password";  // templates/auth/find-password.html 렌더링
    }  // findPasswordForm 메서드 끝

    /**
     * 비밀번호 찾기 처리.
     * POST /auth/find-password
     *
     * loginId와 이메일이 일치하면 비밀번호 힌트(첫 글자 + 마스킹)를 표시.
     *
     * @param loginId 로그인 ID
     * @param email   이메일
     * @param model   뷰에 전달할 데이터
     * @return 비밀번호 찾기 화면 (결과 포함)
     */
    @PostMapping("/find-password")  // POST /auth/find-password 요청을 이 메서드에 연결
    // loginId·이메일을 받고, 결과를 담을 Model도 받음
    public String findPassword(@RequestParam String loginId, @RequestParam String email, Model model) {
        String password = memberService.findPasswordByLoginIdAndEmail(loginId, email);  // loginId+이메일로 비밀번호 조회 (없으면 null)
        if (password != null) {  // 찾았으면
            // 비밀번호 첫 글자만 보여주고 나머지는 * 처리 (보안)
            String masked = password.substring(0, 1) + "*".repeat(password.length() - 1);  // 첫 글자 + 나머지 길이만큼 '*'를 이어 붙임
            model.addAttribute("result", "회원님의 비밀번호 힌트: " + masked);  // 마스킹된 힌트를 Model에 담음
        } else {  // 못 찾았으면 (if 끝, else 시작)
            model.addAttribute("error", "일치하는 회원 정보가 없습니다.");  // 에러 메시지를 Model에 담음
        }  // if-else 끝
        return "auth/find-password";  // 같은 페이지에 결과 표시
    }  // findPassword 메서드 끝
}  // AuthController 클래스 끝
