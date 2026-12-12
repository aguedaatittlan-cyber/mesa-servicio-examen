package ejercicio4;

import ejercicio3.servicio.FalloNegocio;
import ejercicio4.ApiDtos.ErrorDto;
import jakarta.validation.ConstraintViolationException;
import java.time.Clock;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes=ApiController.class)
@Order(0)
public class ApiErrores {
    private final Clock reloj;
    public ApiErrores(Clock reloj) { this.reloj = reloj; }

    @ExceptionHandler(FalloNegocio.class)
    ResponseEntity<ErrorDto> fallo(FalloNegocio e) {
        return switch (e.clase) {
            case ENTRADA -> error(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", e.getMessage());
            case AUSENTE -> error(HttpStatus.NOT_FOUND, "RECURSO_INEXISTENTE", e.getMessage());
            case CONFLICTO -> error(HttpStatus.CONFLICT, "CONFLICTO", e.getMessage());
        };
    }

    @ExceptionHandler(BindException.class)
    ResponseEntity<ErrorDto> formulario(BindException e) {
        var resumen = e.getFieldErrors().stream().map(f -> f.getField() + ": " + f.getDefaultMessage())
                .distinct().reduce((a,b) -> a + "; " + b).orElse("Revise los datos de entrada");
        return error(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", resumen);
    }

    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentTypeMismatchException.class,
            ServletRequestBindingException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErrorDto> entrada() {
        return error(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", "Revise el formato, los campos y los encabezados obligatorios");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<ErrorDto> version() {
        return error(HttpStatus.CONFLICT, "VERSION_OBSOLETA", "Versión obsoleta. Vuelva a consultar la solicitud");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorDto> integridad() {
        return error(HttpStatus.CONFLICT, "CONFLICTO", "La operación incumple una restricción de datos");
    }

    private ResponseEntity<ErrorDto> error(HttpStatus status, String codigo, String mensaje) {
        return ResponseEntity.status(status).body(new ErrorDto(codigo, mensaje, reloj.instant()));
    }
}