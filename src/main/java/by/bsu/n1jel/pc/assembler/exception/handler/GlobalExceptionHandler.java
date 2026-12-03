package by.bsu.n1jel.pc.assembler.exception.handler;

import by.bsu.n1jel.pc.assembler.dto.response.ErrorInfoResponseDto;
import by.bsu.n1jel.pc.assembler.exception.common.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ControllerAdvice;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFoundException(ResourceNotFoundException ex, HttpServletRequest request) {
        if (!request.getRequestURI().startsWith("/api/")) {
            return new ModelAndView("error/404", java.util.Map.of(), HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<ErrorInfoResponseDto>(new ErrorInfoResponseDto(
                ex.getStatus(),
                ex.getMessage()),
                HttpStatus.NOT_FOUND
                );
    }
}
