package kr.ac.unilife.web;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@ControllerAdvice
public class ErrorAdvice {
    @ExceptionHandler(ResponseStatusException.class)
    String status(ResponseStatusException ex,HttpServletResponse response,Model m) {
        response.setStatus(ex.getStatusCode().value()); m.addAttribute("errorCode",ex.getStatusCode().value()); m.addAttribute("errorMessage",ex.getReason()==null?"요청을 처리할 수 없습니다.":ex.getReason()); return "error";
    }
    @ExceptionHandler({BindException.class,MethodArgumentTypeMismatchException.class,DataIntegrityViolationException.class})
    String invalid(Exception ex,HttpServletResponse response,Model m) {
        response.setStatus(HttpStatus.BAD_REQUEST.value()); m.addAttribute("errorCode",400);
        m.addAttribute("errorMessage",ex instanceof DataIntegrityViolationException ? "이미 등록된 데이터입니다. 목록을 확인해 주세요." : "입력한 값의 길이, 날짜, 시간과 필수 항목을 확인해 주세요."); return "error";
    }
}
