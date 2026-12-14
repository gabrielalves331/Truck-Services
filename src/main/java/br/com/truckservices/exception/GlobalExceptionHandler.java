package br.com.truckservices.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Respostas de erro padronizadas (ProblemDetail), sem detalhes internos. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NegocioException.class)
    ProblemDetail tratarNegocio(NegocioException erro) {
        return ProblemDetail.forStatusAndDetail(erro.getStatus(), erro.getMessage());
    }

    /** Ex.: dois cadastros simultâneos com o mesmo CPF. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail tratarIntegridade(DataIntegrityViolationException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Os dados informados conflitam com um registro existente.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError campo : erro.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(campo.getField(), campo.getDefaultMessage());
        }
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(status, "Confira os campos informados.");
        corpo.setProperty("erros", campos);
        return handleExceptionInternal(erro, corpo, headers, status, request);
    }

    /** Ex.: tipo=FOGUETE na busca, ou um ID que não é número. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String parametro = erro instanceof MethodArgumentTypeMismatchException tipo
                ? tipo.getName() : erro.getPropertyName();
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(status,
                "Valor inválido para o parâmetro '" + parametro + "'.");
        return handleExceptionInternal(erro, corpo, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(status,
                "Não foi possível ler os dados. Confira o formato (datas: AAAA-MM-DD).");
        return handleExceptionInternal(erro, corpo, headers, status, request);
    }
}
