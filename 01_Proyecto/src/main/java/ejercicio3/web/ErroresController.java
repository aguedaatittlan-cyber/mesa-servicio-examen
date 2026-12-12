package ejercicio3.web;

import ejercicio3.servicio.FalloNegocio;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class ErroresController {
    @ExceptionHandler(FalloNegocio.class)
    ModelAndView negocio(FalloNegocio error) {
        int codigo = switch (error.clase) {
            case ENTRADA -> 400;
            case AUSENTE -> 404;
            case CONFLICTO -> 409;
        };
        return vista(codigo, error.getMessage());
    }

    @ExceptionHandler(BindException.class)
    ModelAndView formulario(BindException error) {
        String mensaje = error.getFieldErrors().stream()
                .map(campo -> campo.getField() + " (" + campo.getDefaultMessage() + ")")
                .distinct().reduce((a, b) -> a + ", " + b).orElse("Revise los datos ingresados");
        return vista(400, mensaje);
    }

    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ModelAndView entrada(Exception error) { return vista(400, "Revise el formato y los campos obligatorios."); }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ModelAndView concurrencia() { return vista(409, "Versión obsoleta. Vuelva a abrir la solicitud."); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ModelAndView integridad() { return vista(409, "La operación incumple una restricción de datos."); }

    private ModelAndView vista(int codigo, String mensaje) {
        var respuesta = new ModelAndView("error-negocio");
        respuesta.setStatus(org.springframework.http.HttpStatusCode.valueOf(codigo));
        respuesta.addObject("codigo", codigo);
        respuesta.addObject("mensaje", mensaje);
        return respuesta;
    }
}