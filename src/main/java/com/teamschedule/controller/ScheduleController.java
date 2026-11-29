package com.teamschedule.controller;  // 이 클래스가 속한 패키지 (컨트롤러 계층)

import com.teamschedule.entity.Member;  // 회원 엔티티 가져오기
import com.teamschedule.entity.Schedule;  // 일정 엔티티 가져오기
import com.teamschedule.service.MemberService;  // 회원 서비스 가져오기
import com.teamschedule.service.ScheduleService;  // 일정 서비스 가져오기
import jakarta.servlet.http.HttpSession;  // HTTP 세션 (로그인 정보 보관용)
import lombok.RequiredArgsConstructor;  // Lombok: final 필드용 생성자 자동 생성 어노테이션
import org.springframework.stereotype.Controller;  // MVC 컨트롤러 어노테이션
import org.springframework.ui.Model;  // 뷰(HTML)에 데이터를 넘기는 Model
import org.springframework.web.bind.annotation.*;  // @GetMapping, @PostMapping, @RequestParam 등 웹 어노테이션 전체
import org.springframework.web.servlet.mvc.support.RedirectAttributes;  // 리다이렉트 시 일회성 메시지 전달용

import java.time.LocalDateTime;  // 날짜+시간을 함께 다루는 타입
import java.util.List;  // 여러 값을 담는 리스트

/**
 * 일정 관리 요청을 처리하는 컨트롤러.
 * 일정 CRUD(생성, 조회, 수정, 삭제) 및 완료 처리 기능을 담당한다.
 *
 * @Controller: Spring MVC 컨트롤러
 * @RequestMapping("/schedule"): 모든 URL이 /schedule로 시작
 * @RequiredArgsConstructor: ScheduleService, MemberService를 생성자 주입 (DI)
 */
@Controller  // Spring이 이 클래스를 MVC 컨트롤러 빈으로 등록
@RequestMapping("/schedule")  // 이 클래스의 모든 URL 앞에 /schedule을 붙임
@RequiredArgsConstructor  // Lombok이 final 필드 생성자를 만들어 서비스들을 주입(DI)
public class ScheduleController {  // 일정 컨트롤러 클래스 선언

    private final ScheduleService scheduleService; // 일정 비즈니스 로직 서비스
    private final MemberService memberService;     // 회원 서비스 (태그 가능한 멤버 조회용)

    /**
     * 일정 목록 페이지 표시.
     * GET /schedule
     *
     * 키워드/완료상태 파라미터가 있으면 검색, 없으면 전체 조회.
     * 목록/캘린더/간트 뷰를 모두 이 페이지에서 제공 (뷰 전환은 프론트엔드 JS가 처리).
     *
     * @param keyword   검색 키워드 (선택)
     * @param completed 완료 상태 필터 (선택)
     * @param model     뷰에 전달할 데이터
     * @return 일정 목록 화면 템플릿 경로
     */
    @GetMapping  // GET /schedule 요청을 이 메서드가 처리
    public String list(@RequestParam(required = false) String keyword,  // list 메서드 선언: keyword 파라미터는 없어도 됨
                       @RequestParam(required = false) Boolean completed,  // completed 파라미터도 없어도 됨
                       Model model) {  // 뷰에 데이터를 넘길 Model, 본문 시작
        List<Schedule> schedules;  // 화면에 보여줄 일정 목록 변수
        if (keyword != null || completed != null) {  // 검색 조건이 하나라도 있으면
            schedules = scheduleService.search(keyword, completed); // 키워드/상태 검색
        } else {  // 검색 조건이 없으면
            schedules = scheduleService.getAll(); // 전체 조회
        }  // if-else 끝
        model.addAttribute("schedules", schedules);  // 일정 목록을 뷰에 전달
        model.addAttribute("keyword", keyword);       // 검색 폼에 현재 키워드 유지
        model.addAttribute("completed", completed);   // 필터 상태 유지
        return "schedule/list"; // templates/schedule/list.html 렌더링
    }  // list 메서드 끝

