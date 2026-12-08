package br.edu.diaw.campus.web;

import java.util.Map;
import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {
    private static final Logger log=LoggerFactory.getLogger(ApiErrors.class);
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalid(IllegalArgumentException e) { return error(400,e.getMessage()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException e) {
        String msg=e.getBindingResult().getFieldErrors().stream()
            .map(x -> x.getField()+": "+x.getDefaultMessage()).findFirst().orElse("Dados inválidos.");
        return error(400,msg);
    }
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    ResponseEntity<?> malformed(Exception e) { return error(400,"Verifique os campos e o formato das datas."); }
    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<?> duplicate(Exception e) { return error(409,"Esse usuário já existe."); }
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<?> concurrent(Exception e) { return error(409,"O currículo foi alterado por outra operação. Atualize e tente novamente."); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied(Exception e) { return error(403,"Você não tem permissão para esta operação."); }
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> missing(ResponseStatusException e) { return error(e.getStatusCode().value(),e.getReason()); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception e) { log.error("Falha na operação",e); return error(500,"Não foi possível concluir. Verifique a conexão com o banco de dados."); }
    private ResponseEntity<?> error(int status,String message) { return ResponseEntity.status(status).body(Map.of("message",message)); }
}