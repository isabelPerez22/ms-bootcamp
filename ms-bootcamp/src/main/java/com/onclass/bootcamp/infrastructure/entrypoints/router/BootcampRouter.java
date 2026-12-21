package com.onclass.bootcamp.infrastructure.entrypoints.router;

import org.springframework.context.annotation.Configuration;

/**
 * Rutas funcionales del microservicio. Aún no hay endpoints.
 *
 * <p>No se registra todavía un bean RouterFunction vacío porque
 * RouterFunctions.route().build() sin rutas lanza IllegalStateException al arrancar.
 */
@Configuration
public class BootcampRouter {

    // Ejemplo de referencia para documentar rutas funcionales en Swagger.
    // Reemplazar path, handler y método por los reales al crear el primer endpoint.
    //
    // @Bean
    // @RouterOperations({
    //     @RouterOperation(
    //         path = "/api/ejemplo",
    //         method = RequestMethod.GET,
    //         beanClass = BootcampHandler.class,
    //         beanMethod = "metodoDelHandler",
    //         operation = @Operation(
    //             operationId = "metodoDelHandler",
    //             summary = "Descripción breve de la operación"
    //         )
    //     )
    // })
    // public RouterFunction<ServerResponse> bootcampRoutes(BootcampHandler handler) {
    //     return RouterFunctions.route()
    //             .GET("/api/ejemplo", handler::metodoDelHandler)
    //             .build();
    // }
}