    /**
     * 새 일정 등록 폼 페이지 표시.
     * GET /schedule/new
     *
     * 태그 가능한 승인된 멤버 목록을 조회하여 폼에 전달.
     *
     * @param model 뷰에 전달할 데이터
     * @return 일정 등록 폼 화면 템플릿 경로
     */
    @GetMapping("/new")  // GET /schedule/new 요청을 이 메서드가 처리
    public String createForm(Model model) {  // createForm 메서드 선언: 등록 폼 표시
        model.addAttribute("members", memberService.getApprovedMembers());  // 태그 선택용 승인된 회원 목록을 뷰에 전달
        return "schedule/form"; // templates/schedule/form.html 렌더링
    }  // createForm 메서드 끝

    /**
     * 새 일정 등록 처리.
     * POST /schedule/new
     *
     * 폼에서 입력한 데이터를 받아 일정을 생성하고, 목록으로 리다이렉트.
     * PRG(Post-Redirect-Get) 패턴으로 중복 제출을 방지한다.
     *
     * @param title           일정명
     * @param content         내용/메모 (선택)
     * @param startAt         시작일 문자열 (선택 — null이면 단일일 일정)
     * @param scheduledAt     종료일/일정일 문자열
     * @param taggedMemberIds 태그된 멤버 ID 목록 (선택)
     * @param session         세션에서 로그인 회원 정보 조회
     * @param ra              리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/new")  // POST /schedule/new 요청(폼 제출)을 이 메서드가 처리
    public String create(@RequestParam String title,  // create 메서드 선언: 일정명은 필수 파라미터
                         @RequestParam(required = false) String content,  // 내용은 선택
                         @RequestParam(required = false) String startAt,  // 시작일은 선택 (문자열로 받음)
                         @RequestParam String scheduledAt,  // 종료일/일정일은 필수 (문자열로 받음)
                         @RequestParam(required = false) List<Long> taggedMemberIds,  // 태그 회원 ID 목록 (체크박스 여러 개, 선택)
                         HttpSession session, RedirectAttributes ra) {  // 세션과 리다이렉트 속성, 본문 시작
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인한 회원을 꺼내 Member로 형변환
        // 시작일: 빈 문자열이면 null (단일일 일정), 값이 있으면 LocalDateTime으로 파싱
        // 시작일 값이 있으면 LocalDateTime으로 파싱, 없으면 null
        LocalDateTime startDateTime = (startAt != null && !startAt.isBlank()) ? LocalDateTime.parse(startAt) : null;
        LocalDateTime dateTime = LocalDateTime.parse(scheduledAt);  // 종료일 문자열을 LocalDateTime으로 변환
        // 서비스에 일정 생성 요청
        scheduleService.create(title, content, startDateTime, dateTime, taggedMemberIds, loginMember);
        ra.addFlashAttribute("message", "일정이 등록되었습니다.");  // 리다이렉트 후 한 번만 보여줄 성공 메시지
        return "redirect:/schedule";  // 일정 목록으로 리다이렉트 (PRG 패턴)
    }  // create 메서드 끝

    /**
     * 일정 수정 폼 페이지 표시.
     * GET /schedule/{id}/edit
     *
     * @param id    수정할 일정 ID (@PathVariable: URL 경로에서 추출)
     * @param model 뷰에 전달할 데이터
     * @return 일정 수정 폼 화면 (등록 폼과 같은 템플릿 재사용)
     */
    @GetMapping("/{id}/edit")  // GET /schedule/{id}/edit 요청을 이 메서드가 처리
    public String editForm(@PathVariable Long id, Model model) {  // editForm 메서드 선언: URL의 {id} 값을 id로 받음
        scheduleService.findById(id).ifPresent(schedule -> {  // ID로 일정을 찾고, 있으면 람다 실행
            model.addAttribute("schedule", schedule);  // 수정할 일정을 뷰에 전달
            // 현재 태그된 멤버 ID 목록을 추출하여 폼에서 선택 상태 유지
            model.addAttribute("taggedIds", schedule.getTaggedMembers().stream()  // 태그된 회원 목록을 스트림으로 꺼내 "taggedIds"로 전달
                    .map(Member::getId).toList());  // 각 회원을 ID로 바꿔 리스트로 모음
        });  // ifPresent 람다 끝
        model.addAttribute("members", memberService.getApprovedMembers());  // 태그 선택용 승인된 회원 목록 전달
        return "schedule/form"; // 등록/수정 폼을 같은 템플릿으로 재사용
    }  // editForm 메서드 끝

