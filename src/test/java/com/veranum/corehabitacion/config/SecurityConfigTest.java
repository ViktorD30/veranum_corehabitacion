package com.veranum.corehabitacion.config;

import com.veranum.corehabitacion.controller.HabitacionController;
import com.veranum.corehabitacion.service.HabitacionService;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = HabitacionController.class,
    properties = "jwt.secret=CLAVE_FICTICIA_SOLO_PARA_TESTS_1234567890"
)
@Import({SecurityConfig.class, JwtConfig.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecretKey secretKey;

    @MockitoBean
    private HabitacionService habitacionService;

    private static final String URL =
            "/api/v1/habitaciones";

    @Test
    void rechazarSolicitudSinJwt() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));

        verifyNoInteractions(habitacionService);
    }

    @Test
    void permitirListadoAdmin() throws Exception {

        when(habitacionService.obtenerTodas())
                .thenReturn(List.of());

        mockMvc.perform(
                get(URL).header(
                    HttpHeaders.AUTHORIZATION,
                    bearer("ADMIN")
                )
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.codigo").value(200));

        verify(habitacionService).obtenerTodas();
    }

    @Test
    void permitirConsultaHabitacionCliente() throws Exception {

        mockMvc.perform(
                get(URL + "/1").header(
                    HttpHeaders.AUTHORIZATION,
                    bearer("CLIENTE")
                )
        )
        .andExpect(status().isOk());

        verify(habitacionService).obtenerPorId(1L);
    }

    @Test
    void impedirEliminarHabitacionCliente() throws Exception {

        mockMvc.perform(
                delete(URL + "/1").header(
                    HttpHeaders.AUTHORIZATION,
                    bearer("CLIENTE")
                )
        )
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.codigo").value(403));

        verifyNoInteractions(habitacionService);
    }

    @Test
    void impedirEliminarHabitacionRecepcionista() throws Exception {

        mockMvc.perform(
                delete(URL + "/1").header(
                    HttpHeaders.AUTHORIZATION,
                    bearer("RECEPCIONISTA")
                )
        )
        .andExpect(status().isForbidden());

        verifyNoInteractions(habitacionService);
    }

    @Test
    void permitirEliminarHabitacionAdmin() throws Exception {

        mockMvc.perform(
                delete(URL + "/1").header(
                    HttpHeaders.AUTHORIZATION,
                    bearer("ADMIN")
                )
        )
        .andExpect(status().isOk());

        verify(habitacionService).eliminar(1L);
    }

    private String bearer(String rol) throws Exception {

        Instant ahora = Instant.now();

        JWTClaimsSet claims =
                new JWTClaimsSet.Builder()
                        .issuer("veranum-coreusuario")
                        .subject("11111111-1")
                        .claim("rol", rol)
                        .issueTime(Date.from(ahora))
                        .expirationTime(
                            Date.from(ahora.plusSeconds(3600))
                        )
                        .build();

        SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        jwt.sign(new MACSigner(secretKey.getEncoded()));

        return "Bearer " + jwt.serialize();
    }
}