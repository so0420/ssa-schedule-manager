package com.teamschedule.service;  // 이 클래스가 속한 패키지 (서비스 계층)

import com.fasterxml.jackson.core.JsonProcessingException;  // JSON 변환 실패 시 발생하는 예외
import com.fasterxml.jackson.databind.ObjectMapper;  // 자바 객체를 JSON 문자열로 바꿔 주는 Jackson 클래스
import com.teamschedule.entity.Member;  // 회원 엔티티 (알림 설정, 웹훅 URL 보유)
import com.teamschedule.entity.Schedule;  // 일정 엔티티 (알림 내용의 재료)
import org.slf4j.Logger;  // 로그 출력용 인터페이스
import org.slf4j.LoggerFactory;  // Logger 객체를 만들어 주는 팩토리
import org.springframework.stereotype.Component;  // @Component 어노테이션

import java.net.URI;  // 요청을 보낼 주소 타입
import java.net.http.HttpClient;  // 자바 기본 HTTP 클라이언트 (외부 라이브러리 불필요)
import java.net.http.HttpRequest;  // 보낼 HTTP 요청
import java.net.http.HttpResponse;  // 받은 HTTP 응답
import java.time.Duration;  // 시간 길이 (타임아웃 지정용)
import java.time.LocalDateTime;  // 날짜+시간 타입
import java.time.format.DateTimeFormatter;  // 날짜를 문자열로 바꾸는 형식 지정
import java.util.LinkedHashSet;  // 중복 없이, 넣은 순서를 지키는 집합
import java.util.List;  // 리스트 타입
import java.util.Map;  // 키-값 묶음 (JSON 본문 구성용)
import java.util.Set;  // 집합 인터페이스
import java.util.regex.Pattern;  // 정규식 (URL 형식 검사용)
import java.util.stream.Collectors;  // 스트림 결과를 문자열로 합칠 때 사용

/**
 * Discord 웹훅으로 일정 알림을 보내는 클래스.
 *
 * 일정이 등록/수정/마감되면 ScheduleService가 notifyTaggedMembers()를 호출한다.
 * 태그된 회원 중 알림을 켜고 Discord 웹훅 URL을 등록한 회원의 채널로 메시지를 전송한다.
 *
 * - 같은 URL(같은 채널)은 한 번만 보낸다 (팀원 여러 명이 같은 채널을 쓰는 경우 중복 방지)
 * - 전송은 비동기(sendAsync)로 처리해, Discord가 느리거나 실패해도 일정 저장에는 영향이 없다
 * - 웹훅 URL에는 토큰이 들어 있으므로 로그에 URL을 남기지 않는다
 */
@Component  // Spring이 이 클래스를 빈으로 등록 → ScheduleService에 주입됨
public class DiscordNotifier {  // Discord 알림 전송 클래스 선언

    private static final Logger log = LoggerFactory.getLogger(DiscordNotifier.class);  // 전송 실패 등을 기록할 로거

    // Discord 웹훅 URL 형식: https://discord.com/api/webhooks/{숫자 ID}/{토큰}
    private static final Pattern DISCORD_WEBHOOK = Pattern.compile(
            "^https://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com/api/(?:v\\d+/)?webhooks/\\d+/[\\w-]+/?(?:\\?.*)?$");  // ptb/canary, 구버전 도메인, API 버전 경로도 허용

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");  // 메시지에 쓸 날짜 형식
    private static final int MAX_CONTENT_LENGTH = 2000;  // Discord 메시지 최대 글자 수

    private final HttpClient httpClient = HttpClient.newBuilder()  // HTTP 클라이언트 생성 시작
            .connectTimeout(Duration.ofSeconds(5))  // 연결이 5초 안에 안 되면 포기
            .build();  // HTTP 클라이언트 생성 완료
    private final ObjectMapper objectMapper = new ObjectMapper();  // JSON 변환기

    /**
     * Discord 웹훅 URL 형식인지 검사한다.
     * @param url 검사할 URL
     * @return Discord 웹훅 URL이면 true
     */
    public static boolean isDiscordWebhookUrl(String url) {  // 다른 클래스(MemberController)에서도 쓰는 정적 검사 메서드
        return url != null && DISCORD_WEBHOOK.matcher(url).matches();  // null이 아니고 정규식과 일치하면 true
    }  // isDiscordWebhookUrl 메서드 끝

    /**
     * 일정에 태그된 회원들에게 Discord 알림을 보낸다.
     * 반드시 트랜잭션 안에서 호출해야 한다 (태그 목록을 지연 로딩으로 읽기 때문).
     *
     * @param schedule 알림 대상 일정
     * @param event    알림 종류 (예: "새 일정", "일정 수정", "일정 마감")
     */
    public void notifyTaggedMembers(Schedule schedule, String event) {  // 태그된 회원 알림 메서드
        Set<String> urls = new LinkedHashSet<>();  // 보낼 웹훅 URL 모음 (중복 자동 제거)
        for (Member m : schedule.getTaggedMembers()) {  // 태그된 회원을 하나씩 확인
            if (m.isNotificationEnabled() && isDiscordWebhookUrl(m.getWebhookUrl())) {  // 알림을 켰고 올바른 Discord URL이면
                urls.add(m.getWebhookUrl());  // 전송 대상에 추가
            }  // if 끝
        }  // for 끝
        if (urls.isEmpty()) {  // 보낼 곳이 없으면
            return;  // 메시지를 만들 필요 없이 종료
        }  // if 끝

        String message = buildMessage(schedule, event);  // 보낼 메시지 문자열 생성
        for (String url : urls) {  // 웹훅 URL마다
            send(url, message);  // 메시지 전송
        }  // for 끝
    }  // notifyTaggedMembers 메서드 끝

