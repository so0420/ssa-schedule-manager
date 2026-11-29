package com.teamschedule.controller;  // 이 클래스가 속한 패키지 (컨트롤러 계층)

import com.teamschedule.entity.Schedule;  // 일정 엔티티 가져오기
import com.teamschedule.service.ScheduleService;  // 일정 서비스 가져오기
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.stereotype.Controller;  // MVC 컨트롤러 어노테이션
import org.springframework.ui.Model;  // 뷰(HTML)에 데이터를 넘기는 Model
import org.springframework.web.bind.annotation.GetMapping;  // GET 요청 매핑 어노테이션

import java.util.List;  // 여러 값을 담는 리스트

/**
 * 대시보드(메인 페이지) 요청을 처리하는 컨트롤러.
 * 1주일 이내 다가오는 미완료 일정을 조회하여 대시보드에 표시한다.
 *
 * @Controller: Spring MVC 컨트롤러
 * @RequiredArgsConstructor: ScheduleService를 생성자 주입 (DI)
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록
@RequiredArgsConstructor  // Lombok이 final 필드 생성자를 만들어 ScheduleService를 주입(DI)
public class HomeController {  // 대시보드 컨트롤러 클래스 선언

    private final ScheduleService scheduleService; // 일정 비즈니스 로직 서비스

    /**
     * 대시보드 페이지 표시.
     * GET /
     *
     * 현재 시각부터 7일 이내의 미완료 일정을 조회하여 모델에 전달.
     *
     * @param model 뷰에 전달할 데이터 (Thymeleaf가 렌더링)
     * @return 대시보드 화면 템플릿 경로
     */
    @GetMapping("/")  // GET / (메인 주소) 요청을 이 메서드가 처리
    public String home(Model model) {  // home 메서드 선언: 대시보드 화면 표시
        List<Schedule> upcoming = scheduleService.getUpcoming(); // 1주일 내 미완료 일정 조회
        model.addAttribute("upcomingSchedules", upcoming);       // 모델에 담아 뷰로 전달
        return "index"; // templates/index.html 렌더링
    }  // home 메서드 끝
}  // HomeController 클래스 끝
