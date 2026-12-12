package ejercicio2;

interface EstadoSolicitud {
    Estado codigo();

    default EstadoSolicitud asignar(String tecnico) { throw rechazo("asignar"); }
    default EstadoSolicitud iniciar(String tecnico) { throw rechazo("iniciar"); }
    default EstadoSolicitud esperar(String motivo) { throw rechazo("poner en espera"); }
    default EstadoSolicitud reanudar(String observacion) { throw rechazo("reanudar"); }
    default EstadoSolicitud resolver(String diagnostico) { throw rechazo("resolver"); }
    default EstadoSolicitud cancelar(String motivo) { throw rechazo("cancelar"); }

    private IllegalStateException rechazo(String accion) {
        return new IllegalStateException("No se puede " + accion + " desde " + codigo());
    }

    private static void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio");
        }
    }

    final class Registrada implements EstadoSolicitud {
        public Estado codigo() { return Estado.REGISTRADA; }

        public EstadoSolicitud asignar(String tecnico) {
            exigirTexto(tecnico, "El técnico");
            return new Asignada();
        }

        public EstadoSolicitud cancelar(String motivo) {
            exigirTexto(motivo, "El motivo");
            return new Cancelada();
        }
    }

    final class Asignada implements EstadoSolicitud {
        public Estado codigo() { return Estado.ASIGNADA; }

        public EstadoSolicitud iniciar(String tecnico) {
            if (tecnico == null || tecnico.isBlank()) {
                throw new IllegalStateException("La solicitud requiere un técnico asignado");
            }
            return new EnAtencion();
        }

        public EstadoSolicitud cancelar(String motivo) {
            exigirTexto(motivo, "El motivo");
            return new Cancelada();
        }
    }

    final class EnAtencion implements EstadoSolicitud {
        public Estado codigo() { return Estado.EN_ATENCION; }

        public EstadoSolicitud esperar(String motivo) {
            exigirTexto(motivo, "El motivo");
            return new EnEspera();
        }

        public EstadoSolicitud resolver(String diagnostico) {
            exigirTexto(diagnostico, "El diagnóstico");
            return new Resuelta();
        }
    }

    final class EnEspera implements EstadoSolicitud {
        public Estado codigo() { return Estado.EN_ESPERA; }

        public EstadoSolicitud reanudar(String observacion) {
            exigirTexto(observacion, "La observación");
            return new EnAtencion();
        }
    }

    final class Resuelta implements EstadoSolicitud {
        public Estado codigo() { return Estado.RESUELTA; }
    }

    final class Cancelada implements EstadoSolicitud {
        public Estado codigo() { return Estado.CANCELADA; }
    }
}