    /**
     * 일정 수정 처리.
     * POST /schedule/{id}/edit
     *
     * @param id              수정할 일정 ID
     * @param title           수정할 일정명
     * @param content         수정할 내용 (선택)
     * @param startAt         수정할 시작일 (선택)
     * @param scheduledAt     수정할 종료일
     * @param taggedMemberIds 수정할 태그 멤버 ID 목록 (선택)
     * @param session         세션에서 로그인 회원 정보 조회
     * @param ra              리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/{id}/edit")  // POST /schedule/{id}/edit 요청을 이 메서드가 처리
    public String update(@PathVariable Long id,  // update 메서드 선언: URL의 일정 ID
                         @RequestParam String title,  // 수정할 일정명 (필수)
                         @RequestParam(required = false) String content,  // 수정할 내용 (선택)
                         @RequestParam(required = false) String startAt,  // 수정할 시작일 (선택)
                         @RequestParam String scheduledAt,  // 수정할 종료일 (필수)
                         @RequestParam(required = false) List<Long> taggedMemberIds,  // 수정할 태그 회원 ID 목록 (선택)
                         HttpSession session, RedirectAttributes ra) {  // 세션과 리다이렉트 속성, 본문 시작
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인한 회원 꺼내기
        // 시작일 값이 있으면 파싱, 없으면 null
        LocalDateTime startDateTime = (startAt != null && !startAt.isBlank()) ? LocalDateTime.parse(startAt) : null;
        LocalDateTime dateTime = LocalDateTime.parse(scheduledAt);  // 종료일 문자열을 LocalDateTime으로 변환
        // 서비스에 수정 요청 (로그용으로 loginId 전달)
        scheduleService.update(id, title, content, startDateTime, dateTime, taggedMemberIds, loginMember.getLoginId());
        ra.addFlashAttribute("message", "일정이 수정되었습니다.");  // 수정 완료 메시지
        return "redirect:/schedule";  // 일정 목록으로 리다이렉트
    }  // update 메서드 끝

    /**
     * 일정 삭제 처리.
     * POST /schedule/{id}/delete
     *
     * @param id      삭제할 일정 ID
     * @param session 세션에서 로그인 회원 정보 조회
     * @param ra      리다이렉트 시 메시지 전달
     * @return 리다이렉트 URL
     */
    @PostMapping("/{id}/delete")  // POST /schedule/{id}/delete 요청을 이 메서드가 처리
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {  // delete 메서드 선언: 일정 삭제 처리
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인한 회원 꺼내기
        scheduleService.delete(id, loginMember.getLoginId());  // 서비스에 삭제 요청 (로그용으로 loginId 전달)
        ra.addFlashAttribute("message", "일정이 삭제되었습니다.");  // 삭제 완료 메시지
        return "redirect:/schedule";  // 일정 목록으로 리다이렉트
    }  // delete 메서드 끝

    /**
     * 일정 완료/미완료 토글 처리.
     * POST /schedule/{id}/toggle
     *
     * completed 값을 반전(true↔false) 시킨다.
     *
     * @param id      토글할 일정 ID
     * @param session 세션에서 로그인 회원 정보 조회
     * @return 리다이렉트 URL
     */
    @PostMapping("/{id}/toggle")  // POST /schedule/{id}/toggle 요청을 이 메서드가 처리
    public String toggleComplete(@PathVariable Long id, HttpSession session) {  // toggleComplete 메서드 선언: 완료/미완료 전환
        Member loginMember = (Member) session.getAttribute("loginMember");  // 세션에서 로그인한 회원 꺼내기
        scheduleService.toggleComplete(id, loginMember.getLoginId());  // 서비스에 완료 상태 토글 요청
        return "redirect:/schedule";  // 일정 목록으로 리다이렉트
    }  // toggleComplete 메서드 끝
}  // ScheduleController 클래스 끝
