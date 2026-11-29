package com.teamschedule.controller;  // 이 클래스가 속한 패키지(폴더 경로) 선언

import org.springframework.stereotype.Controller;  // @Controller 어노테이션 가져오기
import org.springframework.web.bind.annotation.GetMapping;  // GET 요청 매핑 어노테이션
import org.springframework.web.bind.annotation.RequestMapping;  // 공통 URL 경로 지정 어노테이션

/**
 * 서비스 정보 페이지 요청을 처리하는 컨트롤러.
 * 이용약관, 개인정보처리방침 열람 기능을 담당한다.
 *
 * @Controller: Spring MVC 컨트롤러
 * @RequestMapping("/service"): 모든 URL이 /service로 시작
 *
 * LoginInterceptor의 excludePathPatterns에 "/service/**"가 등록되어 있으므로,
 * 로그인하지 않은 사용자도 이 페이지에 접근할 수 있다.
 *
 * 별도의 Service 계층 호출 없이, 정적 HTML 템플릿만 반환한다.
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록 (뷰 이름 반환)
@RequestMapping("/service")  // 이 컨트롤러의 모든 URL 앞에 /service를 붙임
public class ServiceController {  // 서비스 정보 컨트롤러 클래스 시작 (주입할 의존성 없음)

    /**
     * 이용약관 페이지 표시.
     * GET /service/terms
     *
     * @return 이용약관 화면 템플릿 경로
     */
    @GetMapping("/terms")  // GET /service/terms 요청을 이 메서드에 연결
    public String terms() {  // 이용약관 화면을 보여주는 메서드
        return "service/terms"; // templates/service/terms.html 렌더링
    }  // terms 메서드 끝

    /**
     * 개인정보처리방침 페이지 표시.
     * GET /service/privacy
     *
     * @return 개인정보처리방침 화면 템플릿 경로
     */
    @GetMapping("/privacy")  // GET /service/privacy 요청을 이 메서드에 연결
    public String privacy() {  // 개인정보처리방침 화면을 보여주는 메서드
        return "service/privacy"; // templates/service/privacy.html 렌더링
    }  // privacy 메서드 끝
}  // ServiceController 클래스 끝