    /**
     * Discord에 보낼 메시지 본문을 만든다.
     * @param schedule 일정
     * @param event    알림 종류
     * @return 메시지 문자열 (최대 2000자)
     */
    String buildMessage(Schedule schedule, String event) {  // 메시지 생성 메서드 (같은 패키지에서만 사용)
        StringBuilder sb = new StringBuilder();  // 문자열을 이어 붙일 빌더
        sb.append("**[Team Schedule] ").append(event).append("**\n");  // 첫 줄: 알림 종류 (굵게)
        sb.append("제목: ").append(schedule.getTitle()).append("\n");  // 일정 제목
        sb.append("일시: ").append(formatPeriod(schedule.getStartAt(), schedule.getScheduledAt())).append("\n");  // 일정 날짜
        if (schedule.getCreatedBy() != null) {  // 작성자가 남아 있으면 (탈퇴 시 null)
            sb.append("작성자: ").append(schedule.getCreatedBy().getName()).append("\n");  // 작성자 이름
        }  // if 끝
        String tagged = schedule.getTaggedMembers().stream()  // 태그된 회원 목록을 스트림으로
                .map(Member::getName)  // 회원 → 이름
                .collect(Collectors.joining(", "));  // "홍길동, 김철수" 형태로 합침
        if (!tagged.isEmpty()) {  // 태그된 회원이 있으면
            sb.append("태그: ").append(tagged).append("\n");  // 태그 목록 줄 추가
        }  // if 끝
        if (schedule.getContent() != null && !schedule.getContent().isBlank()) {  // 내용이 있으면
            sb.append("내용: ").append(schedule.getContent());  // 내용 추가
        }  // if 끝

        String message = sb.toString().strip();  // 앞뒤 공백/줄바꿈 정리
        if (message.length() > MAX_CONTENT_LENGTH) {  // Discord 제한(2000자)을 넘으면
            message = message.substring(0, MAX_CONTENT_LENGTH - 3) + "...";  // 잘라내고 ... 표시
        }  // if 끝
        return message;  // 완성된 메시지 반환
    }  // buildMessage 메서드 끝

    /**
     * 일정 날짜를 문자열로 만든다.
     * @param startAt     시작일 (null이면 단일일 일정)
     * @param scheduledAt 종료일 또는 단일 일정일
     * @return "2026-11-30 14:00" 또는 "2026-11-30 09:00 ~ 2026-12-01 18:00"
     */
    private String formatPeriod(LocalDateTime startAt, LocalDateTime scheduledAt) {  // 날짜 표시 문자열 생성 메서드
        String end = scheduledAt == null ? "미정" : scheduledAt.format(DATE_FORMAT);  // 종료일 문자열 (없으면 "미정")
        if (startAt == null) {  // 단일일 일정이면
            return end;  // 종료일만 반환
        }  // if 끝
        return startAt.format(DATE_FORMAT) + " ~ " + end;  // 기간 일정이면 "시작 ~ 종료"
    }  // formatPeriod 메서드 끝

    /**
     * 웹훅 URL로 메시지를 비동기 전송한다.
     * @param url     Discord 웹훅 URL
     * @param message 보낼 메시지
     */
    private void send(String url, String message) {  // 실제 HTTP 전송 메서드
        String body;  // 요청 본문(JSON)을 담을 변수
        try {  // JSON 변환은 예외가 날 수 있으므로 try
            body = objectMapper.writeValueAsString(Map.of(  // 자바 Map을 JSON 문자열로 변환
                    "content", message,  // 보낼 메시지
                    "allowed_mentions", Map.of("parse", List.of())));  // 제목에 @everyone 등이 있어도 실제 멘션은 막음
        } catch (JsonProcessingException e) {  // 변환 실패 시
            log.warn("Discord 알림 본문 생성 실패: {}", e.getMessage());  // 경고 로그
            return;  // 전송하지 않고 종료
        }  // try-catch 끝

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))  // 웹훅 URL로 보낼 요청 생성 시작
                .timeout(Duration.ofSeconds(10))  // 응답을 10초까지만 기다림
                .header("Content-Type", "application/json")  // 본문이 JSON임을 알림
                .POST(HttpRequest.BodyPublishers.ofString(body))  // POST 방식으로 JSON 본문 전송
                .build();  // 요청 생성 완료

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())  // 비동기 전송 (응답 본문은 버림)
                .whenComplete((response, error) -> {  // 전송이 끝나면 결과 확인
                    if (error != null) {  // 네트워크 오류 등으로 실패하면
                        log.warn("Discord 알림 전송 실패: {}", error.getMessage());  // 경고 로그 (URL은 토큰 때문에 남기지 않음)
                    } else if (response.statusCode() >= 300) {  // Discord가 오류 응답을 주면 (성공은 204)
                        log.warn("Discord 알림 전송 실패: HTTP {}", response.statusCode());  // 상태 코드를 로그로 남김
                    }  // if 끝
                });  // whenComplete 람다 끝
    }  // send 메서드 끝
}  // DiscordNotifier 클래스 끝
